package com.example.data

import com.example.model.PrayerTimeEntry
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

object PrayerTimeCalculator {

    fun calculateDailyPrayers(
        latitude: Double,
        longitude: Double,
        calendar: Calendar = Calendar.getInstance()
    ): List<PrayerTimeEntry> {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val tzOffsetHours = resolveTimeZoneOffset(latitude, longitude, calendar.timeZone)

        val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)

        val fajrAngle = 18.0
        val ishaAngle = 17.5

        var fajr = computePrayerTime(jd, 5.0 / 24.0, latitude, fajrAngle, isAfterNoon = false)
        var sunrise = computePrayerTime(jd, 6.0 / 24.0, latitude, 0.833, isAfterNoon = false)
        var dhuhr = computeMidDay(jd, 12.0 / 24.0)
        var asr = computeAsr(jd, 13.0 / 24.0, latitude, factor = 1.0)
        var maghrib = computePrayerTime(jd, 18.0 / 24.0, latitude, 0.833, isAfterNoon = true)
        var isha = computePrayerTime(jd, 18.0 / 24.0, latitude, ishaAngle, isAfterNoon = true)

        val times = listOf(fajr, sunrise, dhuhr, asr, maghrib, isha).map { hours ->
            val adjusted = fixHour(hours + tzOffsetHours - longitude / 15.0)
            val totalMinutes = ((adjusted * 60.0) + 0.5).toInt()
            val h = (totalMinutes / 60).mod(24)
            val m = totalMinutes.mod(60)
            h to m
        }

        val nowMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        val prayerMinutes = times.map { (h, m) -> h * 60 + m }

        // Determine next prayer (excluding Sunrise if desired, or highlight next obligatory prayer)
        val obligatoryIndices = listOf(0, 2, 3, 4, 5)
        val nextIndex = obligatoryIndices.firstOrNull { idx -> prayerMinutes[idx] > nowMinutes } ?: 0

        val metadata = listOf(
            Triple("fajr", "الفجر", "ركعتان فرضاً + ركعتان سنة قبلها"),
            Triple("sunrise", "الشروق", "انتهاء وقت الفجر وبداية وقت الضحى بعده بـ ١٥ دقيقة"),
            Triple("dhuhr", "الظهر", "٤ ركعات فرضاً + ٤ قبلها وركعتان بعدها"),
            Triple("asr", "العصر", "٤ ركعات فرضاً (ويُستحب ٤ ركعات قبلها)"),
            Triple("maghrib", "المغرب", "٣ ركعات فرضاً + ركعتان سنة بعدها"),
            Triple("isha", "العشاء", "٤ ركعات فرضاً + ركعتان سنة + الشفع والوتر")
        )

        return metadata.mapIndexed { idx, (id, name, rakaat) ->
            val (h, m) = times[idx]
            PrayerTimeEntry(
                id = id,
                nameAr = name,
                timeFormatted = formatArabicTime12h(h, m),
                hour = h,
                minute = m,
                isNext = idx == nextIndex,
                rakaatInfo = rakaat
            )
        }
    }

    fun minutesUntilNextPrayer(prayers: List<PrayerTimeEntry>, calendar: Calendar = Calendar.getInstance()): Int {
        val next = prayers.firstOrNull { it.isNext } ?: return 0
        val nowMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        val target = next.hour * 60 + next.minute
        return if (target >= nowMinutes) target - nowMinutes else (24 * 60 - nowMinutes) + target
    }

    private fun resolveTimeZoneOffset(lat: Double, lon: Double, fallbackTz: TimeZone): Double {
        // Check known city match first so remote city selections display that city's local prayer times
        val matched = IslamicStaticCatalog.cities.minByOrNull {
            val dLat = it.lat - lat
            val dLon = it.lon - lon
            dLat * dLat + dLon * dLon
        }
        if (matched != null) {
            val distSq = (matched.lat - lat) * (matched.lat - lat) + (matched.lon - lon) * (matched.lon - lon)
            if (distSq < 4.0) return matched.timezoneOffsetHours
        }
        return fallbackTz.getOffset(System.currentTimeMillis()) / 3600000.0
    }

    private fun formatArabicTime12h(hour24: Int, minute: Int): String {
        val period = if (hour24 < 12) "ص" else "م"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format("%02d:%02d %s", hour12, minute, period)
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        val decl = darcsin(dsin(e) * dsin(l))
        return decl to eqt
    }

    private fun computeMidDay(jd: Double, t: Double): Double {
        val (_, eqt) = sunPosition(jd + t)
        return fixHour(12.0 - eqt)
    }

    private fun computePrayerTime(
        jd: Double,
        t: Double,
        latitude: Double,
        angle: Double,
        isAfterNoon: Boolean
    ): Double {
        val (decl, _) = sunPosition(jd + t)
        val noon = computeMidDay(jd, t)
        val cosVal = (-dsin(angle) - dsin(decl) * dsin(latitude)) / (dcos(decl) * dcos(latitude))
        val clamped = cosVal.coerceIn(-0.9999, 0.9999)
        val v = darccos(clamped) / 15.0
        return noon + if (isAfterNoon) v else -v
    }

    private fun computeAsr(jd: Double, t: Double, latitude: Double, factor: Double): Double {
        val (decl, _) = sunPosition(jd + t)
        val angle = -darccot(factor + dtan(kotlin.math.abs(latitude - decl)))
        return computePrayerTime(jd, t, latitude, angle, isAfterNoon = true)
    }

    private fun dsin(d: Double) = sin(d * PI / 180.0)
    private fun dcos(d: Double) = cos(d * PI / 180.0)
    private fun dtan(d: Double) = tan(d * PI / 180.0)
    private fun darcsin(x: Double) = asin(x) * 180.0 / PI
    private fun darccos(x: Double) = acos(x) * 180.0 / PI
    private fun darctan2(y: Double, x: Double) = atan2(y, x) * 180.0 / PI
    private fun darccot(x: Double) = atan(1.0 / x) * 180.0 / PI

    private fun fixAngle(a: Double): Double {
        val res = a - 360.0 * floor(a / 360.0)
        return if (res < 0) res + 360.0 else res
    }

    private fun fixHour(a: Double): Double {
        val res = a - 24.0 * floor(a / 24.0)
        return if (res < 0) res + 24.0 else res
    }
}
