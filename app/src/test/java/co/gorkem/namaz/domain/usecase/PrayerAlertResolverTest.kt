package co.gorkem.namaz.domain.usecase

import co.gorkem.namaz.domain.model.PrayerName
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerAlertResolverTest {

    @Test
    fun defaultMode_usesGlobalVoiceSetting() {
        val voice = PrayerAlertResolver.resolve(PrayerName.OGLE, emptyMap(), true)
        assertTrue(voice.shouldNotify)
        assertTrue(voice.voiceEnabled)
        val silent = PrayerAlertResolver.resolve(PrayerName.OGLE, emptyMap(), false)
        assertTrue(silent.shouldNotify)
        assertFalse(silent.voiceEnabled)
    }

    @Test
    fun perPrayerModesOverrideGlobalSetting() {
        val modes = mapOf(
            PrayerName.IMSAK.name to PrayerAlertResolver.MODE_ADHAN,
            PrayerName.OGLE.name to PrayerAlertResolver.MODE_NOTIFICATION,
            PrayerName.AKSAM.name to PrayerAlertResolver.MODE_SILENT
        )
        val fajr = PrayerAlertResolver.resolve(PrayerName.IMSAK, modes, false)
        assertTrue(fajr.shouldNotify)
        assertTrue(fajr.voiceEnabled)
        val dhuhr = PrayerAlertResolver.resolve(PrayerName.OGLE, modes, true)
        assertTrue(dhuhr.shouldNotify)
        assertFalse(dhuhr.voiceEnabled)
        val maghrib = PrayerAlertResolver.resolve(PrayerName.AKSAM, modes, true)
        assertFalse(maghrib.shouldNotify)
        assertFalse(maghrib.voiceEnabled)
    }
}
