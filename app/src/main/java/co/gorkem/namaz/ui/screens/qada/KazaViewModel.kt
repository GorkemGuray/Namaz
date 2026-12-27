package co.gorkem.namaz.ui.screens.qada

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.gorkem.namaz.service.WearSyncManager
import co.gorkem.namaz.domain.model.PrayerName
import co.gorkem.namaz.domain.model.QadaHistoryEntry
import co.gorkem.namaz.domain.usecase.GetQadaCountsUseCase
import co.gorkem.namaz.domain.usecase.QadaDebtCalculator
import co.gorkem.namaz.domain.usecase.ToggleQadaUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class QadaUndoKind { DECREMENT, INCREMENT }

data class QadaUndoAction(
    val prayer: PrayerName,
    val kind: QadaUndoKind,
    val token: Long = System.nanoTime()
)

@HiltViewModel
class KazaViewModel @Inject constructor(
    private val getQadaCountsUseCase: GetQadaCountsUseCase,
    private val toggleQadaUseCase: ToggleQadaUseCase,
    private val wearSyncManager: WearSyncManager
) : ViewModel() {

    val prayers: List<PrayerName> = listOf(
        PrayerName.IMSAK,
        PrayerName.OGLE,
        PrayerName.IKINDI,
        PrayerName.AKSAM,
        PrayerName.YATSI
    )

    val counts: StateFlow<Map<PrayerName, Int>> = getQadaCountsUseCase()
        .map { counts -> prayers.associateWith { counts[it] ?: 0 } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = prayers.associateWith { 0 }
        )

    val history: StateFlow<List<QadaHistoryEntry>> = getQadaCountsUseCase.history(40)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private var lastUndo: QadaUndoAction? = null

    init {
        viewModelScope.launch {
            counts.collect { map ->
                wearSyncManager.syncQadaCounts(map.mapKeys { it.key.name })
            }
        }
    }

    fun decrement(prayer: PrayerName) {
        lastUndo = QadaUndoAction(prayer, QadaUndoKind.DECREMENT)
        viewModelScope.launch { toggleQadaUseCase.decrement(prayer.name) }
    }

    fun increment(prayer: PrayerName) {
        lastUndo = QadaUndoAction(prayer, QadaUndoKind.INCREMENT)
        viewModelScope.launch { toggleQadaUseCase.increment(prayer.name) }
    }

    fun addDebtIncrement(prayer: PrayerName, amount: Int) {
        lastUndo = QadaUndoAction(prayer, QadaUndoKind.INCREMENT)
        viewModelScope.launch { toggleQadaUseCase.increment(prayer.name, amount.coerceAtLeast(1)) }
    }

    fun undoLast() {
        val action = lastUndo ?: return
        lastUndo = null
        viewModelScope.launch {
            when (action.kind) {
                QadaUndoKind.DECREMENT -> toggleQadaUseCase.undoDecrement(action.prayer.name)
                QadaUndoKind.INCREMENT -> toggleQadaUseCase.undoIncrement(action.prayer.name)
            }
        }
    }

    fun applyDebtCalculator(years: Int) {
        val perPrayer = QadaDebtCalculator.perPrayer(years)
        viewModelScope.launch { toggleQadaUseCase.addDebtToAll(perPrayer) }
    }

    fun resetAll() {
        lastUndo = null
        viewModelScope.launch { toggleQadaUseCase.resetAll() }
    }
}
