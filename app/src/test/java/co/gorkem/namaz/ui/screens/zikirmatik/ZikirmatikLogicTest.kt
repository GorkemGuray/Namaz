package co.gorkem.namaz.ui.screens.zikirmatik

import co.gorkem.namaz.domain.model.Zikir
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ZikirmatikLogicTest {

    private fun customZikir(id: Int, title: String, target: Int = 33, count: Int = 0, countPhase: Int = 0) =
        Zikir(
            id = id,
            title = title,
            targetCount = target,
            currentCount = count,
            isNamazTesbihati = false,
            currentPhase = countPhase
        )

    private fun namazTesbihatiRow() = Zikir(
        id = 1,
        title = "Namaz Tesbihatı",
        targetCount = 33,
        currentCount = 0,
        isNamazTesbihati = true
    )

    @Test
    fun deletingLastCustomZikir_fallsBackToFreeCounter() {
        val selected = ActiveZikirSelection.Custom(customZikir(2, "Salavat"))
        val remaining = listOf(namazTesbihatiRow())

        val result = ZikirmatikLogic.selectionAfterDeletion(
            current = selected,
            deletedId = 2,
            allZikirs = remaining
        )

        assertEquals(ActiveZikirSelection.FreeCounter, result)
    }

    @Test
    fun deletingSelectedCustomZikir_selectsNextRemainingCustomZikir() {
        val selected = ActiveZikirSelection.Custom(customZikir(2, "Salavat"))
        val all = listOf(namazTesbihatiRow(), customZikir(3, "Sübhanallah"), customZikir(4, "Elhamdülillah"))

        val result = ZikirmatikLogic.selectionAfterDeletion(
            current = selected,
            deletedId = 2,
            allZikirs = all
        )

        assertTrue(result is ActiveZikirSelection.Custom)
        assertEquals(3, (result as ActiveZikirSelection.Custom).zikir.id)
    }

    @Test
    fun listUpdateWithNoCustomZikirs_keepsFreeCounterNeverNull() {
        val resolved = ZikirmatikLogic.selectionAfterListUpdate(
            current = ActiveZikirSelection.Custom(customZikir(2, "Salavat")),
            zikirs = listOf(namazTesbihatiRow())
        )
        assertEquals(ActiveZikirSelection.FreeCounter, resolved)
    }

    @Test
    fun incrementPastTarget_continuesMultiRoundCounting() {
        var count = 0
        repeat(40) {
            count = ZikirmatikLogic.incrementCount(count)
        }

        assertEquals(40, count)
        assertEquals(1, ZikirmatikLogic.completedRounds(40, 33))
        assertEquals(1f, ZikirmatikLogic.roundProgress(33, 33))
        assertEquals(1f / 33f, ZikirmatikLogic.roundProgress(34, 33), 0.0001f)
        assertEquals(2f / 33f, ZikirmatikLogic.roundProgress(35, 33), 0.0001f)
        assertEquals(2, ZikirmatikLogic.completedRounds(66, 33))
    }

    @Test
    fun unlimitedTarget_usesContinuousBeadCycle() {
        assertEquals(0f, ZikirmatikLogic.roundProgress(0, 0))
        assertEquals(1f / 33f, ZikirmatikLogic.roundProgress(1, 0), 0.0001f)
        assertEquals(1f, ZikirmatikLogic.roundProgress(33, 0))
        assertEquals(1f / 33f, ZikirmatikLogic.roundProgress(34, 0), 0.0001f)
        assertEquals(0, ZikirmatikLogic.completedRounds(100, 0))
    }

    @Test
    fun decrementStopsAtZero() {
        assertEquals(0, ZikirmatikLogic.decrementCount(0))
        assertEquals(0, ZikirmatikLogic.decrementCount(1))
        assertEquals(4, ZikirmatikLogic.decrementCount(5))
    }

    @Test
    fun addingCustomZikir_autoSelectsIt() {
        val created = customZikir(9, "Yeni Zikir", target = 100)
        assertEquals(
            ActiveZikirSelection.Custom(created),
            ZikirmatikLogic.selectionAfterAdd(created)
        )
    }

    @Test
    fun restoringDefaultZikirs_addsOnlyMissingDefaultsWithoutDuplicates() {
        val templates = listOf(
            DefaultZikirTemplate("Sübhanallah", 33),
            DefaultZikirTemplate("Elhamdülillah", 33),
            DefaultZikirTemplate("Allahu ekber", 33),
            DefaultZikirTemplate("Estağfirullah", 99),
            DefaultZikirTemplate("Kelime-i Tevhid", 99),
            DefaultZikirTemplate("Salavat", 0)
        )

        val allFromEmpty = ZikirmatikLogic.defaultZikirsToAdd(emptyList(), templates)
        assertEquals(templates, allFromEmpty)

        val existing = listOf(
            namazTesbihatiRow(),
            customZikir(2, "Sübhanallah"),
            customZikir(3, "Kendi Zikrim", target = 0)
        )
        val missing = ZikirmatikLogic.defaultZikirsToAdd(existing, templates)
        assertEquals(5, missing.size)
        assertTrue(missing.none { it.title == "Sübhanallah" })
        assertTrue(missing.any { it.title == "Salavat" && it.targetCount == 0 })

        val restoredSelection = ZikirmatikLogic.restoreSelectionAfterRestore(
            listOf(customZikir(10, "Sübhanallah"), customZikir(11, "Elhamdülillah"))
        )
        assertEquals(
            ActiveZikirSelection.Custom(customZikir(10, "Sübhanallah")),
            restoredSelection
        )
        assertEquals(
            ActiveZikirSelection.FreeCounter,
            ZikirmatikLogic.restoreSelectionAfterRestore(emptyList())
        )
    }

    @Test
    fun targetPresetCyclesThroughAllPresets() {
        assertEquals(33, ZikirmatikLogic.nextTargetPreset(0))
        assertEquals(99, ZikirmatikLogic.nextTargetPreset(33))
        assertEquals(100, ZikirmatikLogic.nextTargetPreset(99))
        assertEquals(1000, ZikirmatikLogic.nextTargetPreset(100))
        assertEquals(0, ZikirmatikLogic.nextTargetPreset(1000))
        assertEquals(0, ZikirmatikLogic.nextTargetPreset(7))
    }

    @Test
    fun arabicFontSizeClampsToAllowedRange() {
        assertEquals(22, ZikirmatikLogic.clampArabicFontSize(10))
        assertEquals(22, ZikirmatikLogic.clampArabicFontSize(22))
        assertEquals(28, ZikirmatikLogic.clampArabicFontSize(28))
        assertEquals(38, ZikirmatikLogic.clampArabicFontSize(38))
        assertEquals(38, ZikirmatikLogic.clampArabicFontSize(60))
    }

    @Test
    fun initialSelection_restoresSavedCustomOrFreeCounter() {
        val zikirs = listOf(namazTesbihatiRow(), customZikir(2, "Salavat"))

        assertEquals(
            ActiveZikirSelection.Custom(customZikir(2, "Salavat")),
            ZikirmatikLogic.resolveInitialSelection(zikirs, savedZikirId = 2)
        )
        assertEquals(
            ActiveZikirSelection.FreeCounter,
            ZikirmatikLogic.resolveInitialSelection(zikirs, savedZikirId = -1)
        )
        assertEquals(
            ActiveZikirSelection.FreeCounter,
            ZikirmatikLogic.resolveInitialSelection(zikirs, savedZikirId = 99)
        )
        assertEquals(
            ActiveZikirSelection.FreeCounter,
            ZikirmatikLogic.resolveInitialSelection(emptyList(), savedZikirId = 2)
        )
    }
}
