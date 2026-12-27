package co.gorkem.namaz.service

import co.gorkem.namaz.domain.model.PrayerName
import co.gorkem.namaz.domain.model.PrayerTime
import co.gorkem.namaz.util.DateTimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class PrayerExtrasResolversTest {

    private val zone = ZoneId.of("Europe/Istanbul")
    private fun at(date: String, h: Int, m: Int): ZonedDateTime =
        ZonedDateTime.of(LocalDate.parse(date, DateTimeUtils.DATE_FORMATTER), LocalTime.of(h, m), zone)
    private fun day(date: String) = PrayerTime(
        date = date, gregorianDate = "", hijriDay = "", hijriMonthNumber = 0, hijriYear = "",
        imsak = "05:30", gunes = "07:00", ogle = "13:00", ikindi = "16:00", aksam = "18:30", yatsi = "20:00",
        timezone = "Europe/Istanbul"
    )

    @Test
    fun iqamahSchedules_addMinutesAndExcludeSunrise() {
        val now = at("27-12-2026", 12, 0)
        val schedules = resolveIqamahSchedules(listOf(day("27-12-2026")), 10, now)
        val today = schedules.filter { it.uniqueWorkName.endsWith("27-12-2026") }
        assertTrue(today.none { it.prayerName == PrayerName.GUNES })
        val dhuhr = today.first { it.prayerName == PrayerName.OGLE }
        assertEquals("13:10", dhuhr.iqamahTime)
        assertEquals(at("27-12-2026", 13, 10).toInstant().toEpochMilli(), dhuhr.targetDateTime.toInstant().toEpochMilli())
    }

    @Test
    fun iqamahSchedules_skipPastAndClampMinutes() {
        val now = at("27-12-2026", 14, 30)
        val schedules = resolveIqamahSchedules(listOf(day("27-12-2026")), 99, now)
        val names = schedules.filter { it.uniqueWorkName.endsWith("27-12-2026") }.map { it.prayerName }
        assertTrue(PrayerName.OGLE !in names)
        assertTrue(PrayerName.IKINDI in names)
        assertEquals("17:00", schedules.first { it.prayerName == PrayerName.IKINDI }.iqamahTime)
    }

    @Test
    fun silenceWindows_applyBeforeAndDuration() {
        val now = at("27-12-2026", 12, 0)
        val windows = resolvePrayerSilenceWindows(listOf(day("27-12-2026")), 5, 20, now)
        val today = windows.filter { it.uniqueName.endsWith("27-12-2026") }
        val dhuhr = today.first { it.prayerName == PrayerName.OGLE }
        assertEquals(at("27-12-2026", 12, 55).toInstant().toEpochMilli(), dhuhr.startMillis)
        assertEquals(at("27-12-2026", 13, 15).toInstant().toEpochMilli(), dhuhr.endMillis)
        assertTrue(today.none { it.prayerName == PrayerName.GUNES })
    }

    @Test
    fun silenceWindows_skipAlreadyEnded() {
        val now = at("27-12-2026", 13, 20)
        val windows = resolvePrayerSilenceWindows(listOf(day("27-12-2026")), 0, 15, now)
        assertTrue(windows.none { it.uniqueName.endsWith("27-12-2026") && it.prayerName == PrayerName.OGLE })
        assertTrue(windows.any { it.uniqueName.endsWith("27-12-2026") && it.prayerName == PrayerName.IKINDI })
    }
}
