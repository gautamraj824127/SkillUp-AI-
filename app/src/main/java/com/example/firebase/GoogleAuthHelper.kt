package com.example.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "Auth"

sealed interface GoogleTokenResult {
    data class Success(val idToken: String) : GoogleTokenResult
    data object Cancelled : GoogleTokenResult
    data object NoAuthorizedAccount : GoogleTokenResult
    data class Failure(val message: String) : GoogleTokenResult
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

/**
 * Silent Credential Manager lookup for returning users who have NOT explicitly signed out.
 */
suspend fun fetchGoogleIdTokenSilent(
    context: Context,
    credentialManager: CredentialManager
): GoogleTokenResult {
    val clientId = runCatching { context.getString(R.string.default_web_client_id) }
        .getOrNull()
        ?.takeIf { it.isNotBlank() }
        ?: return GoogleTokenResult.NoAuthorizedAccount

    val activity = context.findActivity() ?: return GoogleTokenResult.NoAuthorizedAccount

    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()

    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    return try {
        val cred = credentialManager.getCredential(activity, request).credential
        if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
            GoogleTokenResult.Success(token)
        } else {
            GoogleTokenResult.NoAuthorizedAccount
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: NoCredentialException) {
        Log.d(AUTH_TAG, "No authorized Google account for silent restore: ${e.message}")
        GoogleTokenResult.NoAuthorizedAccount
    } catch (e: GetCredentialCancellationException) {
        GoogleTokenResult.Cancelled
    } catch (e: Exception) {
        Log.d(AUTH_TAG, "Silent Google restore unavailable: ${e.message}")
        GoogleTokenResult.NoAuthorizedAccount
    }
}

/**
 * Interactive Google Sign-In / Signup via Jetpack Credential Manager.
 * Returns only the verified Google ID Token so Firebase sign-in can complete inside
 * a lifecycle-safe ViewModel scope with NonCancellable persistence.
 */
suspend fun fetchGoogleIdTokenInteractive(
    context: Context,
    credentialManager: CredentialManager
): GoogleTokenResult {
    val clientId = runCatching { context.getString(R.string.default_web_client_id) }
        .getOrNull()
        ?.takeIf { it.isNotBlank() }
        ?: return GoogleTokenResult.Failure(
            "Google Sign-In configuration missing: default_web_client_id not found."
        )

    val activity = context.findActivity()
        ?: return GoogleTokenResult.Failure(
            "Unable to start Google Sign-In without an active Activity context."
        )

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    return try {
        val cred = credentialManager.getCredential(activity, request).credential
        if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
            GoogleTokenResult.Success(token)
        } else {
            GoogleTokenResult.Failure("Unexpected credential type returned by Google Sign-In.")
        }
    } catch (e: GetCredentialCancellationException) {
        Log.w(AUTH_TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
        GoogleTokenResult.Cancelled
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(AUTH_TAG, "Google Sign-In failed", e)
        GoogleTokenResult.Failure(
            e.localizedMessage ?: "Google Sign-In failed. Please try again."
        )
    }
}

suspend fun clearGoogleCredentialStateSafely(credentialManager: CredentialManager) {
    withContext(NonCancellable) {
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.w(AUTH_TAG, "Failed to clear Credential Manager state: ${e.message}")
        }
    }
}
