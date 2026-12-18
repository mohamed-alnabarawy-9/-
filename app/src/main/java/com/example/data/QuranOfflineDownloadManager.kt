package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.model.ReciterInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.TimeUnit

data class DownloadedSurahSummary(
    val reciterId: String,
    val reciterNameAr: String,
    val surahNumber: Int,
    val surahNameAr: String,
    val downloadedAyahCount: Int,
    val expectedAyahCount: Int,
    val totalBytes: Long
) {
    val isComplete: Boolean get() = downloadedAyahCount >= expectedAyahCount && expectedAyahCount > 0
}

enum class QuranDownloadPhase {
    IDLE,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    ERROR
}

data class QuranDownloadState(
    val phase: QuranDownloadPhase = QuranDownloadPhase.IDLE,
    val reciterId: String = "",
    val reciterNameAr: String = "",
    val surahNumber: Int = 0,
    val surahNameAr: String = "",
    val completedAyahs: Int = 0,
    val totalAyahs: Int = 0,
    val startAyah: Int = 1,
    val endAyah: Int = 1,
    val downloadedBytesThisTask: Long = 0L,
    val messageAr: String = ""
) {
    val progress: Float
        get() = if (totalAyahs <= 0) 0f else (completedAyahs.toFloat() / totalAyahs.toFloat()).coerceIn(0f, 1f)
}

/**
 * Organized, resume-safe, budget-aware offline Quran audio downloader & resolver.
 * Files are stored strictly per reciter and surah:
 *   filesDir/quran_audio/<reciterId>/<SSS>/<SSS><AAA>.mp3
 */
object QuranOfflineDownloadManager {
    private const val LARGE_DOWNLOAD_THRESHOLD_BYTES = 20L * 1024L * 1024L

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    @Volatile
    private var appContext: Context? = null

    private val folderToReciterId: Map<String, String> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        IslamicStaticCatalog.reciters.associate { it.everyAyahFolder to it.id }
    }
    private val everyAyahRegex = Regex("""everyayah\.com/data/([^/]+)/(\d{3})(\d{3})\.mp3""", RegexOption.IGNORE_CASE)

    private val _downloadState = MutableStateFlow(QuranDownloadState())
    val downloadState: StateFlow<QuranDownloadState> = _downloadState.asStateFlow()

    private val _downloadedSummaries = MutableStateFlow<List<DownloadedSurahSummary>>(emptyList())
    val downloadedSummaries: StateFlow<List<DownloadedSurahSummary>> = _downloadedSummaries.asStateFlow()

    private val _tafsirBulkProgress = MutableStateFlow<Pair<Int, Int>?>(null)
    val tafsirBulkProgress: StateFlow<Pair<Int, Int>?> = _tafsirBulkProgress.asStateFlow()

    @Volatile
    private var lastTask: Triple<ReciterInfo, Int, IntRange>? = null

    fun init(context: Context) {
        val app = context.applicationContext
        appContext = app
        OfflineStorageManager.init(app)
        scope.launch { refreshSummaries(app) }
    }

    fun getAudioRootDir(context: Context? = appContext): File? {
        val ctx = context ?: return null
        return File(ctx.filesDir, "quran_audio")
    }

    fun ayahFile(context: Context, reciterId: String, surahNumber: Int, ayahNumber: Int): File {
        val s = surahNumber.toString().padStart(3, '0')
        val a = ayahNumber.toString().padStart(3, '0')
        return File(File(File(context.filesDir, "quran_audio"), reciterId), "$s/$s$a.mp3")
    }

    fun surahDir(context: Context, reciterId: String, surahNumber: Int): File {
        val s = surahNumber.toString().padStart(3, '0')
        return File(File(File(context.filesDir, "quran_audio"), reciterId), s)
    }

    fun isAyahDownloaded(reciterId: String, surahNumber: Int, ayahNumber: Int, context: Context? = appContext): Boolean {
        val ctx = context ?: return false
        val f = ayahFile(ctx, reciterId, surahNumber, ayahNumber)
        return f.exists() && SoundEngine.isValidMp3File(f)
    }

    /**
     * Resolves an EveryAyah stream URL to its exact per-reciter local MP3 file if already downloaded and valid.
     */
    fun resolveLocalAyahFile(url: String, context: Context? = appContext): File? {
        val ctx = context ?: return null
        val match = everyAyahRegex.find(url) ?: return null
        val folder = match.groupValues[1]
        val surah = match.groupValues[2].toIntOrNull() ?: return null
        val ayah = match.groupValues[3].toIntOrNull() ?: return null
        val reciterId = folderToReciterId[folder] ?: return null
        val file = ayahFile(ctx, reciterId, surah, ayah)
        return if (file.exists() && SoundEngine.isValidMp3File(file)) file else null
    }

    fun estimateSurahDownloadBytes(ayahCount: Int, reciter: ReciterInfo): Long {
        val avgBytesPerAyah = when {
            reciter.everyAyahFolder.contains("192") -> 140_000L
            reciter.everyAyahFolder.contains("128") -> 95_000L
            reciter.everyAyahFolder.contains("64") -> 52_000L
            else -> 40_000L
        }
        return ayahCount.coerceAtLeast(1) * avgBytesPerAyah
    }

    fun isLargeDownload(ayahCount: Int, reciter: ReciterInfo): Boolean =
        estimateSurahDownloadBytes(ayahCount, reciter) >= LARGE_DOWNLOAD_THRESHOLD_BYTES

    fun isWifiConnected(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        } catch (_: Exception) {
            false
        }
    }

    fun startDownload(
        context: Context,
        reciter: ReciterInfo,
        surahNumber: Int,
        ayahRange: IntRange? = null
    ) {
        val ctx = context.applicationContext
        appContext = ctx
        OfflineStorageManager.init(ctx)

        val meta = IslamicStaticCatalog.surahs.firstOrNull { it.number == surahNumber } ?: return
        val fullRange = ayahRange?.let { it.first.coerceAtLeast(1)..it.last.coerceAtMost(meta.ayahCount) }
            ?: (1..meta.ayahCount)
        if (fullRange.isEmpty()) return

        if (OfflineStorageManager.isWifiOnlyEnabled(ctx) && !isWifiConnected(ctx)) {
            _downloadState.value = QuranDownloadState(
                phase = QuranDownloadPhase.ERROR,
                reciterId = reciter.id,
                reciterNameAr = reciter.nameAr,
                surahNumber = surahNumber,
                surahNameAr = meta.nameAr,
                totalAyahs = fullRange.count(),
                startAyah = fullRange.first,
                endAyah = fullRange.last,
                messageAr = "خيار «التنزيل عبر Wi-Fi فقط» مفعّل. اتصل بشبكة Wi-Fi أو عطّل الخيار من الإعدادات."
            )
            return
        }

        activeJob?.cancel()
        lastTask = Triple(reciter, surahNumber, fullRange)

        val total = fullRange.count()
        _downloadState.value = QuranDownloadState(
            phase = QuranDownloadPhase.DOWNLOADING,
            reciterId = reciter.id,
            reciterNameAr = reciter.nameAr,
            surahNumber = surahNumber,
            surahNameAr = meta.nameAr,
            completedAyahs = 0,
            totalAyahs = total,
            startAyah = fullRange.first,
            endAyah = fullRange.last,
            messageAr = "جارٍ تجهيز تنزيل سورة ${meta.nameAr} بصوت ${reciter.nameAr}..."
        )

        activeJob = scope.launch {
            var completed = 0
            var bytesWritten = 0L
            try {
                for (ayahNum in fullRange) {
                    val dest = ayahFile(ctx, reciter.id, surahNumber, ayahNum)
                    dest.parentFile?.mkdirs()

                    // Never re-download already verified MP3 files
                    if (dest.exists() && SoundEngine.isValidMp3File(dest)) {
                        completed++
                        _downloadState.value = _downloadState.value.copy(
                            completedAyahs = completed,
                            messageAr = "تم التحقق من الآية $ayahNum (محفوظة مسبقاً)"
                        )
                        continue
                    }

                    if (!OfflineStorageManager.canFitAdditionalBytes(64L * 1024L, ctx)) {
                        _downloadState.value = _downloadState.value.copy(
                            phase = QuranDownloadPhase.ERROR,
                            completedAyahs = completed,
                            downloadedBytesThisTask = bytesWritten,
                            messageAr = "توقّف التنزيل لأن المساحة المخصصة للتخزين دون إنترنت قد امتلأت. يمكنك زيادة الحد من الإعدادات."
                        )
                        refreshSummaries(ctx)
                        return@launch
                    }

                    val url = IslamicStaticCatalog.buildAyahAudioUrl(reciter, surahNumber, ayahNum)
                    val part = File(dest.parentFile, "${dest.name}.part")
                    val existingLen = if (part.exists()) part.length() else 0L

                    val reqBuilder = Request.Builder().url(url)
                    if (existingLen > 0L) {
                        reqBuilder.addHeader("Range", "bytes=$existingLen-")
                    }

                    val addedBytes = downloadFileWithResume(reqBuilder.build(), part, dest, existingLen, ctx)
                    if (addedBytes < 0L) {
                        _downloadState.value = _downloadState.value.copy(
                            phase = QuranDownloadPhase.ERROR,
                            completedAyahs = completed,
                            downloadedBytesThisTask = bytesWritten,
                            messageAr = if (addedBytes == -2L) {
                                "تم بلوغ حد التخزين الذي اخترته. ارفع المساحة من الإعدادات لاستكمال التنزيل."
                            } else {
                                "تعذّر تنزيل الآية $ayahNum حالياً. تحقّق من الاتصال بالإنترنت ويمكنك استئناف التنزيل لاحقاً."
                            }
                        )
                        refreshSummaries(ctx)
                        return@launch
                    }

                    bytesWritten += addedBytes
                    completed++
                    _downloadState.value = _downloadState.value.copy(
                        phase = QuranDownloadPhase.DOWNLOADING,
                        completedAyahs = completed,
                        downloadedBytesThisTask = bytesWritten,
                        messageAr = "تم تنزيل $completed من $total آية (${OfflineStorageManager.formatBytesAr(bytesWritten)})"
                    )
                }

                _downloadState.value = _downloadState.value.copy(
                    phase = QuranDownloadPhase.COMPLETED,
                    completedAyahs = total,
                    downloadedBytesThisTask = bytesWritten,
                    messageAr = "اكتمل تنزيل سورة ${meta.nameAr} (${reciter.nameAr}) وهي جاهزة الآن دون إنترنت ✓"
                )
            } catch (_: CancellationException) {
                // Pause/cancel handled by caller state
            } finally {
                refreshSummaries(ctx)
                OfflineStorageManager.refreshSnapshot(ctx)
            }
        }
    }

    /**
     * Returns bytes added on success, -1L on network/integrity failure, -2L when user budget is exceeded.
     */
    private fun downloadFileWithResume(
        request: Request,
        part: File,
        dest: File,
        existingLen: Long,
        ctx: Context
    ): Long {
        return try {
            client.newCall(request).execute().use { resp ->
                if (resp.code == 416) {
                    // Range already satisfied -> validate existing partial
                    if (SoundEngine.isValidMp3File(part)) {
                        if (dest.exists()) dest.delete()
                        if (part.renameTo(dest)) return 0L
                    }
                    part.delete()
                    return -1L
                }
                if (!resp.isSuccessful) return -1L
                val body = resp.body ?: return -1L
                val isPartial = resp.code == 206 && existingLen > 0L
                val expectedRemaining = body.contentLength()
                if (expectedRemaining > 0L && !OfflineStorageManager.canFitAdditionalBytes(expectedRemaining, ctx)) {
                    return -2L
                }

                var written = 0L
                RandomAccessFile(part, "rw").use { raf ->
                    if (isPartial) {
                        raf.seek(existingLen)
                    } else {
                        raf.setLength(0L)
                        raf.seek(0L)
                    }
                    val buf = ByteArray(16 * 1024)
                    body.byteStream().use { input ->
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            if (written % (256L * 1024L) == 0L && !OfflineStorageManager.canFitAdditionalBytes(read.toLong(), ctx)) {
                                return -2L
                            }
                            raf.write(buf, 0, read)
                            written += read
                        }
                    }
                }

                if (!SoundEngine.isValidMp3File(part)) {
                    part.delete()
                    return -1L
                }
                if (dest.exists()) dest.delete()
                if (!part.renameTo(dest)) {
                    part.copyTo(dest, overwrite = true)
                    part.delete()
                }
                written
            }
        } catch (_: Exception) {
            -1L
        }
    }

    fun pauseDownload() {
        val current = _downloadState.value
        if (current.phase != QuranDownloadPhase.DOWNLOADING) return
        activeJob?.cancel()
        _downloadState.value = current.copy(
            phase = QuranDownloadPhase.PAUSED,
            messageAr = "تم إيقاف التنزيل مؤقتاً عند ${current.completedAyahs} من ${current.totalAyahs} آية."
        )
    }

    fun resumeDownload(context: Context) {
        val task = lastTask ?: return
        startDownload(context, task.first, task.second, task.third)
    }

    fun cancelDownload() {
        activeJob?.cancel()
        _downloadState.value = QuranDownloadState()
    }

    fun deleteSurahAudio(context: Context, reciterId: String, surahNumber: Int): Long {
        val dir = surahDir(context, reciterId, surahNumber)
        val freed = OfflineStorageManager.directorySizeBytes(dir)
        dir.deleteRecursively()
        scope.launch {
            refreshSummaries(context)
            OfflineStorageManager.refreshSnapshot(context)
        }
        return freed
    }

    fun deleteReciterAudio(context: Context, reciterId: String): Long {
        val dir = File(File(context.filesDir, "quran_audio"), reciterId)
        val freed = OfflineStorageManager.directorySizeBytes(dir)
        dir.deleteRecursively()
        scope.launch {
            refreshSummaries(context)
            OfflineStorageManager.refreshSnapshot(context)
        }
        return freed
    }

    suspend fun refreshSummaries(context: Context? = appContext): List<DownloadedSurahSummary> =
        withContext(Dispatchers.IO) {
            val ctx = context ?: return@withContext emptyList()
            val root = File(ctx.filesDir, "quran_audio")
            if (!root.exists()) {
                _downloadedSummaries.value = emptyList()
                return@withContext emptyList()
            }
            val reciterNames = IslamicStaticCatalog.reciters.associate { it.id to it.nameAr }
            val surahMap = IslamicStaticCatalog.surahs.associateBy { it.number }
            val result = mutableListOf<DownloadedSurahSummary>()
            root.listFiles()?.filter { it.isDirectory }?.forEach { recDir ->
                val recId = recDir.name
                val recName = reciterNames[recId] ?: recId
                recDir.listFiles()?.filter { it.isDirectory }?.forEach { sDir ->
                    val sNum = sDir.name.toIntOrNull() ?: return@forEach
                    val mp3s = sDir.listFiles()?.filter { it.isFile && it.name.endsWith(".mp3") && !it.name.endsWith(".part") }.orEmpty()
                    if (mp3s.isEmpty()) return@forEach
                    val meta = surahMap[sNum]
                    result.add(
                        DownloadedSurahSummary(
                            reciterId = recId,
                            reciterNameAr = recName,
                            surahNumber = sNum,
                            surahNameAr = meta?.nameAr ?: "سورة $sNum",
                            downloadedAyahCount = mp3s.size,
                            expectedAyahCount = meta?.ayahCount ?: mp3s.size,
                            totalBytes = mp3s.sumOf { it.length() }
                        )
                    )
                }
            }
            val sorted = result.sortedWith(compareBy({ it.reciterNameAr }, { it.surahNumber }))
            _downloadedSummaries.value = sorted
            sorted
        }

    fun cacheAllTafsirForOffline(context: Context, onFinished: (cachedCount: Int, errorMsg: String?) -> Unit) {
        val ctx = context.applicationContext
        QuranNetworkRepository.initCache(ctx)
        if (OfflineStorageManager.isWifiOnlyEnabled(ctx) && !isWifiConnected(ctx)) {
            onFinished(0, "خيار «التنزيل عبر Wi-Fi فقط» مفعّل. اتصل بشبكة Wi-Fi أولاً.")
            return
        }
        scope.launch {
            var success = 0
            val total = IslamicStaticCatalog.surahs.size
            _tafsirBulkProgress.value = 0 to total
            for ((idx, surah) in IslamicStaticCatalog.surahs.withIndex()) {
                if (!OfflineStorageManager.canFitAdditionalBytes(32L * 1024L, ctx)) {
                    _tafsirBulkProgress.value = null
                    OfflineStorageManager.refreshSnapshot(ctx)
                    withContext(Dispatchers.Main) {
                        onFinished(success, "تم بلوغ حد التخزين المخصص للتطبيق.")
                    }
                    return@launch
                }
                val (_, isFallback) = QuranNetworkRepository.getSurahTafsir(surah.number)
                if (!isFallback) success++
                _tafsirBulkProgress.value = (idx + 1) to total
            }
            _tafsirBulkProgress.value = null
            OfflineStorageManager.refreshSnapshot(ctx)
            withContext(Dispatchers.Main) {
                onFinished(
                    success,
                    if (success == 0) "تعذّر جلب التفسير حالياً. تحقّق من الاتصال بالإنترنت." else null
                )
            }
        }
    }
}
