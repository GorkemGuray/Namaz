package co.gorkem.namaz.wear.complication

import androidx.wear.watchface.complications.data.ComplicationType
import co.gorkem.namaz.wear.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerComplicationPreviewTest {

    private val fakeStringResolver: (Int) -> String = { resId ->
        when (resId) {
            R.string.prayer_aksam -> "Akşam"
            R.string.wear_prayer_time -> "Sıradaki Vakit"
            R.string.wear_prayer_times -> "Namaz Vakitleri"
            R.string.wear_hijri_date_label -> "Hicri Tarih"
            R.string.wear_loading -> "Yükleniyor…"
            R.string.wear_preview_countdown -> "1sa 30dk"
            R.string.wear_preview_countdown_short -> "1s 30d"
            R.string.wear_preview_hijri_short_month -> "Ram"
            R.string.wear_preview_hijri_long -> "15 Ramazan 1448"
            else -> "Res_$resId"
        }
    }

    @Test
    fun prayerComplication_previewSupportsAllDeclaredTypes() {
        val shortModel = resolvePrayerComplicationPreviewTexts(ComplicationType.SHORT_TEXT, fakeStringResolver)
        assertNotNull(shortModel)
        assertEquals("20:28", shortModel!!.text)
        assertEquals("Akşam", shortModel.title)
        assertTrue(shortModel.isStaticText)

        val longModel = resolvePrayerComplicationPreviewTexts(ComplicationType.LONG_TEXT, fakeStringResolver)
        assertNotNull(longModel)
        assertEquals("1sa 30dk", longModel!!.text)
        assertEquals("Akşam · 20:28", longModel.title)

        val rangedModel = resolvePrayerComplicationPreviewTexts(ComplicationType.RANGED_VALUE, fakeStringResolver)
        assertNotNull(rangedModel)
        assertEquals("20:28", rangedModel!!.text)
        assertEquals("Akşam", rangedModel.title)
        assertEquals(70f, rangedModel.value, 0.01f)
        assertEquals(100f, rangedModel.max, 0.01f)

        val iconModel = resolvePrayerComplicationPreviewTexts(ComplicationType.MONOCHROMATIC_IMAGE, fakeStringResolver)
        assertNotNull(iconModel)

        assertNull(resolvePrayerComplicationPreviewTexts(ComplicationType.SMALL_IMAGE, fakeStringResolver))
    }

    @Test
    fun countdownComplication_previewSupportsAllDeclaredTypes() {
        val shortModel = resolveCountdownComplicationPreviewTexts(ComplicationType.SHORT_TEXT, fakeStringResolver)
        assertNotNull(shortModel)
        assertTrue(shortModel!!.isStaticText)
        assertEquals("1s 30d", shortModel.text)
        assertTrue("SHORT_TEXT önizlemesi 7 karakteri geçmemelidir", shortModel.text.length <= 7)
        assertEquals("Akşam", shortModel.title)

        val longModel = resolveCountdownComplicationPreviewTexts(ComplicationType.LONG_TEXT, fakeStringResolver)
        assertNotNull(longModel)
        assertEquals("1sa 30dk", longModel!!.text)
        assertEquals("Akşam · 20:28", longModel.title)

        val rangedModel = resolveCountdownComplicationPreviewTexts(ComplicationType.RANGED_VALUE, fakeStringResolver)
        assertNotNull(rangedModel)
        assertEquals("1s 30d", rangedModel!!.text)
        assertEquals("Akşam", rangedModel.title)
        assertEquals(70f, rangedModel.value, 0.01f)

        assertNull(resolveCountdownComplicationPreviewTexts(ComplicationType.MONOCHROMATIC_IMAGE, fakeStringResolver))
    }

    @Test
    fun hijriComplication_previewSupportsAllDeclaredTypes() {
        val shortModel = resolveHijriComplicationPreviewTexts(ComplicationType.SHORT_TEXT, fakeStringResolver)
        assertNotNull(shortModel)
        assertEquals("15", shortModel!!.text)
        assertEquals("Ram", shortModel.title)

        val longModel = resolveHijriComplicationPreviewTexts(ComplicationType.LONG_TEXT, fakeStringResolver)
        assertNotNull(longModel)
        assertEquals("15 Ramazan 1448", longModel!!.text)
        assertEquals("Hicri Tarih", longModel.title)

        val iconModel = resolveHijriComplicationPreviewTexts(ComplicationType.MONOCHROMATIC_IMAGE, fakeStringResolver)
        assertNotNull(iconModel)

        assertNull(resolveHijriComplicationPreviewTexts(ComplicationType.RANGED_VALUE, fakeStringResolver))
    }
}
