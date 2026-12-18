package com.example

import com.example.firebase.AuthSessionStore
import com.example.firebase.GoogleTokenResult
import com.example.viewmodel.AuthBackendGateway
import com.example.viewmodel.AuthSessionController
import com.example.viewmodel.AuthSessionState
import com.example.viewmodel.AuthUserSnapshot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthSessionStateMachineTest {

    private class InMemoryAuthSessionStore(
        initialExplicitlySignedOut: Boolean = false
    ) : AuthSessionStore {
        var explicitlySignedOut: Boolean = initialExplicitlySignedOut

        override suspend fun isExplicitlySignedOut(): Boolean = explicitlySignedOut

        override suspend fun setExplicitlySignedOut(signedOut: Boolean) {
            explicitlySignedOut = signedOut
        }
    }

    private class FakeAuthBackendGateway(
        initialUser: AuthUserSnapshot? = null
    ) : AuthBackendGateway {
        var activeUser: AuthUserSnapshot? = initialUser
        val authStream = MutableSharedFlow<AuthUserSnapshot?>(replay = 1)
        var signInDelayMs: Long = 0L
        var emitNullDuringSignIn: Boolean = false
        var signOutCalls: Int = 0
        var fakeToken: String? = "fake-firebase-id-token"
        var fakeExp: Long = 1_900_000_000L

        init {
            authStream.tryEmit(initialUser)
        }

        override fun currentUser(): AuthUserSnapshot? = activeUser

        override fun authStateChanges(): Flow<AuthUserSnapshot?> = authStream

        override suspend fun signInWithGoogleIdToken(idToken: String): AuthUserSnapshot {
            if (emitNullDuringSignIn) {
                // Simulates transient null emission from FirebaseAuth.AuthStateListener
                // while Credential Manager hands control back to the Activity.
                authStream.emit(null)
            }
            if (signInDelayMs > 0L) {
                delay(signInDelayMs)
            }
            val signedIn = AuthUserSnapshot(
                uid = "uid_new_student_001",
                displayName = "Aarav Sharma",
                email = "aarav@example.com",
                emailVerified = true,
                providerId = "google.com"
            )
            activeUser = signedIn
            authStream.emit(signedIn)
            return signedIn
        }

        override suspend fun signOut() {
            signOutCalls++
            activeUser = null
            authStream.emit(null)
        }

        override suspend fun fetchFreshIdToken(forceRefresh: Boolean): Pair<String?, Long> {
            return if (activeUser != null) fakeToken to fakeExp else null to 0L
        }
    }

    @Test
    fun signupPersistsSessionAndIgnoresTransientNullAuthStreamEmissions() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val controllerScope = TestScope(dispatcher)
        val gateway = FakeAuthBackendGateway(initialUser = null).apply {
            signInDelayMs = 50L
            emitNullDuringSignIn = true
        }
        val store = InMemoryAuthSessionStore(initialExplicitlySignedOut = true)
        val controller = AuthSessionController(gateway, store, controllerScope)

        controllerScope.advanceUntilIdle()
        assertTrue(controller.state.value is AuthSessionState.SignedOut)

        controller.signInInteractive {
            GoogleTokenResult.Success("google-id-token-signup")
        }
        assertEquals(AuthSessionState.SigningIn, controller.state.value)

        controllerScope.advanceUntilIdle()

        val finalState = controller.state.value
        assertTrue("Expected Authenticated after signup, got $finalState", finalState is AuthSessionState.Authenticated)
        assertEquals("uid_new_student_001", (finalState as AuthSessionState.Authenticated).user.uid)
        assertFalse("Signup must clear explicit logout flag", store.explicitlySignedOut)
    }

    @Test
    fun coldRestartWithPersistedFirebaseUserStartsAuthenticatedWithoutFlashingSignedOut() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val controllerScope = TestScope(dispatcher)
        val persistedUser = AuthUserSnapshot(
            uid = "uid_persisted_99",
            displayName = "Priya Verma",
            email = "priya@example.com",
            emailVerified = true,
            providerId = "google.com"
        )
        val gateway = FakeAuthBackendGateway(initialUser = persistedUser)
        val store = InMemoryAuthSessionStore(initialExplicitlySignedOut = false)
        val controller = AuthSessionController(gateway, store, controllerScope)

        // Immediately Authenticated before even advancing coroutines (prevents logged-out flicker)
        val initial = controller.state.value
        assertTrue(initial is AuthSessionState.Authenticated)
        assertEquals("uid_persisted_99", (initial as AuthSessionState.Authenticated).user.uid)

        controllerScope.advanceUntilIdle()
        assertTrue(controller.state.value is AuthSessionState.Authenticated)
    }

    @Test
    fun explicitLogoutBlocksSilentAutoSignInAndClearsCredentials() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val controllerScope = TestScope(dispatcher)
        val existingUser = AuthUserSnapshot(
            uid = "uid_logged_in_42",
            displayName = "Rohan Gupta",
            email = "rohan@example.com",
            emailVerified = true,
            providerId = "google.com"
        )
        val gateway = FakeAuthBackendGateway(initialUser = existingUser)
        val store = InMemoryAuthSessionStore(initialExplicitlySignedOut = false)
        val controller = AuthSessionController(gateway, store, controllerScope)
        controllerScope.advanceUntilIdle()

        var clearedCredentials = false
        controller.signOut {
            clearedCredentials = true
        }
        controllerScope.advanceUntilIdle()

        assertTrue(clearedCredentials)
        assertEquals(1, gateway.signOutCalls)
        assertTrue(store.explicitlySignedOut)

        val afterLogout = controller.state.value
        assertTrue(afterLogout is AuthSessionState.SignedOut)
        assertTrue((afterLogout as AuthSessionState.SignedOut).explicitlySignedOut)

        // Even on a fresh controller instance (simulating app restart after logout),
        // silent auto sign-in must NOT auto-log the user back in.
        val restartedController = AuthSessionController(gateway, store, controllerScope)
        controllerScope.advanceUntilIdle()
        var silentFetcherCalled = false
        restartedController.trySilentRestoreIfEligible {
            silentFetcherCalled = true
            GoogleTokenResult.Success("should-never-be-used")
        }
        controllerScope.advanceUntilIdle()

        assertFalse("Silent restore must be blocked after explicit logout", silentFetcherCalled)
        assertTrue(restartedController.state.value is AuthSessionState.SignedOut)
    }

    @Test
    fun returningUserWithoutExplicitLogoutRestoresViaSilentGoogleToken() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val controllerScope = TestScope(dispatcher)
        val gateway = FakeAuthBackendGateway(initialUser = null)
        val store = InMemoryAuthSessionStore(initialExplicitlySignedOut = false)
        val controller = AuthSessionController(gateway, store, controllerScope)
        controllerScope.advanceUntilIdle()

        controller.trySilentRestoreIfEligible {
            GoogleTokenResult.Success("silent-google-token")
        }
        controllerScope.advanceUntilIdle()

        val restored = controller.state.value
        assertTrue(restored is AuthSessionState.Authenticated)
        assertEquals("uid_new_student_001", (restored as AuthSessionState.Authenticated).user.uid)
    }

    @Test
    fun cancelledAndFailedInteractiveSignInReturnCleanlyToSignedOut() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val controllerScope = TestScope(dispatcher)
        val gateway = FakeAuthBackendGateway(initialUser = null)
        val store = InMemoryAuthSessionStore(initialExplicitlySignedOut = false)
        val controller = AuthSessionController(gateway, store, controllerScope)
        controllerScope.advanceUntilIdle()

        controller.signInInteractive { GoogleTokenResult.Cancelled }
        controllerScope.advanceUntilIdle()
        val afterCancel = controller.state.value as AuthSessionState.SignedOut
        assertNull(afterCancel.errorMessage)

        controller.signInInteractive { GoogleTokenResult.Failure("No internet connection") }
        controllerScope.advanceUntilIdle()
        val afterFailure = controller.state.value as AuthSessionState.SignedOut
        assertEquals("No internet connection", afterFailure.errorMessage)
    }

    @Test
    fun runSessionDiagnosticsReportsValidTokenAndSignedOutStates() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val controllerScope = TestScope(dispatcher)
        val gateway = FakeAuthBackendGateway(initialUser = null)
        val store = InMemoryAuthSessionStore(initialExplicitlySignedOut = true)
        val controller = AuthSessionController(gateway, store, controllerScope)
        controllerScope.advanceUntilIdle()

        val signedOutDiag = controller.runSessionDiagnostics()
        assertFalse(signedOutDiag.idTokenValid)
        assertTrue(signedOutDiag.explicitlySignedOutFlag)

        controller.signInInteractive { GoogleTokenResult.Success("valid-google-token") }
        controllerScope.advanceUntilIdle()

        val activeDiag = controller.runSessionDiagnostics()
        assertTrue(activeDiag.idTokenValid)
        assertFalse(activeDiag.explicitlySignedOutFlag)
        assertEquals("uid_new_student_001", activeDiag.uid)
        assertEquals("google.com", activeDiag.providerId)
    }
}
