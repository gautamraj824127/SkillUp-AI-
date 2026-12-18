package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.firebase.AuthSessionStore
import com.example.firebase.DataStoreAuthSessionStore
import com.example.firebase.GoogleTokenResult
import com.example.firebase.authStateFlow
import com.example.firebase.clearGoogleCredentialStateSafely
import com.example.firebase.fetchGoogleIdTokenInteractive
import com.example.firebase.fetchGoogleIdTokenSilent
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_VM_TAG = "AuthSessionVM"

data class AuthUserSnapshot(
    val uid: String,
    val displayName: String,
    val email: String?,
    val emailVerified: Boolean,
    val providerId: String
)

sealed interface AuthSessionState {
    data object RestoringSession : AuthSessionState

    data class SignedOut(
        val isCheckingSilentRestore: Boolean = false,
        val errorMessage: String? = null,
        val explicitlySignedOut: Boolean = false
    ) : AuthSessionState

    data object SigningIn : AuthSessionState

    data class Authenticated(val user: AuthUserSnapshot) : AuthSessionState

    data object SigningOut : AuthSessionState
}

data class SessionTokenDiagnostics(
    val uid: String,
    val email: String?,
    val emailVerified: Boolean,
    val providerId: String,
    val idTokenValid: Boolean,
    val tokenExpirationEpochSeconds: Long,
    val explicitlySignedOutFlag: Boolean,
    val note: String
)

interface AuthBackendGateway {
    fun currentUser(): AuthUserSnapshot?
    fun authStateChanges(): Flow<AuthUserSnapshot?>
    suspend fun signInWithGoogleIdToken(idToken: String): AuthUserSnapshot
    suspend fun signOut()
    suspend fun fetchFreshIdToken(forceRefresh: Boolean = false): Pair<String?, Long>
}

class FirebaseAuthBackendGateway(
    private val auth: FirebaseAuth = Firebase.auth
) : AuthBackendGateway {

    override fun currentUser(): AuthUserSnapshot? = auth.currentUser?.toSnapshot()

    override fun authStateChanges(): Flow<AuthUserSnapshot?> =
        auth.authStateFlow().map { it?.toSnapshot() }

    override suspend fun signInWithGoogleIdToken(idToken: String): AuthUserSnapshot {
        val result = auth.signInWithCredential(
            GoogleAuthProvider.getCredential(idToken, null)
        ).await()
        val firebaseUser = result.user ?: auth.currentUser
            ?: throw IllegalStateException("Firebase sign-in succeeded without an active user session.")
        // Warm up the ID token immediately without failing sign-in on transient offline conditions.
        runCatching { firebaseUser.getIdToken(false).await() }
        return firebaseUser.toSnapshot()
    }

    override suspend fun signOut() {
        auth.signOut()
    }

    override suspend fun fetchFreshIdToken(forceRefresh: Boolean): Pair<String?, Long> {
        val user = auth.currentUser ?: return null to 0L
        val tokenResult = user.getIdToken(forceRefresh).await()
        return tokenResult.token to (tokenResult.expirationTimestamp)
    }

    private fun FirebaseUser.toSnapshot(): AuthUserSnapshot {
        val primaryProvider = providerData
            .firstOrNull { it.providerId != "firebase" }
            ?.providerId
            ?: providerId
        return AuthUserSnapshot(
            uid = uid,
            displayName = displayName?.takeIf { it.isNotBlank() } ?: "Skill Up Learner",
            email = email,
            emailVerified = isEmailVerified,
            providerId = primaryProvider
        )
    }
}

/**
 * Pure coroutine Auth Session Controller decoupled from Android UI so signup, login,
 * explicit logout, and cold restart session restoration can be rigorously unit-tested.
 */
class AuthSessionController(
    private val gateway: AuthBackendGateway,
    private val store: AuthSessionStore,
    private val scope: CoroutineScope
) {
    private val initialUser = gateway.currentUser()
    private val _state = MutableStateFlow<AuthSessionState>(
        if (initialUser != null) AuthSessionState.Authenticated(initialUser)
        else AuthSessionState.RestoringSession
    )
    val state: StateFlow<AuthSessionState> = _state.asStateFlow()

    @Volatile
    private var authTransitionInFlight = false
    private var silentRestoreJob: Job? = null
    private var hasAttemptedSilentRestore = false

    init {
        observeFirebaseAuthState()
    }

    private fun observeFirebaseAuthState() {
        scope.launch {
            gateway.authStateChanges().collect { user ->
                // Never clobber an active sign-in or sign-out transition with intermediate null emissions.
                if (authTransitionInFlight) return@collect

                if (user != null) {
                    silentRestoreJob?.cancel()
                    silentRestoreJob = null
                    _state.value = AuthSessionState.Authenticated(user)
                } else {
                    val wasExplicitlySignedOut = store.isExplicitlySignedOut()
                    val current = _state.value
                    val preservedError = (current as? AuthSessionState.SignedOut)?.errorMessage
                    _state.value = AuthSessionState.SignedOut(
                        isCheckingSilentRestore = false,
                        errorMessage = preservedError,
                        explicitlySignedOut = wasExplicitlySignedOut
                    )
                }
            }
        }
    }

    fun trySilentRestoreIfEligible(fetchSilentToken: suspend () -> GoogleTokenResult) {
        if (hasAttemptedSilentRestore || authTransitionInFlight) return
        val current = _state.value
        if (current is AuthSessionState.Authenticated || current is AuthSessionState.SigningIn) return
        if (current is AuthSessionState.SignedOut && current.explicitlySignedOut) return

        hasAttemptedSilentRestore = true
        silentRestoreJob?.cancel()
        silentRestoreJob = scope.launch {
            if (gateway.currentUser() != null) {
                _state.value = AuthSessionState.Authenticated(gateway.currentUser()!!)
                return@launch
            }
            if (store.isExplicitlySignedOut()) {
                _state.value = AuthSessionState.SignedOut(
                    isCheckingSilentRestore = false,
                    explicitlySignedOut = true
                )
                return@launch
            }

            _state.value = AuthSessionState.SignedOut(
                isCheckingSilentRestore = true,
                explicitlySignedOut = false
            )

            when (val tokenRes = fetchSilentToken()) {
                is GoogleTokenResult.Success -> {
                    completeSignInWithIdToken(tokenRes.idToken, surfaceErrors = false)
                }
                else -> {
                    if (!authTransitionInFlight && gateway.currentUser() == null) {
                        _state.value = AuthSessionState.SignedOut(
                            isCheckingSilentRestore = false,
                            explicitlySignedOut = false
                        )
                    }
                }
            }
        }
    }

    fun signInInteractive(fetchInteractiveToken: suspend () -> GoogleTokenResult) {
        if (authTransitionInFlight) return
        silentRestoreJob?.cancel()
        silentRestoreJob = null
        authTransitionInFlight = true
        _state.value = AuthSessionState.SigningIn

        scope.launch {
            try {
                when (val tokenRes = fetchInteractiveToken()) {
                    is GoogleTokenResult.Success -> {
                        completeSignInWithIdToken(tokenRes.idToken, surfaceErrors = true)
                    }
                    GoogleTokenResult.Cancelled, GoogleTokenResult.NoAuthorizedAccount -> {
                        authTransitionInFlight = false
                        val explicitOut = store.isExplicitlySignedOut()
                        _state.value = AuthSessionState.SignedOut(
                            isCheckingSilentRestore = false,
                            errorMessage = null,
                            explicitlySignedOut = explicitOut
                        )
                    }
                    is GoogleTokenResult.Failure -> {
                        authTransitionInFlight = false
                        val explicitOut = store.isExplicitlySignedOut()
                        _state.value = AuthSessionState.SignedOut(
                            isCheckingSilentRestore = false,
                            errorMessage = tokenRes.message,
                            explicitlySignedOut = explicitOut
                        )
                    }
                }
            } catch (e: CancellationException) {
                authTransitionInFlight = false
                throw e
            } catch (e: Exception) {
                authTransitionInFlight = false
                val explicitOut = store.isExplicitlySignedOut()
                _state.value = AuthSessionState.SignedOut(
                    isCheckingSilentRestore = false,
                    errorMessage = e.localizedMessage ?: "Sign in failed. Please try again.",
                    explicitlySignedOut = explicitOut
                )
            }
        }
    }

    private suspend fun completeSignInWithIdToken(idToken: String, surfaceErrors: Boolean) {
        authTransitionInFlight = true
        try {
            // NonCancellable protects Firebase Auth session persistence if the Activity
            // recomposes or rotates right as Google Sign-In finishes.
            val signedInUser = withContext(NonCancellable) {
                val user = gateway.signInWithGoogleIdToken(idToken)
                store.setExplicitlySignedOut(false)
                user
            }
            _state.value = AuthSessionState.Authenticated(signedInUser)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AUTH_VM_TAG, "Firebase signInWithCredential failed", e)
            val explicitOut = store.isExplicitlySignedOut()
            _state.value = AuthSessionState.SignedOut(
                isCheckingSilentRestore = false,
                errorMessage = if (surfaceErrors) {
                    e.localizedMessage ?: "Firebase authentication failed. Please try again."
                } else null,
                explicitlySignedOut = explicitOut
            )
        } finally {
            authTransitionInFlight = false
        }
    }

    fun signOut(clearCredentials: suspend () -> Unit) {
        silentRestoreJob?.cancel()
        silentRestoreJob = null
        authTransitionInFlight = true
        hasAttemptedSilentRestore = true
        _state.value = AuthSessionState.SigningOut

        scope.launch {
            try {
                withContext(NonCancellable) {
                    store.setExplicitlySignedOut(true)
                    runCatching { clearCredentials() }
                    gateway.signOut()
                }
            } finally {
                authTransitionInFlight = false
                _state.value = AuthSessionState.SignedOut(
                    isCheckingSilentRestore = false,
                    errorMessage = null,
                    explicitlySignedOut = true
                )
            }
        }
    }

    suspend fun runSessionDiagnostics(): SessionTokenDiagnostics {
        val user = gateway.currentUser()
        val explicitOut = store.isExplicitlySignedOut()
        if (user == null) {
            return SessionTokenDiagnostics(
                uid = "none",
                email = null,
                emailVerified = false,
                providerId = "none",
                idTokenValid = false,
                tokenExpirationEpochSeconds = 0L,
                explicitlySignedOutFlag = explicitOut,
                note = "No active Firebase Auth session."
            )
        }
        return try {
            val (token, exp) = gateway.fetchFreshIdToken(forceRefresh = false)
            val valid = !token.isNullOrBlank()
            SessionTokenDiagnostics(
                uid = user.uid,
                email = user.email,
                emailVerified = user.emailVerified,
                providerId = user.providerId,
                idTokenValid = valid,
                tokenExpirationEpochSeconds = exp,
                explicitlySignedOutFlag = explicitOut,
                note = if (valid) "Active Firebase session & valid ID token." else "Empty ID token returned."
            )
        } catch (e: Exception) {
            SessionTokenDiagnostics(
                uid = user.uid,
                email = user.email,
                emailVerified = user.emailVerified,
                providerId = user.providerId,
                idTokenValid = false,
                tokenExpirationEpochSeconds = 0L,
                explicitlySignedOutFlag = explicitOut,
                note = "Token refresh failed: ${e.localizedMessage ?: "unknown error"}"
            )
        }
    }
}

class AuthSessionViewModel(application: Application) : AndroidViewModel(application) {
    private val controller = AuthSessionController(
        gateway = FirebaseAuthBackendGateway(),
        store = DataStoreAuthSessionStore(application.applicationContext),
        scope = viewModelScope
    )

    val authState: StateFlow<AuthSessionState> = controller.state

    fun attemptSilentRestore(context: Context, credentialManager: CredentialManager) {
        controller.trySilentRestoreIfEligible {
            fetchGoogleIdTokenSilent(context, credentialManager)
        }
    }

    fun signInWithGoogle(context: Context, credentialManager: CredentialManager) {
        controller.signInInteractive {
            fetchGoogleIdTokenInteractive(context, credentialManager)
        }
    }

    fun signOut(credentialManager: CredentialManager) {
        controller.signOut {
            clearGoogleCredentialStateSafely(credentialManager)
        }
    }

    suspend fun verifySessionDiagnostics(): SessionTokenDiagnostics =
        controller.runSessionDiagnostics()
}
