package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.model.UserGender
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

private const val TAG = "SoundEngine"

class SoundEngine(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var ambientJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var currentGender = UserGender.MALE

    private val _isAmbientPlaying = MutableStateFlow(false)
    val isAmbientPlaying: StateFlow<Boolean> = _isAmbientPlaying.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isAudioStreaming = MutableStateFlow(false)
    val isAudioStreaming: StateFlow<Boolean> = _isAudioStreaming.asStateFlow()

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@TextToSpeech
                    val arabicSa = Locale("ar", "SA")
                    val res = engine.setLanguage(arabicSa)
                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.setLanguage(Locale("ar"))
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
            // Warm, natural human cadence (not robotic)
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

    /**
     * Synthesizes a soothing organic stereo nature soundscape:
     * gentle flowing water stream + soft winter rain droplets + delicate morning birdsong.
     */
    fun startAmbientNatureSound() {
        if (ambientJob?.isActive == true) return
        _isAmbientPlaying.value = true
        ambientJob = scope.launch {
            val sampleRate = 22050
            val bufferFrames = 2048
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(bufferFrames * 2)

            var track: AudioTrack? = null
            try {
                track = AudioTrack(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                    minBuf,
                    AudioTrack.MODE_STREAM,
                    AudioManager.AUDIO_SESSION_ID_GENERATE
                )
                track.play()

                val pcm = ShortArray(bufferFrames)
                var lp1 = 0.0
                var lp2 = 0.0
                var lpRain = 0.0
                var sampleIndex = 0L

                // Bird chirp envelope state
                var birdActive = false
                var birdAge = 0
                var birdDuration = 3000
                var birdBaseFreq = 2600.0
                var birdSweep = 500.0
                var nextBirdAt = (sampleRate * 2L)

                // Rain droplet state
                var dropAmp = 0.0
                var dropPhase = 0.0
                var dropFreq = 1400.0

                val rng = Random(42)

                while (isActive && _isAmbientPlaying.value) {
                    for (i in 0 until bufferFrames) {
                        val t = sampleIndex.toDouble() / sampleRate

                        // 1. Flowing stream water (filtered pink-like noise modulated by slow tide)
                        val white = rng.nextDouble() * 2.0 - 1.0
                        lp1 = lp1 * 0.96 + white * 0.04
                        lp2 = lp2 * 0.90 + lp1 * 0.10
                        val waterFlowMod = 0.65 + 0.35 * sin(2.0 * PI * 0.12 * t)
                        val streamSample = lp2 * 0.35 * waterFlowMod

                        // 2. Soft winter rain & occasional gentle droplet plink
                        lpRain = lpRain * 0.80 + white * 0.20
                        val rainBed = lpRain * 0.09
                        if (dropAmp < 0.001 && rng.nextInt(9000) == 0) {
                            dropAmp = 0.14
                            dropFreq = 950.0 + rng.nextDouble() * 900.0
                            dropPhase = 0.0
                        }
                        var dropSample = 0.0
                        if (dropAmp > 0.001) {
                            dropSample = sin(dropPhase) * dropAmp
                            dropPhase += 2.0 * PI * dropFreq / sampleRate
                            dropFreq *= 1.00018
                            dropAmp *= 0.9965
                        }

                        // 3. Morning birdsong chirps (soft harmonic bell-like warbles)
                        if (!birdActive && sampleIndex >= nextBirdAt) {
                            birdActive = true
                            birdAge = 0
                            birdDuration = (sampleRate * (0.14 + rng.nextDouble() * 0.18)).toInt()
                            birdBaseFreq = 2100.0 + rng.nextDouble() * 1400.0
                            birdSweep = (rng.nextDouble() - 0.35) * 900.0
                            nextBirdAt = sampleIndex + (sampleRate * (1.8 + rng.nextDouble() * 3.8)).toLong()
                        }
                        var birdSample = 0.0
                        if (birdActive) {
                            val p = birdAge.toDouble() / birdDuration
                            val env = sin(PI * p) * exp(-1.5 * p)
                            val f = birdBaseFreq + birdSweep * p + 120.0 * sin(2.0 * PI * 18.0 * p)
                            birdSample = sin(2.0 * PI * f * t) * env * 0.065
                            birdAge++
                            if (birdAge >= birdDuration) {
                                birdActive = false
                            }
                        }

                        val mixed = (streamSample + rainBed + dropSample + birdSample) * 0.45
                        val clamped = mixed.coerceIn(-0.95, 0.95)
                        pcm[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
                        sampleIndex++
                    }
                    track.write(pcm, 0, bufferFrames)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Ambient audio engine stopped: ${e.message}")
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Exception) {
                }
                _isAmbientPlaying.value = false
            }
        }
    }

    fun stopAmbientNatureSound() {
        _isAmbientPlaying.value = false
        ambientJob?.cancel()
        ambientJob = null
    }

    fun toggleAmbientNatureSound(enable: Boolean) {
        if (enable) startAmbientNatureSound() else stopAmbientNatureSound()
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

    fun release() {
        stopAmbientNatureSound()
        stopAudioStream()
        stopSpeaking()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
    }
}
