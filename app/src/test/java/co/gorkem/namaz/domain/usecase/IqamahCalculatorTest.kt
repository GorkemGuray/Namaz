package co.gorkem.namaz.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

class IqamahCalculatorTest {

    @Test
    fun addsMinutesToPrayerTime() {
        assertEquals(LocalTime.of(13, 23), IqamahCalculator.iqamahTime(LocalTime.of(13, 13), 10))
        assertEquals(LocalTime.of(5, 0), IqamahCalculator.iqamahTime(LocalTime.of(4, 45), 15))
    }

    @Test
    fun clampsInvalidMinutes() {
        assertEquals(LocalTime.of(13, 13), IqamahCalculator.iqamahTime(LocalTime.of(13, 13), -5))
        assertEquals(LocalTime.of(14, 13), IqamahCalculator.iqamahTime(LocalTime.of(13, 13), 90))
    }

    @Test
    fun wrapsAroundMidnight() {
        assertEquals(LocalTime.of(0, 10), IqamahCalculator.iqamahTime(LocalTime.of(23, 55), 15))
    }
}
