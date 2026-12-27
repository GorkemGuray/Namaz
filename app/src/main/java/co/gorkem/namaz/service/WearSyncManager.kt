package co.gorkem.namaz.service

import android.content.Context
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton
import co.gorkem.namaz.domain.model.LocationInfo
import co.gorkem.namaz.domain.model.PrayerTime
import co.gorkem.namaz.domain.usecase.GetNextPrayerUseCase
import co.gorkem.namaz.domain.usecase.GetPrayerDashboardUseCase
import co.gorkem.namaz.util.DateTimeUtils
import java.time.LocalDate

@Singleton
class WearSyncManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dataClient: DataClient by lazy { Wearable.getDataClient(context) }

    @Volatile
    private var lastSentSignature: String? = null

    @Volatile
    private var lastQadaSignature: String? = null

    suspend fun syncPrayerData(data: WearPrayerData) {
        return withContext(Dispatchers.IO) {
            try {
                val signature = data.copy(timestamp = 0L).toString().hashCode().toString()
                if (signature == lastSentSignature) return@withContext
                val putDataRequest = PutDataMapRequest.create(SYNC_PATH).apply {
                    dataMap.putString(KEY_PRAYER_JSON, WearPrayerData.toJson(data))
                    dataMap.putLong(KEY_TIMESTAMP, System.currentTimeMillis())
                }.setUrgent()
                    .asPutDataRequest()

                val result = withTimeoutOrNull(10_000L) {
                    Tasks.await(dataClient.putDataItem(putDataRequest))
                }
                if (result != null) {
                    lastSentSignature = signature
                }
            } catch (_: Exception) {
            }
        }
    }

    suspend fun syncData(
        prayerTimes: List<PrayerTime>,
        location: LocationInfo,
        themeId: Int,
        getNextPrayerUseCase: GetNextPrayerUseCase,
        getPrayerDashboardUseCase: GetPrayerDashboardUseCase,
        dataSource: Int = 0,
        method: Int = 13,
        school: Int = 0
    ) {
        val todayData = prayerTimes.find { it.date == LocalDate.now(DateTimeUtils.zoneIdOrDefault(location.timezone)).format(DateTimeUtils.DATE_FORMATTER) }
            ?: prayerTimes.find { it.date == LocalDate.now().format(DateTimeUtils.DATE_FORMATTER) }
            ?: return
        val zone = DateTimeUtils.zoneIdOrDefault(location.timezone.ifBlank { todayData.timezone })
        val today = LocalDate.now(zone)
        val now = java.time.LocalTime.now(zone)

        val nextPrayerInfo = getNextPrayerUseCase(todayData, now = now, today = today, zone = zone)
        val tomorrow = prayerTimes.find { it.date == today.plusDays(1).format(DateTimeUtils.DATE_FORMATTER) }
        val dashboard = getPrayerDashboardUseCase.execute(todayData, tomorrow, now = now, zone = zone)
        val kerahatInfo = dashboard?.kerahatInfo

        val wearData = createWearPrayerData(
            todayData = todayData,
            location = location,
            themeId = themeId,
            dataSource = dataSource,
            nextPrayerInfo = nextPrayerInfo,
            kerahatInfo = kerahatInfo,
            method = method,
            school = school
        )
        syncPrayerData(wearData)
    }

    suspend fun syncQadaCounts(counts: Map<String, Int>) {
        return withContext(Dispatchers.IO) {
            try {
                val signature = counts.entries.sortedBy { it.key }.joinToString("|") { "${it.key}:${it.value}" }
                if (signature == lastQadaSignature) return@withContext
                val putDataRequest = PutDataMapRequest.create(QADA_SYNC_PATH).apply {
                    dataMap.putString(KEY_QADA_JSON, com.google.gson.Gson().toJson(counts))
                    dataMap.putLong(KEY_TIMESTAMP, System.currentTimeMillis())
                }.setUrgent()
                    .asPutDataRequest()
                val result = withTimeoutOrNull(10_000L) {
                    Tasks.await(dataClient.putDataItem(putDataRequest))
                }
                if (result != null) lastQadaSignature = signature
            } catch (_: Exception) {
            }
        }
    }

    companion object {
        const val SYNC_PATH = "/namaz_prayer_data"
        const val QADA_SYNC_PATH = "/namaz_qada_data"
        const val KEY_QADA_JSON = "qada_json"
        const val KEY_PRAYER_JSON = "prayer_json"
        const val KEY_TIMESTAMP = "timestamp"

        fun createWearPrayerData(
            todayData: PrayerTime,
            location: LocationInfo,
            themeId: Int,
            dataSource: Int,
            nextPrayerInfo: GetNextPrayerUseCase.NextPrayerInfo?,
            kerahatInfo: co.gorkem.namaz.domain.usecase.KerahatInfo?,
            method: Int = 13,
            school: Int = 0
        ): WearPrayerData {
            val wearKerahat = kerahatInfo?.let { k ->
                WearKerahatInfo(
                    isCurrentlyKerahat = k.isCurrentlyKerahat,
                    prayerName = k.prayerName.name,
                    remainingMinutes = if (k.isCurrentlyKerahat) k.remainingToEndMinutes else k.remainingToStartMinutes
                )
            }

            return WearPrayerData(
                cityName = location.formattedName,
                prayers = todayData.getAllPrayers().map { (name, time) ->
                    WearPrayerItem(
                        name = name.name,
                        time = time
                    )
                },
                nextPrayer = nextPrayerInfo?.let { nextPrayer ->
                    WearNextPrayer(
                        name = nextPrayer.prayerName.name,
                        time = nextPrayer.prayerTime,
                        remainingMinutes = nextPrayer.remainingMinutes,
                        targetTimeMillis = nextPrayer.targetPrayerTimeInMillis
                    )
                },
                kerahat = wearKerahat,
                themeId = themeId,
                latitude = location.latitude,
                longitude = location.longitude,
                districtId = location.districtId,
                dataSource = dataSource,
                date = todayData.date,
                timezone = todayData.timezone.ifEmpty { location.timezone },
                method = method,
                school = school
            )
        }
    }
}
