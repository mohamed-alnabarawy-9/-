package com.example.core

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

internal enum class AppCheckProviderMode {
    DEBUG_PROVIDER,
    RECAPTCHA_PRODUCTION,
    MISSING_RELEASE_SITE_KEY
}

internal fun resolveAppCheckProviderMode(
    isDebugBuild: Boolean,
    recaptchaSiteKey: String
): AppCheckProviderMode = when {
    isDebugBuild -> AppCheckProviderMode.DEBUG_PROVIDER
    recaptchaSiteKey.isNotBlank() -> AppCheckProviderMode.RECAPTCHA_PRODUCTION
    else -> AppCheckProviderMode.MISSING_RELEASE_SITE_KEY
}

@SuppressLint("ApplySharedPref")
fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
        val resId = context.resources.getIdentifier(
            RECAPTCHA_SITE_KEY_RES,
            "string",
            context.packageName
        )
        val recaptchaSiteKey = if (resId != 0) context.getString(resId).trim() else ""

        when (resolveAppCheckProviderMode(BuildConfig.DEBUG, recaptchaSiteKey)) {
            AppCheckProviderMode.DEBUG_PROVIDER -> {
                if (!debugToken.isNullOrEmpty()) {
                    val persistenceKey = FirebaseApp.getInstance().persistenceKey
                    val prefs = context.getSharedPreferences(
                        "$DEBUG_STORE_PREFIX$persistenceKey",
                        Context.MODE_PRIVATE
                    )
                    prefs.edit()
                        .putString(DEBUG_SECRET_KEY, debugToken)
                        .commit()
                    Log.d(TAG, "App Check debug secret configured successfully.")
                }
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                Log.d(TAG, "DebugAppCheckProviderFactory installed (Debug build).")
            }
            AppCheckProviderMode.RECAPTCHA_PRODUCTION -> {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(recaptchaSiteKey)
                )
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed (Release build).")
            }
            AppCheckProviderMode.MISSING_RELEASE_SITE_KEY -> {
                Log.e(
                    TAG,
                    "recaptcha_site_key string resource is missing or blank in release build; Debug provider will NOT be installed."
                )
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
