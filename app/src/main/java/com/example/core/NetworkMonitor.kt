package com.example.core

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

enum class ConnectivityState {
    ONLINE,
    UNVALIDATED_NETWORK,
    OFFLINE
}

data class NetworkStatus(
    val state: ConnectivityState = ConnectivityState.OFFLINE,
    val hasInternetCapability: Boolean = false,
    val isValidated: Boolean = false,
    val transportLabelAr: String = "غير متصل"
) {
    val isConnected: Boolean get() = hasInternetCapability
}

class NetworkMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _status = MutableStateFlow(
        NetworkStatus(
            state = ConnectivityState.UNVALIDATED_NETWORK,
            hasInternetCapability = true,
            isValidated = false,
            transportLabelAr = "جارٍ فحص الشبكة..."
        )
    )
    val status: StateFlow<NetworkStatus> = _status.asStateFlow()

    @Volatile
    private var defaultCallbackRegistered = false
    @Volatile
    private var requestCallbackRegistered = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _status.value = readCurrentStatus()
        }

        override fun onLost(network: Network) {
            _status.value = readCurrentStatus()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            _status.value = readCurrentStatus()
        }

        override fun onUnavailable() {
            _status.value = readCurrentStatus()
        }
    }

    private val requestNetworkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _status.value = readCurrentStatus()
        }

        override fun onLost(network: Network) {
            _status.value = readCurrentStatus()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            _status.value = readCurrentStatus()
        }

        override fun onUnavailable() {
            _status.value = readCurrentStatus()
        }
    }

    init {
        scope.launch {
            registerCallbackSafely()
            _status.value = readCurrentStatus()
        }
    }

    private fun registerCallbackSafely() {
        val cm = connectivityManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                cm.registerDefaultNetworkCallback(networkCallback)
                defaultCallbackRegistered = true
            }
        } catch (_: Exception) {
            // Safe no-op on restricted environments / unit test shadows
        }
        try {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, requestNetworkCallback)
            requestCallbackRegistered = true
        } catch (_: Exception) {
            // Safe no-op on restricted environments / unit test shadows
        }
    }

    fun unregister() {
        scope.cancel()
        val cm = connectivityManager ?: return
        if (defaultCallbackRegistered) {
            try {
                cm.unregisterNetworkCallback(networkCallback)
            } catch (_: Exception) {
            } finally {
                defaultCallbackRegistered = false
            }
        }
        if (requestCallbackRegistered) {
            try {
                cm.unregisterNetworkCallback(requestNetworkCallback)
            } catch (_: Exception) {
            } finally {
                requestCallbackRegistered = false
            }
        }
    }

    fun isNetworkInterfaceConnected(): Boolean {
        val latest = readCurrentStatus()
        _status.value = latest
        return latest.isConnected
    }

    fun readCurrentStatus(): NetworkStatus {
        val cm = connectivityManager ?: return NetworkStatus(
            state = ConnectivityState.OFFLINE,
            hasInternetCapability = false,
            isValidated = false,
            transportLabelAr = "تعذر فحص الشبكة"
        )
        return try {
            @Suppress("DEPRECATION")
            val candidates = buildList {
                cm.activeNetwork?.let { add(it) }
                cm.allNetworks.forEach { add(it) }
            }.distinct()

            var bestInternetCaps: NetworkCapabilities? = null
            for (net in candidates) {
                val netCaps = cm.getNetworkCapabilities(net) ?: continue
                if (netCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                    val isNetValidated = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        netCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                    } else {
                        true
                    }
                    if (isNetValidated) {
                        bestInternetCaps = netCaps
                        break
                    } else if (bestInternetCaps == null) {
                        bestInternetCaps = netCaps
                    }
                }
            }

            if (bestInternetCaps == null) {
                @Suppress("DEPRECATION")
                val legacyInfo = cm.activeNetworkInfo
                @Suppress("DEPRECATION")
                val legacyConnected = legacyInfo?.isConnected == true
                return if (legacyConnected) {
                    NetworkStatus(
                        state = ConnectivityState.ONLINE,
                        hasInternetCapability = true,
                        isValidated = true,
                        transportLabelAr = "متصل بالشبكة"
                    )
                } else {
                    NetworkStatus(
                        state = ConnectivityState.OFFLINE,
                        hasInternetCapability = false,
                        isValidated = false,
                        transportLabelAr = "غير متصل"
                    )
                }
            }

            val caps = bestInternetCaps
            val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            val validated = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            } else {
                hasInternet
            }
            val hasTransport = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)

            val transportLabel = when {
                !hasInternet -> "غير متصل"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "واي فاي (Wi-Fi)"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "بيانات الهاتف (4G/5G)"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "شبكة سلكية"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "اتصال VPN"
                hasTransport -> "متصل بالإنترنت"
                else -> "متصل بالشبكة"
            }

            val state = when {
                !hasInternet -> ConnectivityState.OFFLINE
                validated -> ConnectivityState.ONLINE
                else -> ConnectivityState.UNVALIDATED_NETWORK
            }
            NetworkStatus(
                state = state,
                hasInternetCapability = hasInternet,
                isValidated = validated,
                transportLabelAr = transportLabel
            )
        } catch (_: Exception) {
            NetworkStatus(
                state = ConnectivityState.UNVALIDATED_NETWORK,
                hasInternetCapability = true,
                isValidated = false,
                transportLabelAr = "متصل"
            )
        }
    }
}

enum class AiErrorCategory {
    OFFLINE,
    APP_CHECK_OR_ATTESTATION,
    QUOTA_OR_OVERLOADED,
    TIMEOUT,
    NETWORK_GLITCH,
    CONFIG_OR_MODEL,
    INVALID_INPUT,
    UNKNOWN
}

data class AiErrorAssessment(
    val category: AiErrorCategory,
    val userMessageAr: String,
    val technicalHintAr: String,
    val isInternetIssue: Boolean
)

object AiErrorClassifier {

    fun isDnsOrNoRoute(t: Throwable?): Boolean {
        var cur: Throwable? = t
        while (cur != null) {
            if (cur is UnknownHostException || cur is NoRouteToHostException) return true
            val msg = cur.message.orEmpty().lowercase()
            if ("unable to resolve host" in msg ||
                "no address associated with hostname" in msg ||
                "network is unreachable" in msg ||
                "enetunreach" in msg
            ) {
                return true
            }
            cur = cur.cause
        }
        return false
    }

    fun isTransientSocketOrIo(t: Throwable?): Boolean {
        var cur: Throwable? = t
        while (cur != null) {
            if (cur is SocketTimeoutException ||
                cur is ConnectException ||
                cur is SocketException ||
                cur is SSLException ||
                cur is IOException
            ) {
                if (!isDnsOrNoRoute(cur)) return true
            }
            cur = cur.cause
        }
        return false
    }

    fun collectFullMessageLower(t: Throwable?): String {
        val sb = StringBuilder()
        var cur: Throwable? = t
        var depth = 0
        while (cur != null && depth < 6) {
            if (!cur.message.isNullOrBlank()) {
                sb.append(' ').append(cur.message!!.lowercase())
            }
            cur = cur.cause
            depth++
        }
        return sb.toString()
    }

    fun classify(
        error: Throwable,
        networkConnected: Boolean,
        fallbackArabic: String
    ): AiErrorAssessment {
        val raw = collectFullMessageLower(error)

        if (!networkConnected || isDnsOrNoRoute(error)) {
            return AiErrorAssessment(
                category = AiErrorCategory.OFFLINE,
                userMessageAr = "لا يتوفر اتصال فعّال بالإنترنت حالياً على جهازك. تظل جميع سور القرآن الكريم (١١٤ سورة) والأذكار والأحاديث والمواقيت ودروس الصلاة متاحة بالكامل دون اتصال، ويمكنك إعادة المحاولة فور عودة الإنترنت.",
                technicalHintAr = "انقطاع الشبكة أو تعذر الوصول لاسم النطاق (DNS)",
                isInternetIssue = true
            )
        }

        if ("app check" in raw ||
            "appcheck" in raw ||
            "attestation" in raw ||
            "recaptcha" in raw ||
            "token is invalid" in raw ||
            "client is not authorized" in raw ||
            "permission_denied" in raw ||
            Regex("\\b403\\b").containsMatchIn(raw)
        ) {
            return AiErrorAssessment(
                category = AiErrorCategory.APP_CHECK_OR_ATTESTATION,
                userMessageAr = "الإنترنت متصل على جهازك، لكن تعذّر توثيق الأمان السحابي (App Check) لهذه النسخة من التطبيق (قد يحدث ذلك عند تشغيل نسخة تجريبية غير مسجّلة في Firebase أو عند تعذر تحقق Google Play / reCAPTCHA). جميع الميزات المدمجة (المصحف الكامل، المواقيت، الأذان، الأدعية والأحاديث) تعمل لديك بشكل كامل.",
                technicalHintAr = "رفض التحقق الأمني للخادم (App Check / HTTP 403) وليس انقطاع إنترنت",
                isInternetIssue = false
            )
        }

        if (error is TimeoutCancellationException ||
            error is RequestTimeoutException ||
            hasCauseOf<SocketTimeoutException>(error) ||
            "timed out" in raw ||
            "timeout" in raw ||
            "deadline exceeded" in raw ||
            Regex("\\b504\\b").containsMatchIn(raw)
        ) {
            return AiErrorAssessment(
                category = AiErrorCategory.TIMEOUT,
                userMessageAr = "الإنترنت متاح على جهازك، لكن الخادم استغرق وقتاً أطول من المعتاد للرد. يرجى المحاولة مرة أخرى بعد لحظات.",
                technicalHintAr = "انتهاء مهلة استجابة الخادم",
                isInternetIssue = false
            )
        }

        if (error is QuotaExceededException ||
            "quota" in raw ||
            "resource_exhausted" in raw ||
            "resource exhausted" in raw ||
            "too many requests" in raw ||
            "overloaded" in raw ||
            "high demand" in raw ||
            "unavailable" in raw ||
            Regex("\\b(?:429|503)\\b").containsMatchIn(raw)
        ) {
            return AiErrorAssessment(
                category = AiErrorCategory.QUOTA_OR_OVERLOADED,
                userMessageAr = "اتصالك بالإنترنت نشط، لكن الخدمة السحابية تشهد ضغطاً مؤقتاً الآن. انتظر ثواني قليلة ثم أعد المحاولة.",
                technicalHintAr = "ضغط مؤقت أو حد استخدام للخادم (429/503)",
                isInternetIssue = false
            )
        }

        if ("not found" in raw ||
            "api key" in raw ||
            "billing" in raw ||
            "invalid_argument" in raw ||
            Regex("\\b(?:400|401|404)\\b").containsMatchIn(raw)
        ) {
            return AiErrorAssessment(
                category = AiErrorCategory.CONFIG_OR_MODEL,
                userMessageAr = "الإنترنت متصل، لكن تعذّر إتمام الطلب بسبب إعدادات الخدمة السحابية أو صيغة الطلب الحالية. حاول صياغة السؤال بشكل أوضح أو تحقق من تحديث التطبيق.",
                technicalHintAr = "خطأ إعداد أو طلب غير صالح (400/401/404)",
                isInternetIssue = false
            )
        }

        if (error is IllegalArgumentException && !error.message.isNullOrBlank()) {
            return AiErrorAssessment(
                category = AiErrorCategory.INVALID_INPUT,
                userMessageAr = error.message!!,
                technicalHintAr = "مدخلات غير صالحة",
                isInternetIssue = false
            )
        }

        if (isTransientSocketOrIo(error) ||
            "connection reset" in raw ||
            "broken pipe" in raw ||
            "failed to connect" in raw ||
            error is ServerException
        ) {
            return AiErrorAssessment(
                category = AiErrorCategory.NETWORK_GLITCH,
                userMessageAr = "جهازك متصل بالشبكة، لكن حدث تقطع مؤقت أثناء الوصول للخادم السحابي. أعد المحاولة أو بدّل بين Wi-Fi وبيانات الهاتف إذا استمر التقطع.",
                technicalHintAr = "تقطع مؤقت في الاتصال بالخادم",
                isInternetIssue = false
            )
        }

        return AiErrorAssessment(
            category = AiErrorCategory.UNKNOWN,
            userMessageAr = fallbackArabic,
            technicalHintAr = error.javaClass.simpleName,
            isInternetIssue = false
        )
    }

    private inline fun <reified T : Throwable> hasCauseOf(t: Throwable?): Boolean {
        var cur: Throwable? = t
        var depth = 0
        while (cur != null && depth < 6) {
            if (cur is T) return true
            cur = cur.cause
            depth++
        }
        return false
    }
}
