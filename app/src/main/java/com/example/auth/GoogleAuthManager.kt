package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

object GooglePlayHelper {
    private const val GMS_PACKAGE = "com.google.android.gms"

    fun buildAppPlayStoreUris(packageName: String): Pair<Uri, Uri> =
        Uri.parse("market://details?id=$packageName") to
            Uri.parse("https://play.google.com/store/apps/details?id=$packageName")

    fun openAppInPlayStore(context: Context): Boolean = openPackageInPlayStore(context, context.packageName)

    fun openGooglePlayServicesInStore(context: Context): Boolean = openPackageInPlayStore(context, GMS_PACKAGE)

    fun openPackageInPlayStore(context: Context, targetPackage: String): Boolean {
        val (marketUri, webUri) = buildAppPlayStoreUris(targetPackage)
        return try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, marketUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            true
        } catch (_: Exception) {
            try {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, webUri).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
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
