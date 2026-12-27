package co.gorkem.namaz.core

import java.time.ZoneOffset
import java.time.ZonedDateTime
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

data class SunPosition(
    val azimuthDeg: Double,
    val altitudeDeg: Double
) {
    val isDay: Boolean get() = altitudeDeg > 0.0
    val shadowAzimuthDeg: Double get() = (azimuthDeg + 180.0) % 360.0
}

object QiblaSolar {

    fun sunPosition(dateTime: ZonedDateTime, latitude: Double, longitude: Double): SunPosition {
        val utc = dateTime.withZoneSameInstant(ZoneOffset.UTC)
        val jd0 = julianDay(utc.year, utc.monthValue, utc.dayOfMonth)
        val fractionalDay = (utc.hour + utc.minute / 60.0 + utc.second / 3600.0) / 24.0
        val jd = jd0 + fractionalDay
        val t = (jd - 2451545.0) / 36525.0

        val l0 = normalizeDeg(280.46646 + t * (36000.76983 + t * 0.0003032))
        val m = normalizeDeg(357.52911 + t * (35999.05029 - t * 0.0001537))
        val e = 0.016708634 - t * (0.000042037 + t * 0.0000001267)
        val mRad = Math.toRadians(m)
        val c = (1.914602 - t * (0.004817 + t * 0.000014)) * sin(mRad) +
            (0.019993 - t * 0.000101) * sin(2 * mRad) +
            0.000289 * sin(3 * mRad)
        val trueLong = l0 + c
        val omega = 125.04 - 1934.136 * t
        val lambda = trueLong - 0.00569 - 0.00478 * sin(Math.toRadians(omega))
        val meanObliq = 23.0 + (26.0 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60.0) / 60.0
        val obliq = meanObliq + 0.00256 * cos(Math.toRadians(omega))
        val obliqRad = Math.toRadians(obliq)
        val lambdaRad = Math.toRadians(lambda)
        val declination = asin(sin(obliqRad) * sin(lambdaRad))

        val y = tan(obliqRad / 2.0) * tan(obliqRad / 2.0)
        val l0Rad = Math.toRadians(l0)
        val eqTimeMinutes = 4.0 * Math.toDegrees(
            y * sin(2 * l0Rad) - 2 * e * sin(mRad) +
                4 * e * y * sin(mRad) * cos(2 * l0Rad) -
                0.5 * y * y * sin(4 * l0Rad) -
                1.25 * e * e * sin(2 * mRad)
        )

        val localMinutes = dateTime.hour * 60.0 + dateTime.minute + dateTime.second / 60.0
        val tzOffsetMinutes = dateTime.offset.totalSeconds / 60.0
        val trueSolarTime = ((localMinutes + eqTimeMinutes + 4.0 * longitude - tzOffsetMinutes) % 1440.0 + 1440.0) % 1440.0
        var hourAngle = trueSolarTime / 4.0 - 180.0
        if (hourAngle < -180.0) hourAngle += 360.0
        val haRad = Math.toRadians(hourAngle)
        val latRad = Math.toRadians(latitude)

        val cosZenith = (sin(latRad) * sin(declination) +
            cos(latRad) * cos(declination) * cos(haRad)).coerceIn(-1.0, 1.0)
        val zenith = acos(cosZenith)
        val altitude = 90.0 - Math.toDegrees(zenith)

        val azY = sin(haRad)
        val azX = cos(haRad) * sin(latRad) - tan(declination) * cos(latRad)
        val azimuth = normalizeDeg(Math.toDegrees(atan2(azY, azX)) + 180.0)
        return SunPosition(azimuthDeg = azimuth, altitudeDeg = altitude)
    }

    fun relativeTurnDegrees(fromAzimuth: Double, toAzimuth: Double): Double {
        var delta = normalizeDeg(toAzimuth - fromAzimuth)
        if (delta > 180.0) delta -= 360.0
        if (delta <= -180.0) delta += 360.0
        return delta
    }

    private fun julianDay(year: Int, month: Int, day: Int): Double {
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

    private fun normalizeDeg(value: Double): Double = ((value % 360.0) + 360.0) % 360.0
}
