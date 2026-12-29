package co.gorkem.namaz.ui.screens.onboarding

import android.app.AlarmManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.gorkem.namaz.data.local.datastore.UserPreferencesRepository
import co.gorkem.namaz.data.repository.PrayerTimeRepositoryImpl
import co.gorkem.namaz.service.GeocoderHelper
import co.gorkem.namaz.service.LocationTracker
import co.gorkem.namaz.util.NotificationPermissionHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OnboardingUiState(
    val hasLocationPermission: Boolean = false,
    val isDetectingLocation: Boolean = false,
    val locationDenied: Boolean = false,
    val selectedCityDisplay: String = "",
    val hasNotificationPermission: Boolean = false,
    val notificationDenied: Boolean = false,
    val notificationsEnabled: Boolean = false,
    val notificationMinutesBefore: Int = 15,
    val prayerVoiceEnabled: Boolean = false,
    val fullScreenAlarmEnabled: Boolean = true,
    val hasExactAlarmPermission: Boolean = true,
    val isBatteryUnrestricted: Boolean = false
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val locationTracker: LocationTracker,
    private val geocoderHelper: GeocoderHelper,
    private val prayerTimeRepo: PrayerTimeRepositoryImpl,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(readInitialState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                val cityDisplay = when {
                    prefs.manualCityName.isNotEmpty() -> {
                        if (prefs.manualDistrictName.isNotEmpty() && prefs.manualDistrictName != prefs.manualCityName) {
                            "${prefs.manualDistrictName}, ${prefs.manualCityName}"
                        } else {
                            prefs.manualCityName
                        }
                    }
                    prefs.lastAutoCityName.isNotEmpty() -> {
                        if (prefs.lastAutoDistrictName.isNotEmpty() && prefs.lastAutoDistrictName != prefs.lastAutoCityName) {
                            "${prefs.lastAutoDistrictName}, ${prefs.lastAutoCityName}"
                        } else {
                            prefs.lastAutoCityName
                        }
                    }
                    else -> ""
                }
                _uiState.update { current ->
                    current.copy(
                        selectedCityDisplay = cityDisplay,
                        notificationsEnabled = prefs.notificationsEnabled,
                        notificationMinutesBefore = prefs.notificationMinutesBefore,
                        prayerVoiceEnabled = prefs.prayerVoiceEnabled,
                        fullScreenAlarmEnabled = prefs.fullScreenAlarmEnabled
                    )
                }
            }
        }
    }

    private fun readInitialState(): OnboardingUiState {
        return OnboardingUiState(
            hasLocationPermission = locationTracker.hasLocationPermission(),
            hasNotificationPermission = NotificationPermissionHelper.checkNotificationPermission(context),
            hasExactAlarmPermission = checkExactAlarmPermission(),
            isBatteryUnrestricted = checkBatteryUnrestricted()
        )
    }

    fun refreshPermissionStates() {
        val hasNotif = NotificationPermissionHelper.checkNotificationPermission(context)
        val hasLoc = locationTracker.hasLocationPermission()
        _uiState.update { current ->
            current.copy(
                hasLocationPermission = hasLoc,
                locationDenied = if (hasLoc) false else current.locationDenied,
                hasNotificationPermission = hasNotif,
                notificationDenied = if (hasNotif) false else current.notificationDenied,
                hasExactAlarmPermission = checkExactAlarmPermission(),
                isBatteryUnrestricted = checkBatteryUnrestricted()
            )
        }
        if (hasNotif && !_uiState.value.notificationsEnabled) {
            viewModelScope.launch {
                preferencesRepository.setNotificationsEnabled(true)
            }
        }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        _uiState.update {
            it.copy(
                hasLocationPermission = granted,
                locationDenied = !granted
            )
        }
        if (granted) {
            locationTracker.registerPassiveLocationListener()
            detectAndSaveCurrentLocation()
        }
    }

    fun detectAndSaveCurrentLocation() {
        if (!locationTracker.hasLocationPermission()) return
        _uiState.update { it.copy(isDetectingLocation = true, locationDenied = false) }
        viewModelScope.launch {
            try {
                preferencesRepository.clearManualCity()
                val location = locationTracker.getCurrentLocation()
                if (location != null) {
                    val info = geocoderHelper.getLocationInfo(
                        latitude = location.latitude,
                        longitude = location.longitude
                    )
                    val districtId = if (info.districtName.isNotEmpty() || info.cityName.isNotEmpty()) {
                        prayerTimeRepo.findDistrictId(info.cityName, info.districtName) ?: ""
                    } else {
                        ""
                    }
                    preferencesRepository.setLastAutoLocation(
                        name = info.cityName,
                        districtName = info.districtName,
                        latitude = info.latitude,
                        longitude = info.longitude,
                        districtId = districtId,
                        timezone = info.timezone
                    )
                }
            } catch (_: Exception) {
                // Keep UI responsive even if GPS fix times out; user can pick city manually or continue.
            } finally {
                _uiState.update { it.copy(isDetectingLocation = false) }
            }
        }
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        _uiState.update {
            it.copy(
                hasNotificationPermission = granted,
                notificationDenied = !granted
            )
        }
        viewModelScope.launch {
            preferencesRepository.setNotificationPermissionRequested(true)
            preferencesRepository.setNotificationsEnabled(granted)
        }
    }

    fun enableNotificationsDirectly() {
        viewModelScope.launch {
            preferencesRepository.setNotificationPermissionRequested(true)
            preferencesRepository.setNotificationsEnabled(true)
        }
    }

    fun setNotificationMinutesBefore(minutes: Int) {
        viewModelScope.launch {
            preferencesRepository.setNotificationMinutesBefore(minutes)
        }
    }

    fun setPrayerVoiceEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setPrayerVoiceEnabled(enabled)
        }
    }

    fun setFullScreenAlarmEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setFullScreenAlarmEnabled(enabled)
        }
    }

    fun completeOnboarding(onCompleted: () -> Unit) {
        viewModelScope.launch {
            // If system notification permission is already granted (e.g. Android <13 or granted during onboarding),
            // make sure notifications are not accidentally left off if the user didn't deny them.
            if (NotificationPermissionHelper.checkNotificationPermission(context) &&
                !_uiState.value.notificationDenied &&
                !_uiState.value.notificationsEnabled
            ) {
                preferencesRepository.setNotificationsEnabled(true)
            }
            preferencesRepository.setOnboardingCompleted(true)
            onCompleted()
        }
    }

    private fun checkExactAlarmPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            alarmManager?.canScheduleExactAlarms() ?: false
        } else {
            true
        }
    }

    private fun checkBatteryUnrestricted(): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        return powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true
    }
}
