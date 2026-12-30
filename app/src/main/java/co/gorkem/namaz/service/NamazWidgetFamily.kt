package co.gorkem.namaz.service

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.action.clickable
import androidx.glance.action.actionStartActivity
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.glance.ColorFilter
import androidx.glance.Image
import androidx.glance.ImageProvider
import co.gorkem.namaz.BuildConfig
import co.gorkem.namaz.MainActivity
import co.gorkem.namaz.R
import co.gorkem.namaz.domain.model.PrayerName
import co.gorkem.namaz.ui.theme.AppThemeSelection
import co.gorkem.namaz.ui.theme.AppThemeUtils
import dagger.hilt.android.EntryPointAccessors

data class WidgetListRow(
    val prayerName: PrayerName,
    val time: String,
    val isNext: Boolean
)

internal fun buildWidgetListRows(
    times: List<Pair<PrayerName, String>>,
    nextPrayerName: PrayerName?
): List<WidgetListRow> = times.map { (name, time) ->
    WidgetListRow(prayerName = name, time = time, isNext = name == nextPrayerName)
}

class NamazMiniWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            NamazWidgetEntryPoint::class.java
        )
        val appWidgetId = try {
            GlanceAppWidgetManager(context).getAppWidgetId(id)
        } catch (_: Exception) {
            AppWidgetManager.INVALID_APPWIDGET_ID
        }
        provideContent {
            val ctx = LocalContext.current
            val prefsFlow = remember { entryPoint.userPreferencesRepository().preferences }
            val prefsState by prefsFlow.collectAsState(initial = null)
            val state by produceState<NamazWidgetState?>(
                initialValue = null,
                prefsState
            ) {
                val currentPrefs = prefsState
                if (currentPrefs != null) {
                    val loaded = loadWidgetState(ctx, entryPoint, currentPrefs, NamazWidgetPrefs.LAYOUT_COMPACT)
                    value = loaded
                    loaded.nextKerahatStartEpochMillis?.let { epoch ->
                        val target = loaded.targetEpochMillis
                        WidgetAlarm.schedulePrayerTransitionAlarm(ctx, minOf(epoch, target ?: epoch))
                    } ?: loaded.targetEpochMillis?.let { WidgetAlarm.schedulePrayerTransitionAlarm(ctx, it) }
                }
            }
            val current = state
            if (current == null) {
                LoadingContent()
            } else {
                val appTheme = AppThemeSelection.values().getOrElse(prefsState?.appTheme ?: 0) { AppThemeSelection.EMERALD_OASIS }
                val widgetColors = AppThemeUtils.getGlanceColors(appTheme)
                GlanceTheme(colors = widgetColors) {
                    MiniWidgetContent(current, appTheme)
                }
            }
        }
    }
}

class NamazListWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            NamazWidgetEntryPoint::class.java
        )
        val appWidgetId = try {
            GlanceAppWidgetManager(context).getAppWidgetId(id)
        } catch (_: Exception) {
            AppWidgetManager.INVALID_APPWIDGET_ID
        }
        provideContent {
            val ctx = LocalContext.current
            val prefsFlow = remember { entryPoint.userPreferencesRepository().preferences }
            val prefsState by prefsFlow.collectAsState(initial = null)
            val state by produceState<NamazWidgetState?>(
                initialValue = null,
                prefsState
            ) {
                val currentPrefs = prefsState
                if (currentPrefs != null) {
                    val loaded = loadWidgetState(ctx, entryPoint, currentPrefs, NamazWidgetPrefs.LAYOUT_EXPANDED)
                    value = loaded
                    loaded.nextKerahatStartEpochMillis?.let { epoch ->
                        val target = loaded.targetEpochMillis
                        WidgetAlarm.schedulePrayerTransitionAlarm(ctx, minOf(epoch, target ?: epoch))
                    } ?: loaded.targetEpochMillis?.let { WidgetAlarm.schedulePrayerTransitionAlarm(ctx, it) }
                }
            }
            val current = state
            if (current == null) {
                LoadingContent()
            } else {
                val appTheme = AppThemeSelection.values().getOrElse(prefsState?.appTheme ?: 0) { AppThemeSelection.EMERALD_OASIS }
                val widgetColors = AppThemeUtils.getGlanceColors(appTheme)
                GlanceTheme(colors = widgetColors) {
                    ListWidgetContent(current, appTheme)
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
internal fun MiniWidgetContent(state: NamazWidgetState, appTheme: AppThemeSelection) {
    val context = LocalContext.current
    if (state.error != null) {
        ErrorContent(state.error)
        return
    }
    val nextName = state.nextPrayerName
    val nextTime = state.nextPrayerTime
    if (nextName == null || nextTime == null) {
        LoadingContent()
        return
    }
    val localizedName = getLocalizedString(context, nextName.nameRes, state.language)
    val onSurface = GlanceTheme.colors.onSurface
    val onSurfaceVariant = GlanceTheme.colors.onSurfaceVariant
    val primary = GlanceTheme.colors.primary
    val chronometerText = formatRemainingTime(state.remainingMinutes ?: 0L, state.language)

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .cornerRadius(android.R.dimen.system_app_widget_background_radius)
            .padding(6.dp)
            .clickable(actionStartActivity<MainActivity>())
    ) {
        Column(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (state.isKerahat) {
                Box(
                    modifier = GlanceModifier
                        .background(GlanceTheme.colors.error)
                        .cornerRadius(8.dp)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (state.language == "en") "Kerahat" else "Kerahat",
                        style = TextStyle(
                            color = GlanceTheme.colors.onError,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
                Spacer(modifier = GlanceModifier.height(4.dp))
            }
            Text(
                text = localizedName,
                style = TextStyle(color = primary, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            Text(
                text = nextTime,
                style = TextStyle(color = onSurface, fontSize = 19.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            Text(
                text = chronometerText,
                style = TextStyle(color = onSurfaceVariant, fontSize = 8.sp),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = state.cityName,
                style = TextStyle(color = onSurfaceVariant, fontSize = 8.sp),
                maxLines = 1
            )
        }
    }
}

@androidx.compose.runtime.Composable
internal fun ListWidgetContent(state: NamazWidgetState, appTheme: AppThemeSelection) {
    val context = LocalContext.current
    if (state.error != null) {
        ErrorContent(state.error)
        return
    }
    val onSurface = GlanceTheme.colors.onSurface
    val onSurfaceVariant = GlanceTheme.colors.onSurfaceVariant
    val primary = GlanceTheme.colors.primary
    val rows = buildWidgetListRows(state.todayPrayerTimes, state.nextPrayerName)
    val nextName = state.nextPrayerName
    val localizedNext = nextName?.let { getLocalizedString(context, it.nameRes, state.language) } ?: ""

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .cornerRadius(android.R.dimen.system_app_widget_background_radius)
            .padding(12.dp)
            .clickable(actionStartActivity<MainActivity>())
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = state.cityName,
                    style = TextStyle(color = onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
                if (localizedNext.isNotEmpty() && state.nextPrayerTime != null) {
                    Text(
                        text = "$localizedNext ${state.nextPrayerTime}",
                        style = TextStyle(color = primary, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }
            if (state.hijriDate.isNotBlank()) {
                Text(
                    text = state.hijriDate,
                    style = TextStyle(color = onSurfaceVariant, fontSize = 10.sp),
                    maxLines = 1
                )
            }
            if (state.isKerahat) {
                Text(
                    text = if (state.language == "en") "Kerahat time" else "Kerahat vakti",
                    style = TextStyle(color = GlanceTheme.colors.error, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.height(6.dp))
            rows.forEach { row ->
                val localizedName = getLocalizedString(context, row.prayerName.nameRes, state.language)
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = localizedName,
                        style = TextStyle(
                            color = if (row.isNext) primary else onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = if (row.isNext) FontWeight.Bold else FontWeight.Normal
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Text(
                        text = row.time,
                        style = TextStyle(
                            color = if (row.isNext) primary else onSurface,
                            fontSize = 12.sp,
                            fontWeight = if (row.isNext) FontWeight.Bold else FontWeight.Normal
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

class NamazMiniWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NamazMiniWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetMinuteReceiver.scheduleNextMinute(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        if (!WidgetMinuteReceiver.hasActiveWidgets(context)) {
            WidgetMinuteReceiver.cancelMinuteUpdates(context)
        }
    }
}

class NamazListWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NamazListWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetMinuteReceiver.scheduleNextMinute(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        if (!WidgetMinuteReceiver.hasActiveWidgets(context)) {
            WidgetMinuteReceiver.cancelMinuteUpdates(context)
        }
    }
}
