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
import java.util.Locale

private const val TAG = "SoundEngine"

class SoundEngine(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var mediaPlayer: MediaPlayer? = null
    private var nextPreparedPlayer: MediaPlayer? = null
    private var nextPreparedUrl: String? = null
    private var progressJob: Job? = null
    private var activePlaylistToken: Long = 0L

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var currentGender = UserGender.MALE

    private var mediaRecorder: MediaRecorder? = null
    private var recordMeterJob: Job? = null
    private val recordedAudioFile = java.io.File(appContext.cacheDir, "recitation_capture.m4a")

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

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

    init {
        initTts()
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
                    applyGenderVoice(currentGender)
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                        }
                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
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

    private fun applyGenderVoice(gender: UserGender) {
        val engine = tts ?: return
        try {
            val voices = engine.voices.orEmpty().filter { it.locale.language == "ar" }
            val desiredKeywords = if (gender == UserGender.FEMALE) {
                listOf("female", "f0", "wavenet-a", "wavenet-d", "standard-a", "standard-d", "salma", "laila", "fatima")
            } else {
                listOf("male", "m0", "wavenet-b", "wavenet-c", "standard-b", "standard-c", "tariq", "omar", "ahmed")
            }
            val matched = voices.firstOrNull { v ->
                val name = v.name.lowercase()
                desiredKeywords.any { key -> key in name }
            }
            if (matched != null) {
                engine.voice = matched
            }
            if (gender == UserGender.MALE) {
                engine.setPitch(0.92f)
                engine.setSpeechRate(0.93f)
            } else {
                engine.setPitch(1.08f)
                engine.setSpeechRate(0.95f)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to apply gender voice", e)
        }
    }

    fun speakArabic(text: String, gender: UserGender = currentGender) {
        setGender(gender)
        if (!ttsReady) return
        try {
            val clean = text.replace(Regex("[*_#`]"), " ").trim()
            if (clean.isEmpty()) return
            val params = Bundle()
            params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 0.95f)
            tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, params, "aldeen_${System.currentTimeMillis()}")
        } catch (e: Exception) {
            Log.w(TAG, "TTS speak error", e)
        }
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        _isSpeaking.value = false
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
            url = url,
            nextUrl = null,
            onPrepared = onPrepared,
            onComplete = onComplete,
            onErrorFallback = onErrorFallback
        )
    }

    /**
     * Plays a queue of Ayah URLs seamlessly using MediaPlayer.setNextMediaPlayer() so there is
     * zero multi-second pause between consecutive ayahs.
     */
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
        val token = System.currentTimeMillis()
        activePlaylistToken = token
        _audioProgress.value = 0f
        _isAudioStreaming.value = true
        playQueueStep(
            urls = urls,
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
                try {
                    finished.setNextMediaPlayer(null)
                } catch (_: Exception) {}
                try {
                    finished.release()
                } catch (_: Exception) {}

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
            // Android automatically started preloadedPlayer via setNextMediaPlayer at the exact end boundary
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
                setDataSource(url)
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
            Log.w(TAG, "MediaPlayer failed for $url", e)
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
        try {
            mediaPlayer?.setNextMediaPlayer(null)
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        try {
            nextPreparedPlayer?.release()
        } catch (_: Exception) {
        }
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
                    val amp = try {
                        mediaRecorder?.maxAmplitude ?: 0
                    } catch (_: Exception) {
                        0
                    }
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
            try {
                rec.stop()
            } catch (e: Exception) {
                Log.w(TAG, "MediaRecorder stop warning: ${e.message}")
            }
            try {
                rec.release()
            } catch (_: Exception) {
            }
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

    fun release() {
        stopVoiceRecording(discard = true)
        stopAudioStream()
        stopSpeaking()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
    }
}
