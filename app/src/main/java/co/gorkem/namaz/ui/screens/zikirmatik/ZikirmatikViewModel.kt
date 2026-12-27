package co.gorkem.namaz.ui.screens.zikirmatik

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.gorkem.namaz.R
import co.gorkem.namaz.domain.model.Zikir
import co.gorkem.namaz.domain.usecase.GetNamazTesbihatiUseCase
import co.gorkem.namaz.domain.usecase.GetZikirsUseCase
import co.gorkem.namaz.domain.usecase.ManageZikirUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private val Context.zikirmatikDataStore by preferencesDataStore(name = "zikirmatik_prefs")

@HiltViewModel
class ZikirmatikViewModel @Inject constructor(
    private val getZikirsUseCase: GetZikirsUseCase,
    private val getNamazTesbihatiUseCase: GetNamazTesbihatiUseCase,
    private val manageZikirUseCase: ManageZikirUseCase,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val localizedContext = co.gorkem.namaz.LocaleManager.applyLocale(context)

    private val KEY_SCREEN_MODE = intPreferencesKey("screen_mode")
    private val KEY_TESBIHAT_MODE = intPreferencesKey("tesbihat_mode")
    private val KEY_PRAYER_TIME = intPreferencesKey("prayer_time")
    private val KEY_STEP_INDEX = intPreferencesKey("step_index")
    private val KEY_STEP_COUNT = intPreferencesKey("step_count")
    private val KEY_ZIKIR_ID = intPreferencesKey("zikir_id")

    private val _screenMode = MutableStateFlow(0)
    val screenMode: StateFlow<Int> = _screenMode.asStateFlow()
    private var savedZikirId: Int = -1

    private val _zikirs = MutableStateFlow<List<Zikir>>(emptyList())
    val zikirs: StateFlow<List<Zikir>> = _zikirs.asStateFlow()

    private val _currentZikir = MutableStateFlow<Zikir?>(null)
    val currentZikir: StateFlow<Zikir?> = _currentZikir.asStateFlow()

    private val _namazTesbihati = MutableStateFlow<Zikir?>(null)

    val namazTesbihatPhases = listOf(
        localizedContext.getString(R.string.zikir_subhanallah),
        localizedContext.getString(R.string.zikir_elhamdulillah),
        localizedContext.getString(R.string.zikir_allahu_ekber)
    )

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
            }
        }
        viewModelScope.launch {
            getZikirsUseCase().collect { list ->
                _zikirs.value = list
                if (_currentZikir.value == null && list.isNotEmpty()) {
                    _currentZikir.value = list.firstOrNull { it.id == savedZikirId }
                        ?: list.firstOrNull { it.isNamazTesbihati }
                        ?: list.first()
                } else if (_currentZikir.value != null) {
                    val updated = list.find { it.id == _currentZikir.value?.id }
                    if (updated != null) {
                        _currentZikir.value = updated
                    }
                }
            }
        }

        viewModelScope.launch {
            getNamazTesbihatiUseCase().collect { tesbihat ->
                _namazTesbihati.value = tesbihat
                if (tesbihat == null) {
                    // Initialize Namaz Tesbihati if it doesn't exist
                    manageZikirUseCase.addZikir(
                        title = localizedContext.getString(R.string.zikir_namaz_tesbihati),
                        targetCount = 33,
                        isNamazTesbihati = true
                    )
                    // Pre-populate popular default zikirs
                    manageZikirUseCase.addZikir(title = localizedContext.getString(R.string.zikir_subhanallah), targetCount = 33, isNamazTesbihati = false)
                    manageZikirUseCase.addZikir(title = localizedContext.getString(R.string.zikir_elhamdulillah), targetCount = 33, isNamazTesbihati = false)
                    manageZikirUseCase.addZikir(title = localizedContext.getString(R.string.zikir_allahu_ekber), targetCount = 33, isNamazTesbihati = false)
                    manageZikirUseCase.addZikir(title = localizedContext.getString(R.string.zikir_estagfirullah), targetCount = 99, isNamazTesbihati = false)
                    manageZikirUseCase.addZikir(title = localizedContext.getString(R.string.zikir_kelime_i_tevhid), targetCount = 99, isNamazTesbihati = false)
                    manageZikirUseCase.addZikir(title = localizedContext.getString(R.string.zikir_salavat), targetCount = 0, isNamazTesbihati = false)
                }
            }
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

    fun selectZikir(zikir: Zikir) {
        _currentZikir.value = zikir
        savedZikirId = zikir.id
        viewModelScope.launch {
            context.zikirmatikDataStore.edit { it[KEY_ZIKIR_ID] = zikir.id }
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
        val zikir = _currentZikir.value ?: return
        if (!zikir.isNamazTesbihati) {
            val optimistic = zikir.copy(currentCount = zikir.currentCount + 1)
            _currentZikir.value = optimistic
            viewModelScope.launch {
                manageZikirUseCase.incrementZikir(zikir.id)
            }
            return
        }
        var newCount = zikir.currentCount + 1
        var newPhase = zikir.currentPhase

        if (newCount > 33) {
            if (newPhase < 2) {
                newPhase += 1
                newCount = 1
            } else {
                newCount = 33
            }
        }

        viewModelScope.launch {
            manageZikirUseCase.updateCount(zikir.id, newCount, newPhase)
        }
    }

    fun reset() {
        val zikir = _currentZikir.value ?: return
        viewModelScope.launch {
            manageZikirUseCase.resetZikir(zikir.id)
        }
    }

    fun addCustomZikir(title: String, targetCount: Int) {
        viewModelScope.launch {
            manageZikirUseCase.addZikir(title, targetCount, false)
        }
    }
    
    fun deleteCustomZikir(zikir: Zikir) {
        viewModelScope.launch {
            manageZikirUseCase.deleteZikir(zikir)
            if (_currentZikir.value?.id == zikir.id) {
                _currentZikir.value = _zikirs.value.firstOrNull {
                    !it.isNamazTesbihati && it.id != zikir.id
                } ?: _namazTesbihati.value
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
