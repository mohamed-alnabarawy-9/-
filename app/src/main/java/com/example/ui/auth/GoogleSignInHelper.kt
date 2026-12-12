package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val TAG = "Auth"
private const val CREDENTIAL_TIMEOUT_MS = 25_000L
private const val FIREBASE_AUTH_TIMEOUT_MS = 20_000L

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
): Job {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return Job().apply { complete() }
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return Job().apply { complete() }
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return Job().apply { complete() }
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    return scope.launch {
        try {
            val cred = withTimeout(12_000L) {
                credentialManager.getCredential(activity, request).credential
            }
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                withTimeout(FIREBASE_AUTH_TIMEOUT_MS) {
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                }
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "Silent Google Sign-In timed out", e)
            onUnauthenticated()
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
    onAuthCancelled: () -> Unit = {}
): Job {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return Job().apply { complete() }
    }
    val activity = context.findActivity() ?: run {
        onAuthError("تعذّر العثور على نافذة التطبيق لتسجيل الدخول.")
        return Job().apply { complete() }
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("إعدادات تسجيل الدخول بحساب جوجل غير مكتملة.")
        return Job().apply { complete() }
    }
    if (clientId.isBlank() || clientId.startsWith("placeholder")) {
        onAuthError("ملف ربط Google Sign-In غير مكتمل في هذه النسخة.")
        return Job().apply { complete() }
    }

    return scope.launch {
        try {
            val cred = requestGoogleCredentialWithFallback(activity, credentialManager, clientId)
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                withTimeout(FIREBASE_AUTH_TIMEOUT_MS) {
                    Firebase.auth.signInWithCredential(
                        GoogleAuthProvider.getCredential(token, null)
                    ).await()
                }
                onAuthSuccess()
            } else {
                onAuthError("نوع بيانات اعتماد غير متوقع من حساب جوجل.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Google Sign-In timed out", e)
            onAuthError("انتهت مهلة الاتصال بجوجل. تأكد من الإنترنت وأعد المحاولة.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "تعذّر تسجيل الدخول بحساب جوجل. أعد المحاولة.")
        }
    }
}

private suspend fun requestGoogleCredentialWithFallback(
    activity: Activity,
    credentialManager: CredentialManager,
    clientId: String
): androidx.credentials.Credential {
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val primaryRequest = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    return try {
        withTimeout(CREDENTIAL_TIMEOUT_MS) {
            credentialManager.getCredential(activity, primaryRequest).credential
        }
    } catch (e: GetCredentialCancellationException) {
        throw e
    } catch (e: TimeoutCancellationException) {
        throw e
    } catch (e: CancellationException) {
        throw e
    } catch (e: NoCredentialException) {
        Log.w(TAG, "GetSignInWithGoogleOption returned NoCredentialException; trying GetGoogleIdOption fallback", e)
        val fallbackOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(false)
            .build()
        val fallbackRequest = GetCredentialRequest.Builder()
            .addCredentialOption(fallbackOption)
            .build()
        withTimeout(CREDENTIAL_TIMEOUT_MS) {
            credentialManager.getCredential(activity, fallbackRequest).credential
        }
    } catch (e: GetCredentialException) {
        Log.w(TAG, "Primary Google Sign-In failed (${e.type}); trying GetGoogleIdOption fallback", e)
        val fallbackOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(false)
            .build()
        val fallbackRequest = GetCredentialRequest.Builder()
            .addCredentialOption(fallbackOption)
            .build()
        withTimeout(CREDENTIAL_TIMEOUT_MS) {
            credentialManager.getCredential(activity, fallbackRequest).credential
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
