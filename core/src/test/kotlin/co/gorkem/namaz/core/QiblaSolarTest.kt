package co.gorkem.namaz.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class QiblaSolarTest {

    private val istanbul = ZoneId.of("Europe/Istanbul")

    @Test
    fun summerNoon_sunIsSouthAndHigh() {
        val dt = ZonedDateTime.of(2026, 6, 21, 13, 5, 0, 0, istanbul)
        val pos = QiblaSolar.sunPosition(dt, 41.0082, 28.9784)
        assertTrue("azimuth=${pos.azimuthDeg}", pos.azimuthDeg in 165.0..205.0)
        assertTrue("altitude=${pos.altitudeDeg}", pos.altitudeDeg > 65.0)
        assertTrue(pos.isDay)
    }

    @Test
    fun summerMorning_sunIsEastNorthEast() {
        val dt = ZonedDateTime.of(2026, 6, 21, 8, 0, 0, 0, istanbul)
        val pos = QiblaSolar.sunPosition(dt, 41.0082, 28.9784)
        assertTrue("azimuth=${pos.azimuthDeg}", pos.azimuthDeg in 70.0..115.0)
        assertTrue("altitude=${pos.altitudeDeg}", pos.altitudeDeg in 20.0..50.0)
    }

    @Test
    fun winterAfternoon_sunIsSouthWest() {
        val dt = ZonedDateTime.of(2026, 12, 21, 15, 0, 0, 0, istanbul)
        val pos = QiblaSolar.sunPosition(dt, 41.0082, 28.9784)
        assertTrue("azimuth=${pos.azimuthDeg}", pos.azimuthDeg in 200.0..235.0)
        assertTrue("altitude=${pos.altitudeDeg}", pos.altitudeDeg in 5.0..30.0)
    }

    @Test
    fun midnight_sunIsBelowHorizon() {
        val dt = ZonedDateTime.of(2026, 6, 21, 0, 30, 0, 0, istanbul)
        val pos = QiblaSolar.sunPosition(dt, 41.0082, 28.9784)
        assertFalse(pos.isDay)
        assertTrue(pos.altitudeDeg < -10.0)
    }

    @Test
    fun shadowAzimuth_isOppositeSun() {
        val dt = ZonedDateTime.of(2026, 6, 21, 10, 0, 0, 0, istanbul)
        val pos = QiblaSolar.sunPosition(dt, 41.0082, 28.9784)
        assertEquals((pos.azimuthDeg + 180.0) % 360.0, pos.shadowAzimuthDeg, 0.0001)
    }

    @Test
    fun relativeTurn_normalizesAcrossNorth() {
        assertEquals(20.0, QiblaSolar.relativeTurnDegrees(350.0, 10.0), 0.0001)
        assertEquals(-20.0, QiblaSolar.relativeTurnDegrees(10.0, 350.0), 0.0001)
        assertEquals(0.0, QiblaSolar.relativeTurnDegrees(145.0, 145.0), 0.0001)
        assertEquals(180.0, QiblaSolar.relativeTurnDegrees(0.0, 180.0), 0.0001)
        assertEquals(-90.0, QiblaSolar.relativeTurnDegrees(90.0, 0.0), 0.0001)
    }

    @Test
    fun qiblaBearingFromIstanbul_isSouthEast() {
        val qibla = QiblaUseCase()(41.0082, 28.9784)
        assertTrue("bearing=${qibla.bearing}", qibla.bearing in 145.0..160.0)
    }
}
