package co.gorkem.namaz.wear.tile

import android.content.Context
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.DimensionBuilders
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.expression.ProtoLayoutExperimental
import androidx.wear.protolayout.ResourceBuilders as ProtoResourceBuilders
import androidx.wear.protolayout.TimelineBuilders as ProtoTimelineBuilders
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import co.gorkem.namaz.wear.R
import co.gorkem.namaz.wear.data.WearPrayerData
import co.gorkem.namaz.wear.di.WearDataEntryPoint
import co.gorkem.namaz.wear.calculateNextPrayer
import co.gorkem.namaz.wear.prayerNameFromEnum
import co.gorkem.namaz.wear.resolveEffectiveKerahat
import co.gorkem.namaz.wear.safeZoneId
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import com.google.android.horologist.annotations.ExperimentalHorologistApi
import com.google.android.horologist.tiles.SuspendingTileService
import dagger.hilt.EntryPoints

const val STALE_CACHE_MILLIS = 24 * 60 * 60 * 1000L

enum class DisplaySource { LIVE, CACHE, EMPTY, PREVIEW }

data class ResolvedDisplay(
    val data: WearPrayerData?,
    val source: DisplaySource
)

data class TileDisplayTexts(
    val kerahatBadge: String?,
    val mainText: String,
    val subText: String
)

fun isCacheUsable(data: WearPrayerData?, nowMillis: Long): Boolean {
    if (data == null) return false
    return nowMillis - data.timestamp < STALE_CACHE_MILLIS
}

fun resolveDisplayData(
    live: WearPrayerData?,
    cached: WearPrayerData?,
    nowMillis: Long
): ResolvedDisplay {
    if (isCacheUsable(live, nowMillis)) {
        return ResolvedDisplay(live, DisplaySource.LIVE)
    }
    if (isCacheUsable(cached, nowMillis)) {
        return ResolvedDisplay(cached, DisplaySource.CACHE)
    }
    val staleFallback = live ?: cached
    if (staleFallback != null) {
        return ResolvedDisplay(staleFallback, DisplaySource.CACHE)
    }
    return ResolvedDisplay(null, DisplaySource.EMPTY)
}

fun resolveTileTexts(
    data: WearPrayerData?,
    source: DisplaySource,
    getString: (Int) -> String,
    prayerNameResolver: (String) -> String,
    now: LocalTime? = null,
    today: LocalDate? = null,
    nowMillis: Long? = null
): TileDisplayTexts {
    val zone = safeZoneId(data?.timezone)
    val effectiveNow = now ?: LocalTime.now(zone)
    val effectiveToday = today ?: LocalDate.now(zone)
    val effectiveNowMillis = nowMillis ?: System.currentTimeMillis()
    val kerahat = resolveEffectiveKerahat(data?.kerahat, data?.timestamp ?: effectiveNowMillis, effectiveNowMillis)
    val kerahatBadge = if (kerahat != null && kerahat.isCurrentlyKerahat) {
        "⚠️ " + getString(R.string.wear_kerahat_active) + " (-${kerahat.remainingMinutes}dk)"
    } else {
        null
    }

    val (text, subText) = if (data == null) {
        getString(R.string.wear_loading) to getString(R.string.wear_prayer_times)
    } else {
        val computedNext = calculateNextPrayer(data.prayers, effectiveNow, effectiveToday, zone)
        val nextPrayer = computedNext ?: data.nextPrayer
        if (nextPrayer != null) {
            val remaining = computedNext?.remainingMinutes ?: nextPrayer.remainingMinutes
            "${prayerNameResolver(nextPrayer.name)}: ${nextPrayer.time}" to
                (if (source == DisplaySource.CACHE) {
                    getString(R.string.wear_standalone_mode)
                } else {
                    remaining.toString() + getString(R.string.wear_minutes_left)
                })
        } else {
            getString(R.string.wear_prayer_times) to data.cityName
        }
    }

    return TileDisplayTexts(kerahatBadge, text, subText)
}

@androidx.annotation.OptIn(ProtoLayoutExperimental::class)
fun buildTileLayout(
    context: Context,
    resolved: ResolvedDisplay
): LayoutElementBuilders.Layout {
    val texts = resolveTileTexts(
        data = resolved.data,
        source = resolved.source,
        getString = { resId -> context.getString(resId) },
        prayerNameResolver = { enumName -> prayerNameFromEnum(context, enumName) }
    )

    val launchAction = ActionBuilders.LaunchAction.Builder()
        .setAndroidActivity(
            ActionBuilders.AndroidActivity.Builder()
                .setPackageName(context.packageName)
                .setClassName("co.gorkem.namaz.wear.MainActivity")
                .build()
        )
        .build()
    val clickable = ModifiersBuilders.Clickable.Builder()
        .setId("open_app")
        .setOnClick(launchAction)
        .build()
    val tileModifiers = ModifiersBuilders.Modifiers.Builder()
        .setClickable(clickable)
        .setSemantics(
            ModifiersBuilders.Semantics.Builder()
                .setContentDescription("${texts.mainText} ${texts.subText}")
                .build()
        )
        .build()

    val padding = ModifiersBuilders.Padding.Builder()
        .setAll(DimensionBuilders.DpProp.Builder().setValue(8f).build())
        .build()
    val columnModifiers = ModifiersBuilders.Modifiers.Builder()
        .setClickable(clickable)
        .setSemantics(
            ModifiersBuilders.Semantics.Builder()
                .setContentDescription("${texts.mainText} ${texts.subText}")
                .build()
        )
        .setPadding(padding)
        .build()
    val columnBuilder = LayoutElementBuilders.Column.Builder()
        .setModifiers(columnModifiers)

    if (texts.kerahatBadge != null) {
        columnBuilder.addContent(
            LayoutElementBuilders.Text.Builder()
                .setText(texts.kerahatBadge)
                .setFontStyle(
                    LayoutElementBuilders.FontStyle.Builder()
                        .setSize(DimensionBuilders.SpProp.Builder().setValue(11f).build())
                        .setWeight(LayoutElementBuilders.FONT_WEIGHT_MEDIUM)
                        .build()
                )
                .build()
        )
    }

    columnBuilder
        .addContent(
            LayoutElementBuilders.Text.Builder()
                .setText(texts.mainText)
                .setFontStyle(
                    LayoutElementBuilders.FontStyle.Builder()
                        .setSize(DimensionBuilders.SpProp.Builder().setValue(18f).build())
                        .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                        .build()
                )
                .build()
        )
        .addContent(
            LayoutElementBuilders.Text.Builder()
                .setText(texts.subText)
                .setFontStyle(
                    LayoutElementBuilders.FontStyle.Builder()
                        .setSize(DimensionBuilders.SpProp.Builder().setValue(12f).build())
                        .build()
                )
                .build()
        )

    return LayoutElementBuilders.Layout.Builder()
        .setRoot(columnBuilder.build())
        .build()
}

@OptIn(ExperimentalHorologistApi::class)
class PrayerTileService : SuspendingTileService() {

    private val entryPoint by lazy {
        EntryPoints.get(applicationContext, WearDataEntryPoint::class.java)
    }

    override suspend fun resourcesRequest(
        requestParams: RequestBuilders.ResourcesRequest
    ): ProtoResourceBuilders.Resources {
        return ProtoResourceBuilders.Resources.Builder().setVersion("1").build()
    }

    override suspend fun tileRequest(
        requestParams: RequestBuilders.TileRequest
    ): TileBuilders.Tile {
        val live = kotlinx.coroutines.withTimeoutOrNull(2000L) {
            entryPoint.dataLayerService.getLatestPrayerData()
        }
        val resolved = resolveDisplayData(
            live = live,
            cached = live,
            nowMillis = System.currentTimeMillis()
        )

        return TileBuilders.Tile.Builder()
            .setResourcesVersion("1")
            .setTileTimeline(
                ProtoTimelineBuilders.Timeline.Builder()
                    .addTimelineEntry(
                        ProtoTimelineBuilders.TimelineEntry.Builder()
                            .setLayout(buildTileLayout(this, resolved))
                            .build()
                    )
                    .build()
            )
            .build()
    }
}
