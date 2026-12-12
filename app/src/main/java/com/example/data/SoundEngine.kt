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

    fun playAudioUrl(
        url: String,
        onPrepared: () -> Unit = {},
        onComplete: () -> Unit = {},
        onErrorFallback: () -> Unit = {}
    ) {
        stopAudioStream()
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
                    it.start()
                    onPrepared()
                }
                setOnCompletionListener {
                    _isAudioStreaming.value = false
                    onComplete()
                }
                setOnErrorListener { _, _, _ ->
                    _isAudioStreaming.value = false
                    onErrorFallback()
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

    fun stopAudioStream() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        _isAudioStreaming.value = false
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
