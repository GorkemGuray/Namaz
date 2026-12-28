package co.gorkem.namaz.ui.screens.zikirmatik

import co.gorkem.namaz.domain.model.Zikir

sealed interface ActiveZikirSelection {
    data object FreeCounter : ActiveZikirSelection
    data class Custom(val zikir: Zikir) : ActiveZikirSelection
}

data class DefaultZikirTemplate(
    val title: String,
    val targetCount: Int
)

object ZikirmatikLogic {
    const val DEFAULT_FREE_TARGET = 33
    const val UNLIMITED_CYCLE_BEADS = 33
    const val ARABIC_FONT_SIZE_MIN = 22
    const val ARABIC_FONT_SIZE_MAX = 38
    const val ARABIC_FONT_SIZE_DEFAULT = 28
    const val ARABIC_FONT_SIZE_STEP = 2
    val TARGET_PRESETS = listOf(0, 33, 99, 100, 1000)

    fun nextTargetPreset(current: Int): Int {
        val index = TARGET_PRESETS.indexOf(current)
        return if (index == -1) {
            TARGET_PRESETS.first()
        } else {
            TARGET_PRESETS[(index + 1) % TARGET_PRESETS.size]
        }
    }

    fun clampArabicFontSize(sp: Int): Int =
        sp.coerceIn(ARABIC_FONT_SIZE_MIN, ARABIC_FONT_SIZE_MAX)

    fun customZikirs(zikirs: List<Zikir>): List<Zikir> = zikirs.filter { !it.isNamazTesbihati }

    fun resolveInitialSelection(zikirs: List<Zikir>, savedZikirId: Int): ActiveZikirSelection {
        if (savedZikirId <= 0) return ActiveZikirSelection.FreeCounter
        val saved = customZikirs(zikirs).firstOrNull { it.id == savedZikirId }
        return if (saved != null) ActiveZikirSelection.Custom(saved) else ActiveZikirSelection.FreeCounter
    }

    fun selectionAfterAdd(newZikir: Zikir): ActiveZikirSelection =
        ActiveZikirSelection.Custom(newZikir)

    fun selectionAfterDeletion(
        current: ActiveZikirSelection,
        deletedId: Int,
        allZikirs: List<Zikir>
    ): ActiveZikirSelection {
        if (current !is ActiveZikirSelection.Custom || current.zikir.id != deletedId) {
            return current
        }
        val remaining = customZikirs(allZikirs).filter { it.id != deletedId }
        return remaining.firstOrNull()?.let { ActiveZikirSelection.Custom(it) }
            ?: ActiveZikirSelection.FreeCounter
    }

    fun selectionAfterListUpdate(
        current: ActiveZikirSelection,
        zikirs: List<Zikir>
    ): ActiveZikirSelection {
        if (current !is ActiveZikirSelection.Custom) return ActiveZikirSelection.FreeCounter
        val updated = customZikirs(zikirs).firstOrNull { it.id == current.zikir.id }
        return if (updated != null) {
            ActiveZikirSelection.Custom(updated)
        } else {
            customZikirs(zikirs).firstOrNull()?.let { ActiveZikirSelection.Custom(it) }
                ?: ActiveZikirSelection.FreeCounter
        }
    }

    fun incrementCount(currentCount: Int): Int = currentCount + 1

    fun decrementCount(currentCount: Int): Int = (currentCount - 1).coerceAtLeast(0)

    fun completedRounds(count: Int, target: Int): Int {
        if (target <= 0) return 0
        return count / target
    }

    fun roundProgress(count: Int, target: Int): Float {
        if (target > 0) {
            val remainder = count % target
            return if (remainder == 0 && count > 0) 1f else remainder.toFloat() / target.toFloat()
        }
        val remainder = count % UNLIMITED_CYCLE_BEADS
        return if (remainder == 0 && count > 0) 1f
        else remainder.toFloat() / UNLIMITED_CYCLE_BEADS.toFloat()
    }

    fun defaultZikirsToAdd(
        existing: List<Zikir>,
        templates: List<DefaultZikirTemplate>
    ): List<DefaultZikirTemplate> {
        val existingTitles = customZikirs(existing)
            .map { normalizeTitle(it.title) }
            .toSet()
        return templates.filter { normalizeTitle(it.title) !in existingTitles }
    }

    fun restoreSelectionAfterRestore(restored: List<Zikir>): ActiveZikirSelection {
        return restored.firstOrNull { !it.isNamazTesbihati }?.let { ActiveZikirSelection.Custom(it) }
            ?: ActiveZikirSelection.FreeCounter
    }

    private fun normalizeTitle(title: String): String = title.trim().lowercase()
}
