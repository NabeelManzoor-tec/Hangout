package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "Auth"

internal tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type returned")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(AUTH_TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed")
        }
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

fun hasPasswordProvider(user: FirebaseUser?): Boolean {
    return user?.providerData?.any { it.providerId == EmailAuthProvider.PROVIDER_ID } == true
}

suspend fun linkEmailPasswordCredential(
    email: String,
    password: String,
): Result<Unit> {
    val user = Firebase.auth.currentUser
        ?: return Result.failure(IllegalStateException("Sign in with Google first."))
    val cleanEmail = email.trim()
    if (cleanEmail.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
        return Result.failure(IllegalArgumentException("Enter a valid email address."))
    }
    if (password.length < 6) {
        return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
    }
    return try {
        val credential = EmailAuthProvider.getCredential(cleanEmail, password)
        user.linkWithCredential(credential).await()
        user.reload().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseAuthException) {
        val message = when (e.errorCode) {
            "ERROR_OPERATION_NOT_ALLOWED" ->
                "Enable Email/Password under Authentication → Sign-in method in the Firebase Console first."
            "ERROR_PROVIDER_ALREADY_LINKED" ->
                "An email & password credential is already linked to this account."
            "ERROR_CREDENTIAL_ALREADY_IN_USE", "ERROR_EMAIL_ALREADY_IN_USE" ->
                "This email is already linked to another account."
            "ERROR_WEAK_PASSWORD" ->
                "Choose a stronger password (at least 6 characters)."
            else -> e.localizedMessage ?: "Could not link email & password."
        }
        Result.failure(IllegalStateException(message, e))
    } catch (e: Exception) {
        Result.failure(e)
    }
}

suspend fun updateLinkedPassword(newPassword: String): Result<Unit> {
    val user = Firebase.auth.currentUser
        ?: return Result.failure(IllegalStateException("Sign in with Google first."))
    if (newPassword.length < 6) {
        return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
    }
    return try {
        user.updatePassword(newPassword).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (_: FirebaseAuthRecentLoginRequiredException) {
        Result.failure(IllegalStateException("For security, sign out and sign back in with Google before updating your password."))
    } catch (e: Exception) {
        Result.failure(e)
    }
}

suspend fun signInWithEmailPasswordCredential(
    email: String,
    password: String,
): Result<Unit> {
    val cleanEmail = email.trim()
    if (cleanEmail.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
        return Result.failure(IllegalArgumentException("Enter a valid email address."))
    }
    if (password.isEmpty()) {
        return Result.failure(IllegalArgumentException("Enter your password."))
    }
    return try {
        val credential = EmailAuthProvider.getCredential(cleanEmail, password)
        Firebase.auth.signInWithCredential(credential).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseAuthException) {
        val message = when (e.errorCode) {
            "ERROR_OPERATION_NOT_ALLOWED" ->
                "Enable Email/Password under Authentication → Sign-in method in the Firebase Console first."
            "ERROR_INVALID_CREDENTIAL", "ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND" ->
                "Incorrect email or password. Make sure you set a password in Profile first, or tap Forgot password."
            "ERROR_INVALID_EMAIL" ->
                "Enter a valid email address."
            "ERROR_USER_DISABLED" ->
                "This account has been disabled."
            "ERROR_TOO_MANY_REQUESTS" ->
                "Too many attempts. Please wait a moment and try again."
            else -> e.localizedMessage ?: "Could not sign in with email & password."
        }
        Result.failure(IllegalStateException(message, e))
    } catch (e: Exception) {
        Result.failure(e)
    }
}

suspend fun sendPasswordResetEmailSafe(email: String): Result<Unit> {
    val cleanEmail = email.trim()
    if (cleanEmail.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
        return Result.failure(IllegalArgumentException("Enter a valid email address."))
    }
    return try {
        Firebase.auth.sendPasswordResetEmail(cleanEmail).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseAuthException) {
        val message = if (e.errorCode == "ERROR_OPERATION_NOT_ALLOWED") {
            "Enable Email/Password under Authentication → Sign-in method in the Firebase Console first."
        } else {
            e.localizedMessage ?: "Could not send password reset email."
        }
        Result.failure(IllegalStateException(message, e))
    } catch (e: Exception) {
        Result.failure(e)
    }
}
