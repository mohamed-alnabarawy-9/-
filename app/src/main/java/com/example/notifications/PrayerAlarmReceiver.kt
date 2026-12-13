package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.PrayerTimeCalculator
import com.example.model.PrayerCalcMethod
import com.example.model.UserProfile
import java.util.Calendar

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val prayerName = intent?.getStringExtra(EXTRA_PRAYER_NAME) ?: "الصلاة"
        val prayerTime = intent?.getStringExtra(EXTRA_PRAYER_TIME).orEmpty()
        val prayerId = intent?.getStringExtra(EXTRA_PRAYER_ID) ?: "prayer"

        PrayerReminderScheduler.ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            prayerId.hashCode(),
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = if (prayerTime.isNotBlank()) {
            "حان الآن موعد أذان $prayerName ($prayerTime) — حيّ على الصلاة، حيّ على الفلاح."
        } else {
            "تذكير بموعد صلاة $prayerName — بارك الله في وقتك."
        }

        val notification = NotificationCompat.Builder(context, PrayerReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("موعد صلاة $prayerName")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .build()

        NotificationManagerCompat.from(context).notify(prayerId.hashCode(), notification)
    }

    companion object {
        const val EXTRA_PRAYER_ID = "extra_prayer_id"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_PRAYER_TIME = "extra_prayer_time"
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
    }

    fun syncScheduleForProfile(context: Context, profile: UserProfile) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        if (!profile.notifyPrayer) {
            cancelAll(context, alarmManager)
            return
        }

        val tz = java.util.TimeZone.getTimeZone(profile.locationTimeZoneId.ifBlank { "Africa/Cairo" })
        val now = Calendar.getInstance(tz)
        val prayers = PrayerTimeCalculator.calculateDailyPrayers(
            latitude = profile.latitude,
            longitude = profile.longitude,
            calendar = now,
            method = PrayerCalcMethod.fromRaw(profile.prayerCalcMethod),
            manualOffsets = PrayerTimeCalculator.parseOffsetsCsv(profile.prayerOffsetsCsv),
            timeZoneId = profile.locationTimeZoneId
        )

        prayers.filter { it.id in OBLIGATORY_IDS }.forEachIndexed { idx, entry ->
            val target = Calendar.getInstance(tz).apply {
                timeInMillis = now.timeInMillis
                set(Calendar.HOUR_OF_DAY, entry.hour)
                set(Calendar.MINUTE, entry.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now.timeInMillis + 10_000L) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_ID, entry.id)
                putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_NAME, entry.nameAr)
                putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TIME, entry.timeFormatted)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                4000 + idx,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target.timeInMillis, pi)
            } catch (_: Exception) {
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
