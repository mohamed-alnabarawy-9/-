package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.model.UserGender
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val TAG = "SoundEngine"

class SoundEngine(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val downloadClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private var mediaPlayer: MediaPlayer? = null
    private var nextPreparedPlayer: MediaPlayer? = null
    private var nextPreparedUrl: String? = null
    private var progressJob: Job? = null
    private var activePlaylistToken: Long = 0L

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var currentGender = UserGender.MALE
    private var ttsFallbackJob: Job? = null
    private var receivedRangeCallback = false
    private var activeSpokenFullText: String = ""
    private var resumeOffsetIndex: Int = 0
    private var lastReportedStartIndex: Int = 0
    private var activeUtteranceId: String = ""

    private var mediaRecorder: MediaRecorder? = null
    private var recordMeterJob: Job? = null
    private val recordedAudioFile = File(appContext.cacheDir, "recitation_capture.m4a")
    private val adhanDir = File(appContext.filesDir, "adhan").apply { if (!exists()) mkdirs() }

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isSpeechPaused = MutableStateFlow(false)
    val isSpeechPaused: StateFlow<Boolean> = _isSpeechPaused.asStateFlow()

    private val _spokenText = MutableStateFlow("")
    val spokenText: StateFlow<String> = _spokenText.asStateFlow()

    private val _spokenRange = MutableStateFlow<IntRange?>(null)
    val spokenRange: StateFlow<IntRange?> = _spokenRange.asStateFlow()

    private val _speechRate = MutableStateFlow(0.95f)
    val speechRate: StateFlow<Float> = _speechRate.asStateFlow()

    private val _availableArabicVoices = MutableStateFlow<List<String>>(emptyList())
    val availableArabicVoices: StateFlow<List<String>> = _availableArabicVoices.asStateFlow()

    private val _selectedVoiceName = MutableStateFlow<String?>(null)
    val selectedVoiceName: StateFlow<String?> = _selectedVoiceName.asStateFlow()

    private val _isAudioStreaming = MutableStateFlow(false)
    val isAudioStreaming: StateFlow<Boolean> = _isAudioStreaming.asStateFlow()

    private val _audioProgress = MutableStateFlow(0f)
    val audioProgress: StateFlow<Float> = _audioProgress.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordingAmplitude = MutableStateFlow(0f)
    val recordingAmplitude: StateFlow<Float> = _recordingAmplitude.asStateFlow()

    private val _recordingSeconds = MutableStateFlow(0)
    val recordingSeconds: StateFlow<Int> = _recordingSeconds.asStateFlow()

    private val _hasRecordedAudio = MutableStateFlow(false)
    val hasRecordedAudio: StateFlow<Boolean> = _hasRecordedAudio.asStateFlow()

    private val _downloadedAdhanIds = MutableStateFlow<Set<String>>(emptySet())
    val downloadedAdhanIds: StateFlow<Set<String>> = _downloadedAdhanIds.asStateFlow()

    private val _downloadingAdhanId = MutableStateFlow<String?>(null)
    val downloadingAdhanId: StateFlow<String?> = _downloadingAdhanId.asStateFlow()

    init {
        initTts()
        refreshDownloadedAdhanIds()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@TextToSpeech
                    val arabicSa = Locale.forLanguageTag("ar-SA")
                    val res = engine.setLanguage(arabicSa)
                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.setLanguage(Locale.forLanguageTag("ar"))
                    }
                    val arVoices = try {
                        engine.voices.orEmpty()
                            .filter { it.locale.language == "ar" }
                            .map { it.name }
                            .sorted()
                    } catch (_: Exception) {
                        emptyList()
                    }
                    _availableArabicVoices.value = arVoices
                    applyGenderVoice(currentGender)

                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            if (utteranceId == activeUtteranceId) {
                                _isSpeaking.value = true
                                _isSpeechPaused.value = false
                            }
                        }

                        override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                            if (utteranceId != activeUtteranceId) return
                            receivedRangeCallback = true
                            ttsFallbackJob?.cancel()
                            val absStart = (resumeOffsetIndex + start).coerceIn(0, activeSpokenFullText.length)
                            val absEnd = (resumeOffsetIndex + end).coerceIn(absStart, activeSpokenFullText.length)
                            lastReportedStartIndex = absStart
                            _spokenRange.value = absStart until absEnd
                        }

                        override fun onDone(utteranceId: String?) {
                            if (utteranceId != activeUtteranceId) return
                            ttsFallbackJob?.cancel()
                            if (!_isSpeechPaused.value) {
                                _isSpeaking.value = false
                                _spokenRange.value = null
                                lastReportedStartIndex = 0
                                resumeOffsetIndex = 0
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            if (utteranceId != activeUtteranceId) return
                            ttsFallbackJob?.cancel()
                            _isSpeaking.value = false
                            _isSpeechPaused.value = false
                            _spokenRange.value = null
                        }
                    })
                    ttsReady = true
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "TTS init failed gracefully", e)
        }
    }

    fun setGender(gender: UserGender) {
        currentGender = gender
        if (ttsReady) {
            applyGenderVoice(gender)
        }
    }

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.65f, 1.45f)
        _speechRate.value = clamped
        if (ttsReady) {
            try {
                tts?.setSpeechRate(clamped)
            } catch (_: Exception) {
            }
        }
    }

    fun selectArabicVoice(voiceName: String?) {
        _selectedVoiceName.value = voiceName
        val engine = tts ?: return
        if (!ttsReady) return
        try {
            if (voiceName != null) {
                val target = engine.voices.orEmpty().firstOrNull { it.name == voiceName }
                if (target != null) {
                    engine.voice = target
                }
            } else {
                applyGenderVoice(currentGender)
            }
        } catch (_: Exception) {
        }
    }

    private fun applyGenderVoice(gender: UserGender) {
        val engine = tts ?: return
        try {
            val selectedName = _selectedVoiceName.value
            val voices = engine.voices.orEmpty().filter { it.locale.language == "ar" }
            val matched = if (!selectedName.isNullOrBlank()) {
                voices.firstOrNull { it.name == selectedName }
            } else {
                val desiredKeywords = if (gender == UserGender.FEMALE) {
                    listOf("female", "f0", "wavenet-a", "wavenet-d", "standard-a", "standard-d", "salma", "laila", "fatima")
                } else {
                    listOf("male", "m0", "wavenet-b", "wavenet-c", "standard-b", "standard-c", "tariq", "omar", "ahmed")
                }
                voices.firstOrNull { v ->
                    val name = v.name.lowercase()
                    desiredKeywords.any { key -> key in name }
                }
            }
            if (matched != null) {
                engine.voice = matched
                if (_selectedVoiceName.value == null) {
                    _selectedVoiceName.value = matched.name
                }
            }
            engine.setPitch(if (gender == UserGender.MALE) 0.94f else 1.06f)
            engine.setSpeechRate(_speechRate.value)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to apply gender voice", e)
        }
    }

    fun speakArabic(text: String, gender: UserGender = currentGender) {
        setGender(gender)
        val clean = cleanForSpeech(text)
        if (clean.isEmpty()) return

        activeSpokenFullText = clean
        _spokenText.value = clean
        _spokenRange.value = null
        _isSpeechPaused.value = false
        resumeOffsetIndex = 0
        lastReportedStartIndex = 0

        if (!ttsReady) return
        speakChunkFrom(0)
    }

    fun pauseSpeaking() {
        if (!_isSpeaking.value) return
        _isSpeechPaused.value = true
        _isSpeaking.value = false
        ttsFallbackJob?.cancel()
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun resumeSpeaking() {
        if (!_isSpeechPaused.value || activeSpokenFullText.isEmpty() || !ttsReady) return
        val wordBoundary = findWordStartAtOrBefore(activeSpokenFullText, lastReportedStartIndex)
        _isSpeechPaused.value = false
        speakChunkFrom(wordBoundary)
    }

    private fun speakChunkFrom(startIndex: Int) {
        val safeStart = startIndex.coerceIn(0, activeSpokenFullText.length)
        val slice = activeSpokenFullText.substring(safeStart).trimStart()
        if (slice.isEmpty()) {
            stopSpeaking()
            return
        }
        val actualOffset = activeSpokenFullText.length - slice.length
        resumeOffsetIndex = actualOffset
        receivedRangeCallback = false
        val uttId = "aldeen_${System.currentTimeMillis()}"
        activeUtteranceId = uttId

        try {
            tts?.setSpeechRate(_speechRate.value)
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 0.96f)
            }
            _isSpeaking.value = true
            tts?.speak(slice, TextToSpeech.QUEUE_FLUSH, params, uttId)
            startTtsWordFallbackJob(slice, actualOffset, uttId)
        } catch (e: Exception) {
            Log.w(TAG, "TTS speak error", e)
            _isSpeaking.value = false
        }
    }

    private fun startTtsWordFallbackJob(slice: String, baseOffset: Int, uttId: String) {
        ttsFallbackJob?.cancel()
        ttsFallbackJob = scope.launch {
            delay(650L)
            if (!isActive || receivedRangeCallback || activeUtteranceId != uttId || !_isSpeaking.value) return@launch
            val matches = Regex("\\S+").findAll(slice).toList()
            for (match in matches) {
                if (!isActive || receivedRangeCallback || activeUtteranceId != uttId || !_isSpeaking.value) break
                val start = baseOffset + match.range.first
                val end = baseOffset + match.range.last + 1
                lastReportedStartIndex = start
                _spokenRange.value = start until end
                val msPerChar = (52f / _speechRate.value.coerceAtLeast(0.6f)).toLong().coerceIn(28L, 95L)
                delay((match.value.length * msPerChar + 90L).coerceIn(180L, 850L))
            }
        }
    }

    fun stopSpeaking() {
        ttsFallbackJob?.cancel()
        ttsFallbackJob = null
        activeUtteranceId = ""
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        _isSpeaking.value = false
        _isSpeechPaused.value = false
        _spokenRange.value = null
        resumeOffsetIndex = 0
        lastReportedStartIndex = 0
    }

    private fun cleanForSpeech(raw: String): String =
        raw.replace(Regex("[*_#`]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun findWordStartAtOrBefore(text: String, idx: Int): Int {
        var i = idx.coerceIn(0, text.length)
        while (i > 0 && !text[i - 1].isWhitespace()) {
            i--
        }
        return i
    }

    // ---- Offline Adhan Downloads & Playback Resolution ----
    fun refreshDownloadedAdhanIds() {
        val ids = adhanDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".mp3") && isValidMp3File(it) }
            ?.map { it.name.removeSuffix(".mp3") }
            ?.toMutableSet()
            ?: mutableSetOf()
        // Default Adhan (makkah) is always available offline via R.raw.adhan_default
        ids.add("makkah")
        _downloadedAdhanIds.value = ids
    }

    fun isAdhanDownloadedOffline(voiceId: String): Boolean {
        if (voiceId == "makkah") return true
        val f = File(adhanDir, "$voiceId.mp3")
        return f.exists() && isValidMp3File(f)
    }

    fun resolveOfflineAdhanFileOrNull(voiceId: String): File? {
        val f = File(adhanDir, "$voiceId.mp3")
        return if (f.exists() && isValidMp3File(f)) f else null
    }

    suspend fun downloadAdhanOffline(voiceId: String, streamUrl: String): Result<File> {
        _downloadingAdhanId.value = voiceId
        return withContext(Dispatchers.IO) {
            try {
                val target = File(adhanDir, "$voiceId.mp3")
                val tmp = File(adhanDir, "$voiceId.mp3.tmp")
                val request = Request.Builder().url(streamUrl).build()
                downloadClient.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                    }
                    val contentType = resp.header("Content-Type").orEmpty().lowercase()
                    if ("text/html" in contentType || "text/plain" in contentType || "application/json" in contentType) {
                        return@withContext Result.failure(IllegalStateException("المصدر لا يعيد ملف صوت صالح"))
                    }
                    val body = resp.body ?: return@withContext Result.failure(IllegalStateException("Empty body"))
                    body.byteStream().use { input ->
                        tmp.outputStream().use { out -> input.copyTo(out) }
                    }
                }
                if (!isValidMp3File(tmp)) {
                    tmp.delete()
                    return@withContext Result.failure(IllegalStateException("ملف الصوت غير مكتمل أو غير صالح"))
                }
                if (target.exists()) target.delete()
                tmp.renameTo(target)
                refreshDownloadedAdhanIds()
                Result.success(target)
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                _downloadingAdhanId.value = null
            }
        }
    }

    fun deleteOfflineAdhan(voiceId: String) {
        val f = File(adhanDir, "$voiceId.mp3")
        if (f.exists()) f.delete()
        refreshDownloadedAdhanIds()
    }

    internal fun resolvePlayableSource(url: String): String {
        val matchedAdhan = IslamicStaticCatalog.adhanVoices.firstOrNull { it.streamUrl == url }
        if (matchedAdhan != null) {
            val localFile = File(adhanDir, "${matchedAdhan.id}.mp3")
            if (localFile.exists() && isValidMp3File(localFile)) {
                return localFile.absolutePath
            }
            if (matchedAdhan.id == "makkah") {
                return BUNDLED_ADHAN_URI_SCHEME
            }
        }
        return url
    }

    fun playAdhanVoice(
        voiceId: String,
        streamUrl: String,
        onPrepared: () -> Unit = {},
        onComplete: () -> Unit = {},
        onErrorFallback: () -> Unit = {}
    ) {
        val offlineFile = resolveOfflineAdhanFileOrNull(voiceId)
        if (offlineFile != null) {
            playAudioUrl(offlineFile.absolutePath, onPrepared, onComplete, onErrorFallback)
            return
        }
        if (voiceId == "makkah") {
            playBundledAdhanRaw(onPrepared, onComplete, onErrorFallback)
            return
        }
        playAudioUrl(
            url = streamUrl,
            onPrepared = onPrepared,
            onComplete = onComplete,
            onErrorFallback = {
                playBundledAdhanRaw(onPrepared, onComplete, onErrorFallback)
            }
        )
    }

    fun playBundledAdhanRaw(
        onPrepared: () -> Unit = {},
        onComplete: () -> Unit = {},
        onErrorFallback: () -> Unit = {}
    ) {
        stopAudioStream()
        val token = System.currentTimeMillis()
        activePlaylistToken = token
        _audioProgress.value = 0f
        try {
            val afd = appContext.resources.openRawResourceFd(com.example.R.raw.adhan_default)
            _isAudioStreaming.value = true
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setOnPreparedListener {
                    if (activePlaylistToken != token) {
                        try { it.release() } catch (_: Exception) {}
                        return@setOnPreparedListener
                    }
                    it.start()
                    startProgressTracker(token)
                    onPrepared()
                }
                setOnCompletionListener {
                    if (activePlaylistToken == token) {
                        _isAudioStreaming.value = false
                        _audioProgress.value = 1f
                        onComplete()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (activePlaylistToken == token) {
                        _isAudioStreaming.value = false
                        onErrorFallback()
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (e: Exception) {
            Log.w(TAG, "Bundled Adhan raw playback failed", e)
            _isAudioStreaming.value = false
            onErrorFallback()
        }
    }

    private fun startProgressTracker(token: Long) {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive && activePlaylistToken == token) {
                val player = mediaPlayer
                if (player != null) {
                    try {
                        if (player.isPlaying) {
                            val dur = player.duration.coerceAtLeast(1)
                            val pos = player.currentPosition.coerceIn(0, dur)
                            _audioProgress.value = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                        }
                    } catch (_: Exception) {
                    }
                }
                delay(55L)
            }
        }
    }

    fun playAudioUrl(
        url: String,
        onPrepared: () -> Unit = {},
        onComplete: () -> Unit = {},
        onErrorFallback: () -> Unit = {}
    ) {
        playAudioUrlWithPreload(
            url = resolvePlayableSource(url),
            nextUrl = null,
            onPrepared = onPrepared,
            onComplete = onComplete,
            onErrorFallback = onErrorFallback
        )
    }

    fun playContinuousUrls(
        urls: List<String>,
        startIndex: Int = 0,
        onTrackStarted: (Int) -> Unit = {},
        onQueueFinished: () -> Unit = {},
        onErrorFallback: (Int) -> Unit = {}
    ) {
        stopAudioStream()
        if (startIndex !in urls.indices) {
            onQueueFinished()
            return
        }
        val resolved = urls.map { resolvePlayableSource(it) }
        val token = System.currentTimeMillis()
        activePlaylistToken = token
        _audioProgress.value = 0f
        _isAudioStreaming.value = true
        playQueueStep(
            urls = resolved,
            index = startIndex,
            token = token,
            preloadedPlayer = null,
            onTrackStarted = onTrackStarted,
            onQueueFinished = onQueueFinished,
            onErrorFallback = onErrorFallback
        )
    }

    private fun playQueueStep(
        urls: List<String>,
        index: Int,
        token: Long,
        preloadedPlayer: MediaPlayer?,
        onTrackStarted: (Int) -> Unit,
        onQueueFinished: () -> Unit,
        onErrorFallback: (Int) -> Unit
    ) {
        if (activePlaylistToken != token || index !in urls.indices) {
            _isAudioStreaming.value = false
            _audioProgress.value = 0f
            onQueueFinished()
            return
        }

        val currentUrl = urls[index]
        val nextUrl = urls.getOrNull(index + 1)

        fun attachCompletionAndPreloadNext(active: MediaPlayer) {
            var chainedNextPlayer: MediaPlayer? = null
            var chainedReady = false

            if (nextUrl != null) {
                try {
                    val np = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        setDataSource(nextUrl)
                        setOnPreparedListener { readyPlayer ->
                            if (activePlaylistToken != token) {
                                try { readyPlayer.release() } catch (_: Exception) {}
                                return@setOnPreparedListener
                            }
                            try {
                                active.setNextMediaPlayer(readyPlayer)
                                chainedReady = true
                            } catch (e: Exception) {
                                Log.w(TAG, "setNextMediaPlayer fallback for $nextUrl", e)
                            }
                        }
                        setOnErrorListener { _, _, _ ->
                            chainedReady = false
                            true
                        }
                        prepareAsync()
                    }
                    chainedNextPlayer = np
                    nextPreparedPlayer = np
                    nextPreparedUrl = nextUrl
                } catch (e: Exception) {
                    Log.w(TAG, "Next ayah preload skipped for $nextUrl", e)
                }
            }

            active.setOnCompletionListener { finished ->
                if (activePlaylistToken != token) return@setOnCompletionListener
                try { finished.setNextMediaPlayer(null) } catch (_: Exception) {}
                try { finished.release() } catch (_: Exception) {}

                if (index + 1 < urls.size) {
                    _audioProgress.value = 0f
                    val readyHandOff = if (chainedReady && chainedNextPlayer != null) chainedNextPlayer else {
                        try { chainedNextPlayer?.release() } catch (_: Exception) {}
                        null
                    }
                    nextPreparedPlayer = null
                    nextPreparedUrl = null
                    playQueueStep(
                        urls = urls,
                        index = index + 1,
                        token = token,
                        preloadedPlayer = readyHandOff,
                        onTrackStarted = onTrackStarted,
                        onQueueFinished = onQueueFinished,
                        onErrorFallback = onErrorFallback
                    )
                } else {
                    try { chainedNextPlayer?.release() } catch (_: Exception) {}
                    mediaPlayer = null
                    nextPreparedPlayer = null
                    nextPreparedUrl = null
                    _isAudioStreaming.value = false
                    _audioProgress.value = 1f
                    onQueueFinished()
                }
            }
        }

        if (preloadedPlayer != null) {
            mediaPlayer = preloadedPlayer
            _isAudioStreaming.value = true
            _audioProgress.value = 0f
            try {
                if (!preloadedPlayer.isPlaying) {
                    preloadedPlayer.start()
                }
            } catch (_: Exception) {}
            onTrackStarted(index)
            startProgressTracker(token)
            preloadedPlayer.setOnErrorListener { _, _, _ ->
                if (activePlaylistToken == token) {
                    _isAudioStreaming.value = false
                    onErrorFallback(index)
                }
                true
            }
            attachCompletionAndPreloadNext(preloadedPlayer)
            return
        }

        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(currentUrl)
                setOnPreparedListener {
                    if (activePlaylistToken != token) {
                        try { it.release() } catch (_: Exception) {}
                        return@setOnPreparedListener
                    }
                    it.start()
                    _audioProgress.value = 0f
                    onTrackStarted(index)
                    startProgressTracker(token)
                    attachCompletionAndPreloadNext(it)
                }
                setOnErrorListener { _, _, _ ->
                    if (activePlaylistToken == token) {
                        _isAudioStreaming.value = false
                        onErrorFallback(index)
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (e: Exception) {
            Log.w(TAG, "Queue MediaPlayer failed for $currentUrl", e)
            _isAudioStreaming.value = false
            onErrorFallback(index)
        }
    }

    fun playAudioUrlWithPreload(
        url: String,
        nextUrl: String? = null,
        onPrepared: () -> Unit = {},
        onComplete: () -> Unit = {},
        onErrorFallback: () -> Unit = {}
    ) {
        stopAudioStream()
        val resolved = resolvePlayableSource(url)
        if (resolved == BUNDLED_ADHAN_URI_SCHEME) {
            playBundledAdhanRaw(onPrepared, onComplete, onErrorFallback)
            return
        }
        val token = System.currentTimeMillis()
        activePlaylistToken = token
        _audioProgress.value = 0f
        try {
            _isAudioStreaming.value = true
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(resolved)
                setOnPreparedListener {
                    if (activePlaylistToken != token) {
                        try { it.release() } catch (_: Exception) {}
                        return@setOnPreparedListener
                    }
                    it.start()
                    startProgressTracker(token)
                    onPrepared()
                }
                setOnCompletionListener {
                    if (activePlaylistToken == token) {
                        _isAudioStreaming.value = false
                        _audioProgress.value = 1f
                        onComplete()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (activePlaylistToken == token) {
                        _isAudioStreaming.value = false
                        onErrorFallback()
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (e: Exception) {
            Log.w(TAG, "MediaPlayer failed for $resolved", e)
            _isAudioStreaming.value = false
            onErrorFallback()
        }
    }

    fun pauseAudioStream() {
        try {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
                _isAudioStreaming.value = false
            }
        } catch (_: Exception) {
        }
    }

    fun resumeAudioStream() {
        try {
            val mp = mediaPlayer ?: return
            if (!mp.isPlaying) {
                mp.start()
                _isAudioStreaming.value = true
            }
        } catch (_: Exception) {
        }
    }

    fun stopAudioStream() {
        activePlaylistToken = 0L
        progressJob?.cancel()
        progressJob = null
        try { mediaPlayer?.setNextMediaPlayer(null) } catch (_: Exception) {}
        try { mediaPlayer?.stop() } catch (_: Exception) {}
        try { mediaPlayer?.release() } catch (_: Exception) {}
        try { nextPreparedPlayer?.release() } catch (_: Exception) {}
        mediaPlayer = null
        nextPreparedPlayer = null
        nextPreparedUrl = null
        _isAudioStreaming.value = false
        _audioProgress.value = 0f
    }

    fun startVoiceRecording(): Boolean {
        stopAudioStream()
        stopSpeaking()
        stopVoiceRecording(discard = true)
        return try {
            if (recordedAudioFile.exists()) recordedAudioFile.delete()
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(appContext)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128000)
                setAudioSamplingRate(44100)
                setOutputFile(recordedAudioFile.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            _isRecording.value = true
            _hasRecordedAudio.value = false
            _recordingSeconds.value = 0
            _recordingAmplitude.value = 0f

            val startMs = System.currentTimeMillis()
            recordMeterJob = scope.launch {
                while (isActive && _isRecording.value) {
                    val amp = try { mediaRecorder?.maxAmplitude ?: 0 } catch (_: Exception) { 0 }
                    _recordingAmplitude.value = (amp / 18000f).coerceIn(0.05f, 1f)
                    _recordingSeconds.value = ((System.currentTimeMillis() - startMs) / 1000L).toInt()
                    delay(70)
                }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start voice recording", e)
            stopVoiceRecording(discard = true)
            false
        }
    }

    fun stopVoiceRecording(discard: Boolean = false): ByteArray? {
        recordMeterJob?.cancel()
        recordMeterJob = null
        val rec = mediaRecorder
        mediaRecorder = null
        _isRecording.value = false
        _recordingAmplitude.value = 0f

        if (rec != null) {
            try { rec.stop() } catch (e: Exception) {
                Log.w(TAG, "MediaRecorder stop warning: ${e.message}")
            }
            try { rec.release() } catch (_: Exception) {}
        }
        if (discard) {
            if (recordedAudioFile.exists()) recordedAudioFile.delete()
            _hasRecordedAudio.value = false
            return null
        }
        return try {
            if (recordedAudioFile.exists() && recordedAudioFile.length() > 200) {
                _hasRecordedAudio.value = true
                recordedAudioFile.readBytes()
            } else {
                _hasRecordedAudio.value = false
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read recorded audio bytes", e)
            _hasRecordedAudio.value = false
            null
        }
    }

    fun playRecordedAudio() {
        if (!recordedAudioFile.exists() || recordedAudioFile.length() < 200) return
        playAudioUrl(url = recordedAudioFile.absolutePath)
    }

    fun stopAllOnScreenExit() {
        if (_isRecording.value || mediaRecorder != null) {
            stopVoiceRecording(discard = true)
        }
        stopAudioStream()
        stopSpeaking()
    }

    fun release() {
        stopVoiceRecording(discard = true)
        stopAudioStream()
        stopSpeaking()
        try { tts?.shutdown() } catch (_: Exception) {}
    }

    companion object {
        const val BUNDLED_ADHAN_URI_SCHEME = "raw://adhan_default"

        fun isValidMp3File(file: File): Boolean {
            if (!file.exists() || file.length() < 2048L) return false
            return try {
                val head = ByteArray(16)
                val read = file.inputStream().use { it.read(head) }
                if (read < 3) return false
                val textPrefix = String(head, 0, read.coerceAtMost(12), Charsets.US_ASCII).lowercase()
                if ("<html" in textPrefix || "<!doc" in textPrefix || "<script" in textPrefix) {
                    return false
                }
                val isId3 = head[0] == 'I'.code.toByte() && head[1] == 'D'.code.toByte() && head[2] == '3'.code.toByte()
                val isMpegSync = (head[0].toInt() and 0xFF) == 0xFF && ((head[1].toInt() and 0xE0) == 0xE0)
                val isOggOrRiff = (head[0] == 'O'.code.toByte() && head[1] == 'g'.code.toByte()) ||
                    (head[0] == 'R'.code.toByte() && head[1] == 'I'.code.toByte())
                isId3 || isMpegSync || isOggOrRiff
            } catch (_: Exception) {
                false
            }
        }

        /**
         * Returns number of words currently visible in word-by-word mode so unspoken future words
         * are NEVER rendered prematurely.
         */
        fun computeVisibleWordCount(
            totalWords: Int,
            progress: Float,
            wordByWordMode: Boolean
        ): Int {
            if (totalWords <= 0) return 0
            if (!wordByWordMode) return totalWords
            val clamped = progress.coerceIn(0f, 1f)
            return ((clamped * totalWords).toInt() + 1).coerceIn(1, totalWords)
        }

        /**
         * Progressive speech-synchronized text reveal for "استماع" mode so future words
         * are NOT shown prematurely while listening, whereas "قراءة" reveals the entire text immediately.
         */
        fun computeSyncedRevealText(
            fullText: String,
            activeSpokenText: String,
            spokenRange: IntRange?,
            isSpeaking: Boolean,
            isSpeechPaused: Boolean,
            hasStartedListening: Boolean
        ): String {
            val cleanFull = fullText.replace(Regex("[*_#`]"), " ").replace(Regex("\\s+"), " ").trim()
            if (cleanFull.isEmpty()) return ""
            if (!hasStartedListening) return ""
            if (activeSpokenText != cleanFull) {
                return if (!isSpeaking && !isSpeechPaused) cleanFull else ""
            }
            if (!isSpeaking && !isSpeechPaused) {
                return cleanFull
            }
            val range = spokenRange ?: return cleanFull.substringBefore(' ').ifBlank { cleanFull.take(24) }
            val endIdx = (range.last + 1).coerceIn(1, cleanFull.length)
            return cleanFull.substring(0, endIdx)
        }

        /**
         * Returns the live Adhan phrase synchronized to audio progress [0f..1f], always starting
         * prominently with «اللَّهُ أَكْبَرُ، اللَّهُ أَكْبَرُ».
         */
        fun computeAdhanPhraseForProgress(fraction: Float, isFajr: Boolean = false): String {
            val p = fraction.coerceIn(0f, 1f)
            return when {
                p < 0.22f -> "اللَّهُ أَكْبَرُ، اللَّهُ أَكْبَرُ"
                p < 0.40f -> "أَشْهَدُ أَنْ لَا إِلَٰهَ إِلَّا اللَّهُ"
                p < 0.56f -> "أَشْهَدُ أَنَّ مُحَمَّدًا رَسُولُ اللَّهِ"
                p < 0.72f -> "حَيَّ عَلَى الصَّلَاةِ"
                p < 0.85f -> if (isFajr) "حَيَّ عَلَى الْفَلَاحِ • الصَّلَاةُ خَيْرٌ مِنَ النَّوْمِ" else "حَيَّ عَلَى الْفَلَاحِ"
                p < 0.94f -> "اللَّهُ أَكْبَرُ، اللَّهُ أَكْبَرُ"
                else -> "لَا إِلَٰهَ إِلَّا اللَّهُ"
            }
        }
    }
}
