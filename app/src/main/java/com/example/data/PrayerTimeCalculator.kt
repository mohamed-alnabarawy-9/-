package com.example.data

import com.example.model.CityLocation
import com.example.model.PrayerCalcMethod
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

    fun parseOffsetsCsv(csv: String?): List<Int> {
        if (csv.isNullOrBlank()) return List(6) { 0 }
        val parsed = csv.split(",").mapNotNull { it.trim().toIntOrNull()?.coerceIn(-30, 30) }
        return List(6) { idx -> parsed.getOrElse(idx) { 0 } }
    }

    fun formatOffsetsCsv(offsets: List<Int>): String =
        (0 until 6).joinToString(",") { idx -> offsets.getOrElse(idx) { 0 }.coerceIn(-30, 30).toString() }

    fun resolveCityFromCoordinates(
        latitude: Double,
        longitude: Double,
        geocodedCity: String?,
        geocodedCountry: String?,
        deviceTimeZone: TimeZone = TimeZone.getDefault()
    ): CityLocation {
        val nearest = IslamicStaticCatalog.cities.minByOrNull { c ->
            val dLat = c.lat - latitude
            val dLon = c.lon - longitude
            dLat * dLat + dLon * dLon
        }
        val distSq = if (nearest != null) {
            (nearest.lat - latitude) * (nearest.lat - latitude) + (nearest.lon - longitude) * (nearest.lon - longitude)
        } else {
            Double.MAX_VALUE
        }
        val nearCatalogCity = if (nearest != null && distSq < 4.0) nearest else null

        val resolvedCityName = geocodedCity?.takeIf { it.isNotBlank() }
            ?: nearCatalogCity?.cityAr?.ifBlank { "موقعي الحالي" }
            ?: "موقعي الحالي"
        val resolvedCountry = geocodedCountry?.takeIf { it.isNotBlank() }
            ?: nearCatalogCity?.countryAr.orEmpty()
        val resolvedTzId = nearCatalogCity?.timeZoneId?.takeIf { it.isNotBlank() }
            ?: deviceTimeZone.id
        val effectiveTz = TimeZone.getTimeZone(resolvedTzId)
        val offsetHours = effectiveTz.getOffset(System.currentTimeMillis()) / 3600000.0
        val resolvedGov = nearCatalogCity?.governorateAr.orEmpty()

        return CityLocation(
            cityAr = resolvedCityName,
            countryAr = resolvedCountry,
            lat = latitude,
            lon = longitude,
            timezoneOffsetHours = offsetHours,
            timeZoneId = resolvedTzId,
            governorateAr = resolvedGov
        )
    }

    fun calculateDailyPrayers(
        latitude: Double,
        longitude: Double,
        calendar: Calendar = Calendar.getInstance(),
        method: PrayerCalcMethod = PrayerCalcMethod.EGYPTIAN_SURVEY,
        manualOffsets: List<Int> = emptyList(),
        timeZoneId: String? = null
    ): List<PrayerTimeEntry> {
        val effectiveTz = resolveTimeZone(latitude, longitude, calendar.timeZone, timeZoneId)
        val zonedCal = (calendar.clone() as Calendar).apply { timeZone = effectiveTz }
        val year = zonedCal.get(Calendar.YEAR)
        val month = zonedCal.get(Calendar.MONTH) + 1
        val day = zonedCal.get(Calendar.DAY_OF_MONTH)
        val tzOffsetHours = resolveTimeZoneOffset(latitude, longitude, zonedCal, effectiveTz, timeZoneId)

        val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)

        val fajr = computePrayerTime(jd, 5.0 / 24.0, latitude, method.fajrAngle, isAfterNoon = false)
        val sunrise = computePrayerTime(jd, 6.0 / 24.0, latitude, 0.833, isAfterNoon = false)
        val dhuhr = computeMidDay(jd, 12.0 / 24.0)
        val asr = computeAsr(jd, 13.0 / 24.0, latitude, factor = 1.0)
        val maghrib = computePrayerTime(jd, 18.0 / 24.0, latitude, 0.833, isAfterNoon = true)
        val isha = if (method.ishaMinutesAfterMaghrib != null) {
            maghrib + method.ishaMinutesAfterMaghrib / 60.0
        } else {
            computePrayerTime(jd, 18.0 / 24.0, latitude, method.ishaAngle, isAfterNoon = true)
        }

        val times = listOf(fajr, sunrise, dhuhr, asr, maghrib, isha).mapIndexed { index, hours ->
            val adjusted = fixHour(hours + tzOffsetHours - longitude / 15.0)
            val offsetMin = manualOffsets.getOrElse(index) { 0 }.coerceIn(-30, 30)
            val totalMinutes = (((adjusted * 60.0) + 0.5).toInt() + offsetMin).mod(24 * 60)
            val h = totalMinutes / 60
            val m = totalMinutes.mod(60)
            h to m
        }

        val nowMinutes = zonedCal.get(Calendar.HOUR_OF_DAY) * 60 + zonedCal.get(Calendar.MINUTE)
        val prayerMinutes = times.map { (h, m) -> h * 60 + m }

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

    fun isDaylightSavingActive(timeZoneId: String?, timestampMs: Long = System.currentTimeMillis()): Boolean {
        val tzId = timeZoneId?.takeIf { it.isNotBlank() } ?: return false
        val tz = TimeZone.getTimeZone(tzId)
        return tz.inDaylightTime(java.util.Date(timestampMs))
    }

    fun effectiveUtcOffsetLabel(
        latitude: Double,
        longitude: Double,
        timeZoneId: String?,
        calendar: Calendar = Calendar.getInstance()
    ): String {
        val tz = resolveTimeZone(latitude, longitude, calendar.timeZone, timeZoneId)
        val offset = resolveTimeZoneOffset(latitude, longitude, calendar, tz, timeZoneId)
        val hours = offset.toInt()
        val mins = kotlin.math.abs(((offset - hours) * 60).toInt())
        val dstSuffix = if (tz.inDaylightTime(calendar.time)) " (التوقيت الصيفي)" else ""
        return if (mins == 0) {
            "UTC${if (hours >= 0) "+" else ""}$hours$dstSuffix"
        } else {
            "UTC${if (hours >= 0) "+" else ""}$hours:${mins.toString().padStart(2, '0')}$dstSuffix"
        }
    }

    fun minutesUntilNextPrayer(prayers: List<PrayerTimeEntry>, calendar: Calendar = Calendar.getInstance()): Int {
        val next = prayers.firstOrNull { it.isNext } ?: return 0
        val nowMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        val target = next.hour * 60 + next.minute
        return if (target >= nowMinutes) target - nowMinutes else (24 * 60 - nowMinutes) + target
    }

    private fun resolveTimeZone(
        lat: Double,
        lon: Double,
        fallbackTz: TimeZone,
        explicitTzId: String?
    ): TimeZone {
        if (!explicitTzId.isNullOrBlank()) {
            return TimeZone.getTimeZone(explicitTzId)
        }
        val matched = IslamicStaticCatalog.cities.minByOrNull {
            val dLat = it.lat - lat
            val dLon = it.lon - lon
            dLat * dLat + dLon * dLon
        }
        if (matched != null && matched.timeZoneId.isNotBlank()) {
            val distSq = (matched.lat - lat) * (matched.lat - lat) + (matched.lon - lon) * (matched.lon - lon)
            if (distSq < 4.0) return TimeZone.getTimeZone(matched.timeZoneId)
        }
        return fallbackTz
    }

    private fun resolveTimeZoneOffset(
        lat: Double,
        lon: Double,
        calendar: Calendar,
        resolvedTz: TimeZone,
        explicitTzId: String?
    ): Double {
        if (!explicitTzId.isNullOrBlank()) {
            return resolvedTz.getOffset(calendar.timeInMillis) / 3600000.0
        }
        val matched = IslamicStaticCatalog.cities.minByOrNull {
            val dLat = it.lat - lat
            val dLon = it.lon - lon
            dLat * dLat + dLon * dLon
        }
        if (matched != null) {
            val distSq = (matched.lat - lat) * (matched.lat - lat) + (matched.lon - lon) * (matched.lon - lon)
            if (distSq < 4.0) {
                return if (matched.timeZoneId.isNotBlank()) {
                    TimeZone.getTimeZone(matched.timeZoneId).getOffset(calendar.timeInMillis) / 3600000.0
                } else {
                    matched.timezoneOffsetHours
                }
            }
        }
        return resolvedTz.getOffset(calendar.timeInMillis) / 3600000.0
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
