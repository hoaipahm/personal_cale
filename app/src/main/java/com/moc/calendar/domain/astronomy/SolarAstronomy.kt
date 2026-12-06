package com.moc.calendar.domain.astronomy

import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

data class SolarTimes(
    val sunriseFormatted: String,
    val sunsetFormatted: String,
    val dayLengthFormatted: String
)

/**
 * NOAA-based sunrise, sunset, and day length calculator for any date and location.
 */
object SolarAstronomy {

    fun calculate(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        zoneId: ZoneId
    ): SolarTimes {
        val offsetHours = zoneId.rules.getOffset(date.atTime(12, 0)).totalSeconds / 3600.0
        val n = date.dayOfYear.toDouble()
        val isLeap = date.isLeapYear
        val daysInYear = if (isLeap) 366.0 else 365.0

        // Fractional year gamma in radians
        val gamma = (2.0 * PI / daysInYear) * (n - 1.0)

        val eqTime = 229.18 * (
            0.000075 +
                0.001868 * cos(gamma) -
                0.032077 * sin(gamma) -
                0.014615 * cos(2 * gamma) -
                0.040849 * sin(2 * gamma)
            )

        val decl = 0.006918 -
            0.399912 * cos(gamma) +
            0.070257 * sin(gamma) -
            0.006758 * cos(2 * gamma) +
            0.000907 * sin(2 * gamma) -
            0.002697 * cos(3 * gamma) +
            0.00148 * sin(3 * gamma)

        val latRad = Math.toRadians(latitude.coerceIn(-89.9, 89.9))
        val zenithRad = Math.toRadians(90.833)
        val cosHa = (cos(zenithRad) / (cos(latRad) * cos(decl))) - (tan(latRad) * tan(decl))

        if (cosHa >= 1.0) {
            // Polar night
            return SolarTimes("--:--", "--:--", "00:00")
        }
        if (cosHa <= -1.0) {
            // Midnight sun
            return SolarTimes("00:00", "24:00", "24:00")
        }

        val haDeg = Math.toDegrees(acos(cosHa))
        val sunriseMinutes = 720.0 - 4.0 * (longitude + haDeg) - eqTime + offsetHours * 60.0
        val sunsetMinutes = 720.0 - 4.0 * (longitude - haDeg) - eqTime + offsetHours * 60.0
        val lengthMinutes = (sunsetMinutes - sunriseMinutes).coerceIn(0.0, 1440.0)

        return SolarTimes(
            sunriseFormatted = formatMinutes(sunriseMinutes),
            sunsetFormatted = formatMinutes(sunsetMinutes),
            dayLengthFormatted = formatDurationMinutes(lengthMinutes)
        )
    }

    private fun formatMinutes(rawMinutes: Double): String {
        val total = floor(rawMinutes + 0.5).toInt().mod(1440)
        val h = total / 60
        val m = total % 60
        return "%02d:%02d".format(h, m)
    }

    private fun formatDurationMinutes(rawMinutes: Double): String {
        val total = rawMinutes.roundToInt().coerceIn(0, 1440)
        val h = total / 60
        val m = total % 60
        return "%02d:%02d".format(h, m)
    }
}
