package co.gorkem.namaz.wear.complication

import co.gorkem.namaz.wear.data.WearPrayerItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class PrayerWindowProgressTest {

    private val zone = ZoneId.of("Europe/Istanbul")
    private val today = LocalDate.of(2026, 12, 29)
    private val prayers = listOf(
        WearPrayerItem("IMSAK", "06:45"),
        WearPrayerItem("GUNES", "08:15"),
        WearPrayerItem("OGLE", "13:05"),
        WearPrayerItem("IKINDI", "15:35"),
        WearPrayerItem("AKSAM", "17:50"),
        WearPrayerItem("YATSI", "19:15")
    )

    @Test
    fun midDayWindow_computesElapsedAndTotalMinutes() {
        // Between OGLE (13:05) and IKINDI (15:35) -> total 150 min; at 14:05 -> elapsed 60 min
        val progress = calculatePrayerWindowProgress(
            prayers = prayers,
            now = LocalTime.of(14, 5),
            today = today,
            zone = zone
        )
        assertNotNull(progress)
        assertEquals("IKINDI", progress!!.nextPrayer.name)
        assertEquals("15:35", progress.nextPrayer.time)
        assertEquals(150L, progress.totalMinutes)
        assertEquals(60L, progress.elapsedMinutes)
        assertEquals(90L, progress.nextPrayer.remainingMinutes)
    }

    @Test
    fun afterYatsi_wrapsToNextDayImsak() {
        // YATSI 19:15 -> next day IMSAK 06:45 = 11h 30m = 690 min; at 21:15 -> elapsed 120 min
        val progress = calculatePrayerWindowProgress(
            prayers = prayers,
            now = LocalTime.of(21, 15),
            today = today,
            zone = zone
        )
        assertNotNull(progress)
        assertEquals("IMSAK", progress!!.nextPrayer.name)
        assertEquals(690L, progress.totalMinutes)
        assertEquals(120L, progress.elapsedMinutes)
        assertEquals(570L, progress.nextPrayer.remainingMinutes)
    }

    @Test
    fun beforeImsak_wrapsFromPreviousDayYatsi() {
        // Previous day YATSI 19:15 -> today IMSAK 06:45 = 690 min; at 05:45 -> remaining 60 min, elapsed 630 min
        val progress = calculatePrayerWindowProgress(
            prayers = prayers,
            now = LocalTime.of(5, 45),
            today = today,
            zone = zone
        )
        assertNotNull(progress)
        assertEquals("IMSAK", progress!!.nextPrayer.name)
        assertEquals(690L, progress.totalMinutes)
        assertEquals(630L, progress.elapsedMinutes)
        assertEquals(60L, progress.nextPrayer.remainingMinutes)
    }

    @Test
    fun emptyPrayers_returnsNull() {
        assertNull(calculatePrayerWindowProgress(emptyList(), LocalTime.of(12, 0), today, zone))
    }
}
