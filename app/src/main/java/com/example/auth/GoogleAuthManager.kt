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
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val TAG = "GoogleAuthManager"

data class GoogleUserSession(
    val uid: String,
    val displayName: String,
    val email: String
)

sealed interface AuthOperationResult {
    data class Success(val session: GoogleUserSession) : AuthOperationResult
    data object Cancelled : AuthOperationResult
    data class Error(val messageAr: String) : AuthOperationResult
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

object GoogleAuthManager {

    private fun resolveWebClientId(context: Context): String? {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (resId == 0) return null
        return context.getString(resId).trim().takeIf { it.isNotEmpty() }
    }

    fun isPlayServicesAvailable(context: Context): Boolean {
        return try {
            GoogleApiAvailability.getInstance()
                .isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
        } catch (_: Exception) {
            false
        }
    }

    fun currentSessionOrNull(): GoogleUserSession? {
        val user = try {
            FirebaseAuth.getInstance().currentUser
        } catch (_: Exception) {
            null
        } ?: return null
        return GoogleUserSession(
            uid = user.uid,
            displayName = user.displayName.orEmpty().ifBlank { "مسلم كريم" },
            email = user.email.orEmpty()
        )
    }

    suspend fun attemptSilentAutoSignIn(context: Context): GoogleUserSession? {
        currentSessionOrNull()?.let { return it }
        if (!isPlayServicesAvailable(context)) return null
        val activity = context.findActivity() ?: return null
        val webClientId = resolveWebClientId(context) ?: return null
        return try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val cm = CredentialManager.create(activity)
            val result = withTimeout(12_000L) {
                cm.getCredential(request = request, context = activity)
            }
            val cred = result.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val authResult = withTimeout(15_000L) {
                    FirebaseAuth.getInstance().signInWithCredential(firebaseCred).await()
                }
                val user = authResult.user
                if (user != null) {
                    GoogleUserSession(
                        uid = user.uid,
                        displayName = user.displayName ?: googleCred.displayName.orEmpty(),
                        email = user.email ?: googleCred.id
                    )
                } else null
            } else null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(TAG, "Silent auto-sign-in skipped: ${e.javaClass.simpleName}")
            null
        }
    }

    suspend fun signInWithGoogleInteractive(context: Context): AuthOperationResult {
        if (!isPlayServicesAvailable(context)) {
            return AuthOperationResult.Error(
                "خدمات Google Play غير متوفرة أو تحتاج إلى تحديث على هذا الجهاز. يمكنك متابعة استخدام التطبيق كاملاً دون تسجيل دخول."
            )
        }
        val activity = context.findActivity()
            ?: return AuthOperationResult.Error("تعذّر العثور على شاشة نشطة لتسجيل الدخول.")
        val webClientId = resolveWebClientId(context)
            ?: return AuthOperationResult.Error(
                "إعداد معرف الدخول بجوجل غير مكتمل في هذا الإصدار. يمكنك المتابعة واستخدام التطبيق كاملاً بدون حساب."
            )

        return try {
            val signInOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()
            val cm = CredentialManager.create(activity)
            val result = withTimeout(25_000L) {
                cm.getCredential(request = request, context = activity)
            }
            val cred = result.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val authResult = withTimeout(20_000L) {
                    FirebaseAuth.getInstance().signInWithCredential(firebaseCred).await()
                }
                val user = authResult.user
                if (user != null) {
                    AuthOperationResult.Success(
                        GoogleUserSession(
                            uid = user.uid,
                            displayName = user.displayName ?: googleCred.displayName.orEmpty().ifBlank { "مسلم كريم" },
                            email = user.email ?: googleCred.id
                        )
                    )
                } else {
                    AuthOperationResult.Error("تعذّر إتمام المصادقة، يُرجى المحاولة مجدداً.")
                }
            } else {
                AuthOperationResult.Error("بيانات الدخول المستلمة لا تطابق حساب Google القياسي.")
            }
        } catch (e: GetCredentialCancellationException) {
            AuthOperationResult.Cancelled
        } catch (e: NoCredentialException) {
            AuthOperationResult.Error("لا يوجد حساب Google مسجّل على هذا الجهاز، أو تم إلغاء الاختيار.")
        } catch (e: GetCredentialException) {
            Log.w(TAG, "CredentialManager error", e)
            AuthOperationResult.Error(
                "تعذّر فتح نافذة تسجيل الدخول بجوجل. تأكد من تحديث خدمات Google Play واتصال الإنترنت، أو واصل التصفح دون تسجيل."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Interactive Google sign-in failed", e)
            val msg = e.localizedMessage.orEmpty().lowercase()
            val friendly = when {
                "network" in msg || "unable to resolve" in msg ->
                    "يرجى التحقق من اتصال الإنترنت ثم إعادة محاولة تسجيل الدخول."
                else ->
                    "تعذّر إتمام تسجيل الدخول بجوجل حالياً. يمكنك استخدام كافة أقسام التطبيق بدون تسجيل."
            }
            AuthOperationResult.Error(friendly)
        }
    }

    suspend fun switchGoogleAccount(context: Context): AuthOperationResult {
        signOut(context)
        return signInWithGoogleInteractive(context)
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            try {
                FirebaseAuth.getInstance().signOut()
            } catch (e: Exception) {
                Log.w(TAG, "Firebase signOut warning", e)
            }
            try {
                CredentialManager.create(context.applicationContext)
                    .clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "CredentialManager clearState warning", e)
            }
        }
    }
}

object GooglePlayHelper {
    private const val GMS_PACKAGE = "com.google.android.gms"

    fun buildAppPlayStoreUris(packageName: String): Pair<android.net.Uri, android.net.Uri> =
        android.net.Uri.parse("market://details?id=$packageName") to
            android.net.Uri.parse("https://play.google.com/store/apps/details?id=$packageName")

    fun openAppInPlayStore(context: Context): Boolean = openPackageInPlayStore(context, context.packageName)

    fun openGooglePlayServicesInStore(context: Context): Boolean = openPackageInPlayStore(context, GMS_PACKAGE)

    fun openPackageInPlayStore(context: Context, targetPackage: String): Boolean {
        val (marketUri, webUri) = buildAppPlayStoreUris(targetPackage)
        return try {
            context.startActivity(
                android.content.Intent(android.content.Intent.ACTION_VIEW, marketUri).apply {
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            true
        } catch (_: Exception) {
            try {
                context.startActivity(
                    android.content.Intent(android.content.Intent.ACTION_VIEW, webUri).apply {
                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun resolvePlayServicesIfNeeded(context: Context): Boolean {
        val api = GoogleApiAvailability.getInstance()
        val status = try {
            api.isGooglePlayServicesAvailable(context)
        } catch (_: Exception) {
            return openGooglePlayServicesInStore(context)
        }
        if (status == ConnectionResult.SUCCESS) return true
        val activity = context.findActivity()
        if (activity != null && api.isUserResolvableError(status)) {
            return try {
                val shown = api.showErrorDialogFragment(activity, status, 9001)
                if (!shown) openGooglePlayServicesInStore(context) else true
            } catch (_: Exception) {
                openGooglePlayServicesInStore(context)
            }
        }
        return openGooglePlayServicesInStore(context)
    }

    fun playServicesStatusSummaryAr(context: Context): Pair<Boolean, String> {
        return try {
            val api = GoogleApiAvailability.getInstance()
            val status = api.isGooglePlayServicesAvailable(context)
            when (status) {
                ConnectionResult.SUCCESS -> true to "متوفرة ومحدّثة — جميع خدمات Google Play جاهزة"
                ConnectionResult.SERVICE_VERSION_UPDATE_REQUIRED -> false to "يتطلب تحديث خدمات Google Play من المتجر"
                ConnectionResult.SERVICE_DISABLED -> false to "خدمات Google Play معطّلة في إعدادات الجهاز"
                ConnectionResult.SERVICE_MISSING -> false to "خدمات Google Play غير مثبّتة على هذا الجهاز"
                else -> false to "يحتاج فحص أو تحديث عبر Google Play"
            }
        } catch (_: Exception) {
            false to "تعذّر فحص خدمات Google Play"
        }
    }
}

