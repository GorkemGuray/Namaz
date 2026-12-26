package co.gorkem.namaz.domain.calculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class CalculationMethodTest {

    @Test
    fun methodCode_mapsToExpectedPreset() {
        assertEquals(CalculationMethod.DIYANET, CalculationMethod.fromMethodCode(13))
        assertEquals(CalculationMethod.MWL, CalculationMethod.fromMethodCode(3))
        assertEquals(CalculationMethod.ISNA, CalculationMethod.fromMethodCode(2))
        assertEquals(CalculationMethod.UMM_AL_QURA, CalculationMethod.fromMethodCode(4))
        assertEquals(CalculationMethod.DIYANET, CalculationMethod.fromMethodCode(999))
    }

    @Test
    fun ummAlQura_ishaIsNinetyMinutesAfterMaghrib() {
        val calculator = PrayerTimeCalculator()
        val times = calculator.calculate(
            date = LocalDate.of(2026, 3, 21),
            latitude = 41.0082,
            longitude = 28.9784,
            timezone = ZoneId.of("Europe/Istanbul"),
            method = CalculationMethod.UMM_AL_QURA
        )
        val maghrib = times.aksam
        val expected = maghrib + 90
        assertEquals(expected, times.yatsi)
    }

    @Test
    fun isnaDiffersFromDiyanetAtHighLatitude() {
        val calculator = PrayerTimeCalculator()
        val date = LocalDate.of(2026, 6, 21)
        val diyanet = calculator.calculate(date, 41.0082, 28.9784, ZoneId.of("Europe/Istanbul"), CalculationMethod.DIYANET)
        val isna = calculator.calculate(date, 41.0082, 28.9784, ZoneId.of("Europe/Istanbul"), CalculationMethod.ISNA)
        assertTrue("ISNA Fajr must be later than Diyanet Fajr in summer", isna.imsak > diyanet.imsak)
        assertTrue("ISNA Isha must be earlier than Diyanet Isha in summer", isna.yatsi < diyanet.yatsi)
    }
}
