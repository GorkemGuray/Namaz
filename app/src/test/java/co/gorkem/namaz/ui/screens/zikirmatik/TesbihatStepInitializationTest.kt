package co.gorkem.namaz.ui.screens.zikirmatik

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TesbihatStepInitializationTest {

    @Test
    fun uzunTesbihatSteps_forAllPrayers_areNonEmptyAndDistinctFromKisa() {
        val kisaSteps = NamazTesbihatiSteps.steps
        assertTrue(kisaSteps.isNotEmpty())

        TesbihatPrayerTime.values().forEach { prayerTime ->
            val uzunSteps = LongTesbihatSteps.getSteps(prayerTime)
            assertTrue("Steps for $prayerTime should not be empty", uzunSteps.isNotEmpty())
            assertNotEquals("Uzun steps for $prayerTime should differ from Kısa steps", kisaSteps, uzunSteps)
            assertEquals("Last step of $prayerTime must be COMPLETED", StepType.COMPLETED, uzunSteps.last().type)
        }
    }

    @Test
    fun tesbihatModes_displayNameIntegrity() {
        assertEquals("Uzun", TesbihatMode.UZUN.displayName)
        assertEquals("Kısa", TesbihatMode.KISA.displayName)
    }

    @Test
    fun uzunTesbihatSteps_perPrayerStepCountsAndNoFatiha() {
        assertEquals(18, LongTesbihatSteps.sabahSteps.size)
        assertEquals(13, LongTesbihatSteps.ogleSteps.size)
        assertEquals(13, LongTesbihatSteps.ikindiSteps.size)
        assertEquals(17, LongTesbihatSteps.aksamSteps.size)
        assertEquals(13, LongTesbihatSteps.yatsiSteps.size)

        TesbihatPrayerTime.values().forEach { prayerTime ->
            val steps = LongTesbihatSteps.getSteps(prayerTime)
            assertTrue(steps.none { it.title.contains("Fatiha", ignoreCase = true) || it.title.contains("Fâtiha", ignoreCase = true) })
        }
    }

    @Test
    fun kisaTesbihat_hasEightAuthenticStepsInHadithOrder() {
        val steps = NamazTesbihatiSteps.steps
        assertEquals(8, steps.size)

        // 1. İstiğfar ve Selam
        assertEquals("1. İstiğfar ve Selam", steps[0].title)
        assertEquals(StepType.PRAYER, steps[0].type)
        assertEquals("Müslim, Mesâcid, 591", steps[0].source)
        assertTrue(steps[0].textArabic.contains("أَسْتَغْفِرُ"))
        assertTrue(steps[0].textTurkish.contains("Estağfirullah"))
        assertTrue(steps[0].textTurkish.contains("Allâhümme ente"))

        // 2. Tevhid ve Teslimiyet Zikri
        assertEquals("2. Tevhid ve Teslimiyet Zikri", steps[1].title)
        assertEquals(StepType.PRAYER, steps[1].type)
        assertEquals("Buhârî, Ezân, 844", steps[1].source)
        assertTrue(steps[1].textTurkish.contains("Lâ ilâhe illallâhü"))
        assertTrue(steps[1].meaning.contains("Allah’ım!"))

        // 3-5. 33'lük tesbih sayaçları
        assertEquals(listOf(StepType.COUNTER, StepType.COUNTER, StepType.COUNTER), listOf(steps[2].type, steps[3].type, steps[4].type))
        assertEquals(listOf(33, 33, 33), listOf(steps[2].targetCount, steps[3].targetCount, steps[4].targetCount))
        assertEquals("3. Sübhânallah", steps[2].title)
        assertEquals("4. Elhamdülillâh", steps[3].title)
        assertEquals("5. Allâhu Ekber", steps[4].title)
        listOf(steps[2], steps[3], steps[4]).forEach { step ->
            assertEquals("Müslim, Mesâcid, 597", step.source)
        }

        // 6. Yüzü Tamamlama (Tevhid)
        assertEquals("6. Yüzü Tamamlama (Tevhid)", steps[5].title)
        assertEquals(StepType.PRAYER, steps[5].type)
        assertEquals("Müslim, Mesâcid, 597", steps[5].source)
        assertTrue(steps[5].textArabic.contains("لَا إِلٰهَ إِلَّا اللّٰهُ"))

        // 7. Namaz Sonrası Dua
        assertEquals("7. Namaz Sonrası Dua", steps[6].title)
        assertEquals(StepType.PRAYER, steps[6].type)
        assertEquals("Buhârî, Daavât, 6389", steps[6].source)
        assertTrue(steps[6].textArabic.contains("رَبَّنَا آتِنَا"))
        assertTrue(steps[6].meaning.contains("cehennem azabından koru"))

        // 8. Tamamlandı
        assertEquals("8. Tamamlandı", steps[7].title)
        assertEquals(StepType.COMPLETED, steps[7].type)
        assertEquals("Kabûl Olsun", steps[7].textTurkish)
        assertNull(steps[7].source)
    }

    @Test
    fun kisaTesbihat_allNonCompletedStepsHaveSources() {
        val steps = NamazTesbihatiSteps.steps
        steps.dropLast(1).forEach { step ->
            assertTrue("Step ${step.title} should have a hadith source", !step.source.isNullOrBlank())
        }
    }
}
