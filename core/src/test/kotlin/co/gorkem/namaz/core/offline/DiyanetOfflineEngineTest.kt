package co.gorkem.namaz.core.offline

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class DiyanetOfflineEngineTest {

    private val engine = DiyanetOfflineEngine()
    private val istanbul = ZoneId.of("Europe/Istanbul")

    @Test
    fun `bundled database contains provinces and districts`() {
        assertTrue(engine.listProvinces().contains("İstanbul"))
        assertTrue(engine.listProvinces().contains("Ankara"))
        assertTrue(engine.listDistricts("İstanbul").contains("Silivri"))
        assertTrue(engine.listDistricts("İstanbul").contains("Fatih"))
    }

    @Test
    fun `istanbul fatih matches reference engine vectors`() {
        val winter = engine.timesForDistrict(LocalDate.of(2026, 12, 27), "İstanbul", "Fatih", istanbul)!!
        assertEquals("06:49", winter.imsak)
        assertEquals("08:21", winter.gunes)
        assertEquals("13:10", winter.ogle)
        assertEquals("15:28", winter.ikindi)
        assertEquals("17:49", winter.aksam)
        assertEquals("19:16", winter.yatsi)

        val summer = engine.timesForDistrict(LocalDate.of(2026, 6, 21), "İstanbul", "Fatih", istanbul)!!
        assertEquals("03:24", summer.imsak)
        assertEquals("05:25", summer.gunes)
        assertEquals("13:11", summer.ogle)
        assertEquals("17:11", summer.ikindi)
        assertEquals("20:47", summer.aksam)
        assertEquals("22:38", summer.yatsi)
    }

    @Test
    fun `other districts match reference engine vectors`() {
        val silivri = engine.timesForDistrict(LocalDate.of(2026, 12, 27), "İstanbul", "Silivri", istanbul)!!
        assertEquals("06:52", silivri.imsak)
        assertEquals("08:24", silivri.gunes)
        assertEquals("13:13", silivri.ogle)

        val ankara = engine.timesForDistrict(LocalDate.of(2026, 12, 27), "Ankara", "Çankaya", istanbul)!!
        assertEquals("06:32", ankara.imsak)
        assertEquals("17:37", ankara.aksam)
        assertEquals("19:02", ankara.yatsi)

        val adana = engine.timesForDistrict(LocalDate.of(2026, 12, 27), "Adana", "Aladağ", istanbul)!!
        assertEquals("06:18", adana.imsak)
        assertEquals("18:55", adana.yatsi)
    }

    @Test
    fun `leap day and year end match reference engine`() {
        val leapDay = engine.timesForDistrict(LocalDate.of(2028, 2, 29), "İstanbul", "Fatih", istanbul)!!
        assertEquals("06:08", leapDay.imsak)
        assertEquals("20:20", leapDay.yatsi)

        val yearEnd = engine.timesForDistrict(LocalDate.of(2028, 12, 31), "İstanbul", "Fatih", istanbul)!!
        assertEquals("06:50", yearEnd.imsak)
        assertEquals("19:19", yearEnd.yatsi)

        val spring = engine.timesForDistrict(LocalDate.of(2027, 3, 28), "İstanbul", "Fatih", istanbul)!!
        assertEquals("05:22", spring.imsak)
        assertEquals("20:51", spring.yatsi)
    }

    @Test
    fun `leap year dates map to non leap signature day`() {
        val marchSecond = engine.timesForDistrict(LocalDate.of(2028, 3, 2), "İstanbul", "Fatih", istanbul)!!
        assertEquals("19:03", marchSecond.aksam)

        val marchSixth = engine.timesForDistrict(LocalDate.of(2028, 3, 6), "İstanbul", "Fatih", istanbul)!!
        assertEquals("07:23", marchSixth.gunes)
    }

    @Test
    fun `foreign district uses its own timezone data`() {
        val eugene = engine.timesForDistrict(
            LocalDate.of(2026, 12, 27),
            "Amerika Birleşik Devletleri",
            "Eugene, Oregon",
            ZoneId.of("America/Los_Angeles")
        )!!
        assertEquals("06:02", eugene.imsak)
        assertEquals("18:20", eugene.yatsi)
    }

    @Test
    fun `turkish normalization resolves district names`() {
        val ref = engine.findDistrict("istanbul", "silivri")
        assertNotNull(ref)
        assertEquals("İstanbul", ref!!.province)
        assertEquals("Silivri", ref.district)

        val uskudar = engine.findDistrict("ISTANBUL", "USKUDAR")
        assertNotNull(uskudar)
        assertEquals("Üsküdar", uskudar!!.district)
    }

    @Test
    fun `search finds districts case and diacritic insensitively`() {
        val results = engine.searchDistricts("uskudar")
        assertTrue(results.any { it.province == "İstanbul" && it.district == "Üsküdar" })

        val cities = engine.searchDistricts("kırklareli")
        assertTrue(cities.isNotEmpty())
    }

    @Test
    fun `times resolves using city and district names or nearest turkish district`() {
        val named = engine.times(
            date = LocalDate.of(2026, 12, 27),
            latitude = 41.0730,
            longitude = 29.0100,
            timezone = istanbul,
            cityName = "İstanbul",
            districtName = "Üsküdar"
        )
        assertTrue(named.usedExactDistrict)
        assertEquals("Üsküdar", named.matchedDistrict)

        val nearest = engine.times(
            date = LocalDate.of(2026, 12, 27),
            latitude = 41.0730,
            longitude = 29.0100,
            timezone = istanbul,
            cityName = "Bilinmeyen",
            districtName = ""
        )
        assertTrue(nearest.usedExactDistrict)
        assertNotNull(nearest.matchedDistrict)

        val outside = engine.times(
            date = LocalDate.of(2026, 12, 27),
            latitude = 48.8566,
            longitude = 2.3522,
            timezone = ZoneId.of("Europe/Paris"),
            cityName = "Paris",
            districtName = ""
        )
        assertFalse(outside.usedExactDistrict)
        assertNull(outside.matchedDistrict)
        assertTrue(outside.imsak.matches(Regex("\\d{2}:\\d{2}")))
    }
}
