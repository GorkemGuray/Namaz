package co.gorkem.namaz.domain.repository

import co.gorkem.namaz.domain.model.NetworkResult
import co.gorkem.namaz.domain.model.LocationInfo
import co.gorkem.namaz.domain.model.LocationSearchResult
import co.gorkem.namaz.domain.model.PrayerTime
import kotlinx.coroutines.flow.Flow

interface PrayerTimeRepository {
    fun getPrayerTimes(
        location: LocationInfo,
        month: Int,
        year: Int,
        method: Int = 13,
        school: Int = 1,
        forceRefresh: Boolean = false
    ): Flow<NetworkResult<List<PrayerTime>>>

    suspend fun findDistrictId(cityName: String, districtName: String = ""): String?

    suspend fun searchLocations(query: String): List<LocationSearchResult>

    suspend fun searchDistricts(query: String): List<LocationSearchResult> = emptyList()
}
