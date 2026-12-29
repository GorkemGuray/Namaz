package co.gorkem.namaz.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import co.gorkem.namaz.R
import co.gorkem.namaz.core.offline.DiyanetOfflineEngine
import co.gorkem.namaz.data.local.datastore.UserPreferencesRepository
import co.gorkem.namaz.data.local.datastore.activeDataSource
import co.gorkem.namaz.data.local.room.NamazDatabase
import co.gorkem.namaz.data.local.room.PrayerTimeDao
import co.gorkem.namaz.data.local.room.toDomainModel
import co.gorkem.namaz.data.local.room.toEntity
import co.gorkem.namaz.data.remote.api.AladhanApiService
import co.gorkem.namaz.data.remote.api.NominatimApiService
import co.gorkem.namaz.domain.model.LocationInfo
import co.gorkem.namaz.domain.model.LocationSearchResult
import co.gorkem.namaz.domain.model.NetworkResult
import co.gorkem.namaz.domain.model.PrayerTime
import co.gorkem.namaz.domain.repository.PrayerTimeRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class PrayerTimeRepositoryImpl @Inject constructor(
    private val aladhanApiService: AladhanApiService,
    @Named("nominatim") private val nominatimApiService: NominatimApiService,
    private val prayerTimeDao: PrayerTimeDao,
    private val offlineEngine: DiyanetOfflineEngine,
    private val preferencesRepository: UserPreferencesRepository,
    @ApplicationContext private val context: Context
) : PrayerTimeRepository {

    internal suspend fun getActiveDataSource(): Int {
        val prefs = preferencesRepository.preferences.first()
        return prefs.activeDataSource
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    override fun getPrayerTimes(
        location: LocationInfo,
        month: Int,
        year: Int,
        method: Int,
        school: Int,
        forceRefresh: Boolean
    ): Flow<NetworkResult<List<PrayerTime>>> = flow {
        val activeDataSource = getActiveDataSource()
        val cached = prayerTimeDao.getPrayerTimesForMonth(
            location.cityName, location.districtId, month, year, method, school, activeDataSource
        )

        if (activeDataSource == NamazDatabase.LOCAL_CALCULATION_DATA_SOURCE) {
            if (!forceRefresh) {
                if (cached.isNotEmpty()) {
                    emit(NetworkResult.Success(cached.map { it.toDomainModel() }))
                } else {
                    emit(NetworkResult.Loading)
                }
            }
            if (cached.isEmpty()) {
                emitOfflinePrayerTimes(location, month, year, method, school)
            } else if (forceRefresh) {
                emit(NetworkResult.Success(cached.map { it.toDomainModel() }))
            }
            return@flow
        }

        if (!forceRefresh) {
            if (cached.isNotEmpty()) {
                emit(NetworkResult.Success(cached.map { it.toDomainModel() }))
            } else {
                emit(NetworkResult.Loading)
            }
        }

        if (!isNetworkAvailable()) {
            if (cached.isEmpty()) {
                emitOfflinePrayerTimes(location, month, year, method, school)
            }
            return@flow
        }

        val daysInMonth = LocalDate.of(year, month, 1).lengthOfMonth()
        if (!forceRefresh && cached.size >= daysInMonth) return@flow

        try {
            val prayerTimes = fetchFromAladhanApi(location, month, year, method, school)
            if (prayerTimes.isNotEmpty()) {
                prayerTimeDao.insertAll(prayerTimes.map {
                    it.toEntity(location.cityName, month, year, method, school, activeDataSource, location.districtId)
                })
                emit(NetworkResult.Success(prayerTimes))
            } else if (cached.isEmpty()) {
                emitOfflinePrayerTimes(location, month, year, method, school)
            }
        } catch (_: Exception) {
            if (cached.isEmpty()) {
                emitOfflinePrayerTimes(location, month, year, method, school)
            }
        }
    }

    private suspend fun FlowCollector<NetworkResult<List<PrayerTime>>>.emitOfflinePrayerTimes(
        location: LocationInfo,
        month: Int,
        year: Int,
        method: Int,
        school: Int
    ) {
        val offlineData = calculateOffline(location, month, year)
        if (offlineData.isNotEmpty()) {
            prayerTimeDao.insertAll(offlineData.map {
                it.toEntity(
                    location.cityName,
                    month,
                    year,
                    method,
                    school,
                    NamazDatabase.LOCAL_CALCULATION_DATA_SOURCE,
                    location.districtId
                )
            })
            emit(NetworkResult.Success(offlineData))
        } else {
            emit(
                NetworkResult.Error(
                    co.gorkem.namaz.LocaleManager.applyLocale(context).getString(R.string.error_local_calculation_failed)
                )
            )
        }
    }

    private fun calculateOffline(
        location: LocationInfo,
        month: Int,
        year: Int
    ): List<PrayerTime> {
        val timezone = try {
            ZoneId.of(location.timezone)
        } catch (_: Exception) {
            ZoneId.of("Europe/Istanbul")
        }
        val dateFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy")
        val lat = if (location.latitude == 0.0 && location.longitude == 0.0) 41.0082 else location.latitude
        val lon = if (location.latitude == 0.0 && location.longitude == 0.0) 28.9784 else location.longitude
        val daysInMonth = LocalDate.of(year, month, 1).lengthOfMonth()

        return (1..daysInMonth).map { day ->
            val date = LocalDate.of(year, month, day)
            val times = offlineEngine.times(
                date = date,
                latitude = lat,
                longitude = lon,
                timezone = timezone,
                cityName = location.cityName,
                districtName = location.districtName
            )
            val hijriDate = try {
                java.time.chrono.HijrahChronology.INSTANCE.date(date)
            } catch (_: Exception) {
                null
            }
            PrayerTime(
                date = date.format(dateFormatter),
                gregorianDate = date.toString(),
                hijriDay = hijriDate?.get(java.time.temporal.ChronoField.DAY_OF_MONTH)?.toString() ?: "",
                hijriMonthNumber = hijriDate?.get(java.time.temporal.ChronoField.MONTH_OF_YEAR) ?: 0,
                hijriYear = hijriDate?.get(java.time.temporal.ChronoField.YEAR)?.toString() ?: "",
                imsak = times.imsak,
                gunes = times.gunes,
                ogle = times.ogle,
                ikindi = times.ikindi,
                aksam = times.aksam,
                yatsi = times.yatsi,
                timezone = location.timezone
            )
        }
    }

    private suspend fun fetchFromAladhanApi(
        location: LocationInfo,
        month: Int,
        year: Int,
        method: Int,
        school: Int
    ): List<PrayerTime> {
        val lat = location.latitude
        val lon = location.longitude
        if (lat == 0.0 && lon == 0.0) return emptyList()

        val response = aladhanApiService.getMonthlyPrayerTimes(
            year = year,
            month = month,
            latitude = lat,
            longitude = lon,
            method = method,
            school = school
        )

        if (response.code != 200 || response.data.isEmpty()) return emptyList()

        return response.data.map { day ->
            PrayerTime(
                date = day.date.gregorian.date,
                gregorianDate = "",
                hijriDay = day.date.hijri.day,
                hijriMonthNumber = day.date.hijri.month.number,
                hijriYear = day.date.hijri.year,
                imsak = cleanTime(day.timings.fajr),
                gunes = cleanTime(day.timings.sunrise),
                ogle = cleanTime(day.timings.dhuhr),
                ikindi = cleanTime(day.timings.asr),
                aksam = cleanTime(day.timings.maghrib),
                yatsi = cleanTime(day.timings.isha),
                timezone = day.meta.timezone
            )
        }
    }

    private fun cleanTime(timeStr: String): String {
        return timeStr.substringBefore(" ").trim()
    }

    override suspend fun findDistrictId(cityName: String, districtName: String): String? {
        val match = offlineEngine.findDistrict(cityName, districtName)
            ?: offlineEngine.searchDistricts(districtName.takeIf { it.isNotBlank() } ?: cityName, 1).firstOrNull()
            ?: return null
        return districtKey(match.province, match.district)
    }

    override suspend fun searchDistricts(query: String): List<LocationSearchResult> {
        val country = context.getString(R.string.country_turkey)
        return offlineEngine.searchDistricts(query).map { ref ->
            LocationSearchResult(
                displayName = "${ref.district}, ${ref.province}",
                cityName = ref.province,
                districtName = ref.district,
                countryName = country,
                latitude = ref.latitude,
                longitude = ref.longitude,
                districtId = districtKey(ref.province, ref.district)
            )
        }
    }

    override suspend fun searchLocations(query: String): List<LocationSearchResult> {
        val trimmed = query.trim()
        val local = searchDistricts(trimmed)
        if (local.isNotEmpty()) return local
        if (!isNetworkAvailable()) return emptyList()
        return try {
            val response = nominatimApiService.search(
                query = trimmed,
                language = co.gorkem.namaz.LocaleManager.getLanguage(context)
            )
            response.map { place ->
                val lat = place.lat.toDoubleOrNull() ?: 0.0
                val lon = place.lon.toDoubleOrNull() ?: 0.0
                val cityName = place.address?.cityName ?: ""
                val districtName = place.address?.districtName ?: ""
                val countryName = place.address?.country ?: ""
                val finalCityName = if (cityName.isNotEmpty()) cityName else place.displayName.substringBefore(",")

                LocationSearchResult(
                    displayName = place.displayName,
                    cityName = finalCityName,
                    districtName = districtName,
                    countryName = countryName,
                    latitude = lat,
                    longitude = lon,
                    districtId = ""
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun districtKey(province: String, district: String): String = "$province|$district"

    suspend fun refreshPrayerTimes(location: LocationInfo, month: Int, year: Int, method: Int, school: Int): Result<List<PrayerTime>> {
        val activeDataSource = getActiveDataSource()
        val daysInMonth = LocalDate.of(year, month, 1).lengthOfMonth()
        val recordCount = prayerTimeDao.getMonthRecordCount(
            location.cityName, location.districtId, month, year, method, school, activeDataSource
        )

        if (recordCount >= daysInMonth) {
            val cached = prayerTimeDao.getPrayerTimesForMonth(
                location.cityName, location.districtId, month, year, method, school, activeDataSource
            )
            return Result.success(cached.map { it.toDomainModel() })
        }

        if (activeDataSource == NamazDatabase.LOCAL_CALCULATION_DATA_SOURCE || !isNetworkAvailable()) {
            val offlineTimes = calculateOffline(location, month, year)
            return if (offlineTimes.isNotEmpty()) {
                prayerTimeDao.insertAll(offlineTimes.map {
                    it.toEntity(
                        location.cityName,
                        month,
                        year,
                        method,
                        school,
                        NamazDatabase.LOCAL_CALCULATION_DATA_SOURCE,
                        location.districtId
                    )
                })
                Result.success(offlineTimes)
            } else {
                Result.failure(Exception(co.gorkem.namaz.LocaleManager.applyLocale(context).getString(R.string.error_local_calculation_failed)))
            }
        }

        return try {
            val prayerTimes = fetchFromAladhanApi(location, month, year, method, school)
            if (prayerTimes.isNotEmpty()) {
                prayerTimeDao.insertAll(prayerTimes.map {
                    it.toEntity(location.cityName, month, year, method, school, activeDataSource, location.districtId)
                })
                Result.success(prayerTimes)
            } else {
                val offlineTimes = calculateOffline(location, month, year)
                if (offlineTimes.isNotEmpty()) {
                    prayerTimeDao.insertAll(offlineTimes.map {
                        it.toEntity(
                            location.cityName,
                            month,
                            year,
                            method,
                            school,
                            NamazDatabase.LOCAL_CALCULATION_DATA_SOURCE,
                            location.districtId
                        )
                    })
                    Result.success(offlineTimes)
                } else {
                    Result.failure(Exception(co.gorkem.namaz.LocaleManager.applyLocale(context).getString(R.string.error_prayer_times_fetch_failed)))
                }
            }
        } catch (e: Exception) {
            val offlineTimes = calculateOffline(location, month, year)
            if (offlineTimes.isNotEmpty()) {
                prayerTimeDao.insertAll(offlineTimes.map {
                    it.toEntity(
                        location.cityName,
                        month,
                        year,
                        method,
                        school,
                        NamazDatabase.LOCAL_CALCULATION_DATA_SOURCE,
                        location.districtId
                    )
                })
                Result.success(offlineTimes)
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun cleanupOldData(olderThanDays: Int = 30) {
        val cutoff = System.currentTimeMillis() - olderThanDays * 24 * 60 * 60 * 1000L
        prayerTimeDao.deleteOlderThan(cutoff)
    }
}
