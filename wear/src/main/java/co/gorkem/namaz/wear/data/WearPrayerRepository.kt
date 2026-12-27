package co.gorkem.namaz.wear.data

import co.gorkem.namaz.core.AladhanApiService
import co.gorkem.namaz.core.DateTimeUtils
import co.gorkem.namaz.core.offline.DiyanetOfflineEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WearPrayerRepository @Inject constructor(
    private val aladhanApiService: AladhanApiService,
    private val offlineEngine: DiyanetOfflineEngine
) {

    fun loadStandalone(
        latitude: Double = DEFAULT_LATITUDE,
        longitude: Double = DEFAULT_LONGITUDE,
        districtId: String = DEFAULT_DISTRICT_ID,
        method: Int = 13,
        school: Int = 0,
        dataSource: Int = 0,
        timezone: String = ZoneId.systemDefault().id
    ): Flow<Result<List<WearPrayerItem>>> = flow {
        val zone = DateTimeUtils.zoneIdOrDefault(timezone)
        val today = LocalDate.now(zone)
        val lat = if (latitude == 0.0 && longitude == 0.0) DEFAULT_LATITUDE else latitude
        val lon = if (latitude == 0.0 && longitude == 0.0) DEFAULT_LONGITUDE else longitude
        val result: Result<List<WearPrayerItem>> = if (dataSource == 2) {
            try {
                Result.success(offlinePrayers(today, lat, lon, districtId, zone))
            } catch (e: Exception) {
                Result.failure(e)
            }
        } else {
            try {
                val response = aladhanApiService.getMonthlyPrayerTimes(
                    year = today.year,
                    month = today.monthValue,
                    latitude = lat,
                    longitude = lon,
                    method = method,
                    school = school
                )
                if (response.code != 200 || response.data.isEmpty()) {
                    Result.success(offlinePrayers(today, lat, lon, districtId, zone))
                } else {
                    val dateFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy")
                    val todayKey = today.format(dateFormatter)
                    val todayData = response.data.find {
                        it.date.gregorian.date == todayKey
                    } ?: response.data.first()

                    Result.success(
                        listOf(
                            WearPrayerItem("IMSAK", cleanTime(todayData.timings.fajr)),
                            WearPrayerItem("GUNES", cleanTime(todayData.timings.sunrise)),
                            WearPrayerItem("OGLE", cleanTime(todayData.timings.dhuhr)),
                            WearPrayerItem("IKINDI", cleanTime(todayData.timings.asr)),
                            WearPrayerItem("AKSAM", cleanTime(todayData.timings.maghrib)),
                            WearPrayerItem("YATSI", cleanTime(todayData.timings.isha))
                        )
                    )
                }
            } catch (e: Exception) {
                try {
                    Result.success(offlinePrayers(today, lat, lon, districtId, zone))
                } catch (_: Exception) {
                    Result.failure(e)
                }
            }
        }
        emit(result)
    }

    private fun offlinePrayers(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        districtId: String,
        zone: ZoneId
    ): List<WearPrayerItem> {
        val parts = districtId.split("|")
        val times = if (parts.size == 2) {
            offlineEngine.timesForDistrict(date, parts[0], parts[1], zone)
        } else {
            null
        } ?: offlineEngine.times(
            date = date,
            latitude = latitude,
            longitude = longitude,
            timezone = zone,
            cityName = "",
            districtName = ""
        )
        return listOf(
            WearPrayerItem("IMSAK", times.imsak),
            WearPrayerItem("GUNES", times.gunes),
            WearPrayerItem("OGLE", times.ogle),
            WearPrayerItem("IKINDI", times.ikindi),
            WearPrayerItem("AKSAM", times.aksam),
            WearPrayerItem("YATSI", times.yatsi)
        )
    }

    fun loadStandalone(
        method: Int,
        school: Int,
        dataSource: Int,
        timezone: String = ZoneId.systemDefault().id
    ): Flow<Result<List<WearPrayerItem>>> = loadStandalone(
        latitude = DEFAULT_LATITUDE,
        longitude = DEFAULT_LONGITUDE,
        districtId = DEFAULT_DISTRICT_ID,
        method = method,
        school = school,
        dataSource = dataSource,
        timezone = timezone
    )

    fun getPrayerTimesFromApi(
        latitude: Double = DEFAULT_LATITUDE,
        longitude: Double = DEFAULT_LONGITUDE,
        method: Int = 13,
        school: Int = 0,
        districtId: String = DEFAULT_DISTRICT_ID,
        dataSource: Int = 0,
        timezone: String = ZoneId.systemDefault().id
    ): Flow<Result<List<WearPrayerItem>>> = loadStandalone(
        latitude = latitude,
        longitude = longitude,
        districtId = districtId,
        method = method,
        school = school,
        dataSource = dataSource,
        timezone = timezone
    )

    suspend fun findDistrictId(query: String): String? {
        val match = offlineEngine.findDistrict(query, null) ?: offlineEngine.searchDistricts(query, 1).firstOrNull() ?: return null
        return "${match.province}|${match.district}"
    }

    private fun cleanTime(timeStr: String): String {
        return timeStr.substringBefore(" ").trim()
    }

    companion object {
        const val DEFAULT_LATITUDE = 41.0082
        const val DEFAULT_LONGITUDE = 28.9784
        const val DEFAULT_DISTRICT_ID = "İstanbul|Fatih"
    }
}
