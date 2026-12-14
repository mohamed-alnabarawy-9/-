package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.data.PrayerTimeCalculator
import com.example.model.PrayerCalcMethod
import com.example.model.UserProfile
import java.util.Calendar

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val prayerName = intent?.getStringExtra(EXTRA_PRAYER_NAME) ?: "الصلاة"
        val prayerTime = intent?.getStringExtra(EXTRA_PRAYER_TIME).orEmpty()
        val prayerId = intent?.getStringExtra(EXTRA_PRAYER_ID) ?: "prayer"
        val cityName = intent?.getStringExtra(EXTRA_CITY_NAME).orEmpty().ifBlank { "القاهرة" }
        val voiceId = intent?.getStringExtra(EXTRA_VOICE_ID).orEmpty().ifBlank { "makkah" }

        PrayerReminderScheduler.ensureChannel(context)
        AdhanPlaybackService.ensureAlarmChannel(context)
        PrayerReminderScheduler.rescheduleFromAlarmExtras(context, intent)

        AdhanPlaybackService.startAdhanForeground(
            context = context,
            prayerId = prayerId,
            prayerName = prayerName,
            prayerTime = prayerTime,
            cityName = cityName,
            voiceId = voiceId
        )
    }

    companion object {
        const val EXTRA_PRAYER_ID = "extra_prayer_id"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_PRAYER_TIME = "extra_prayer_time"
        const val EXTRA_CITY_NAME = "extra_city_name"
        const val EXTRA_VOICE_ID = "extra_voice_id"
        const val EXTRA_LAT = "extra_lat"
        const val EXTRA_LON = "extra_lon"
        const val EXTRA_TZ_ID = "extra_tz_id"
        const val EXTRA_CALC_METHOD = "extra_calc_method"
        const val EXTRA_OFFSETS_CSV = "extra_offsets_csv"
    }
}

object PrayerReminderScheduler {
    const val CHANNEL_ID = "prayer_alerts_channel"
    private val OBLIGATORY_IDS = setOf("fajr", "dhuhr", "asr", "maghrib", "isha")

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = nm.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "تنبيهات مواقيت الصلاة",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "إشعارات محلية لمواقيت الصلوات الخمس وفق موقعك"
                }
                nm.createNotificationChannel(channel)
            }
        }
        AdhanPlaybackService.ensureAlarmChannel(context)
    }

    fun rescheduleFromAlarmExtras(context: Context, intent: Intent?) {
        if (intent == null || !intent.hasExtra(PrayerAlarmReceiver.EXTRA_LAT)) return
        val lat = intent.getDoubleExtra(PrayerAlarmReceiver.EXTRA_LAT, 30.0444)
        val lon = intent.getDoubleExtra(PrayerAlarmReceiver.EXTRA_LON, 31.2357)
        val tzId = intent.getStringExtra(PrayerAlarmReceiver.EXTRA_TZ_ID).orEmpty().ifBlank { "Africa/Cairo" }
        val method = intent.getStringExtra(PrayerAlarmReceiver.EXTRA_CALC_METHOD).orEmpty()
        val offsetsCsv = intent.getStringExtra(PrayerAlarmReceiver.EXTRA_OFFSETS_CSV).orEmpty()
        val voiceId = intent.getStringExtra(PrayerAlarmReceiver.EXTRA_VOICE_ID).orEmpty().ifBlank { "makkah" }
        val cityName = intent.getStringExtra(PrayerAlarmReceiver.EXTRA_CITY_NAME).orEmpty().ifBlank { "القاهرة" }
        syncScheduleForProfile(
            context = context,
            profile = UserProfile(
                locationCity = cityName,
                latitude = lat,
                longitude = lon,
                locationTimeZoneId = tzId,
                prayerCalcMethod = method,
                prayerOffsetsCsv = offsetsCsv,
                preferredAdhanVoiceId = voiceId,
                notifyPrayer = true
            )
        )
    }

    fun syncScheduleForProfile(context: Context, profile: UserProfile) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        if (!profile.notifyPrayer) {
            cancelAll(context, alarmManager)
            return
        }

        val tzId = profile.locationTimeZoneId.ifBlank { "Africa/Cairo" }
        val tz = java.util.TimeZone.getTimeZone(tzId)
        val now = Calendar.getInstance(tz)
        val prayers = PrayerTimeCalculator.calculateDailyPrayers(
            latitude = profile.latitude,
            longitude = profile.longitude,
            calendar = now,
            method = PrayerCalcMethod.fromRaw(profile.prayerCalcMethod),
            manualOffsets = PrayerTimeCalculator.parseOffsetsCsv(profile.prayerOffsetsCsv),
            timeZoneId = tzId
        )

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                alarmManager.canScheduleExactAlarms()
            } catch (_: Exception) {
                false
            }
        } else {
            true
        }

        val showIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val showPi = PendingIntent.getActivity(
            context,
            4099,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        prayers.filter { it.id in OBLIGATORY_IDS }.forEachIndexed { idx, entry ->
            val target = Calendar.getInstance(tz).apply {
                timeInMillis = now.timeInMillis
                set(Calendar.HOUR_OF_DAY, entry.hour)
                set(Calendar.MINUTE, entry.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now.timeInMillis + 60_000L) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_ID, entry.id)
                putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_NAME, entry.nameAr)
                putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TIME, entry.timeFormatted)
                putExtra(PrayerAlarmReceiver.EXTRA_CITY_NAME, profile.locationCity)
                putExtra(PrayerAlarmReceiver.EXTRA_VOICE_ID, profile.preferredAdhanVoiceId)
                putExtra(PrayerAlarmReceiver.EXTRA_LAT, profile.latitude)
                putExtra(PrayerAlarmReceiver.EXTRA_LON, profile.longitude)
                putExtra(PrayerAlarmReceiver.EXTRA_TZ_ID, tzId)
                putExtra(PrayerAlarmReceiver.EXTRA_CALC_METHOD, profile.prayerCalcMethod)
                putExtra(PrayerAlarmReceiver.EXTRA_OFFSETS_CSV, profile.prayerOffsetsCsv)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                4000 + idx,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try {
                if (canExact) {
                    val alarmClockInfo = AlarmManager.AlarmClockInfo(target.timeInMillis, showPi)
                    alarmManager.setAlarmClock(alarmClockInfo, pi)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target.timeInMillis, pi)
                }
            } catch (_: Exception) {
                try {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target.timeInMillis, pi)
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun cancelAll(context: Context, alarmManager: AlarmManager) {
        repeat(5) { idx ->
            val intent = Intent(context, PrayerAlarmReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                4000 + idx,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
            }
        }
    }
}
