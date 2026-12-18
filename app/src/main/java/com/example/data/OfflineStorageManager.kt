package com.example.data

import android.content.Context
import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class OfflineStorageSnapshot(
    val limitMb: Long = OfflineStorageManager.DEFAULT_LIMIT_MB,
    val wifiOnlyDownloads: Boolean = false,
    val quranAudioBytes: Long = 0L,
    val quranDataAndTafsirBytes: Long = 0L,
    val adhanBytes: Long = 0L,
    val deviceFreeBytes: Long = 0L,
    val cachedTafsirSurahCount: Int = 0
) {
    val limitBytes: Long get() = limitMb * 1024L * 1024L
    val totalUsedBytes: Long get() = quranAudioBytes + quranDataAndTafsirBytes + adhanBytes
    val remainingBytes: Long get() = (limitBytes - totalUsedBytes).coerceAtLeast(0L)
    val usageFraction: Float get() = if (limitBytes <= 0L) 1f else (totalUsedBytes.toFloat() / limitBytes.toFloat()).coerceIn(0f, 1f)
}

/**
 * Manages the user's offline storage budget, Wi-Fi-only preference,
 * and real byte-level accounting across Quran audio, cached Tafsir/data, and Adhan audio.
 */
object OfflineStorageManager {
    private const val PREFS_NAME = "aldeen_offline_storage"
    private const val KEY_LIMIT_MB = "storage_limit_mb"
    private const val KEY_WIFI_ONLY = "wifi_only_downloads"

    const val MIN_LIMIT_MB = 100L
    const val DEFAULT_LIMIT_MB = 1024L // 1 GB
    val PRESET_LIMITS_MB: List<Long> = listOf(500L, 1024L, 2048L, 5120L, 10240L)

    @Volatile
    private var appContext: Context? = null

    private val _snapshot = MutableStateFlow(OfflineStorageSnapshot())
    val snapshot: StateFlow<OfflineStorageSnapshot> = _snapshot.asStateFlow()

    fun init(context: Context) {
        val app = context.applicationContext
        appContext = app
        refreshSnapshotSync(app)
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLimitMb(context: Context? = appContext): Long {
        val ctx = context ?: return _snapshot.value.limitMb
        return prefs(ctx).getLong(KEY_LIMIT_MB, DEFAULT_LIMIT_MB).coerceAtLeast(MIN_LIMIT_MB)
    }

    fun isWifiOnlyEnabled(context: Context? = appContext): Boolean {
        val ctx = context ?: return _snapshot.value.wifiOnlyDownloads
        return prefs(ctx).getBoolean(KEY_WIFI_ONLY, false)
    }

    fun setLimitMb(context: Context, requestedMb: Long): Long {
        val rawFreeBytes = getDeviceFreeBytes(context)
        val clamped = if (rawFreeBytes > 0L) {
            val freeMb = (rawFreeBytes / (1024L * 1024L)).coerceAtLeast(MIN_LIMIT_MB)
            requestedMb.coerceIn(MIN_LIMIT_MB, maxOf(MIN_LIMIT_MB, freeMb))
        } else {
            requestedMb.coerceIn(MIN_LIMIT_MB, 51_200L)
        }
        prefs(context).edit().putLong(KEY_LIMIT_MB, clamped).apply()
        refreshSnapshotSync(context)
        return clamped
    }

    fun setWifiOnlyEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_WIFI_ONLY, enabled).apply()
        _snapshot.value = _snapshot.value.copy(wifiOnlyDownloads = enabled)
    }

    fun canFitAdditionalBytes(additionalBytes: Long, context: Context? = appContext): Boolean {
        if (additionalBytes <= 0L) return true
        val snap = context?.let { computeSnapshot(it) } ?: _snapshot.value
        val withinUserLimit = (snap.totalUsedBytes + additionalBytes) <= snap.limitBytes
        val withinFreeSpace = snap.deviceFreeBytes <= 0L || additionalBytes < (snap.deviceFreeBytes - 16L * 1024L * 1024L)
        return withinUserLimit && withinFreeSpace
    }

    fun getDeviceFreeBytes(context: Context? = appContext): Long {
        val ctx = context ?: return 0L
        return try {
            val stat = StatFs(ctx.filesDir.absolutePath)
            stat.availableBytes
        } catch (_: Exception) {
            0L
        }
    }

    suspend fun refreshSnapshot(context: Context? = appContext): OfflineStorageSnapshot =
        withContext(Dispatchers.IO) {
            val ctx = context ?: return@withContext _snapshot.value
            computeSnapshot(ctx).also { _snapshot.value = it }
        }

    fun refreshSnapshotSync(context: Context? = appContext): OfflineStorageSnapshot {
        val ctx = context ?: return _snapshot.value
        return computeSnapshot(ctx).also { _snapshot.value = it }
    }

    private fun computeSnapshot(context: Context): OfflineStorageSnapshot {
        val audioDir = File(context.filesDir, "quran_audio")
        val cacheDir = File(context.filesDir, "quran_cache")
        val adhanDir = File(context.filesDir, "adhan")
        val tafsirFiles = cacheDir.listFiles { f ->
            f.isFile && f.name.startsWith("tafsir_muyassar_") && f.name.endsWith(".json")
        }?.size ?: 0
        return OfflineStorageSnapshot(
            limitMb = getLimitMb(context),
            wifiOnlyDownloads = isWifiOnlyEnabled(context),
            quranAudioBytes = directorySizeBytes(audioDir),
            quranDataAndTafsirBytes = directorySizeBytes(cacheDir),
            adhanBytes = directorySizeBytes(adhanDir),
            deviceFreeBytes = getDeviceFreeBytes(context),
            cachedTafsirSurahCount = tafsirFiles
        )
    }

    fun directorySizeBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        var total = 0L
        dir.walkTopDown().forEach { f ->
            if (f.isFile) total += f.length()
        }
        return total
    }

    fun clearTafsirCache(context: Context): Long {
        val cacheDir = File(context.filesDir, "quran_cache")
        var freed = 0L
        cacheDir.listFiles()?.forEach { f ->
            if (f.isFile && f.name.startsWith("tafsir_muyassar_")) {
                val len = f.length()
                if (f.delete()) freed += len
            }
        }
        refreshSnapshotSync(context)
        return freed
    }

    fun formatBytesAr(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "$safe بايت"
            safe < 1024L * 1024L -> String.format(Locale.US, "%.1f ك.ب", safe / 1024.0)
            safe < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f م.ب", safe / (1024.0 * 1024.0))
            else -> String.format(Locale.US, "%.2f ج.ب", safe / (1024.0 * 1024.0 * 1024.0))
        }
    }

    fun formatLimitLabelAr(limitMb: Long): String {
        return if (limitMb >= 1024L && limitMb % 1024L == 0L) {
            "${limitMb / 1024L} جيجابايت"
        } else {
            "$limitMb ميجابايت"
        }
    }
}
