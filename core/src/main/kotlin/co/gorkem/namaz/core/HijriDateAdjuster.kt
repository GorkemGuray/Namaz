package co.gorkem.namaz.core

data class HijriDate(val day: Int, val month: Int, val year: Int)

object HijriDateAdjuster {
    const val MAX_OFFSET = 3

    fun shift(day: Int, month: Int, year: Int, offsetDays: Int): HijriDate {
        val safeOffset = offsetDays.coerceIn(-MAX_OFFSET, MAX_OFFSET)
        if (safeOffset == 0) return HijriDate(day, month, year)
        val absolute = toAbsoluteDay(day, month, year) + safeOffset
        return fromAbsoluteDay(absolute)
    }

    fun resolveForTime(
        todayHijri: HijriDate,
        tomorrowHijri: HijriDate?,
        nowMinutesOfDay: Int,
        maghribMinutesOfDay: Int,
        changeAtMaghrib: Boolean,
        offsetDays: Int
    ): HijriDate {
        val isAfterMaghribBeforeMidnight = changeAtMaghrib && nowMinutesOfDay >= maghribMinutesOfDay
        val base = if (isAfterMaghribBeforeMidnight) {
            tomorrowHijri ?: shift(todayHijri.day, todayHijri.month, todayHijri.year, 1)
        } else {
            todayHijri
        }
        return shift(base.day, base.month, base.year, offsetDays)
    }

    private fun daysBeforeYear(year: Int): Long =
        (year - 1).toLong() * 354L + ((3 + 11 * year) / 30).toLong()

    private fun daysBeforeMonth(month: Int): Long =
        29L * (month - 1) + (month / 2)

    private fun toAbsoluteDay(day: Int, month: Int, year: Int): Long =
        daysBeforeYear(year) + daysBeforeMonth(month) + (day - 1)

    private fun fromAbsoluteDay(absolute: Long): HijriDate {
        var year = ((30 * absolute + 10646) / 10631).toInt().coerceAtLeast(1)
        while (daysBeforeYear(year + 1) <= absolute) year++
        while (daysBeforeYear(year) > absolute) year--
        var remaining = absolute - daysBeforeYear(year)
        var month = 1
        while (month < 12) {
            val length = daysBeforeMonth(month + 1) - daysBeforeMonth(month)
            if (remaining < length) break
            remaining -= length
            month++
        }
        return HijriDate((remaining + 1).toInt(), month, year)
    }
}
