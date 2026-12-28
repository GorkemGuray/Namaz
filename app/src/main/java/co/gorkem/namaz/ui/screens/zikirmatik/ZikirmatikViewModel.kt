package co.gorkem.namaz.ui.screens.zikirmatik

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.gorkem.namaz.LocaleManager
import co.gorkem.namaz.R
import co.gorkem.namaz.domain.model.Zikir
import co.gorkem.namaz.domain.usecase.GetZikirsUseCase
import co.gorkem.namaz.domain.usecase.ManageZikirUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

private val Context.zikirmatikDataStore by preferencesDataStore(name = "zikirmatik_prefs")

@HiltViewModel
class ZikirmatikViewModel @Inject constructor(
    private val getZikirsUseCase: GetZikirsUseCase,
    private val manageZikirUseCase: ManageZikirUseCase,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val localizedContext = LocaleManager.applyLocale(context)

    private val KEY_SCREEN_MODE = intPreferencesKey("screen_mode")
    private val KEY_TESBIHAT_MODE = intPreferencesKey("tesbihat_mode")
    private val KEY_PRAYER_TIME = intPreferencesKey("prayer_time")
    private val KEY_STEP_INDEX = intPreferencesKey("step_index")
    private val KEY_STEP_COUNT = intPreferencesKey("step_count")
    private val KEY_ZIKIR_ID = intPreferencesKey("zikir_id")
    private val KEY_FREE_COUNT = intPreferencesKey("free_count")
    private val KEY_FREE_TARGET = intPreferencesKey("free_target")
    private val KEY_DEFAULTS_SEEDED = booleanPreferencesKey("defaults_seeded")
    private val KEY_ARABIC_FONT_SIZE = intPreferencesKey("arabic_font_size")

    private val _screenMode = MutableStateFlow(0)
    val screenMode: StateFlow<Int> = _screenMode.asStateFlow()

    private var savedZikirId: Int = -1
    private var selectionInitialized: Boolean = false
    private var pendingCustomOps: Int = 0
    private var pendingAddedZikir: Zikir? = null

    private val _zikirs = MutableStateFlow<List<Zikir>>(emptyList())
    val zikirs: StateFlow<List<Zikir>> = _zikirs.asStateFlow()

    private val _activeSelection = MutableStateFlow<ActiveZikirSelection>(ActiveZikirSelection.FreeCounter)
    val activeSelection: StateFlow<ActiveZikirSelection> = _activeSelection.asStateFlow()

    private val _freeCount = MutableStateFlow(0)
    val freeCount: StateFlow<Int> = _freeCount.asStateFlow()

    private val _freeTarget = MutableStateFlow(ZikirmatikLogic.DEFAULT_FREE_TARGET)
    val freeTarget: StateFlow<Int> = _freeTarget.asStateFlow()

    private val _arabicFontSizeSp = MutableStateFlow(ZikirmatikLogic.ARABIC_FONT_SIZE_DEFAULT)
    val arabicFontSizeSp: StateFlow<Int> = _arabicFontSizeSp.asStateFlow()

    private val _selectedTesbihatMode = MutableStateFlow(TesbihatMode.UZUN)
    val selectedTesbihatMode: StateFlow<TesbihatMode> = _selectedTesbihatMode.asStateFlow()

    private val _selectedPrayerTime = MutableStateFlow(getDefaultPrayerTime())
    val selectedPrayerTime: StateFlow<TesbihatPrayerTime> = _selectedPrayerTime.asStateFlow()

    private val _activeTesbihatSteps = MutableStateFlow<List<NamazTesbihatiStep>>(
        LongTesbihatSteps.getSteps(_selectedPrayerTime.value)
    )
    val activeTesbihatSteps: StateFlow<List<NamazTesbihatiStep>> = _activeTesbihatSteps.asStateFlow()

    private val _currentTesbihatStepIndex = MutableStateFlow(0)
    val currentTesbihatStepIndex: StateFlow<Int> = _currentTesbihatStepIndex.asStateFlow()

    private val _currentTesbihatCount = MutableStateFlow(0)
    val currentTesbihatCount: StateFlow<Int> = _currentTesbihatCount.asStateFlow()

    companion object {
        private fun getDefaultPrayerTime(): TesbihatPrayerTime {
            val hour = java.time.LocalTime.now().hour
            return when (hour) {
                in 5..10 -> TesbihatPrayerTime.SABAH
                in 11..15 -> TesbihatPrayerTime.OGLE
                in 16..18 -> TesbihatPrayerTime.IKINDI
                in 19..20 -> TesbihatPrayerTime.AKSAM
                else -> TesbihatPrayerTime.YATSI
            }
        }
    }

    init {
        viewModelScope.launch {
            runCatching {
                val prefs = context.zikirmatikDataStore.data.first()
                _screenMode.value = (prefs[KEY_SCREEN_MODE] ?: 0).coerceIn(0, 1)
                savedZikirId = prefs[KEY_ZIKIR_ID] ?: -1
                _freeCount.value = (prefs[KEY_FREE_COUNT] ?: 0).coerceAtLeast(0)
                _freeTarget.value = (prefs[KEY_FREE_TARGET] ?: ZikirmatikLogic.DEFAULT_FREE_TARGET)
                    .coerceAtLeast(0)
                _arabicFontSizeSp.value = ZikirmatikLogic.clampArabicFontSize(
                    prefs[KEY_ARABIC_FONT_SIZE] ?: ZikirmatikLogic.ARABIC_FONT_SIZE_DEFAULT
                )
                val modeOrdinal = (prefs[KEY_TESBIHAT_MODE] ?: TesbihatMode.UZUN.ordinal)
                    .coerceIn(0, TesbihatMode.entries.lastIndex)
                _selectedTesbihatMode.value = TesbihatMode.entries[modeOrdinal]
                val ptOrdinal = (prefs[KEY_PRAYER_TIME] ?: _selectedPrayerTime.value.ordinal)
                    .coerceIn(0, TesbihatPrayerTime.entries.lastIndex)
                _selectedPrayerTime.value = TesbihatPrayerTime.entries[ptOrdinal]
                val steps = if (_selectedTesbihatMode.value == TesbihatMode.KISA) {
                    NamazTesbihatiSteps.steps
                } else {
                    LongTesbihatSteps.getSteps(_selectedPrayerTime.value)
                }
                _activeTesbihatSteps.value = steps
                _currentTesbihatStepIndex.value = (prefs[KEY_STEP_INDEX] ?: 0)
                    .coerceIn(0, maxOf(0, steps.lastIndex))
                _currentTesbihatCount.value = prefs[KEY_STEP_COUNT] ?: 0

                val seeded = prefs[KEY_DEFAULTS_SEEDED] ?: false
                if (!seeded) {
                    seedInitialData()
                }
                if (!selectionInitialized) {
                    selectionInitialized = true
                    val currentList = getZikirsUseCase().first()
                    _activeSelection.value = ZikirmatikLogic.resolveInitialSelection(currentList, savedZikirId)
                }
            }
        }
        viewModelScope.launch {
            getZikirsUseCase().collect { list ->
                onZikirsUpdated(list)
            }
        }
    }

    private fun defaultTemplates(): List<DefaultZikirTemplate> = listOf(
        DefaultZikirTemplate(localizedContext.getString(R.string.zikir_subhanallah), 33),
        DefaultZikirTemplate(localizedContext.getString(R.string.zikir_elhamdulillah), 33),
        DefaultZikirTemplate(localizedContext.getString(R.string.zikir_allahu_ekber), 33),
        DefaultZikirTemplate(localizedContext.getString(R.string.zikir_estagfirullah), 99),
        DefaultZikirTemplate(localizedContext.getString(R.string.zikir_kelime_i_tevhid), 99),
        DefaultZikirTemplate(localizedContext.getString(R.string.zikir_salavat), 0)
    )

    private suspend fun seedInitialData() {
        val existing = getZikirsUseCase().first()
        if (existing.isEmpty()) {
            manageZikirUseCase.addZikir(
                title = localizedContext.getString(R.string.zikir_namaz_tesbihati),
                targetCount = 33,
                isNamazTesbihati = true
            )
            defaultTemplates().forEach { template ->
                manageZikirUseCase.addZikir(
                    title = template.title,
                    targetCount = template.targetCount,
                    isNamazTesbihati = false
                )
            }
        } else if (existing.none { it.isNamazTesbihati }) {
            manageZikirUseCase.addZikir(
                title = localizedContext.getString(R.string.zikir_namaz_tesbihati),
                targetCount = 33,
                isNamazTesbihati = true
            )
        }
        context.zikirmatikDataStore.edit { it[KEY_DEFAULTS_SEEDED] = true }
    }

    private fun onZikirsUpdated(list: List<Zikir>) {
        val pendingAdded = pendingAddedZikir
        if (pendingAdded != null) {
            if (list.none { it.id == pendingAdded.id }) {
                _zikirs.value = (list.filterNot { it.id == pendingAdded.id } + pendingAdded)
                    .sortedBy { it.id }
                return
            }
            pendingAddedZikir = null
        }
        val current = _activeSelection.value
        if (current is ActiveZikirSelection.Custom && pendingCustomOps > 0) {
            val local = current.zikir
            val dbMatch = list.firstOrNull { it.id == local.id }
            if (dbMatch != null) {
                val merged = local.copy(
                    isNamazTesbihati = dbMatch.isNamazTesbihati,
                    currentPhase = dbMatch.currentPhase
                )
                _activeSelection.value = ActiveZikirSelection.Custom(merged)
                _zikirs.value = list.map { if (it.id == local.id) merged else it }
                return
            }
        }
        _zikirs.value = list
        _activeSelection.value = ZikirmatikLogic.selectionAfterListUpdate(current, list)
    }

    private fun applyOptimisticCustomUpdate(updated: Zikir) {
        _activeSelection.value = ActiveZikirSelection.Custom(updated)
        _zikirs.value = _zikirs.value.map { if (it.id == updated.id) updated else it }
    }

    private fun applySelection(selection: ActiveZikirSelection) {
        selectionInitialized = true
        _activeSelection.value = selection
        val id = when (selection) {
            ActiveZikirSelection.FreeCounter -> -1
            is ActiveZikirSelection.Custom -> selection.zikir.id
        }
        savedZikirId = id
        viewModelScope.launch {
            context.zikirmatikDataStore.edit { it[KEY_ZIKIR_ID] = id }
        }
    }

    fun setScreenMode(mode: Int) {
        val safe = mode.coerceIn(0, 1)
        if (_screenMode.value != safe) {
            _screenMode.value = safe
            viewModelScope.launch {
                context.zikirmatikDataStore.edit { it[KEY_SCREEN_MODE] = safe }
            }
        }
    }

    fun selectFreeCounter() {
        applySelection(ActiveZikirSelection.FreeCounter)
    }

    fun selectZikir(zikir: Zikir) {
        if (zikir.isNamazTesbihati) return
        applySelection(ActiveZikirSelection.Custom(zikir))
    }

    fun setFreeTarget(target: Int) {
        val safe = target.coerceAtLeast(0)
        if (_freeTarget.value == safe) return
        _freeTarget.value = safe
        viewModelScope.launch {
            context.zikirmatikDataStore.edit { it[KEY_FREE_TARGET] = safe }
        }
    }

    fun increaseArabicFontSize() {
        val next = ZikirmatikLogic.clampArabicFontSize(
            _arabicFontSizeSp.value + ZikirmatikLogic.ARABIC_FONT_SIZE_STEP
        )
        if (next == _arabicFontSizeSp.value) return
        _arabicFontSizeSp.value = next
        viewModelScope.launch {
            context.zikirmatikDataStore.edit { it[KEY_ARABIC_FONT_SIZE] = next }
        }
    }

    fun decreaseArabicFontSize() {
        val next = ZikirmatikLogic.clampArabicFontSize(
            _arabicFontSizeSp.value - ZikirmatikLogic.ARABIC_FONT_SIZE_STEP
        )
        if (next == _arabicFontSizeSp.value) return
        _arabicFontSizeSp.value = next
        viewModelScope.launch {
            context.zikirmatikDataStore.edit { it[KEY_ARABIC_FONT_SIZE] = next }
        }
    }

    private fun persistStep(index: Int, count: Int) {
        viewModelScope.launch {
            context.zikirmatikDataStore.edit {
                it[KEY_STEP_INDEX] = index
                it[KEY_STEP_COUNT] = count
            }
        }
    }

    fun increment() {
        when (val selection = _activeSelection.value) {
            ActiveZikirSelection.FreeCounter -> {
                val next = ZikirmatikLogic.incrementCount(_freeCount.value)
                _freeCount.value = next
                viewModelScope.launch {
                    context.zikirmatikDataStore.edit { it[KEY_FREE_COUNT] = next }
                }
            }
            is ActiveZikirSelection.Custom -> {
                val zikir = selection.zikir
                val optimistic = zikir.copy(
                    currentCount = ZikirmatikLogic.incrementCount(zikir.currentCount)
                )
                applyOptimisticCustomUpdate(optimistic)
                pendingCustomOps++
                viewModelScope.launch {
                    try {
                        manageZikirUseCase.incrementZikir(zikir.id)
                    } finally {
                        pendingCustomOps = (pendingCustomOps - 1).coerceAtLeast(0)
                    }
                }
            }
        }
    }

    fun decrement() {
        when (val selection = _activeSelection.value) {
            ActiveZikirSelection.FreeCounter -> {
                val next = ZikirmatikLogic.decrementCount(_freeCount.value)
                if (next == _freeCount.value) return
                _freeCount.value = next
                viewModelScope.launch {
                    context.zikirmatikDataStore.edit { it[KEY_FREE_COUNT] = next }
                }
            }
            is ActiveZikirSelection.Custom -> {
                val zikir = selection.zikir
                val next = ZikirmatikLogic.decrementCount(zikir.currentCount)
                if (next == zikir.currentCount) return
                val optimistic = zikir.copy(currentCount = next)
                applyOptimisticCustomUpdate(optimistic)
                pendingCustomOps++
                viewModelScope.launch {
                    try {
                        manageZikirUseCase.decrementZikir(zikir.id)
                    } finally {
                        pendingCustomOps = (pendingCustomOps - 1).coerceAtLeast(0)
                    }
                }
            }
        }
    }

    fun reset() {
        when (val selection = _activeSelection.value) {
            ActiveZikirSelection.FreeCounter -> {
                if (_freeCount.value == 0) return
                _freeCount.value = 0
                viewModelScope.launch {
                    context.zikirmatikDataStore.edit { it[KEY_FREE_COUNT] = 0 }
                }
            }
            is ActiveZikirSelection.Custom -> {
                val zikir = selection.zikir
                val optimistic = zikir.copy(currentCount = 0, currentPhase = 0)
                applyOptimisticCustomUpdate(optimistic)
                pendingCustomOps++
                viewModelScope.launch {
                    try {
                        manageZikirUseCase.resetZikir(zikir.id)
                    } finally {
                        pendingCustomOps = (pendingCustomOps - 1).coerceAtLeast(0)
                    }
                }
            }
        }
    }

    fun addCustomZikir(title: String, targetCount: Int) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val safeTarget = targetCount.coerceAtLeast(0)
        viewModelScope.launch {
            val rowId = manageZikirUseCase.addZikir(trimmed, safeTarget, false)
            val created = Zikir(
                id = rowId.toInt(),
                title = trimmed,
                targetCount = safeTarget,
                currentCount = 0,
                isNamazTesbihati = false,
                currentPhase = 0
            )
            if (_zikirs.value.none { it.id == created.id }) {
                pendingAddedZikir = created
                _zikirs.value = (_zikirs.value + created).sortedBy { it.id }
            }
            applySelection(ZikirmatikLogic.selectionAfterAdd(created))
        }
    }

    fun updateCustomZikir(zikir: Zikir, title: String, targetCount: Int) {
        if (zikir.isNamazTesbihati) return
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val safeTarget = targetCount.coerceAtLeast(0)
        val updated = zikir.copy(title = trimmed, targetCount = safeTarget)
        val current = _activeSelection.value
        if (current is ActiveZikirSelection.Custom && current.zikir.id == zikir.id) {
            applyOptimisticCustomUpdate(updated)
        } else {
            _zikirs.value = _zikirs.value.map { if (it.id == zikir.id) updated else it }
        }
        pendingCustomOps++
        viewModelScope.launch {
            try {
                manageZikirUseCase.updateZikirDetails(zikir.id, trimmed, safeTarget)
            } finally {
                pendingCustomOps = (pendingCustomOps - 1).coerceAtLeast(0)
            }
        }
    }

    fun deleteCustomZikir(zikir: Zikir) {
        if (zikir.isNamazTesbihati) return
        if (pendingAddedZikir?.id == zikir.id) {
            pendingAddedZikir = null
        }
        val remaining = _zikirs.value.filterNot { it.id == zikir.id }
        val nextSelection = ZikirmatikLogic.selectionAfterDeletion(
            current = _activeSelection.value,
            deletedId = zikir.id,
            allZikirs = remaining
        )
        _zikirs.value = remaining
        applySelection(nextSelection)
        viewModelScope.launch {
            manageZikirUseCase.deleteZikir(zikir)
        }
    }

    fun restoreDefaultZikirs() {
        viewModelScope.launch {
            val templates = ZikirmatikLogic.defaultZikirsToAdd(_zikirs.value, defaultTemplates())
            if (templates.isEmpty()) return@launch
            val restored = mutableListOf<Zikir>()
            templates.forEach { template ->
                val rowId = manageZikirUseCase.addZikir(template.title, template.targetCount, false)
                restored += Zikir(
                    id = rowId.toInt(),
                    title = template.title,
                    targetCount = template.targetCount,
                    currentCount = 0,
                    isNamazTesbihati = false,
                    currentPhase = 0
                )
            }
            val knownIds = _zikirs.value.map { it.id }.toSet()
            val toAdd = restored.filterNot { it.id in knownIds }
            if (toAdd.isNotEmpty()) {
                _zikirs.value = (_zikirs.value + toAdd).sortedBy { it.id }
            }
            val selection = ZikirmatikLogic.restoreSelectionAfterRestore(restored)
            if (selection is ActiveZikirSelection.Custom) {
                applySelection(selection)
            }
        }
    }

    private fun updateActiveSteps() {
        _activeTesbihatSteps.value = if (_selectedTesbihatMode.value == TesbihatMode.KISA) {
            NamazTesbihatiSteps.steps
        } else {
            LongTesbihatSteps.getSteps(_selectedPrayerTime.value)
        }
        _currentTesbihatStepIndex.value = 0
        _currentTesbihatCount.value = 0
        persistStep(0, 0)
    }

    fun setTesbihatMode(mode: TesbihatMode) {
        if (_selectedTesbihatMode.value != mode) {
            _selectedTesbihatMode.value = mode
            updateActiveSteps()
            viewModelScope.launch {
                context.zikirmatikDataStore.edit { it[KEY_TESBIHAT_MODE] = mode.ordinal }
            }
        }
    }

    fun setPrayerTime(prayerTime: TesbihatPrayerTime) {
        if (_selectedPrayerTime.value != prayerTime) {
            _selectedPrayerTime.value = prayerTime
            updateActiveSteps()
            viewModelScope.launch {
                context.zikirmatikDataStore.edit { it[KEY_PRAYER_TIME] = prayerTime.ordinal }
            }
        }
    }

    fun jumpToStep(index: Int) {
        if (index in 0 until _activeTesbihatSteps.value.size) {
            _currentTesbihatStepIndex.value = index
            _currentTesbihatCount.value = 0
            persistStep(index, 0)
        }
    }

    fun nextTesbihatStep() {
        val nextIndex = _currentTesbihatStepIndex.value + 1
        if (nextIndex < _activeTesbihatSteps.value.size) {
            _currentTesbihatStepIndex.value = nextIndex
            _currentTesbihatCount.value = 0
            persistStep(nextIndex, 0)
        }
    }

    fun previousTesbihatStep() {
        val prevIndex = _currentTesbihatStepIndex.value - 1
        if (prevIndex >= 0) {
            _currentTesbihatStepIndex.value = prevIndex
            _currentTesbihatCount.value = 0
            persistStep(prevIndex, 0)
        }
    }

    fun incrementTesbihat(onTargetReached: () -> Unit) {
        val currentStep = _activeTesbihatSteps.value.getOrNull(_currentTesbihatStepIndex.value) ?: return
        if (currentStep.type != StepType.COUNTER) return

        val newCount = _currentTesbihatCount.value + 1
        if (newCount <= currentStep.targetCount) {
            _currentTesbihatCount.value = newCount
            persistStep(_currentTesbihatStepIndex.value, newCount)
            if (newCount == currentStep.targetCount) {
                onTargetReached()
                viewModelScope.launch {
                    kotlinx.coroutines.delay(250)
                    nextTesbihatStep()
                }
            }
        }
    }

    fun resetTesbihat() {
        _currentTesbihatStepIndex.value = 0
        _currentTesbihatCount.value = 0
        persistStep(0, 0)
    }

    fun resetCurrentTesbihatStep() {
        _currentTesbihatCount.value = 0
        persistStep(_currentTesbihatStepIndex.value, 0)
    }
}
