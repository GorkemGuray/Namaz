package co.gorkem.namaz.core

import org.junit.Assert.assertEquals
import org.junit.Test

class HijriDateAdjusterTest {

    @Test
    fun zeroOffsetReturnsSameDate() {
        assertEquals(HijriDate(15, 6, 1448), HijriDateAdjuster.shift(15, 6, 1448, 0))
    }

    @Test
    fun shiftsWithinMonth() {
        assertEquals(HijriDate(18, 6, 1448), HijriDateAdjuster.shift(15, 6, 1448, 3))
        assertEquals(HijriDate(12, 6, 1448), HijriDateAdjuster.shift(15, 6, 1448, -3))
    }

    @Test
    fun crossesMonthBoundaryForwardAndBackward() {
        val nextMonth = HijriDateAdjuster.shift(30, 5, 1448, 1)
        assertEquals(HijriDate(1, 6, 1448), nextMonth)
        assertEquals(HijriDate(30, 5, 1448), HijriDateAdjuster.shift(1, 6, 1448, -1))
    }

    @Test
    fun crossesYearBoundary() {
        val yearStart = HijriDateAdjuster.shift(1, 1, 1448, -3)
        assertEquals(1447, yearStart.year)
        assertEquals(12, yearStart.month)
        val back = HijriDateAdjuster.shift(yearStart.day, yearStart.month, yearStart.year, 3)
        assertEquals(HijriDate(1, 1, 1448), back)
    }

    @Test
    fun clampsOffsetToThreeDays() {
        assertEquals(HijriDateAdjuster.shift(15, 6, 1448, 3), HijriDateAdjuster.shift(15, 6, 1448, 99))
        assertEquals(HijriDateAdjuster.shift(15, 6, 1448, -3), HijriDateAdjuster.shift(15, 6, 1448, -99))
    }

    @Test
    fun roundTripsThroughFullYear() {
        for (month in 1..12) {
            for (day in listOf(1, 15, 29)) {
                val shifted = HijriDateAdjuster.shift(day, month, 1448, 3)
                val restored = HijriDateAdjuster.shift(shifted.day, shifted.month, shifted.year, -3)
                assertEquals(HijriDate(day, month, 1448), restored)
            }
        }
    }

    @Test
    fun beforeMaghrib_staysOnTodayHijri() {
        val today = HijriDate(15, 6, 1448)
        val tomorrow = HijriDate(16, 6, 1448)
        val result = HijriDateAdjuster.resolveForTime(
            todayHijri = today,
            tomorrowHijri = tomorrow,
            nowMinutesOfDay = 17 * 60 + 49,
            maghribMinutesOfDay = 17 * 60 + 50,
            changeAtMaghrib = true,
            offsetDays = 0
        )
        assertEquals(today, result)
    }

    @Test
    fun atMaghrib_andLateEvening_advancesToTomorrowHijri() {
        val today = HijriDate(15, 6, 1448)
        val tomorrow = HijriDate(16, 6, 1448)
        val atMaghrib = HijriDateAdjuster.resolveForTime(
            todayHijri = today,
            tomorrowHijri = tomorrow,
            nowMinutesOfDay = 17 * 60 + 50,
            maghribMinutesOfDay = 17 * 60 + 50,
            changeAtMaghrib = true,
            offsetDays = 0
        )
        assertEquals(tomorrow, atMaghrib)

        val lateNight = HijriDateAdjuster.resolveForTime(
            todayHijri = today,
            tomorrowHijri = tomorrow,
            nowMinutesOfDay = 23 * 60 + 59,
            maghribMinutesOfDay = 17 * 60 + 50,
            changeAtMaghrib = true,
            offsetDays = 0
        )
        assertEquals(tomorrow, lateNight)
    }

    @Test
    fun afterMaghrib_missingTomorrow_fallsBackToTabularPlusOne() {
        val today = HijriDate(15, 6, 1448)
        val result = HijriDateAdjuster.resolveForTime(
            todayHijri = today,
            tomorrowHijri = null,
            nowMinutesOfDay = 20 * 60,
            maghribMinutesOfDay = 17 * 60 + 50,
            changeAtMaghrib = true,
            offsetDays = 0
        )
        assertEquals(HijriDate(16, 6, 1448), result)
    }

    @Test
    fun afterMidnight_andBeforeFajr_staysOnTodayHijri_noDoubleShift() {
        val today = HijriDate(16, 6, 1448)
        val tomorrow = HijriDate(17, 6, 1448)
        val afterMidnight = HijriDateAdjuster.resolveForTime(
            todayHijri = today,
            tomorrowHijri = tomorrow,
            nowMinutesOfDay = 0,
            maghribMinutesOfDay = 17 * 60 + 50,
            changeAtMaghrib = true,
            offsetDays = 0
        )
        assertEquals(today, afterMidnight)

        val beforeFajr = HijriDateAdjuster.resolveForTime(
            todayHijri = today,
            tomorrowHijri = tomorrow,
            nowMinutesOfDay = 3 * 60 + 30,
            maghribMinutesOfDay = 17 * 60 + 50,
            changeAtMaghrib = true,
            offsetDays = 0
        )
        assertEquals(today, beforeFajr)
    }

    @Test
    fun monthRollover_usesTomorrowHijriMonthLength() {
        val today = HijriDate(29, 8, 1448)
        val tomorrow = HijriDate(1, 9, 1448)
        val result = HijriDateAdjuster.resolveForTime(
            todayHijri = today,
            tomorrowHijri = tomorrow,
            nowMinutesOfDay = 19 * 60,
            maghribMinutesOfDay = 17 * 60 + 50,
            changeAtMaghrib = true,
            offsetDays = 0
        )
        assertEquals(HijriDate(1, 9, 1448), result)
    }

    @Test
    fun offsetPlusThreeAfterMaghrib_isNotClipped() {
        val today = HijriDate(15, 6, 1448)
        val tomorrow = HijriDate(16, 6, 1448)
        val result = HijriDateAdjuster.resolveForTime(
            todayHijri = today,
            tomorrowHijri = tomorrow,
            nowMinutesOfDay = 20 * 60,
            maghribMinutesOfDay = 17 * 60 + 50,
            changeAtMaghrib = true,
            offsetDays = 3
        )
        assertEquals(HijriDate(19, 6, 1448), result)
    }

    @Test
    fun changeAtMaghribDisabled_keepsTodayHijriAfterMaghrib() {
        val today = HijriDate(15, 6, 1448)
        val tomorrow = HijriDate(16, 6, 1448)
        val result = HijriDateAdjuster.resolveForTime(
            todayHijri = today,
            tomorrowHijri = tomorrow,
            nowMinutesOfDay = 21 * 60,
            maghribMinutesOfDay = 17 * 60 + 50,
            changeAtMaghrib = false,
            offsetDays = 0
        )
        assertEquals(today, result)
    }
}
