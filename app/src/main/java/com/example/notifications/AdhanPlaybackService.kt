package com.example.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.SoundEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

data class AdhanPlaybackState(
    val isPlaying: Boolean = false,
    val prayerId: String = "prayer",
    val prayerName: String = "الصلاة",
    val prayerTime: String = "",
    val cityName: String = "القاهرة",
    val currentPhrase: String = "اللَّهُ أَكْبَرُ، اللَّهُ أَكْبَرُ",
    val progressFraction: Float = 0f
)

class AdhanPlaybackService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var fallbackTts: TextToSpeech? = null
    private var activeVoiceId: String = "makkah"
    private var isFajrPrayer: Boolean = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_ADHAN) {
            stopAdhanAndSelf()
            return START_NOT_STICKY
        }

        val prayerId = intent?.getStringExtra(EXTRA_PRAYER_ID).orEmpty().ifBlank { "prayer" }
        val prayerName = intent?.getStringExtra(EXTRA_PRAYER_NAME).orEmpty().ifBlank { "الصلاة" }
        val prayerTime = intent?.getStringExtra(EXTRA_PRAYER_TIME).orEmpty()
        val cityName = intent?.getStringExtra(EXTRA_CITY_NAME).orEmpty().ifBlank { "مصر" }
        activeVoiceId = intent?.getStringExtra(EXTRA_VOICE_ID).orEmpty().ifBlank { "makkah" }
        isFajrPrayer = prayerId == "fajr"

        ensureAlarmChannel(this)
        val notification = buildOngoingAdhanNotification(prayerId, prayerName, prayerTime, cityName)

        try {
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to enter foreground for Adhan", e)
        }

        acquireWakeLock()
        _playbackState.value = AdhanPlaybackState(
            isPlaying = true,
            prayerId = prayerId,
            prayerName = prayerName,
            prayerTime = prayerTime,
            cityName = cityName,
            currentPhrase = "اللَّهُ أَكْبَرُ، اللَّهُ أَكْبَرُ",
            progressFraction = 0f
        )

        startAdhanAudio(prayerName)
        return START_NOT_STICKY
    }

    private fun acquireWakeLock() {
        try {
            if (wakeLock?.isHeld == true) return
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "aldeen:adhan_wakelock").apply {
                setReferenceCounted(false)
                acquire(5 * 60 * 1000L)
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {
        }
        wakeLock = null
    }

    private fun startAdhanAudio(prayerName: String) {
        releasePlayerOnly()
        val adhanDir = File(filesDir, "adhan")
        val downloaded = File(adhanDir, "$activeVoiceId.mp3")

        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setLegacyStreamType(AudioManager.STREAM_ALARM)
                        .build()
                )
                if (SoundEngine.isValidMp3File(downloaded)) {
                    setDataSource(downloaded.absolutePath)
                } else {
                    val afd = resources.openRawResourceFd(R.raw.adhan_default)
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                }
                setOnPreparedListener { mp ->
                    mp.start()
                    startPhraseSyncLoop()
                }
                setOnCompletionListener {
                    stopAdhanAndSelf()
                }
                setOnErrorListener { _, _, _ ->
                    triggerTtsFallback(prayerName)
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (e: Exception) {
            Log.e(TAG, "Adhan MediaPlayer failed; falling back to TTS", e)
            triggerTtsFallback(prayerName)
        }
    }

    private fun startPhraseSyncLoop() {
        progressJob?.cancel()
        progressJob = serviceScope.launch {
            while (isActive) {
                val mp = mediaPlayer ?: break
                try {
                    if (mp.isPlaying) {
                        val dur = mp.duration.coerceAtLeast(1)
                        val pos = mp.currentPosition.coerceIn(0, dur)
                        val fraction = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                        val phrase = SoundEngine.computeAdhanPhraseForProgress(fraction, isFajrPrayer)
                        val cur = _playbackState.value
                        if (cur.currentPhrase != phrase || kotlin.math.abs(cur.progressFraction - fraction) >= 0.01f) {
                            _playbackState.value = cur.copy(
                                isPlaying = true,
                                currentPhrase = phrase,
                                progressFraction = fraction
                            )
                        }
                    }
                } catch (_: Exception) {
                }
                delay(250L)
            }
        }
    }

    private fun triggerTtsFallback(prayerName: String) {
        progressJob?.cancel()
        try {
            fallbackTts = TextToSpeech(this) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val tts = fallbackTts ?: return@TextToSpeech
                    tts.language = Locale.forLanguageTag("ar-SA")
                    val text = "الله أكبر، الله أكبر. حان الآن موعد صلاة $prayerName. حي على الصلاة، حي على الفلاح."
                    tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "adhan_tts_fallback")
                    serviceScope.launch {
                        delay(12_000L)
                        stopAdhanAndSelf()
                    }
                } else {
                    serviceScope.launch {
                        delay(5_000L)
                        stopAdhanAndSelf()
                    }
                }
            }
        } catch (_: Exception) {
            stopAdhanAndSelf()
        }
    }

    private fun buildOngoingAdhanNotification(
        prayerId: String,
        prayerName: String,
        prayerTime: String,
        cityName: String
    ): Notification {
        val fullScreenIntent = AdhanAlertActivity.createLaunchIntent(
            context = this,
            prayerId = prayerId,
            prayerName = prayerName,
            prayerTime = prayerTime,
            cityName = cityName
        )
        val fullScreenPi = PendingIntent.getActivity(
            this,
            9101,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AdhanPlaybackService::class.java).apply {
            action = ACTION_STOP_ADHAN
        }
        val stopPi = PendingIntent.getService(
            this,
            9102,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val timeSuffix = if (prayerTime.isNotBlank()) " ($prayerTime)" else ""
        val contentText = "الله أكبر، الله أكبر • حان الآن موعد أذان $prayerName$timeSuffix في $cityName"

        return NotificationCompat.Builder(this, ALARM_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("قوم صلي • أذان $prayerName")
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPi)
            .setFullScreenIntent(fullScreenPi, true)
            .addAction(0, "إيقاف الأذان", stopPi)
            .build()
    }

    private fun releasePlayerOnly() {
        progressJob?.cancel()
        progressJob = null
        try { mediaPlayer?.stop() } catch (_: Exception) {}
        try { mediaPlayer?.release() } catch (_: Exception) {}
        mediaPlayer = null
    }

    private fun stopAdhanAndSelf() {
        releasePlayerOnly()
        try { fallbackTts?.stop() } catch (_: Exception) {}
        try { fallbackTts?.shutdown() } catch (_: Exception) {}
        fallbackTts = null
        releaseWakeLock()
        _playbackState.value = _playbackState.value.copy(isPlaying = false, progressFraction = 0f)
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
        }
        stopSelf()
    }

    override fun onDestroy() {
        releasePlayerOnly()
        try { fallbackTts?.shutdown() } catch (_: Exception) {}
        releaseWakeLock()
        _playbackState.value = _playbackState.value.copy(isPlaying = false)
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AdhanPlaybackService"
        const val ALARM_CHANNEL_ID = "aldeen_adhan_alarm_channel_v2"
        const val NOTIFICATION_ID = 9944
        const val ACTION_START_ADHAN = "com.example.action.START_ADHAN"
        const val ACTION_STOP_ADHAN = "com.example.action.STOP_ADHAN"
        const val EXTRA_PRAYER_ID = "extra_prayer_id"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_PRAYER_TIME = "extra_prayer_time"
        const val EXTRA_CITY_NAME = "extra_city_name"
        const val EXTRA_VOICE_ID = "extra_voice_id"

        private val _playbackState = MutableStateFlow(AdhanPlaybackState())
        val playbackState: StateFlow<AdhanPlaybackState> = _playbackState.asStateFlow()

        fun ensureAlarmChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
                if (nm.getNotificationChannel(ALARM_CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        ALARM_CHANNEL_ID,
                        "أذان الصلوات على شاشة القفل",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "تشغيل صوت الأذان الكامل وعرض شاشة الصلاة عند دخول الوقت"
                        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                        setBypassDnd(true)
                        // Audio is played cleanly by AdhanPlaybackService via USAGE_ALARM
                        setSound(null, null)
                        enableVibration(true)
                    }
                    nm.createNotificationChannel(channel)
                }
            }
        }

        fun buildStartIntent(
            context: Context,
            prayerId: String,
            prayerName: String,
            prayerTime: String,
            cityName: String,
            voiceId: String
        ): Intent = Intent(context, AdhanPlaybackService::class.java).apply {
            action = ACTION_START_ADHAN
            putExtra(EXTRA_PRAYER_ID, prayerId)
            putExtra(EXTRA_PRAYER_NAME, prayerName)
            putExtra(EXTRA_PRAYER_TIME, prayerTime)
            putExtra(EXTRA_CITY_NAME, cityName)
            putExtra(EXTRA_VOICE_ID, voiceId)
        }

        fun startAdhanForeground(
            context: Context,
            prayerId: String,
            prayerName: String,
            prayerTime: String,
            cityName: String,
            voiceId: String
        ) {
            val intent = buildStartIntent(context, prayerId, prayerName, prayerTime, cityName, voiceId)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stopAdhan(context: Context) {
            val stopIntent = Intent(context, AdhanPlaybackService::class.java).apply {
                action = ACTION_STOP_ADHAN
            }
            try {
                context.startService(stopIntent)
            } catch (_: Exception) {
            }
        }
    }
}
