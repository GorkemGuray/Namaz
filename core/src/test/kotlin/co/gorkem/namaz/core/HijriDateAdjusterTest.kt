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
}
