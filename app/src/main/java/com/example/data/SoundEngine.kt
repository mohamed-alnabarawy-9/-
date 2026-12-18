package com.example.data

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.audiofx.Visualizer
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.model.UserGender
import com.example.model.VoiceGenderMode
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin

private const val TAG = "SoundEngine"
private const val VOICE_PREFS_NAME = "aldeen_voice_prefs"
private const val KEY_VOICE_GENDER_MODE = "voice_gender_mode"
private const val KEY_SELECTED_ARABIC_VOICE = "selected_arabic_voice_name"

enum class QuranPlaybackStatus {
    IDLE,
    LOADING,
    PLAYING,
    PAUSED,
    COMPLETED,
    ERROR
}

data class VoiceAvailabilityReport(
    val ttsInitialized: Boolean = false,
    val totalArabicVoices: Int = 0,
    val maleVoiceNames: List<String> = emptyList(),
    val femaleVoiceNames: List<String> = emptyList(),
    val unclassifiedVoiceNames: List<String> = emptyList(),
    val activeVoiceName: String? = null,
    val activeVoiceMatchesRequestedGender: Boolean = false,
    val isUsingPitchAdjustmentFallback: Boolean = false,
    val honestStatusAr: String = "جارٍ فحص أصوات القراءة العربية المتاحة على جهازك..."
)

class SoundEngine(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val voicePrefs by lazy(LazyThreadSafetyMode.PUBLICATION) {
        appContext.getSharedPreferences(VOICE_PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val downloadClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private var mediaPlayer: MediaPlayer? = null
    private var nextPreparedPlayer: MediaPlayer? = null
    private var nextPreparedUrl: String? = null
    private var progressJob: Job? = null
    private var activePlaylistToken: Long = 0L
    private var audioVisualizer: Visualizer? = null
    @Volatile
    private var latestVisualizerBars: List<Float>? = null
    @Volatile
    private var lastVisualizerCaptureMs: Long = 0L

    @Volatile
    private var released = false
    @Volatile
    private var hasExplicitGenderChange = false
    @Volatile
    private var hasExplicitVoiceNameChange = false

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ttsFallbackJob: Job? = null
    private var receivedRangeCallback = false
    private var activeSpokenFullText: String = ""
    private var resumeOffsetIndex: Int = 0
    private var lastReportedStartIndex: Int = 0
    private var activeUtteranceId: String = ""

    private var mediaRecorder: MediaRecorder? = null
    private var recordMeterJob: Job? = null
    private val recordedAudioFile by lazy(LazyThreadSafetyMode.PUBLICATION) {
        File(appContext.cacheDir, "recitation_capture.m4a")
    }
    private val adhanDir by lazy(LazyThreadSafetyMode.PUBLICATION) {
        File(appContext.filesDir, "adhan")
    }

    private var currentFocusRequest: AudioFocusRequest? = null
    private var wasStreamPausedByFocusLoss = false
    private var wasTtsPausedByFocusLoss = false

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                wasStreamPausedByFocusLoss = false
                wasTtsPausedByFocusLoss = false
                if (_isAudioStreaming.value) pauseAudioStream(byFocusLoss = true)
                if (_isSpeaking.value) pauseSpeaking()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (_isAudioStreaming.value) {
                    wasStreamPausedByFocusLoss = true
                    pauseAudioStream(byFocusLoss = true)
                }
                if (_isSpeaking.value) {
                    wasTtsPausedByFocusLoss = true
                    pauseSpeaking()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                try {
                    mediaPlayer?.setVolume(0.28f, 0.28f)
                } catch (_: Exception) {
                }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                try {
                    mediaPlayer?.setVolume(1.0f, 1.0f)
                } catch (_: Exception) {
                }
                if (wasStreamPausedByFocusLoss) {
                    wasStreamPausedByFocusLoss = false
                    resumeAudioStream()
                }
                if (wasTtsPausedByFocusLoss && _isSpeechPaused.value) {
                    wasTtsPausedByFocusLoss = false
                    resumeSpeaking()
                }
            }
        }
    }

    private val _voiceGenderMode = MutableStateFlow(VoiceGenderMode.MALE)
    val voiceGenderMode: StateFlow<VoiceGenderMode> = _voiceGenderMode.asStateFlow()

    private val _voiceAvailability = MutableStateFlow(VoiceAvailabilityReport())
    val voiceAvailability: StateFlow<VoiceAvailabilityReport> = _voiceAvailability.asStateFlow()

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

    private val _quranPlaybackStatus = MutableStateFlow(QuranPlaybackStatus.IDLE)
    val quranPlaybackStatus: StateFlow<QuranPlaybackStatus> = _quranPlaybackStatus.asStateFlow()

    private val _playbackError = MutableStateFlow<String?>(null)
    val playbackError: StateFlow<String?> = _playbackError.asStateFlow()

    private val _waveformLevels = MutableStateFlow(List(WAVEFORM_BAR_COUNT) { 0f })
    val waveformLevels: StateFlow<List<Float>> = _waveformLevels.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordingAmplitude = MutableStateFlow(0f)
    val recordingAmplitude: StateFlow<Float> = _recordingAmplitude.asStateFlow()

    private val _recordingSeconds = MutableStateFlow(0)
    val recordingSeconds: StateFlow<Int> = _recordingSeconds.asStateFlow()

    private val _hasRecordedAudio = MutableStateFlow(false)
    val hasRecordedAudio: StateFlow<Boolean> = _hasRecordedAudio.asStateFlow()

    private val _downloadedAdhanIds = MutableStateFlow<Set<String>>(setOf("makkah"))
    val downloadedAdhanIds: StateFlow<Set<String>> = _downloadedAdhanIds.asStateFlow()

    private val _downloadingAdhanId = MutableStateFlow<String?>(null)
    val downloadingAdhanId: StateFlow<String?> = _downloadingAdhanId.asStateFlow()

    private val initTtsRunnable = Runnable {
        if (!released && tts == null) {
            initTts()
        }
    }

    init {
        mainHandler.post(initTtsRunnable)
        scope.launch {
            val savedGender = VoiceGenderMode.fromRaw(
                voicePrefs.getString(KEY_VOICE_GENDER_MODE, VoiceGenderMode.MALE.name)
            )
            if (!hasExplicitGenderChange) {
                _voiceGenderMode.value = savedGender
            }
            val savedVoice = voicePrefs.getString(KEY_SELECTED_ARABIC_VOICE, null)
            if (!hasExplicitVoiceNameChange) {
                _selectedVoiceName.value = savedVoice
            }
            refreshDownloadedAdhanIds()
        }
    }

    private fun requestFocus(usage: Int, contentType: Int, focusGain: Int): Boolean {
        val am = audioManager ?: return true
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                currentFocusRequest?.let { prev ->
                    try { am.abandonAudioFocusRequest(prev) } catch (_: Exception) {}
                }
                val attrs = AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(contentType)
                    .build()
                val req = AudioFocusRequest.Builder(focusGain)
                    .setAudioAttributes(attrs)
                    .setAcceptsDelayedFocusGain(true)
                    .setWillPauseWhenDucked(contentType == AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setOnAudioFocusChangeListener(audioFocusListener)
                    .build()
                currentFocusRequest = req
                am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    audioFocusListener,
                    if (usage == AudioAttributes.USAGE_ALARM) AudioManager.STREAM_ALARM else AudioManager.STREAM_MUSIC,
                    focusGain
                ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
        } catch (_: Exception) {
            true
        }
    }

    private fun abandonFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                currentFocusRequest?.let { req ->
                    am.abandonAudioFocusRequest(req)
                    currentFocusRequest = null
                }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(audioFocusListener)
            }
        } catch (_: Exception) {
        }
    }

    private fun ensureTtsInitialized() {
        if (!released && tts == null) {
            mainHandler.removeCallbacks(initTtsRunnable)
            initTts()
        }
    }

    private fun initTts() {
        if (released || tts != null) return
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@TextToSpeech
                    val arabicSa = Locale.forLanguageTag("ar-SA")
                    val res = engine.setLanguage(arabicSa)
                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.setLanguage(Locale.forLanguageTag("ar"))
                    }
                    refreshAvailableVoicesInternal(engine)
                    applyVoicePreferences(engine)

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
                                abandonFocus()
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            if (utteranceId != activeUtteranceId) return
                            ttsFallbackJob?.cancel()
                            _isSpeaking.value = false
                            _isSpeechPaused.value = false
                            _spokenRange.value = null
                            abandonFocus()
                        }
                    })
                    ttsReady = true
                } else {
                    _voiceAvailability.value = VoiceAvailabilityReport(
                        ttsInitialized = false,
                        honestStatusAr = "محرك النطق الآلي غير مفعّل أو يحتاج تثبيت بيانات اللغة العربية من إعدادات الجهاز."
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "TTS init failed gracefully", e)
            _voiceAvailability.value = VoiceAvailabilityReport(
                ttsInitialized = false,
                honestStatusAr = "تعذّر تشغيل محرك النطق على هذا الجهاز."
            )
        }
    }

    private fun refreshAvailableVoicesInternal(engine: TextToSpeech) {
        val arVoices = try {
            engine.voices.orEmpty()
                .filter { it.locale.language == "ar" }
                .sortedBy { it.name }
        } catch (_: Exception) {
            emptyList()
        }
        _availableArabicVoices.value = arVoices.map { it.name }
    }

    fun setVoiceGenderMode(mode: VoiceGenderMode) {
        hasExplicitGenderChange = true
        _voiceGenderMode.value = mode
        voicePrefs.edit().putString(KEY_VOICE_GENDER_MODE, mode.name).apply()
        ensureTtsInitialized()
        val engine = tts
        if (ttsReady && engine != null) {
            // Clear custom voice if it contradicts newly requested explicit gender mode
            val curSelected = _selectedVoiceName.value
            if (!curSelected.isNullOrBlank()) {
                val detected = classifyVoiceNameGender(curSelected)
                if (detected != null && detected != mode) {
                    hasExplicitVoiceNameChange = true
                    _selectedVoiceName.value = null
                    voicePrefs.edit().remove(KEY_SELECTED_ARABIC_VOICE).apply()
                }
            }
            applyVoicePreferences(engine)
        } else {
            _voiceAvailability.value = _voiceAvailability.value.copy(
                honestStatusAr = evaluateAvailabilityMessage(
                    mode = mode,
                    total = 0,
                    maleCount = 0,
                    femaleCount = 0,
                    matched = false,
                    ttsReady = false
                )
            )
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
        hasExplicitVoiceNameChange = true
        _selectedVoiceName.value = voiceName
        if (voiceName.isNullOrBlank()) {
            voicePrefs.edit().remove(KEY_SELECTED_ARABIC_VOICE).apply()
        } else {
            voicePrefs.edit().putString(KEY_SELECTED_ARABIC_VOICE, voiceName).apply()
        }
        ensureTtsInitialized()
        val engine = tts ?: return
        if (!ttsReady) return
        applyVoicePreferences(engine)
    }

    fun buildInstallTtsDataIntent(): Intent =
        Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)

    fun buildSystemTtsSettingsIntent(): Intent =
        Intent("com.android.settings.TTS_SETTINGS")

    private fun applyVoicePreferences(engine: TextToSpeech) {
        try {
            val mode = _voiceGenderMode.value
            val voices = engine.voices.orEmpty().filter { it.locale.language == "ar" }
            val maleVoices = voices.filter { classifyVoiceGender(it) == VoiceGenderMode.MALE }.map { it.name }
            val femaleVoices = voices.filter { classifyVoiceGender(it) == VoiceGenderMode.FEMALE }.map { it.name }
            val unclassified = voices.filter { classifyVoiceGender(it) == null }.map { it.name }

            val explicitName = _selectedVoiceName.value
            val chosenExplicit = if (!explicitName.isNullOrBlank()) {
                voices.firstOrNull { it.name == explicitName }
            } else null

            val genderMatchedVoice = if (chosenExplicit != null) {
                chosenExplicit
            } else {
                val targetNames = if (mode == VoiceGenderMode.FEMALE) femaleVoices else maleVoices
                voices.firstOrNull { it.name in targetNames } ?: voices.firstOrNull()
            }

            if (genderMatchedVoice != null) {
                engine.voice = genderMatchedVoice
            }

            val detectedActiveGender = genderMatchedVoice?.let { classifyVoiceGender(it) }
            val matchesRequested = detectedActiveGender == mode
            val usingPitchFallback = !matchesRequested && voices.isNotEmpty()

            // Only adjust pitch subtly when device does NOT expose a distinct native voice of requested gender
            val targetPitch = when {
                matchesRequested -> 1.0f
                mode == VoiceGenderMode.MALE -> 0.89f
                else -> 1.11f
            }
            engine.setPitch(targetPitch)
            engine.setSpeechRate(_speechRate.value)

            _voiceAvailability.value = VoiceAvailabilityReport(
                ttsInitialized = true,
                totalArabicVoices = voices.size,
                maleVoiceNames = maleVoices,
                femaleVoiceNames = femaleVoices,
                unclassifiedVoiceNames = unclassified,
                activeVoiceName = genderMatchedVoice?.name,
                activeVoiceMatchesRequestedGender = matchesRequested,
                isUsingPitchAdjustmentFallback = usingPitchFallback,
                honestStatusAr = evaluateAvailabilityMessage(
                    mode = mode,
                    total = voices.size,
                    maleCount = maleVoices.size,
                    femaleCount = femaleVoices.size,
                    matched = matchesRequested,
                    ttsReady = true
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "Unable to apply voice preferences", e)
        }
    }

    fun speakArabic(text: String) {
        val clean = cleanForSpeech(text)
        if (clean.isEmpty()) return

        stopAudioStream()
        activeSpokenFullText = clean
        _spokenText.value = clean
        _spokenRange.value = null
        _isSpeechPaused.value = false
        resumeOffsetIndex = 0
        lastReportedStartIndex = 0

        ensureTtsInitialized()
        if (!ttsReady) return
        speakChunkFrom(0)
    }

    /**
     * Compatibility overload: accepts optional UserGender from older call sites WITHOUT
     * overwriting the user's explicit VoiceGenderMode preference.
     */
    fun speakArabic(text: String, @Suppress("UNUSED_PARAMETER") ignoredUserGender: UserGender) {
        speakArabic(text)
    }

    fun speakArabicFromOffset(fullText: String, charOffset: Int) {
        val clean = cleanForSpeech(fullText)
        if (clean.isEmpty()) return
        stopAudioStream()
        activeSpokenFullText = clean
        _spokenText.value = clean
        _isSpeechPaused.value = false
        val safeOffset = findWordStartAtOrBefore(clean, charOffset.coerceIn(0, clean.length))
        resumeOffsetIndex = safeOffset
        lastReportedStartIndex = safeOffset
        if (!ttsReady) return
        speakChunkFrom(safeOffset)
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
        abandonFocus()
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
        requestFocus(
            usage = AudioAttributes.USAGE_MEDIA,
            contentType = AudioAttributes.CONTENT_TYPE_SPEECH,
            focusGain = AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
        )
        val actualOffset = activeSpokenFullText.length - slice.length
        resumeOffsetIndex = actualOffset
        receivedRangeCallback = false
        val uttId = "aldeen_${System.currentTimeMillis()}"
        activeUtteranceId = uttId

        try {
            val engine = tts
            if (engine != null) {
                applyVoicePreferences(engine)
                val params = Bundle().apply {
                    putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 0.96f)
                }
                _isSpeaking.value = true
                engine.speak(slice, TextToSpeech.QUEUE_FLUSH, params, uttId)
                startTtsWordFallbackJob(slice, actualOffset, uttId)
            }
        } catch (e: Exception) {
            Log.w(TAG, "TTS speak error", e)
            _isSpeaking.value = false
            abandonFocus()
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
        wasTtsPausedByFocusLoss = false
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        _isSpeaking.value = false
        _isSpeechPaused.value = false
        _spokenRange.value = null
        resumeOffsetIndex = 0
        lastReportedStartIndex = 0
        if (!_isAudioStreaming.value && !_isRecording.value) {
            abandonFocus()
        }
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
        val dir = adhanDir
        if (!dir.exists()) dir.mkdirs()
        val ids = dir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".mp3") && isValidMp3File(it) }
            ?.map { it.name.removeSuffix(".mp3") }
            ?.toMutableSet()
            ?: mutableSetOf()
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
                if (!adhanDir.exists()) adhanDir.mkdirs()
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
        QuranOfflineDownloadManager.resolveLocalAyahFile(url, appContext)?.let { localQuranFile ->
            return localQuranFile.absolutePath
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
        stopSpeaking()
        requestFocus(
            usage = AudioAttributes.USAGE_ALARM,
            contentType = AudioAttributes.CONTENT_TYPE_SONIFICATION,
            focusGain = AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
        )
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
                        abandonFocus()
                        onComplete()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (activePlaylistToken == token) {
                        _isAudioStreaming.value = false
                        abandonFocus()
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
            abandonFocus()
            onErrorFallback()
        }
    }

    private fun attachVisualizerSafely(sessionId: Int) {
        releaseVisualizer()
        if (sessionId <= 0) return
        try {
            val sizeRange = Visualizer.getCaptureSizeRange()
            val captureSize = if (sizeRange.size >= 2) {
                sizeRange[1].coerceAtMost(256).coerceAtLeast(sizeRange[0])
            } else 128
            val vis = Visualizer(sessionId).apply {
                this.captureSize = captureSize
                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            visualizer: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int
                        ) {
                            if (waveform == null || _quranPlaybackStatus.value != QuranPlaybackStatus.PLAYING) return
                            val bars = computeWaveformBarsFromPcm(waveform, WAVEFORM_BAR_COUNT)
                            if (bars.any { it > 0.06f }) {
                                latestVisualizerBars = bars
                                lastVisualizerCaptureMs = System.currentTimeMillis()
                            }
                        }

                        override fun onFftDataCapture(
                            visualizer: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int
                        ) {
                            if (fft == null || _quranPlaybackStatus.value != QuranPlaybackStatus.PLAYING) return
                            val bars = computeWaveformBarsFromFft(fft, WAVEFORM_BAR_COUNT)
                            if (bars.any { it > 0.06f }) {
                                latestVisualizerBars = bars
                                lastVisualizerCaptureMs = System.currentTimeMillis()
                            }
                        }
                    },
                    (Visualizer.getMaxCaptureRate() / 2).coerceAtLeast(1000),
                    true,
                    true
                )
                enabled = true
            }
            audioVisualizer = vis
        } catch (_: Throwable) {
            releaseVisualizer()
        }
    }

    private fun releaseVisualizer() {
        try { audioVisualizer?.enabled = false } catch (_: Throwable) {}
        try { audioVisualizer?.release() } catch (_: Throwable) {}
        audioVisualizer = null
        latestVisualizerBars = null
        lastVisualizerCaptureMs = 0L
    }

    private fun startProgressTracker(token: Long) {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive && activePlaylistToken == token) {
                val player = mediaPlayer
                if (player != null) {
                    try {
                        val playing = player.isPlaying
                        if (playing) {
                            val dur = player.duration.coerceAtLeast(1)
                            val pos = player.currentPosition.coerceIn(0, dur)
                            _audioProgress.value = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                            val visFresh = (System.currentTimeMillis() - lastVisualizerCaptureMs) < 380L
                            val visBars = latestVisualizerBars
                            _waveformLevels.value = if (visFresh && visBars != null) {
                                visBars
                            } else {
                                computeWaveformBarsForState(
                                    status = QuranPlaybackStatus.PLAYING,
                                    positionMs = pos,
                                    barCount = WAVEFORM_BAR_COUNT
                                )
                            }
                        } else if (_quranPlaybackStatus.value == QuranPlaybackStatus.PAUSED) {
                            _waveformLevels.value = computeWaveformBarsForState(
                                status = QuranPlaybackStatus.PAUSED,
                                positionMs = 0,
                                barCount = WAVEFORM_BAR_COUNT
                            )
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
        stopSpeaking()
        if (startIndex !in urls.indices) {
            onQueueFinished()
            return
        }
        requestFocus(
            usage = AudioAttributes.USAGE_MEDIA,
            contentType = AudioAttributes.CONTENT_TYPE_SPEECH,
            focusGain = AudioManager.AUDIOFOCUS_GAIN
        )
        val resolved = urls.map { resolvePlayableSource(it) }
        val token = System.currentTimeMillis()
        activePlaylistToken = token
        _audioProgress.value = 0f
        _playbackError.value = null
        _quranPlaybackStatus.value = QuranPlaybackStatus.LOADING
        _waveformLevels.value = computeWaveformBarsForState(QuranPlaybackStatus.LOADING, 0, WAVEFORM_BAR_COUNT)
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
            releaseVisualizer()
            _isAudioStreaming.value = false
            _audioProgress.value = 0f
            _quranPlaybackStatus.value = QuranPlaybackStatus.COMPLETED
            _waveformLevels.value = List(WAVEFORM_BAR_COUNT) { 0f }
            abandonFocus()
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
                    releaseVisualizer()
                    mediaPlayer = null
                    nextPreparedPlayer = null
                    nextPreparedUrl = null
                    _isAudioStreaming.value = false
                    _audioProgress.value = 1f
                    _quranPlaybackStatus.value = QuranPlaybackStatus.COMPLETED
                    _waveformLevels.value = List(WAVEFORM_BAR_COUNT) { 0f }
                    abandonFocus()
                    onQueueFinished()
                }
            }
        }

        if (preloadedPlayer != null) {
            mediaPlayer = preloadedPlayer
            _isAudioStreaming.value = true
            _audioProgress.value = 0f
            _playbackError.value = null
            _quranPlaybackStatus.value = QuranPlaybackStatus.PLAYING
            try {
                if (!preloadedPlayer.isPlaying) {
                    preloadedPlayer.start()
                }
                attachVisualizerSafely(preloadedPlayer.audioSessionId)
            } catch (_: Exception) {}
            onTrackStarted(index)
            startProgressTracker(token)
            preloadedPlayer.setOnErrorListener { _, _, _ ->
                if (activePlaylistToken == token) {
                    releaseVisualizer()
                    _isAudioStreaming.value = false
                    _quranPlaybackStatus.value = QuranPlaybackStatus.ERROR
                    _playbackError.value = "تعذّر تشغيل التلاوة حالياً. تحقّق من الاتصال بالإنترنت أو نزّل السورة من خيارات المصحف للاستماع دون اتصال."
                    _waveformLevels.value = List(WAVEFORM_BAR_COUNT) { 0f }
                    abandonFocus()
                    onErrorFallback(index)
                }
                true
            }
            attachCompletionAndPreloadNext(preloadedPlayer)
            return
        }

        try {
            _quranPlaybackStatus.value = QuranPlaybackStatus.LOADING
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
                    _playbackError.value = null
                    _isAudioStreaming.value = true
                    _quranPlaybackStatus.value = QuranPlaybackStatus.PLAYING
                    attachVisualizerSafely(it.audioSessionId)
                    onTrackStarted(index)
                    startProgressTracker(token)
                    attachCompletionAndPreloadNext(it)
                }
                setOnErrorListener { _, _, _ ->
                    if (activePlaylistToken == token) {
                        releaseVisualizer()
                        _isAudioStreaming.value = false
                        _quranPlaybackStatus.value = QuranPlaybackStatus.ERROR
                        _playbackError.value = "تعذّر تحميل التلاوة حالياً. تحقّق من الاتصال بالإنترنت أو نزّل السورة من خيارات المصحف للاستماع دون اتصال."
                        _waveformLevels.value = List(WAVEFORM_BAR_COUNT) { 0f }
                        abandonFocus()
                        onErrorFallback(index)
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (e: Exception) {
            Log.w(TAG, "Queue MediaPlayer failed for $currentUrl", e)
            releaseVisualizer()
            _isAudioStreaming.value = false
            _quranPlaybackStatus.value = QuranPlaybackStatus.ERROR
            _playbackError.value = "تعذّر تشغيل التلاوة حالياً. تحقّق من الاتصال بالإنترنت أو نزّل السورة من خيارات المصحف للاستماع دون اتصال."
            _waveformLevels.value = List(WAVEFORM_BAR_COUNT) { 0f }
            abandonFocus()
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
        stopSpeaking()
        val resolved = resolvePlayableSource(url)
        if (resolved == BUNDLED_ADHAN_URI_SCHEME) {
            playBundledAdhanRaw(onPrepared, onComplete, onErrorFallback)
            return
        }
        requestFocus(
            usage = AudioAttributes.USAGE_MEDIA,
            contentType = AudioAttributes.CONTENT_TYPE_SPEECH,
            focusGain = AudioManager.AUDIOFOCUS_GAIN
        )
        val token = System.currentTimeMillis()
        activePlaylistToken = token
        _audioProgress.value = 0f
        try {
            _isAudioStreaming.value = true
            _playbackError.value = null
            _quranPlaybackStatus.value = QuranPlaybackStatus.LOADING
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
                    _quranPlaybackStatus.value = QuranPlaybackStatus.PLAYING
                    attachVisualizerSafely(it.audioSessionId)
                    startProgressTracker(token)
                    onPrepared()
                }
                setOnCompletionListener {
                    if (activePlaylistToken == token) {
                        releaseVisualizer()
                        _isAudioStreaming.value = false
                        _audioProgress.value = 1f
                        _quranPlaybackStatus.value = QuranPlaybackStatus.COMPLETED
                        _waveformLevels.value = List(WAVEFORM_BAR_COUNT) { 0f }
                        abandonFocus()
                        onComplete()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (activePlaylistToken == token) {
                        releaseVisualizer()
                        _isAudioStreaming.value = false
                        _quranPlaybackStatus.value = QuranPlaybackStatus.ERROR
                        _playbackError.value = "تعذّر تحميل التلاوة الصوتية حالياً."
                        _waveformLevels.value = List(WAVEFORM_BAR_COUNT) { 0f }
                        abandonFocus()
                        onErrorFallback()
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (e: Exception) {
            Log.w(TAG, "MediaPlayer failed for $resolved", e)
            releaseVisualizer()
            _isAudioStreaming.value = false
            _quranPlaybackStatus.value = QuranPlaybackStatus.ERROR
            _playbackError.value = "تعذّر تشغيل التلاوة الصوتية حالياً."
            _waveformLevels.value = List(WAVEFORM_BAR_COUNT) { 0f }
            abandonFocus()
            onErrorFallback()
        }
    }

    fun pauseAudioStream(byFocusLoss: Boolean = false) {
        try {
            if (!byFocusLoss) wasStreamPausedByFocusLoss = false
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
                try { audioVisualizer?.enabled = false } catch (_: Throwable) {}
                _isAudioStreaming.value = false
                _quranPlaybackStatus.value = QuranPlaybackStatus.PAUSED
                _waveformLevels.value = computeWaveformBarsForState(QuranPlaybackStatus.PAUSED, 0, WAVEFORM_BAR_COUNT)
            }
        } catch (_: Exception) {
        }
    }

    fun resumeAudioStream() {
        try {
            val mp = mediaPlayer ?: return
            if (!mp.isPlaying) {
                requestFocus(
                    usage = AudioAttributes.USAGE_MEDIA,
                    contentType = AudioAttributes.CONTENT_TYPE_SPEECH,
                    focusGain = AudioManager.AUDIOFOCUS_GAIN
                )
                mp.start()
                try {
                    if (audioVisualizer != null) {
                        audioVisualizer?.enabled = true
                    } else {
                        attachVisualizerSafely(mp.audioSessionId)
                    }
                } catch (_: Throwable) {}
                _isAudioStreaming.value = true
                _playbackError.value = null
                _quranPlaybackStatus.value = QuranPlaybackStatus.PLAYING
            }
        } catch (_: Exception) {
        }
    }

    fun stopAudioStream() {
        activePlaylistToken = 0L
        wasStreamPausedByFocusLoss = false
        progressJob?.cancel()
        progressJob = null
        releaseVisualizer()
        try { mediaPlayer?.setNextMediaPlayer(null) } catch (_: Exception) {}
        try { mediaPlayer?.stop() } catch (_: Exception) {}
        try { mediaPlayer?.release() } catch (_: Exception) {}
        try { nextPreparedPlayer?.release() } catch (_: Exception) {}
        mediaPlayer = null
        nextPreparedPlayer = null
        nextPreparedUrl = null
        _isAudioStreaming.value = false
        _audioProgress.value = 0f
        _playbackError.value = null
        _quranPlaybackStatus.value = QuranPlaybackStatus.IDLE
        _waveformLevels.value = List(WAVEFORM_BAR_COUNT) { 0f }
        if (!_isSpeaking.value && !_isRecording.value) {
            abandonFocus()
        }
    }

    fun startVoiceRecording(): Boolean {
        stopAudioStream()
        stopSpeaking()
        stopVoiceRecording(discard = true)
        requestFocus(
            usage = AudioAttributes.USAGE_MEDIA,
            contentType = AudioAttributes.CONTENT_TYPE_SPEECH,
            focusGain = AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE
        )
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
        abandonFocus()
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
        abandonFocus()
    }

    fun release() {
        released = true
        mainHandler.removeCallbacks(initTtsRunnable)
        stopVoiceRecording(discard = true)
        stopAudioStream()
        stopSpeaking()
        abandonFocus()
        try { tts?.shutdown() } catch (_: Exception) {}
        tts = null
    }

    companion object {
        const val BUNDLED_ADHAN_URI_SCHEME = "raw://adhan_default"

        private val MALE_VOICE_KEYWORDS = listOf(
            "male", "m0", "wavenet-b", "wavenet-c", "standard-b", "standard-c",
            "neural2-b", "neural2-c", "x-arc", "x-ard", "x-are", "x-arm",
            "tariq", "majed", "omar", "ahmed", "hamed", "basel", "naayf", "shakir"
        )
        private val FEMALE_VOICE_KEYWORDS = listOf(
            "female", "f0", "wavenet-a", "wavenet-d", "standard-a", "standard-d",
            "neural2-a", "neural2-d", "x-ara", "x-arb", "x-arz",
            "salma", "laila", "layla", "fatima", "hoda", "zariyah", "amina", "amira", "rana"
        )

        fun classifyVoiceNameGender(voiceName: String): VoiceGenderMode? {
            val lower = voiceName.lowercase(Locale.US)
            val isFemale = FEMALE_VOICE_KEYWORDS.any { it in lower } && "male" !in lower.replace("female", "")
            if (isFemale) return VoiceGenderMode.FEMALE
            val isMale = MALE_VOICE_KEYWORDS.any { it in lower }
            if (isMale) return VoiceGenderMode.MALE
            return null
        }

        private fun classifyVoiceGender(voice: Voice): VoiceGenderMode? {
            val byName = classifyVoiceNameGender(voice.name)
            if (byName != null) return byName
            val featStr = voice.features?.joinToString(" ").orEmpty().lowercase(Locale.US)
            return when {
                "female" in featStr -> VoiceGenderMode.FEMALE
                "male" in featStr -> VoiceGenderMode.MALE
                else -> null
            }
        }

        fun evaluateAvailabilityMessage(
            mode: VoiceGenderMode,
            total: Int,
            maleCount: Int,
            femaleCount: Int,
            matched: Boolean,
            ttsReady: Boolean
        ): String {
            if (!ttsReady) {
                return "محرك النطق العربي غير جاهز حالياً على هذا الجهاز."
            }
            if (total == 0) {
                return "لم يوفّر نظام Android حزم أصوات عربية مثبتة حالياً؛ يمكنك تنزيل الأصوات العربية من إعدادات النطق في الجهاز."
            }
            if (matched) {
                return "تم تفعيل ${mode.labelAr} باستخدام صوت عربي متوافق مثبّت على جهازك."
            }
            return if (mode == VoiceGenderMode.FEMALE) {
                "جهازك يوفّر حالياً $total صوتاً عربياً لكنه لا يتضمن صوتاً نسائياً مخصصاً ($femaleCount صوت نسائي). يستخدم التطبيق تعديل الطبقة مؤقتاً — يمكنك تنزيل صوت نسائي عربي من إعدادات TTS بالنظام."
            } else {
                "جهازك يوفّر حالياً $total صوتاً عربياً لكنه لا يتضمن صوتاً رجولياً مخصصاً ($maleCount صوت رجولي). يستخدم التطبيق تعديل الطبقة مؤقتاً — يمكنك تنزيل صوت رجولي عربي من إعدادات TTS بالنظام."
            }
        }

        fun splitIntoPresentationSegments(text: String): List<String> {
            val clean = text.replace(Regex("[*_#`]"), " ")
                .replace(Regex("[ \\t]+"), " ")
                .trim()
            if (clean.isEmpty()) return emptyList()
            val rawParts = clean.split(Regex("(?<=[.؟!؛\\n])\\s+|\\n+"))
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            if (rawParts.size <= 1) return rawParts.ifEmpty { listOf(clean) }

            val merged = mutableListOf<String>()
            var buffer = StringBuilder()
            for (part in rawParts) {
                if (buffer.isEmpty()) {
                    buffer.append(part)
                } else if (buffer.length < 36 && buffer.length + part.length < 130) {
                    buffer.append(' ').append(part)
                } else {
                    merged.add(buffer.toString())
                    buffer = StringBuilder(part)
                }
            }
            if (buffer.isNotEmpty()) merged.add(buffer.toString())
            return merged
        }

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

        const val WAVEFORM_BAR_COUNT = 25

        fun computeWaveformBarsFromFft(
            fft: ByteArray,
            barCount: Int = WAVEFORM_BAR_COUNT
        ): List<Float> {
            if (barCount <= 0) return emptyList()
            if (fft.size < 4) return List(barCount) { 0f }
            val half = barCount / 2
            val usableBins = ((fft.size / 2) - 1).coerceAtLeast(1)
            val magnitudes = FloatArray(half + 1)
            for (i in magnitudes.indices) {
                val binIdx = (1 + (i * usableBins) / (half + 1).coerceAtLeast(1))
                    .coerceIn(1, usableBins)
                val re = fft[binIdx * 2].toFloat()
                val im = fft.getOrNull(binIdx * 2 + 1)?.toFloat() ?: 0f
                val mag = (hypot(re, im) / 96f).coerceIn(0f, 1f)
                val centerBias = 1f - (i.toFloat() / (half + 1).coerceAtLeast(1)) * 0.45f
                magnitudes[i] = (mag * centerBias).coerceIn(0.05f, 1f)
            }
            return List(barCount) { idx ->
                val distFromCenter = abs(idx - half).coerceIn(0, half)
                magnitudes[distFromCenter]
            }
        }

        fun computeWaveformBarsFromPcm(
            pcm: ByteArray,
            barCount: Int = WAVEFORM_BAR_COUNT
        ): List<Float> {
            if (barCount <= 0) return emptyList()
            if (pcm.isEmpty()) return List(barCount) { 0f }
            val step = (pcm.size / barCount).coerceAtLeast(1)
            val half = barCount / 2
            return List(barCount) { idx ->
                val raw = pcm[(idx * step).coerceAtMost(pcm.lastIndex)].toInt() and 0xFF
                val norm = (abs(raw - 128) / 100f).coerceIn(0f, 1f)
                val centerWeight = 1f - (abs(idx - half).toFloat() / (half + 1).coerceAtLeast(1)) * 0.55f
                (norm * centerWeight).coerceIn(0.05f, 1f)
            }
        }

        fun computeWaveformBarsForState(
            status: QuranPlaybackStatus,
            positionMs: Int,
            barCount: Int = WAVEFORM_BAR_COUNT
        ): List<Float> {
            if (barCount <= 0) return emptyList()
            return when (status) {
                QuranPlaybackStatus.IDLE,
                QuranPlaybackStatus.COMPLETED,
                QuranPlaybackStatus.ERROR -> List(barCount) { 0f }
                QuranPlaybackStatus.LOADING -> List(barCount) { 0.05f }
                QuranPlaybackStatus.PAUSED -> List(barCount) { 0.08f }
                QuranPlaybackStatus.PLAYING -> {
                    val half = barCount / 2
                    val t = (positionMs.coerceAtLeast(0) / 140f)
                    List(barCount) { idx ->
                        val dist = abs(idx - half)
                        val envelope = 1f - (dist.toFloat() / (half + 1.2f)) * 0.72f
                        val harmonic = (
                            0.55f +
                                0.30f * sin(t + dist * 0.65f) +
                                0.15f * sin(t * 1.7f - idx * 0.42f)
                            ).coerceIn(0.22f, 1f)
                        (envelope * harmonic).coerceIn(0.08f, 1f)
                    }
                }
            }
        }
    }
}

