package co.gorkem.namaz.ui.screens.qibla

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.gorkem.namaz.R
import co.gorkem.namaz.data.local.datastore.UserPreferencesRepository
import co.gorkem.namaz.data.local.datastore.getLocationInfo
import co.gorkem.namaz.domain.model.LocationInfo
import co.gorkem.namaz.domain.usecase.QiblaUseCase
import co.gorkem.namaz.core.QiblaSolar
import co.gorkem.namaz.ui.state.SolarQiblaGuidance
import co.gorkem.namaz.service.LocationTracker
import co.gorkem.namaz.service.QiblaSensorManager
import co.gorkem.namaz.ui.state.QiblaUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.abs
import java.time.ZoneId
import java.time.ZonedDateTime

@HiltViewModel
class QiblaViewModel @Inject constructor(
    private val qiblaUseCase: QiblaUseCase,
    private val sensorManager: QiblaSensorManager,
    private val locationTracker: LocationTracker,
    private val preferencesRepository: UserPreferencesRepository,
    @param:ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow<QiblaUiState>(QiblaUiState.Loading)
    val uiState: StateFlow<QiblaUiState> = _uiState.asStateFlow()

    private var qiblaDirection: co.gorkem.namaz.domain.model.QiblaDirection? = null
    private var sensorJob: kotlinx.coroutines.Job? = null
    private var loadJob: kotlinx.coroutines.Job? = null
    private var lastLocation: LocationInfo? = null

    init {
        loadQibla()
        viewModelScope.launch {
            preferencesRepository.preferences
                .map { prefs ->
                    listOf(
                        prefs.manualCityName,
                        prefs.manualDistrictId,
                        prefs.manualLatitude.toString(),
                        prefs.manualLongitude.toString(),
                        prefs.lastAutoCityName,
                        prefs.lastAutoDistrictId
                    )
                }
                .distinctUntilChanged()
                .drop(1)
                .collect { loadQibla() }
        }
    }

    private fun loadQibla() {
        loadJob?.cancel()
        sensorJob?.cancel()
        sensorJob = null
        loadJob = viewModelScope.launch {
            _uiState.value = QiblaUiState.Loading

            val prefs = preferencesRepository.preferences.first()
            val info = if (prefs.manualCityName.isNotBlank()) {
                prefs.getLocationInfo()
            } else {
                val location = if (locationTracker.hasLocationPermission()) {
                    kotlinx.coroutines.withTimeoutOrNull(4_000L) {
                        locationTracker.getCurrentLocation()
                    }
                } else {
                    null
                }
                if (location != null) {
                    LocationInfo(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        timezone = ZoneId.systemDefault().id
                    )
                } else if (prefs.lastAutoCityName.isNotEmpty()) {
                    prefs.getLocationInfo()
                } else {
                    null
                }
            }

            if (info == null) {
                _uiState.value = QiblaUiState.LocationRequired
                return@launch
            }

            lastLocation = info
            qiblaDirection = qiblaUseCase(info.latitude, info.longitude)

            val solarGuidance = buildSolarGuidance(info, qiblaDirection!!.bearing)
            _uiState.value = QiblaUiState.StaticDirection(
                qiblaDirection = qiblaDirection!!,
                userLocation = info,
                solarGuidance = solarGuidance
            )
            if (sensorManager.hasMagnetometer()) {
                startCompassMode(info, solarGuidance)
            }
        }
    }

    private fun buildSolarGuidance(location: LocationInfo, qiblaBearing: Double): SolarQiblaGuidance? {
        return try {
            val zone = runCatching { ZoneId.of(location.timezone) }.getOrDefault(ZoneId.systemDefault())
            val now = ZonedDateTime.now(zone)
            val sun = QiblaSolar.sunPosition(now, location.latitude, location.longitude)
            SolarQiblaGuidance(
                sunAzimuthDeg = sun.azimuthDeg,
                sunAltitudeDeg = sun.altitudeDeg,
                shadowAzimuthDeg = sun.shadowAzimuthDeg,
                relativeTurnDeg = QiblaSolar.relativeTurnDegrees(sun.azimuthDeg, qiblaBearing),
                isDay = sun.isDay
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun startCompassMode(userLocation: LocationInfo, solarGuidance: SolarQiblaGuidance? = null) {
        sensorJob?.cancel()
        sensorJob = sensorManager.getOrientationEvents()
            .catch { e ->
                _uiState.value = QiblaUiState.Error(
                    message = e.localizedMessage ?: context.getString(R.string.home_unknown_error)
                )
            }
            .onEach { orientation ->
                when (orientation) {
                    is QiblaSensorManager.QiblaOrientation.MagnetometerUnavailable -> {
                        _uiState.value = QiblaUiState.StaticDirection(
                            qiblaDirection = qiblaDirection!!,
                            userLocation = userLocation,
                            solarGuidance = solarGuidance ?: buildSolarGuidance(userLocation, qiblaDirection!!.bearing)
                        )
                    }
                    is QiblaSensorManager.QiblaOrientation.Available -> {
                        val qibla = qiblaDirection ?: return@onEach
                        val delta = calculateAlignmentDelta(orientation.azimuth, qibla.bearing)
                        _uiState.value = QiblaUiState.CompassActive(
                            qiblaDirection = qibla,
                            userLocation = userLocation,
                            deviceAzimuth = orientation.azimuth,
                            pitch = orientation.pitch,
                            roll = orientation.roll,
                            alignmentDelta = delta,
                            sensorAccuracy = orientation.sensorAccuracy,
                            magneticFieldStrength = orientation.magneticFieldStrength,
                            isMagneticDistorted = orientation.isMagneticDistorted,
                            needsCalibration = orientation.needsCalibration,
                            solarGuidance = solarGuidance ?: buildSolarGuidance(userLocation, qibla.bearing)
                        )
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun calculateAlignmentDelta(deviceAzimuth: Double, qiblaBearing: Double): Double {
        var delta = abs(deviceAzimuth - qiblaBearing)
        if (delta > 180.0) delta = 360.0 - delta
        return delta
    }

    fun retry() {
        loadQibla()
    }

    fun pauseSensor() {
        sensorJob?.cancel()
        sensorJob = null
    }

    fun resumeSensor() {
        val loc = lastLocation ?: return
        if (sensorManager.hasMagnetometer() && (_uiState.value is QiblaUiState.CompassActive || _uiState.value is QiblaUiState.StaticDirection)) {
            val direction = qiblaDirection
            startCompassMode(loc, direction?.let { buildSolarGuidance(loc, it.bearing) })
        }
    }

    override fun onCleared() {
        sensorJob?.cancel()
        loadJob?.cancel()
        super.onCleared()
    }
}
