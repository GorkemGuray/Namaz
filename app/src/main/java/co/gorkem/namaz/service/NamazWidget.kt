package co.gorkem.namaz.service

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.glance.GlanceId
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.provideContent
import co.gorkem.namaz.BuildConfig
import co.gorkem.namaz.R
import co.gorkem.namaz.data.local.datastore.UserPreferences
import co.gorkem.namaz.data.local.datastore.UserPreferencesRepository
import co.gorkem.namaz.data.local.datastore.getLocationInfo
import co.gorkem.namaz.data.repository.PrayerTimeRepositoryImpl
import co.gorkem.namaz.core.HijriDate
import co.gorkem.namaz.core.HijriDateAdjuster
import co.gorkem.namaz.domain.model.NetworkResult
import co.gorkem.namaz.domain.model.PrayerName
import co.gorkem.namaz.domain.model.PrayerTime
import co.gorkem.namaz.domain.usecase.GetNextPrayerUseCase
import co.gorkem.namaz.domain.usecase.GetPrayerDashboardUseCase
import co.gorkem.namaz.domain.usecase.GetPrayerTimesUseCase
import co.gorkem.namaz.ui.theme.AppThemeSelection
import co.gorkem.namaz.ui.theme.AppThemeUtils
import co.gorkem.namaz.util.DateTimeUtils
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@EntryPoint
@InstallIn(SingletonComponent::class)
interface NamazWidgetEntryPoint {
    fun userPreferencesRepository(): UserPreferencesRepository
    fun prayerTimeRepository(): PrayerTimeRepositoryImpl
    fun getPrayerTimesUseCase(): GetPrayerTimesUseCase
    fun getNextPrayerUseCase(): GetNextPrayerUseCase
    fun getPrayerDashboardUseCase(): GetPrayerDashboardUseCase
}

data class NamazWidgetState(
    val cityName: String,
    val language: String,
    val hijriDate: String = "",
    val todayPrayerTimes: List<Pair<PrayerName, String>>,
    val nextPrayerName: PrayerName?,
    val nextPrayerTime: String?,
    val remainingMinutes: Long?,
    val targetEpochMillis: Long?,
    val currentPrayerName: PrayerName?,
    val layoutPreference: Int,
    val isKerahat: Boolean = false,
    val kerahatPrayerName: String? = null,
    val kerahatRemainingMinutes: Long = 0,
    val nextKerahatStartEpochMillis: Long? = null,
    val error: String? = null
)

class NamazWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    companion object {
        @Volatile
        private var memoryCacheKey: String? = null
        @Volatile
        private var memoryCacheTimes: List<PrayerTime>? = null

        fun getCachedMonthTimes(key: String): List<PrayerTime>? {
            return if (memoryCacheKey == key) memoryCacheTimes else null
        }

        fun setCachedMonthTimes(key: String, times: List<PrayerTime>) {
            memoryCacheKey = key
            memoryCacheTimes = times
        }

        fun clearMemoryCache() {
            memoryCacheKey = null
            memoryCacheTimes = null
        }
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            NamazWidgetEntryPoint::class.java
        )

        val appWidgetId = try {
            val resolvedId = GlanceAppWidgetManager(context).getAppWidgetId(id)
            if (BuildConfig.DEBUG) android.util.Log.d("NamazWidget", "provideGlance: resolved appWidgetId = $resolvedId for GlanceId: $id")
            resolvedId
        } catch (e: Exception) {
            android.util.Log.e("NamazWidget", "provideGlance: failed to resolve appWidgetId for GlanceId: $id", e)
            AppWidgetManager.INVALID_APPWIDGET_ID
        }

        provideContent {
            val ctx = LocalContext.current

            val prefsFlow = remember { entryPoint.userPreferencesRepository().preferences }
            val prefsState by prefsFlow.collectAsState(initial = null)

            val layoutPreference = NamazWidgetPrefs.getWidgetLayout(ctx, appWidgetId)

            val updateTrigger = remember { System.currentTimeMillis() }

            val widgetState by produceState<NamazWidgetState?>(
                initialValue = null,
                prefsState,
                layoutPreference,
                updateTrigger
            ) {
                val currentPrefs = prefsState
                if (currentPrefs != null) {
                    val loadedState = loadWidgetState(ctx, entryPoint, currentPrefs, layoutPreference)
                    if (BuildConfig.DEBUG) android.util.Log.d("NamazWidget", "provideContent: loaded state layout=$layoutPreference: $loadedState")
                    value = loadedState
                    val nextAlarmEpoch = when {
                        loadedState.nextKerahatStartEpochMillis != null && loadedState.targetEpochMillis != null ->
                            minOf(loadedState.nextKerahatStartEpochMillis, loadedState.targetEpochMillis)
                        loadedState.nextKerahatStartEpochMillis != null -> loadedState.nextKerahatStartEpochMillis
                        else -> loadedState.targetEpochMillis
                    }
                    nextAlarmEpoch?.let { epoch ->
                        WidgetAlarm.schedulePrayerTransitionAlarm(ctx, epoch)
                    }
                }
            }

            val state = widgetState
            if (state == null) {
                LoadingContent()
            } else {
                val appTheme = AppThemeSelection.values().getOrElse(
                    prefsState?.appTheme ?: 0
                ) { AppThemeSelection.EMERALD_OASIS }

                val widgetColors = AppThemeUtils.getGlanceColors(appTheme)

                GlanceTheme(colors = widgetColors) {
                    WidgetContent(state, appWidgetId, appTheme)
                }
            }
        }
    }
}

internal suspend fun loadWidgetState(
    context: Context,
    entryPoint: NamazWidgetEntryPoint,
    prefs: UserPreferences,
    layoutPreference: Int
): NamazWidgetState {
    return try {
        val getPrayerTimesUseCase = entryPoint.getPrayerTimesUseCase()
        val getNextPrayerUseCase = entryPoint.getNextPrayerUseCase()
        val getPrayerDashboardUseCase = entryPoint.getPrayerDashboardUseCase()

        val language = prefs.language
        val location = prefs.getLocationInfo()
        val zone = DateTimeUtils.zoneIdOrDefault(location.timezone)

        val today = LocalDate.now(zone)
        val todayKey = today.format(DateTimeUtils.DATE_FORMATTER)
        val tomorrowKey = today.plusDays(1).format(DateTimeUtils.DATE_FORMATTER)
        val nowTime = java.time.LocalTime.now(zone)

        val cacheKey = "${location.cityName}_${location.districtName}_${today.year}_${today.monthValue}_${prefs.calculationMethod}_${prefs.school}_${prefs.dataSource}"
        val memoryTimes = NamazWidget.getCachedMonthTimes(cacheKey)

        val prayerTimesList: List<PrayerTime>? = if (memoryTimes != null && memoryTimes.any { it.date == todayKey }) {
            memoryTimes
        } else {
            var fetched: List<PrayerTime>? = null
            getPrayerTimesUseCase(
                location = location,
                month = today.monthValue,
                year = today.year,
                method = prefs.calculationMethod,
                school = prefs.school
            ).first { result ->
                if (result is NetworkResult.Success) {
                    fetched = result.data
                    NamazWidget.setCachedMonthTimes(cacheKey, result.data)
                    true
                } else if (result is NetworkResult.Error) {
                    true
                } else {
                    false
                }
            }
            fetched
        }

        if (prayerTimesList != null) {
            val todayPrayer = prayerTimesList.find { it.date == todayKey }
            if (todayPrayer != null) {
                val nextInfo = getNextPrayerUseCase(todayPrayer, now = nowTime, today = today, zone = zone)
                val nextPrayerName = nextInfo?.prayerName
                val currentPrayerName = nextPrayerName?.let { getCurrentPrayer(it) }

                val tomorrowPrayer = prayerTimesList.find { it.date == tomorrowKey }
                val dashboard = getPrayerDashboardUseCase.execute(todayPrayer, tomorrowPrayer, now = nowTime, zone = zone)
                val kerahatInfo = dashboard?.kerahatInfo
                val nextKerahatInfo = dashboard?.nextKerahatInfo

                val targetEpoch = if (kerahatInfo?.isCurrentlyKerahat == true) {
                    val targetDateTime = LocalDateTime.of(today, kerahatInfo.endTime)
                    targetDateTime.atZone(zone).toInstant().toEpochMilli()
                } else {
                    nextInfo?.targetPrayerTimeInMillis
                }

                val nextKerahatStartEpoch = if (kerahatInfo?.isCurrentlyKerahat != true && nextKerahatInfo != null) {
                    val kerahatStart = LocalDateTime.of(today, nextKerahatInfo.startTime)
                    kerahatStart.atZone(zone).toInstant().toEpochMilli()
                } else {
                    null
                }

                val hijriMonths = getLocalizedStringArray(context, R.array.hijri_months, language)
                val hijriDate = resolveWidgetHijriDate(
                    todayPrayer = todayPrayer,
                    tomorrowPrayer = tomorrowPrayer,
                    nowMinutesOfDay = nowTime.hour * 60 + nowTime.minute,
                    changeAtMaghrib = prefs.hijriChangeAtMaghrib,
                    offsetDays = prefs.hijriOffsetDays,
                    hijriMonths = hijriMonths
                )

                NamazWidgetState(
                    cityName = if (location.districtName.isNotEmpty()) location.districtName else location.cityName,
                    language = language,
                    hijriDate = hijriDate,
                    todayPrayerTimes = todayPrayer.getAllPrayers(),
                    nextPrayerName = nextPrayerName,
                    nextPrayerTime = nextInfo?.prayerTime,
                    remainingMinutes = nextInfo?.remainingMinutes,
                    targetEpochMillis = targetEpoch,
                    currentPrayerName = currentPrayerName,
                    layoutPreference = layoutPreference,
                    isKerahat = kerahatInfo?.isCurrentlyKerahat == true,
                    kerahatPrayerName = kerahatInfo?.prayerName?.name,
                    kerahatRemainingMinutes = kerahatInfo?.remainingToEndMinutes ?: 0,
                    nextKerahatStartEpochMillis = nextKerahatStartEpoch
                )
            } else {
                NamazWidgetState(
                    cityName = location.cityName,
                    language = language,
                    todayPrayerTimes = emptyList(),
                    nextPrayerName = null,
                    nextPrayerTime = null,
                    remainingMinutes = null,
                    targetEpochMillis = null,
                    currentPrayerName = null,
                    layoutPreference = layoutPreference,
                    error = context.getString(R.string.error_today_times_not_found)
                )
            }
        } else {
            NamazWidgetState(
                cityName = location.cityName,
                language = language,
                todayPrayerTimes = emptyList(),
                nextPrayerName = null,
                nextPrayerTime = null,
                remainingMinutes = null,
                targetEpochMillis = null,
                currentPrayerName = null,
                layoutPreference = layoutPreference,
                error = context.getString(R.string.error_prayer_times_fetch_failed)
            )
        }
    } catch (e: Exception) {
        NamazWidgetState(
            cityName = context.getString(R.string.default_city),
            language = "tr",
            todayPrayerTimes = emptyList(),
            nextPrayerName = null,
            nextPrayerTime = null,
            remainingMinutes = null,
            targetEpochMillis = null,
            currentPrayerName = null,
            layoutPreference = layoutPreference,
            error = e.localizedMessage ?: context.getString(R.string.error_unknown)
        )
    }
}

internal fun resolveWidgetHijriDate(
    todayPrayer: PrayerTime,
    tomorrowPrayer: PrayerTime?,
    nowMinutesOfDay: Int,
    changeAtMaghrib: Boolean,
    offsetDays: Int,
    hijriMonths: Array<String>
): String {
    val baseDay = todayPrayer.hijriDay.toIntOrNull() ?: return ""
    val baseYear = todayPrayer.hijriYear.toIntOrNull() ?: return ""
    if (todayPrayer.hijriMonthNumber !in 1..12) return ""

    val todayHijri = HijriDate(baseDay, todayPrayer.hijriMonthNumber, baseYear)
    val tomorrowHijri = tomorrowPrayer?.let { t ->
        val d = t.hijriDay.toIntOrNull()
        val y = t.hijriYear.toIntOrNull()
        if (d != null && y != null && t.hijriMonthNumber in 1..12) {
            HijriDate(d, t.hijriMonthNumber, y)
        } else null
    }
    val aksamParts = todayPrayer.aksam.trim().take(5).split(":")
    val maghribMinutes = if (aksamParts.size == 2) {
        val h = aksamParts[0].toIntOrNull()
        val m = aksamParts[1].toIntOrNull()
        if (h != null && m != null) h * 60 + m else Int.MAX_VALUE
    } else {
        Int.MAX_VALUE
    }
    val adjusted = runCatching {
        HijriDateAdjuster.resolveForTime(
            todayHijri = todayHijri,
            tomorrowHijri = tomorrowHijri,
            nowMinutesOfDay = nowMinutesOfDay,
            maghribMinutesOfDay = maghribMinutes,
            changeAtMaghrib = changeAtMaghrib,
            offsetDays = offsetDays
        )
    }.getOrNull() ?: todayHijri

    val monthName = hijriMonths.getOrElse(adjusted.month - 1) { "" }
    if (monthName.isBlank()) return ""
    return "${adjusted.day} $monthName ${adjusted.year}"
}

class RefreshActionCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        LocationSyncWorker.executeNow(context)
    }
}
