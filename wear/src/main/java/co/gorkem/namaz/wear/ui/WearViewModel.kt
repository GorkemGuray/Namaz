package co.gorkem.namaz.wear.ui

import android.annotation.SuppressLint
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.gorkem.namaz.wear.R
import co.gorkem.namaz.wear.data.WearDataLayerService
import co.gorkem.namaz.wear.data.WearKerahatInfo
import co.gorkem.namaz.wear.data.WearNextPrayer
import co.gorkem.namaz.wear.data.WearPrayerData
import co.gorkem.namaz.wear.data.WearPrayerItem
import co.gorkem.namaz.wear.data.WearPrayerRepository
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlin.coroutines.resume

enum class LocationSource { GPS, CACHE, DEFAULT }

data class ResolvedLocation(
    val latitude: Double,
    val longitude: Double,
    val cityName: String,
    val source: LocationSource,
    val districtId: String = WearPrayerRepository.DEFAULT_DISTRICT_ID
)

fun resolveStandaloneLocation(
    gpsLatitude: Double?,
    gpsLongitude: Double?,
    cachedLatitude: Double?,
    cachedLongitude: Double?,
    cachedCityName: String?,
    cachedDistrictId: String? = null,
    gpsDistrictId: String? = null
): ResolvedLocation {
    val districtId = when {
        !gpsDistrictId.isNullOrBlank() -> gpsDistrictId
        !cachedDistrictId.isNullOrBlank() -> cachedDistrictId
        else -> WearPrayerRepository.DEFAULT_DISTRICT_ID
    }

    if (gpsLatitude != null && gpsLongitude != null) {
        return ResolvedLocation(
            latitude = gpsLatitude,
            longitude = gpsLongitude,
            cityName = "Konumunuz",
            source = LocationSource.GPS,
            districtId = districtId
        )
    }

    if (cachedLatitude != null && cachedLongitude != null &&
        cachedLatitude != 0.0 && cachedLongitude != 0.0
    ) {
        val city = cachedCityName?.trim()?.takeIf { it.isNotEmpty() } ?: "Konumunuz"
        return ResolvedLocation(
            latitude = cachedLatitude,
            longitude = cachedLongitude,
            cityName = city,
            source = LocationSource.CACHE,
            districtId = districtId
        )
    }

    return ResolvedLocation(
        latitude = WearPrayerRepository.DEFAULT_LATITUDE,
        longitude = WearPrayerRepository.DEFAULT_LONGITUDE,
        cityName = "Konumunuz",
        source = LocationSource.DEFAULT,
        districtId = districtId
    )
}

@HiltViewModel
class WearViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dataLayerService: WearDataLayerService,
    private val prayerRepository: WearPrayerRepository
) : ViewModel() {

    private val _prayerItems = MutableStateFlow<List<WearPrayerItem>>(emptyList())
    val prayerItems: StateFlow<List<WearPrayerItem>> = _prayerItems.asStateFlow()

    private val _cityName = MutableStateFlow("")
    val cityName: StateFlow<String> = _cityName.asStateFlow()

    private val _nextPrayerInfo = MutableStateFlow<WearNextPrayer?>(null)
    val nextPrayerInfo = _nextPrayerInfo.asStateFlow()

    private val _kerahatInfo = MutableStateFlow<WearKerahatInfo?>(null)
    val kerahatInfo = _kerahatInfo.asStateFlow()

    private val _syncedAtMillis = MutableStateFlow(0L)
    val syncedAtMillis = _syncedAtMillis.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading = _isLoading.asStateFlow()

    private val _isPhoneSource = MutableStateFlow(false)
    val isPhoneSource = _isPhoneSource.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    private val _themeId = MutableStateFlow(0)
    val themeId = _themeId.asStateFlow()

    val qadaCounts: StateFlow<Map<String, Int>> = dataLayerService.qadaCounts

    fun updateQada(prayerName: String, delta: Int) {
        dataLayerService.sendQadaAction(prayerName, delta)
    }

    private var standaloneJob: Job? = null
    private var currentZone: ZoneId = ZoneId.systemDefault()

    private fun isFreshData(data: WearPrayerData): Boolean {
        val today = LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
        if (data.date.isNotEmpty() && data.date == today) return true
        return System.currentTimeMillis() - data.timestamp < co.gorkem.namaz.wear.tile.STALE_CACHE_MILLIS
    }

    init {
        dataLayerService.startListening()
        viewModelScope.launch {
            dataLayerService.prayerData.collect { data ->
                if (data != null) {
                    currentZone = co.gorkem.namaz.wear.safeZoneId(data.timezone)
                    _prayerItems.value = data.prayers
                    _cityName.value = data.cityName
                    val next = data.nextPrayer
                    val isNextValid = next != null && (next.targetTimeMillis == 0L || next.targetTimeMillis > System.currentTimeMillis())
                    _nextPrayerInfo.value = if (isNextValid) next else co.gorkem.namaz.wear.calculateNextPrayer(
                        data.prayers,
                        now = java.time.LocalTime.now(currentZone),
                        today = java.time.LocalDate.now(currentZone),
                        zone = currentZone
                    )
                    _kerahatInfo.value = data.kerahat
                    _syncedAtMillis.value = data.timestamp
                    _themeId.value = data.themeId
                    _isLoading.value = false
                    if (data.isStandalone) {
                        _isPhoneSource.value = false
                        _errorMessage.value = null
                    } else if (isFreshData(data)) {
                        _isPhoneSource.value = true
                        _errorMessage.value = null
                    } else {
                        _isPhoneSource.value = false
                        loadFromStandalone()
                    }
                }
            }
        }
        viewModelScope.launch {
            kotlinx.coroutines.delay(2000L)
            if (!_isPhoneSource.value) loadFromStandalone()
        }
    }

    fun refreshNextPrayer() {
        if (_prayerItems.value.isNotEmpty()) {
            _nextPrayerInfo.value = co.gorkem.namaz.wear.calculateNextPrayer(
                _prayerItems.value,
                now = java.time.LocalTime.now(currentZone),
                today = java.time.LocalDate.now(currentZone),
                zone = currentZone
            )
        }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        if (granted) {
            loadFromStandalone()
        }
    }

    @SuppressLint("MissingPermission")
    fun loadFromStandalone() {
        if (standaloneJob?.isActive == true) return
        standaloneJob = viewModelScope.launch {
            if (_isPhoneSource.value) return@launch
            _isLoading.value = _prayerItems.value.isEmpty()
            _errorMessage.value = null

            var gpsLatitude: Double? = null
            var gpsLongitude: Double? = null

            try {
                val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
                val cancellationTokenSource = CancellationTokenSource()
                val location: android.location.Location? = withTimeoutOrNull(5000L) {
                    suspendCancellableCoroutine { continuation ->
                        fusedLocationClient.getCurrentLocation(
                            Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                            cancellationTokenSource.token
                        ).addOnSuccessListener { loc ->
                            if (continuation.isActive) continuation.resume(loc)
                        }.addOnFailureListener {
                            if (continuation.isActive) continuation.resume(null)
                        }
                    }
                }
                if (location != null) {
                    gpsLatitude = location.latitude
                    gpsLongitude = location.longitude
                } else {
                    cancellationTokenSource.cancel()
                }
            } catch (e: SecurityException) {
            } catch (e: Exception) {
            }

            var gpsDistrictId: String? = null
            if (gpsLatitude != null && gpsLongitude != null) {
                try {
                    if (android.location.Geocoder.isPresent()) {
                        val districtName = withContext(Dispatchers.IO) {
                            val geocoder = android.location.Geocoder(context, java.util.Locale.getDefault())
                            @Suppress("DEPRECATION")
                            val addresses = geocoder.getFromLocation(gpsLatitude, gpsLongitude, 1)
                            val address = addresses?.firstOrNull()
                            address?.subAdminArea ?: address?.locality
                        }
                        if (!districtName.isNullOrBlank()) {
                            gpsDistrictId = prayerRepository.findDistrictId(districtName)
                        }
                    }
                } catch (_: Exception) {
                }
            }

            val cached = dataLayerService.getLatestPrayerData() ?: dataLayerService.prayerData.value
            val resolvedBase = resolveStandaloneLocation(
                gpsLatitude = gpsLatitude,
                gpsLongitude = gpsLongitude,
                cachedLatitude = cached?.latitude,
                cachedLongitude = cached?.longitude,
                cachedCityName = cached?.cityName,
                cachedDistrictId = cached?.districtId,
                gpsDistrictId = gpsDistrictId
            )
            val resolved = when {
                resolvedBase.source == LocationSource.DEFAULT ->
                    resolvedBase.copy(cityName = context.getString(R.string.wear_default_city_label))
                resolvedBase.cityName == "Konumunuz" ->
                    resolvedBase.copy(cityName = context.getString(R.string.wear_unknown_location))
                else -> resolvedBase
            }

            if (_isPhoneSource.value) return@launch

            val dataSource = cached?.dataSource ?: 0
            val method = cached?.method ?: 13
            val school = cached?.school ?: 0
            val timezone = cached?.timezone ?: ZoneId.systemDefault().id
            currentZone = co.gorkem.namaz.wear.safeZoneId(timezone)

            prayerRepository.loadStandalone(
                latitude = resolved.latitude,
                longitude = resolved.longitude,
                districtId = resolved.districtId,
                dataSource = dataSource,
                method = method,
                school = school,
                timezone = timezone
            ).collect { result ->
                if (_isPhoneSource.value) return@collect
                result.onSuccess { prayers ->
                    _prayerItems.value = prayers
                    _cityName.value = resolved.cityName
                    _isLoading.value = false
                    _nextPrayerInfo.value = co.gorkem.namaz.wear.calculateNextPrayer(
                        prayers,
                        now = java.time.LocalTime.now(currentZone),
                        today = java.time.LocalDate.now(currentZone),
                        zone = currentZone
                    )
                    _kerahatInfo.value = null
                    val nowMillis = System.currentTimeMillis()
                    _syncedAtMillis.value = nowMillis
                    dataLayerService.saveStandalonePrayerData(
                        WearPrayerData(
                            cityName = resolved.cityName,
                            prayers = prayers,
                            nextPrayer = null,
                            kerahat = null,
                            themeId = cached?.themeId ?: 0,
                            latitude = resolved.latitude,
                            longitude = resolved.longitude,
                            timestamp = nowMillis,
                            districtId = resolved.districtId,
                            dataSource = dataSource,
                            date = LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy")),
                            timezone = timezone,
                            method = method,
                            school = school
                        )
                    )
                }.onFailure {
                    _isLoading.value = false
                    _errorMessage.value = context.getString(R.string.wear_load_error)
                }
            }
        }
    }
}
