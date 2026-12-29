package co.gorkem.namaz.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.gorkem.namaz.data.local.datastore.UserPreferences
import co.gorkem.namaz.data.local.datastore.UserPreferencesRepository
import co.gorkem.namaz.data.local.datastore.activeDataSource
import co.gorkem.namaz.data.local.datastore.getLocationInfo
import co.gorkem.namaz.data.local.room.NamazDatabase
import co.gorkem.namaz.domain.model.NetworkResult
import co.gorkem.namaz.data.repository.PrayerTimeRepositoryImpl
import co.gorkem.namaz.domain.model.LocationInfo
import co.gorkem.namaz.domain.model.PrayerTime
import co.gorkem.namaz.domain.model.SpecialDay
import co.gorkem.namaz.domain.usecase.GetNextPrayerUseCase
import co.gorkem.namaz.domain.usecase.GetPrayerTimesUseCase
import co.gorkem.namaz.domain.usecase.GetPrayerDashboardUseCase
import co.gorkem.namaz.domain.usecase.GetRamadanCountersUseCase
import co.gorkem.namaz.domain.usecase.GetSpecialDayUseCase
import co.gorkem.namaz.domain.usecase.PrayerDashboardData
import co.gorkem.namaz.domain.usecase.RamadanCounters
import co.gorkem.namaz.service.GeocoderHelper
import co.gorkem.namaz.service.LocationTracker
import co.gorkem.namaz.service.PrayerNotificationScheduler
import co.gorkem.namaz.service.LocationSyncWorker
import co.gorkem.namaz.service.NamazWidgetUpdater
import co.gorkem.namaz.service.WearKerahatInfo
import co.gorkem.namaz.service.WearNextPrayer
import co.gorkem.namaz.service.WearPrayerData
import co.gorkem.namaz.service.WearPrayerItem
import co.gorkem.namaz.service.WearSyncManager
import co.gorkem.namaz.service.NotificationHelper
import co.gorkem.namaz.util.DateTimeUtils
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import co.gorkem.namaz.util.NotificationPermissionHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getPrayerTimesUseCase: GetPrayerTimesUseCase,
    private val getNextPrayerUseCase: GetNextPrayerUseCase,
    private val getPrayerDashboardUseCase: GetPrayerDashboardUseCase,
    private val getRamadanCountersUseCase: GetRamadanCountersUseCase,
    private val getSpecialDayUseCase: GetSpecialDayUseCase,
    private val locationTracker: LocationTracker,
    private val geocoderHelper: GeocoderHelper,
    private val notificationScheduler: PrayerNotificationScheduler,
    private val wearSyncManager: WearSyncManager,
    private val preferencesRepository: UserPreferencesRepository,
    private val prayerTimeRepo: PrayerTimeRepositoryImpl,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val uiPrefs = context.getSharedPreferences("ui_prefs", Context.MODE_PRIVATE)

    private val _prayerTimes = MutableStateFlow<List<PrayerTime>>(emptyList())
    val prayerTimes: StateFlow<List<PrayerTime>> = _prayerTimes.asStateFlow()

    private val _nextPrayer = MutableStateFlow<GetNextPrayerUseCase.NextPrayerInfo?>(null)
    val nextPrayer: StateFlow<GetNextPrayerUseCase.NextPrayerInfo?> = _nextPrayer.asStateFlow()

    private val _dashboardData = MutableStateFlow<PrayerDashboardData?>(null)
    val dashboardData: StateFlow<PrayerDashboardData?> = _dashboardData.asStateFlow()

    private val _ramadanCounters = MutableStateFlow<RamadanCounters?>(null)
    val ramadanCounters: StateFlow<RamadanCounters?> = _ramadanCounters.asStateFlow()

    private val _specialDay = MutableStateFlow<SpecialDay?>(null)
    val specialDay: StateFlow<SpecialDay?> = _specialDay.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _locationInfo = MutableStateFlow(LocationInfo.DEFAULT)
    val locationInfo: StateFlow<LocationInfo> = _locationInfo.asStateFlow()

    private val _needsLocationPermission = MutableStateFlow(false)
    val needsLocationPermission: StateFlow<Boolean> = _needsLocationPermission.asStateFlow()

    private val _needsBackgroundLocationPermission = MutableStateFlow(false)
    val needsBackgroundLocationPermission: StateFlow<Boolean> = _needsBackgroundLocationPermission.asStateFlow()

    private val _isDefaultLocation = MutableStateFlow(false)
    val isDefaultLocation: StateFlow<Boolean> = _isDefaultLocation.asStateFlow()

    private val _shouldPromptNotifications = MutableStateFlow(false)
    val shouldPromptNotifications: StateFlow<Boolean> = _shouldPromptNotifications.asStateFlow()

    private val _dataSource = MutableStateFlow(0)
    val dataSource: StateFlow<Int> = _dataSource.asStateFlow()

    private val _iqamahEnabled = MutableStateFlow(false)
    val iqamahEnabled: StateFlow<Boolean> = _iqamahEnabled.asStateFlow()

    private val _iqamahMinutes = MutableStateFlow(10)
    val iqamahMinutes: StateFlow<Int> = _iqamahMinutes.asStateFlow()

    private val _hijriOffsetDays = MutableStateFlow(0)
    val hijriOffsetDays: StateFlow<Int> = _hijriOffsetDays.asStateFlow()

    private val _hijriChangeAtMaghrib = MutableStateFlow(true)
    val hijriChangeAtMaghrib: StateFlow<Boolean> = _hijriChangeAtMaghrib.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _lastUpdatedMillis = MutableStateFlow<Long?>(
        uiPrefs.getLong("last_updated_millis", 0L).takeIf { it > 0L }
    )
    val lastUpdatedMillis: StateFlow<Long?> = _lastUpdatedMillis.asStateFlow()

    private fun isBackgroundPromptDismissed(): Boolean = uiPrefs.getBoolean("bg_location_prompt_dismissed", false)

    private var currentPreferences = UserPreferences()
    private var todayPrayerTime: PrayerTime? = null
    private var dashboardRefreshJob: Job? = null
    private var prayerTimesJob: Job? = null
    private var lastDashboardDate: LocalDate? = null
    private var lastOngoingKey: String? = null

    init {
        viewModelScope.launch {
            var lastReloadKey: String? = null
            var lastTheme: Int = -1
            var lastNotificationsEnabled: Boolean? = null
            var lastNotificationMinutesBefore: Int? = null
            var lastExtrasKey: String? = null
            preferencesRepository.preferences.collect { prefs ->
                // Silently align toggle with system permission if previously requested and enabled, but now system permission is denied
                if (prefs.notificationsEnabled && prefs.notificationPermissionRequested &&
                    !NotificationPermissionHelper.checkNotificationPermission(context)) {
                    preferencesRepository.setNotificationsEnabled(false)
                    return@collect
                }

                val extrasKey = "${prefs.iqamahEnabled}|${prefs.iqamahMinutes}|${prefs.prayerAlertModes}|${prefs.prayerSilenceEnabled}|${prefs.prayerSilenceMinutesBefore}|${prefs.prayerSilenceDurationMinutes}"
                val notificationsEnabledChanged = lastNotificationsEnabled != null && prefs.notificationsEnabled != lastNotificationsEnabled
                val notificationMinutesBeforeChanged = lastNotificationMinutesBefore != null && prefs.notificationMinutesBefore != lastNotificationMinutesBefore
                val extrasChanged = lastExtrasKey != null && extrasKey != lastExtrasKey
                val themeChanged = lastTheme != -1 && prefs.appTheme != lastTheme

                currentPreferences = prefs
                _dataSource.value = prefs.activeDataSource
                _iqamahEnabled.value = prefs.iqamahEnabled
                _iqamahMinutes.value = prefs.iqamahMinutes
                _hijriOffsetDays.value = prefs.hijriOffsetDays
                _hijriChangeAtMaghrib.value = prefs.hijriChangeAtMaghrib
                updateOngoingNotification(prefs)
                _shouldPromptNotifications.value = !prefs.notificationsEnabled &&
                    !uiPrefs.getBoolean("notification_prompt_dismissed", false)
                lastNotificationsEnabled = prefs.notificationsEnabled
                lastNotificationMinutesBefore = prefs.notificationMinutesBefore
                lastExtrasKey = extrasKey
                lastTheme = prefs.appTheme

                val cityKey = if (prefs.manualCityName.isNotEmpty()) {
                    "manual:${prefs.manualDistrictId},${prefs.manualCityName}"
                } else {
                    "auto:${prefs.lastAutoDistrictId},${prefs.lastAutoCityName}"
                }
                val reloadKey = "$cityKey|${prefs.activeDataSource}|${prefs.calculationMethod}|${prefs.school}|${prefs.language}"
                val reloadChanged = reloadKey != lastReloadKey

                if (themeChanged || reloadChanged) {
                    NamazWidgetUpdater.update(context)
                }

                if (reloadChanged) {
                    lastReloadKey = reloadKey
                    if (prefs.manualCityName.isNotEmpty()) {
                        _needsLocationPermission.value = false
                        _needsBackgroundLocationPermission.value = false
                        loadPrayerTimes(prefs.getLocationInfo())
                    } else if (locationTracker.hasLocationPermission()) {
                        _needsLocationPermission.value = false
                        _needsBackgroundLocationPermission.value = !locationTracker.hasBackgroundLocationPermission() && !isBackgroundPromptDismissed()
                        val info = prefs.getLocationInfo()
                        if (info.cityName.isEmpty()) {
                            loadWithCurrentLocation()
                        } else {
                            loadPrayerTimes(info)
                            LocationSyncWorker.executeNow(context)
                        }
                    } else {
                        _needsLocationPermission.value = false
                        _needsBackgroundLocationPermission.value = false
                        loadPrayerTimes(LocationInfo.DEFAULT)
                    }
                } else if (themeChanged) {
                    if (_prayerTimes.value.isNotEmpty()) {
                        syncToWear(_prayerTimes.value, _locationInfo.value)
                    }
                } else if (notificationsEnabledChanged || notificationMinutesBeforeChanged || extrasChanged) {
                    if (_prayerTimes.value.isNotEmpty()) {
                        scheduleNotifications(_prayerTimes.value, _locationInfo.value)
                    }
                }
            }
        }
    }

    fun onLocationPermissionGranted() {
        _needsLocationPermission.value = false
        _needsBackgroundLocationPermission.value = !locationTracker.hasBackgroundLocationPermission() && !isBackgroundPromptDismissed()
        locationTracker.registerPassiveLocationListener()
        loadWithCurrentLocation()
    }

    fun onLocationPermissionDenied() {
        _needsLocationPermission.value = false
        _needsBackgroundLocationPermission.value = false
        loadPrayerTimes(LocationInfo.DEFAULT)
    }

    fun useMyLocation() {
        if (locationTracker.hasLocationPermission()) {
            _needsBackgroundLocationPermission.value = !locationTracker.hasBackgroundLocationPermission() && !isBackgroundPromptDismissed()
            viewModelScope.launch {
                preferencesRepository.clearManualCity()
                loadWithCurrentLocation()
            }
        } else {
            _needsLocationPermission.value = true
        }
    }

    fun retry() {
        loadPrayerTimes(_locationInfo.value)
    }

    fun refresh() {
        if (_isRefreshing.value || _dataSource.value == NamazDatabase.LOCAL_CALCULATION_DATA_SOURCE) return
        val location = _locationInfo.value
        val zone = DateTimeUtils.zoneIdOrDefault(location.timezone)
        val today = LocalDate.now(zone)
        viewModelScope.launch {
            _isRefreshing.value = true
            val startTime = System.currentTimeMillis()
            try {
                getPrayerTimesUseCase(
                    location = location,
                    month = today.monthValue,
                    year = today.year,
                    method = currentPreferences.calculationMethod,
                    school = currentPreferences.school,
                    forceRefresh = true
                ).collect { result ->
                    when (result) {
                        is NetworkResult.Loading -> Unit
                        is NetworkResult.Success -> {
                            _error.value = null
                            applyPrayerTimesSuccess(result.data, location)
                        }
                        is NetworkResult.Error -> {
                            _error.value = result.message
                        }
                    }
                }
            } finally {
                val elapsed = System.currentTimeMillis() - startTime
                delay((550L - elapsed).coerceAtLeast(0L))
                _isRefreshing.value = false
            }
        }
    }

    fun dismissNotificationPrompt() {
        uiPrefs.edit().putBoolean("notification_prompt_dismissed", true).apply()
        _shouldPromptNotifications.value = false
    }

    fun dismissBackgroundLocationPermission() {
        uiPrefs.edit().putBoolean("bg_location_prompt_dismissed", true).apply()
        _needsBackgroundLocationPermission.value = false
    }

    fun onBackgroundLocationPermissionResult(granted: Boolean) {
        _needsBackgroundLocationPermission.value = !granted
        if (granted) {
            locationTracker.registerPassiveLocationListener()
        }
    }

    private fun loadWithCurrentLocation() {
        if (_prayerTimes.value.isEmpty()) _isLoading.value = true
        viewModelScope.launch {
            try {
                val location = locationTracker.getCurrentLocation()
                if (location != null) {
                    val info = geocoderHelper.getLocationInfo(
                        latitude = location.latitude,
                        longitude = location.longitude
                    )
                    val districtId = if (info.districtName.isNotEmpty() || info.cityName.isNotEmpty()) {
                        prayerTimeRepo.findDistrictId(info.cityName, info.districtName)
                    } else {
                        null
                    }
                    loadPrayerTimes(info.copy(districtId = districtId ?: ""))
                } else {
                    loadPrayerTimes(LocationInfo.DEFAULT)
                }
            } catch (e: Exception) {
                loadPrayerTimes(LocationInfo.DEFAULT)
            }
        }
    }

    fun loadPrayerTimes(location: LocationInfo) {
        prayerTimesJob?.cancel()
        _locationInfo.value = location
        _isDefaultLocation.value = location.cityName == LocationInfo.DEFAULT.cityName &&
            location.latitude == LocationInfo.DEFAULT.latitude &&
            location.longitude == LocationInfo.DEFAULT.longitude
        _prayerTimes.value = emptyList()
        _error.value = null
        _nextPrayer.value = null
        _dashboardData.value = null
        _ramadanCounters.value = null
        _specialDay.value = null
        val loadZone = DateTimeUtils.zoneIdOrDefault(location.timezone)
        val today = LocalDate.now(loadZone)
        val todayKey = today.format(DateTimeUtils.DATE_FORMATTER)

        prayerTimesJob = viewModelScope.launch {
            getPrayerTimesUseCase(
                location = location,
                month = today.monthValue,
                year = today.year,
                method = currentPreferences.calculationMethod,
                school = currentPreferences.school
            ).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> _isLoading.value = true
                    is NetworkResult.Success -> {
                        _isLoading.value = false
                        _error.value = null
                        applyPrayerTimesSuccess(result.data, location)
                    }
                    is NetworkResult.Error -> {
                        _isLoading.value = false
                        _error.value = result.message
                    }
                }
            }
        }
    }

    private fun applyPrayerTimesSuccess(prayerTimes: List<PrayerTime>, location: LocationInfo) {
        _prayerTimes.value = prayerTimes
        val resolvedTimezone = prayerTimes.firstOrNull()?.timezone
            ?.takeIf { it.isNotBlank() } ?: location.timezone
        val resolvedZone = DateTimeUtils.zoneIdOrDefault(resolvedTimezone)
        val resolvedToday = LocalDate.now(resolvedZone)
        val resolvedTodayKey = resolvedToday.format(DateTimeUtils.DATE_FORMATTER)
        val todayData = prayerTimes.find {
            it.date == resolvedTodayKey
        }
        if (todayData != null) {
            lastDashboardDate = resolvedToday
            todayPrayerTime = todayData
            _nextPrayer.value = getNextPrayerUseCase(
                todayData,
                now = LocalTime.now(resolvedZone),
                today = resolvedToday,
                zone = resolvedZone
            )
            updateOngoingNotification()
            refreshDashboard()
            startDashboardRefresh()
            NamazWidgetUpdater.update(context)
        }
        if (prayerTimes.isNotEmpty()) {
            val now = System.currentTimeMillis()
            _lastUpdatedMillis.value = now
            uiPrefs.edit().putLong("last_updated_millis", now).apply()
            val resolvedTimezoneForSave = prayerTimes.first().timezone
            if (currentPreferences.manualCityName.isNotEmpty()) {
                if (currentPreferences.manualTimezone != resolvedTimezoneForSave) {
                    viewModelScope.launch {
                        preferencesRepository.updateManualTimezone(resolvedTimezoneForSave)
                    }
                }
            } else {
                viewModelScope.launch {
                    preferencesRepository.setLastAutoLocation(
                        name = location.cityName,
                        districtName = location.districtName,
                        latitude = location.latitude,
                        longitude = location.longitude,
                        districtId = location.districtId,
                        timezone = resolvedTimezoneForSave
                    )
                }
            }
        }
        scheduleNotifications(prayerTimes, location)
        syncToWear(prayerTimes, location)
    }

    fun refreshDashboardImmediately() {
        refreshDashboard()
    }

    private fun refreshDashboard() {
        val zone = DateTimeUtils.zoneIdOrDefault(todayPrayerTime?.timezone ?: _locationInfo.value.timezone)
        val todayDate = LocalDate.now(zone)
        val todayKey = todayDate.format(DateTimeUtils.DATE_FORMATTER)
        val today = _prayerTimes.value.find { it.date == todayKey }
        if (today == null) {
            if (lastDashboardDate != todayDate) {
                lastDashboardDate = todayDate
                loadPrayerTimes(_locationInfo.value)
            }
            return
        }
        lastDashboardDate = todayDate
        todayPrayerTime = today
        val now = LocalTime.now(zone)

        _nextPrayer.value = getNextPrayerUseCase(today, now = now, today = todayDate, zone = zone)
        updateOngoingNotification()

        val tomorrowKey = todayDate.plusDays(1).format(DateTimeUtils.DATE_FORMATTER)
        val tomorrow = _prayerTimes.value.find { it.date == tomorrowKey }
        _dashboardData.value = getPrayerDashboardUseCase.execute(today, tomorrow, now = now, zone = zone)
        _ramadanCounters.value = getRamadanCountersUseCase(
            today,
            now = now,
            tomorrowPrayerTimes = tomorrow,
            today = todayDate,
            zone = zone
        )
        _specialDay.value = getSpecialDayUseCase(todayDate)
    }

    private fun updateOngoingNotification(prefs: UserPreferences = currentPreferences) {
        if (!prefs.ongoingNotificationEnabled) {
            if (lastOngoingKey != null) {
                lastOngoingKey = null
                NotificationHelper.cancelOngoingNotification(context)
            }
            return
        }
        val np = _nextPrayer.value ?: return
        val key = "${np.prayerName.name}|${np.targetPrayerTimeInMillis}|${_locationInfo.value.formattedName}"
        if (key == lastOngoingKey) return
        lastOngoingKey = key
        NotificationHelper.showOngoingPrayerNotification(
            context = context,
            prayerName = np.prayerName,
            prayerTime = np.prayerTime,
            targetTimeMillis = np.targetPrayerTimeInMillis,
            cityName = _locationInfo.value.formattedName
        )
    }

    private fun startDashboardRefresh() {
        dashboardRefreshJob?.cancel()
        dashboardRefreshJob = viewModelScope.launch {
            while (isActive) {
                delay(30_000L)
                val zone = DateTimeUtils.zoneIdOrDefault(todayPrayerTime?.timezone ?: _locationInfo.value.timezone)
                val nowDate = LocalDate.now(zone)
                if (lastDashboardDate != null && lastDashboardDate != nowDate) {
                    lastDashboardDate = nowDate
                    loadPrayerTimes(_locationInfo.value)
                    break
                }
                refreshDashboard()
            }
        }
    }

    private fun scheduleNotifications(prayerTimes: List<PrayerTime>, location: LocationInfo) {
        notificationScheduler.cancelAllNotifications()
        val prefs = currentPreferences
        if (!prefs.notificationsEnabled && !prefs.iqamahEnabled && !prefs.prayerSilenceEnabled) return

        notificationScheduler.schedulePrayerNotifications(
            prayerTimes = prayerTimes,
            minutesBefore = prefs.notificationMinutesBefore,
            cityName = location.cityName,
            iqamahEnabled = prefs.iqamahEnabled,
            iqamahMinutes = prefs.iqamahMinutes,
            silenceEnabled = prefs.prayerSilenceEnabled,
            silenceMinutesBefore = prefs.prayerSilenceMinutesBefore,
            silenceDurationMinutes = prefs.prayerSilenceDurationMinutes
        )
    }

    private fun syncToWear(prayerTimes: List<PrayerTime>, location: LocationInfo) {
        val zone = DateTimeUtils.zoneIdOrDefault(location.timezone)
        val today = LocalDate.now(zone)
        val todayData = prayerTimes.find { it.date == today.format(DateTimeUtils.DATE_FORMATTER) } ?: return

        viewModelScope.launch {
            val wearData = WearSyncManager.createWearPrayerData(
                todayData = todayData,
                location = location,
                themeId = currentPreferences.appTheme,
                dataSource = currentPreferences.activeDataSource,
                nextPrayerInfo = _nextPrayer.value,
                kerahatInfo = dashboardData.value?.kerahatInfo,
                method = currentPreferences.calculationMethod,
                school = currentPreferences.school
            )
            wearSyncManager.syncPrayerData(wearData)
        }
    }
}
