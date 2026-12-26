package co.gorkem.namaz.service

import co.gorkem.namaz.domain.model.LocationInfo
import co.gorkem.namaz.domain.model.PrayerName
import co.gorkem.namaz.domain.model.PrayerTime
import org.junit.Assert.assertEquals
import org.junit.Test

class WearSyncMappingTest {

    private fun createPrayerTime(
        date: String = "2026-11-09",
        imsak: String = "05:50",
        gunes: String = "07:15",
        ogle: String = "12:55",
        ikindi: String = "15:40",
        aksam: String = "18:10",
        yatsi: String = "19:30"
    ): PrayerTime = PrayerTime(
        date = date,
        gregorianDate = "",
        hijriDay = "",
        hijriMonthNumber = 0,
        hijriYear = "",
        imsak = imsak,
        gunes = gunes,
        ogle = ogle,
        ikindi = ikindi,
        aksam = aksam,
        yatsi = yatsi,
        timezone = "Europe/Istanbul"
    )

    @Test
    fun cityAndDistrict_mapsFormattedNameToWearDataCityName() {
        val location = LocationInfo(
            latitude = 41.0742,
            longitude = 28.2481,
            timezone = "Europe/Istanbul",
            cityName = "İstanbul",
            districtName = "Silivri",
            districtId = "9548"
        )
        val today = createPrayerTime()

        val wearData = WearSyncManager.createWearPrayerData(
            todayData = today,
            location = location,
            themeId = 0,
            dataSource = 0,
            nextPrayerInfo = null,
            kerahatInfo = null
        )

        assertEquals("İstanbul - Silivri", wearData.cityName)
        assertEquals(location.formattedName, wearData.cityName)
        assertEquals(listOf("IMSAK", "GUNES", "OGLE", "IKINDI", "AKSAM", "YATSI"), wearData.prayers.map { it.name })
        assertEquals(today.date, wearData.date)
        assertEquals(today.timezone, wearData.timezone)

        // JSON serileştirme ve saat tarafı parse sonrası doğrulaması
        val json = WearPrayerData.toJson(wearData)
        val parsed = WearPrayerData.fromJson(json)
        assertEquals("İstanbul - Silivri", parsed?.cityName)
        assertEquals(today.date, parsed?.date)
    }

    @Test
    fun methodsAndSchool_areTransmittedToWear() {
        val location = LocationInfo(
            latitude = 41.0,
            longitude = 29.0,
            timezone = "Europe/Istanbul",
            cityName = "İstanbul",
            districtName = "Kadıköy",
            districtId = "9549"
        )
        val wearData = WearSyncManager.createWearPrayerData(
            todayData = createPrayerTime(),
            location = location,
            themeId = 2,
            dataSource = 2,
            nextPrayerInfo = null,
            kerahatInfo = null,
            method = 3,
            school = 1
        )
        assertEquals(3, wearData.method)
        assertEquals(1, wearData.school)
        assertEquals(2, wearData.dataSource)
        assertEquals("Europe/Istanbul", wearData.timezone)
    }

    @Test
    fun legacyJsonWithoutNewFields_deserializesWithDefaults() {
        val legacy = """{"cityName":"İstanbul","prayers":[{"name":"IMSAK","time":"05:00"}],"nextPrayer":null,"kerahat":null,"themeId":0,"latitude":41.0,"longitude":29.0,"timestamp":1700000000000}"""
        val parsed = WearPrayerData.fromJson(legacy)
        assertEquals("İstanbul", parsed.cityName)
        assertEquals("", parsed.date)
        assertEquals("Europe/Istanbul", parsed.timezone)
        assertEquals(13, parsed.method)
        assertEquals(0, parsed.school)
        assertEquals(false, parsed.isStandalone)
    }

    @Test
    fun cityWithoutDistrict_usesCityNameDirectly() {
        val location = LocationInfo(
            latitude = 39.9334,
            longitude = 32.8597,
            timezone = "Europe/Istanbul",
            cityName = "Ankara",
            districtName = "",
            districtId = "9206"
        )
        val today = createPrayerTime()

        val wearData = WearSyncManager.createWearPrayerData(
            todayData = today,
            location = location,
            themeId = 0,
            dataSource = 0,
            nextPrayerInfo = null,
            kerahatInfo = null
        )

        assertEquals("Ankara", wearData.cityName)
        assertEquals(location.formattedName, wearData.cityName)
    }

    @Test
    fun districtMatchesCity_doesNotDuplicate() {
        val location = LocationInfo(
            latitude = 41.0082,
            longitude = 28.9784,
            timezone = "Europe/Istanbul",
            cityName = "İstanbul",
            districtName = "İstanbul",
            districtId = "9541"
        )
        val today = createPrayerTime()

        val wearData = WearSyncManager.createWearPrayerData(
            todayData = today,
            location = location,
            themeId = 0,
            dataSource = 0,
            nextPrayerInfo = null,
            kerahatInfo = null
        )

        assertEquals("İstanbul", wearData.cityName)
        assertEquals(location.formattedName, wearData.cityName)
    }

    @Test
    fun onlyDistrictProvided_usesDistrictName() {
        val location = LocationInfo(
            latitude = 41.0742,
            longitude = 28.2481,
            timezone = "Europe/Istanbul",
            cityName = "",
            districtName = "Silivri",
            districtId = "9548"
        )
        val today = createPrayerTime()

        val wearData = WearSyncManager.createWearPrayerData(
            todayData = today,
            location = location,
            themeId = 0,
            dataSource = 0,
            nextPrayerInfo = null,
            kerahatInfo = null
        )

        assertEquals("Silivri", wearData.cityName)
        assertEquals(location.formattedName, wearData.cityName)
    }
}
