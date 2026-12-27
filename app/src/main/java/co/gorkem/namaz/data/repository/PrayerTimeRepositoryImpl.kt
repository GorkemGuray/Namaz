package co.gorkem.namaz.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import co.gorkem.namaz.data.local.datastore.UserPreferencesRepository
import co.gorkem.namaz.data.local.datastore.activeDataSource
import co.gorkem.namaz.data.local.room.NamazDatabase
import co.gorkem.namaz.data.local.room.PrayerTimeDao
import co.gorkem.namaz.data.local.room.PrayerTimeEntity
import co.gorkem.namaz.data.local.room.toDomainModel
import co.gorkem.namaz.data.local.room.toEntity
import co.gorkem.namaz.domain.model.NetworkResult
import co.gorkem.namaz.data.remote.api.AladhanApiService
import co.gorkem.namaz.data.remote.api.ImsakiyemApiService
import co.gorkem.namaz.data.remote.api.NominatimApiService
import co.gorkem.namaz.domain.calculator.CalculationMethod
import co.gorkem.namaz.domain.calculator.PrayerTimeCalculator
import co.gorkem.namaz.domain.model.LocationInfo
import co.gorkem.namaz.domain.model.LocationSearchResult
import co.gorkem.namaz.domain.model.PrayerTime
import co.gorkem.namaz.domain.repository.PrayerTimeRepository
import co.gorkem.namaz.R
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
    private val apiService: ImsakiyemApiService,
    private val aladhanApiService: AladhanApiService,
    @Named("nominatim") private val nominatimApiService: NominatimApiService,
    private val prayerTimeDao: PrayerTimeDao,
    private val calculator: PrayerTimeCalculator,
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
        school: Int
    ): Flow<NetworkResult<List<PrayerTime>>> = flow {
        val activeDataSource = getActiveDataSource()
        val cached = prayerTimeDao.getPrayerTimesForMonth(
            location.cityName, location.districtId, month, year, method, school, activeDataSource
        )

        if (cached.isNotEmpty()) {
            emit(NetworkResult.Success(cached.map { it.toDomainModel() }))
        } else {
            emit(NetworkResult.Loading)
        }

        if (activeDataSource == NamazDatabase.LOCAL_CALCULATION_DATA_SOURCE) {
            emitLocalPrayerTimes(location, month, year, method, school)
        } else if (!isNetworkAvailable()) {
            if (cached.isEmpty()) {
                emitLocalPrayerTimes(location, month, year, method, school)
            }
        } else {
            try {
                val prayerTimes = if (activeDataSource == 1) {
                    fetchFromImsakiyemApi(location, month, year, method, school)
                } else {
                    fetchFromAladhanApi(location, month, year, method, school)
                }

                if (prayerTimes.isNotEmpty()) {
                    prayerTimeDao.insertAll(prayerTimes.map {
                        it.toEntity(location.cityName, month, year, method, school, activeDataSource, location.districtId)
                    })
                    emit(NetworkResult.Success(prayerTimes))
                } else if (cached.isEmpty()) {
                    emit(NetworkResult.Error(co.gorkem.namaz.LocaleManager.applyLocale(context).getString(R.string.error_prayer_times_fetch_failed)))
                }
            } catch (e: java.net.UnknownHostException) {
                if (cached.isEmpty()) {
                    emitLocalPrayerTimes(location, month, year, method, school)
                }
            } catch (e: Exception) {
                if (cached.isEmpty()) {
                    emitLocalPrayerTimes(location, month, year, method, school)
                }
            }
        }
    }

    private suspend fun kotlinx.coroutines.flow.FlowCollector<NetworkResult<List<PrayerTime>>>.emitLocalPrayerTimes(
        location: LocationInfo,
        month: Int,
        year: Int,
        method: Int,
        school: Int
    ) {
        val localTimes = calculateLocally(location, month, year, method, school)
        if (localTimes.isNotEmpty()) {
            prayerTimeDao.insertAll(localTimes.map {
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
            emit(NetworkResult.Success(localTimes))
        } else {
            emit(NetworkResult.Error(co.gorkem.namaz.LocaleManager.applyLocale(context).getString(R.string.error_local_calculation_failed)))
        }
    }

    private fun calculateLocally(
        location: LocationInfo,
        month: Int,
        year: Int,
        method: Int,
        school: Int
    ): List<PrayerTime> {
        val timezone = try {
            ZoneId.of(location.timezone)
        } catch (_: Exception) {
            ZoneId.of("Europe/Istanbul")
        }
        val dateFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy")

        val lat = if (location.latitude == 0.0 && location.longitude == 0.0) 41.0082 else location.latitude
        val lon = if (location.latitude == 0.0 && location.longitude == 0.0) 28.9784 else location.longitude

        val customMethod = if (school == 1) {
            CalculationMethod.fromMethodCode(method).copy(asrShadowFactor = 2.0)
        } else {
            CalculationMethod.fromMethodCode(method)
        }

        val daysInMonth = LocalDate.of(year, month, 1).lengthOfMonth()
        return (1..daysInMonth).map { day ->
            val date = LocalDate.of(year, month, day)
            val times = calculator.calculate(date, lat, lon, timezone, customMethod)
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
                imsak = minutesToTimeString(times.imsak),
                gunes = minutesToTimeString(times.gunes),
                ogle = minutesToTimeString(times.ogle),
                ikindi = minutesToTimeString(times.ikindi),
                aksam = minutesToTimeString(times.aksam),
                yatsi = minutesToTimeString(times.yatsi),
                timezone = location.timezone
            )
        }
    }

    private suspend fun fetchFromImsakiyemApi(
        location: LocationInfo,
        month: Int,
        year: Int,
        method: Int,
        school: Int
    ): List<PrayerTime> {
        val districtId = location.districtId
        if (districtId.isEmpty()) return emptyList()

        val startDate = String.format("%04d-%02d-01", year, month)
        val response = apiService.getMonthlyPrayerTimes(districtId, startDate)

        if (!response.success) return emptyList()

        return response.days.map { day ->
            PrayerTime(
                date = LocalDate.parse(day.date.substring(0, 10)).format(DateTimeFormatter.ofPattern("dd-MM-yyyy")),
                gregorianDate = "",
                hijriDay = day.hijriDate?.day?.toString() ?: "",
                hijriMonthNumber = day.hijriDate?.month ?: 0,
                hijriYear = day.hijriDate?.year?.toString() ?: "",
                imsak = day.times.imsak,
                gunes = day.times.gunes,
                ogle = day.times.ogle,
                ikindi = day.times.ikindi,
                aksam = day.times.aksam,
                yatsi = day.times.yatsi,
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
            val cleanFajr = cleanTime(day.timings.fajr)
            val cleanSunrise = cleanTime(day.timings.sunrise)
            val cleanDhuhr = cleanTime(day.timings.dhuhr)
            val cleanAsr = cleanTime(day.timings.asr)
            val cleanMaghrib = cleanTime(day.timings.maghrib)
            val cleanIsha = cleanTime(day.timings.isha)

            PrayerTime(
                date = day.date.gregorian.date,
                gregorianDate = "",
                hijriDay = day.date.hijri.day,
                hijriMonthNumber = day.date.hijri.month.number,
                hijriYear = day.date.hijri.year,
                imsak = cleanFajr,
                gunes = cleanSunrise,
                ogle = cleanDhuhr,
                ikindi = cleanAsr,
                aksam = cleanMaghrib,
                yatsi = cleanIsha,
                timezone = day.meta.timezone
            )
        }
    }

    private fun cleanTime(timeStr: String): String {
        return timeStr.substringBefore(" ").trim()
    }

    override suspend fun findDistrictId(cityName: String, districtName: String): String? {
        val candidates = listOfNotNull(
            districtName.takeIf { it.isNotBlank() },
            cityName.takeIf { it.isNotBlank() }
        )
        if (candidates.isEmpty()) return null

        for (query in candidates) {
            try {
                val upperQuery = query.trim().uppercase(java.util.Locale.forLanguageTag("tr"))
                val response = apiService.searchDistricts(upperQuery)
                if (!response.success || response.districts.isEmpty()) continue
                for (district in response.districts) {
                    val normalizedName = district.name
                        .replace(Regex("[^a-zA-Z0-9ğüşıöçĞÜŞİÖÇ]"), "")
                        .lowercase(java.util.Locale.forLanguageTag("tr"))
                    val normalizedQuery = query
                        .replace(Regex("[^a-zA-Z0-9ğüşıöçĞÜŞİÖÇ]"), "")
                        .lowercase(java.util.Locale.forLanguageTag("tr"))
                    if (normalizedName == normalizedQuery) return district.id
                }
            } catch (_: Exception) {
                continue
            }
        }
        return null
    }

    override suspend fun searchDistricts(query: String): List<LocationSearchResult> {
        return try {
            val upperQuery = query.trim().uppercase(java.util.Locale.forLanguageTag("tr"))
            val response = apiService.searchDistricts(upperQuery)
            if (!response.success) return emptyList()
            val country = context.getString(R.string.country_turkey)
            response.districts.map { district ->
                LocationSearchResult(
                    displayName = "${district.name}, $country",
                    cityName = district.name,
                    districtName = district.name,
                    countryName = country,
                    latitude = 0.0,
                    longitude = 0.0,
                    districtId = district.id
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    override suspend fun searchLocations(query: String): List<LocationSearchResult> {
        return try {
            val response = nominatimApiService.search(query = query.trim())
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
            val localTimes = calculateLocally(location, month, year, method, school)
            return if (localTimes.isNotEmpty()) {
                prayerTimeDao.insertAll(localTimes.map {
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
                Result.success(localTimes)
            } else {
                Result.failure(Exception(co.gorkem.namaz.LocaleManager.applyLocale(context).getString(R.string.error_local_calculation_failed)))
            }
        }

        return try {
            val prayerTimes = if (activeDataSource == 1) {
                fetchFromImsakiyemApi(location, month, year, method, school)
            } else {
                fetchFromAladhanApi(location, month, year, method, school)
            }

            if (prayerTimes.isNotEmpty()) {
                prayerTimeDao.insertAll(prayerTimes.map {
                    it.toEntity(location.cityName, month, year, method, school, activeDataSource, location.districtId)
                })
                Result.success(prayerTimes)
            } else {
                val cached = prayerTimeDao.getPrayerTimesForMonth(
                    location.cityName, location.districtId, month, year, method, school, activeDataSource
                )
                if (cached.isNotEmpty()) {
                    Result.success(cached.map { it.toDomainModel() })
                } else {
                    Result.failure(Exception(co.gorkem.namaz.LocaleManager.applyLocale(context).getString(R.string.error_prayer_times_fetch_failed)))
                }
            }
        } catch (e: Exception) {
            val cached = prayerTimeDao.getPrayerTimesForMonth(
                location.cityName, location.districtId, month, year, method, school, activeDataSource
            )
            if (cached.isNotEmpty()) {
                Result.success(cached.map { it.toDomainModel() })
            } else {
                val localTimes = calculateLocally(location, month, year, method, school)
                if (localTimes.isNotEmpty()) {
                    prayerTimeDao.insertAll(localTimes.map {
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
                    Result.success(localTimes)
                } else {
                    Result.failure(e)
                }
            }
        }
    }

    suspend fun cleanupOldData(olderThanDays: Int = 30) {
        val cutoff = System.currentTimeMillis() - olderThanDays * 24 * 60 * 60 * 1000L
        prayerTimeDao.deleteOlderThan(cutoff)
    }

    private fun minutesToTimeString(totalMinutes: Int): String {
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return String.format("%02d:%02d", hours, minutes)
    }
}
