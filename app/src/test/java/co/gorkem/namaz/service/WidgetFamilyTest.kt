package co.gorkem.namaz.service

import co.gorkem.namaz.domain.model.PrayerName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetFamilyTest {

    private val times = listOf(
        PrayerName.IMSAK to "05:30",
        PrayerName.GUNES to "07:00",
        PrayerName.OGLE to "13:00",
        PrayerName.IKINDI to "16:00",
        PrayerName.AKSAM to "18:30",
        PrayerName.YATSI to "20:00"
    )

    @Test
    fun rowsKeepAllTimesAndMarkNextPrayer() {
        val rows = buildWidgetListRows(times, PrayerName.AKSAM)
        assertEquals(6, rows.size)
        assertEquals(1, rows.count { it.isNext })
        val next = rows.first { it.isNext }
        assertEquals(PrayerName.AKSAM, next.prayerName)
        assertEquals("18:30", next.time)
    }

    @Test
    fun rowsWithoutNextHaveNoHighlight() {
        val rows = buildWidgetListRows(times, null)
        assertEquals(6, rows.size)
        assertTrue(rows.none { it.isNext })
        assertFalse(rows.first().isNext)
    }
}
