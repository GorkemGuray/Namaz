package co.gorkem.namaz.wear.data

import co.gorkem.namaz.core.AladhanApiService
import co.gorkem.namaz.core.AladhanDate
import co.gorkem.namaz.core.AladhanDayData
import co.gorkem.namaz.core.AladhanGregorianDate
import co.gorkem.namaz.core.AladhanHijriDate
import co.gorkem.namaz.core.AladhanHijriMonth
import co.gorkem.namaz.core.AladhanMeta
import co.gorkem.namaz.core.AladhanMonth
import co.gorkem.namaz.core.AladhanResponse
import co.gorkem.namaz.core.AladhanTimings
import co.gorkem.namaz.core.offline.DiyanetOfflineEngine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class WearPrayerRepositoryTest {

    private class FakeAladhanApiService : AladhanApiService {
        var called = false
        var shouldThrow = false
        var errorCode = 200

        override suspend fun getMonthlyPrayerTimes(
            year: Int,
            month: Int,
            latitude: Double,
            longitude: Double,
            method: Int,
            school: Int
        ): AladhanResponse {
            called = true
            if (shouldThrow) {
                throw RuntimeException("Aladhan network failure")
            }
            if (errorCode != 200) {
                return AladhanResponse(code = errorCode, status = "ERROR", data = emptyList())
            }

            val today = LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
            val dayData = AladhanDayData(
                timings = AladhanTimings(
                    fajr = "05:30 (EST)",
                    sunrise = "07:00 (EST)",
                    dhuhr = "12:45 (EST)",
                    asr = "15:30 (EST)",
                    maghrib = "18:15 (EST)",
                    isha = "19:45 (EST)"
                ),
                date = AladhanDate(
                    gregorian = AladhanGregorianDate(
                        date = today,
                        day = "01",
                        month = AladhanMonth(1, "January"),
                        year = "2026"
                    ),
                    hijri = AladhanHijriDate(
                        day = "01",
                        month = AladhanHijriMonth(9, "Ramadan", "رمضان"),
                        year = "1447"
                    )
                ),
                meta = AladhanMeta(timezone = "Europe/Istanbul")
            )
            return AladhanResponse(code = 200, status = "OK", data = listOf(dayData))
        }
    }

    @Test
    fun dataSource0_callsAladhanApi_andEmitsMappedPrayers() = runBlocking {
        val aladhanApi = FakeAladhanApiService()
        val repository = WearPrayerRepository(aladhanApi, DiyanetOfflineEngine())

        val result = repository.loadStandalone(dataSource = 0).first()

        assertTrue(aladhanApi.called)
        assertTrue(result.isSuccess)
        val prayers = result.getOrThrow()
        assertEquals(6, prayers.size)
        assertEquals("05:30", prayers.find { it.name == "IMSAK" }?.time)
        assertEquals("18:15", prayers.find { it.name == "AKSAM" }?.time)
    }

    @Test
    fun dataSource0_fallsBackToOfflineDiyanet_whenApiFails() = runBlocking {
        val aladhanApi = FakeAladhanApiService().apply { shouldThrow = true }
        val engine = DiyanetOfflineEngine()
        val repository = WearPrayerRepository(aladhanApi, engine)

        val result = repository.loadStandalone(
            latitude = 41.0730,
            longitude = 29.0100,
            districtId = "İstanbul|Üsküdar",
            dataSource = 0,
            timezone = "Europe/Istanbul"
        ).first()

        assertTrue(aladhanApi.called)
        assertTrue(result.isSuccess)
        val expected = engine.timesForDistrict(
            LocalDate.now(ZoneId.of("Europe/Istanbul")),
            "İstanbul",
            "Üsküdar",
            ZoneId.of("Europe/Istanbul")
        )!!
        val prayers = result.getOrThrow()
        assertEquals(expected.imsak, prayers.find { it.name == "IMSAK" }?.time)
        assertEquals(expected.yatsi, prayers.find { it.name == "YATSI" }?.time)
    }

    @Test
    fun dataSource2_usesOfflineDiyanet_withoutCallingAladhan() = runBlocking {
        val aladhanApi = FakeAladhanApiService()
        val engine = DiyanetOfflineEngine()
        val repository = WearPrayerRepository(aladhanApi, engine)

        val result = repository.loadStandalone(
            latitude = 41.0730,
            longitude = 29.0100,
            districtId = "İstanbul|Silivri",
            dataSource = 2,
            timezone = "Europe/Istanbul"
        ).first()

        assertFalse(aladhanApi.called)
        assertTrue(result.isSuccess)
        val expected = engine.timesForDistrict(
            LocalDate.now(ZoneId.of("Europe/Istanbul")),
            "İstanbul",
            "Silivri",
            ZoneId.of("Europe/Istanbul")
        )!!
        val prayers = result.getOrThrow()
        assertEquals(expected.imsak, prayers.find { it.name == "IMSAK" }?.time)
        assertEquals(expected.aksam, prayers.find { it.name == "AKSAM" }?.time)
    }

    @Test
    fun findDistrictId_resolvesTurkishDistrictsOffline() = runBlocking {
        val repository = WearPrayerRepository(FakeAladhanApiService(), DiyanetOfflineEngine())

        assertEquals("İstanbul|Silivri", repository.findDistrictId("Silivri"))
        assertEquals("İstanbul|Üsküdar", repository.findDistrictId("uskudar"))
        assertNull(repository.findDistrictId("Atlantis"))
    }

    @Test
    fun loadStandalone_withEmptyLocation_fallsBackToIstanbulDefaults() = runBlocking {
        val aladhanApi = FakeAladhanApiService().apply { errorCode = 500 }
        val engine = DiyanetOfflineEngine()
        val repository = WearPrayerRepository(aladhanApi, engine)

        val result = repository.loadStandalone(
            latitude = 0.0,
            longitude = 0.0,
            districtId = "legacy-numeric-id",
            dataSource = 2,
            timezone = "Europe/Istanbul"
        ).first()

        assertTrue(result.isSuccess)
        val prayers = result.getOrThrow()
        assertEquals(6, prayers.size)
        assertNotNull(prayers.firstOrNull { it.time.matches(Regex("\\d{2}:\\d{2}")) })
    }
}
