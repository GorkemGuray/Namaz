package co.gorkem.namaz.wear.complication

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class HijriDateComplicationTest {

    private val trMonths = arrayOf(
        "Muharrem", "Safer", "Rebiülevvel", "Rebiülahir",
        "Cemaziyelevvel", "Cemaziyelahir", "Recep", "Şaban",
        "Ramazan", "Şevval", "Zilkade", "Zilhicce"
    )

    private val enMonths = arrayOf(
        "Muharram", "Safar", "Rabi' al-awwal", "Rabi' al-thani",
        "Jumada al-awwal", "Jumada al-thani", "Rajab", "Sha'ban",
        "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
    )

    @Test
    fun resolvesValidHijriDateInTurkish() {
        val display = resolveHijriDateDisplay(
            today = LocalDate.of(2026, 12, 29),
            locale = Locale.forLanguageTag("tr-TR"),
            monthNames = trMonths
        )

        assertTrue(display.day in 1..30)
        assertTrue(display.monthNumber in 1..12)
        assertTrue(display.year >= 1447)
        assertEquals(display.day.toString(), display.shortText)
        assertTrue(display.shortTitle.isNotBlank())
        assertEquals("${display.day} ${trMonths[display.monthNumber - 1]} ${display.year}", display.longText)
    }

    @Test
    fun resolvesValidHijriDateInEnglish() {
        val display = resolveHijriDateDisplay(
            today = LocalDate.of(2026, 3, 1),
            locale = Locale.US,
            monthNames = enMonths
        )

        assertEquals(9, display.monthNumber) // Ramadan 1447
        assertEquals("Ram", display.shortTitle)
        assertTrue(display.longText.contains("Ramadan"))
        assertTrue(display.longText.contains("1447"))
    }
}
