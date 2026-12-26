package co.gorkem.namaz.wear.tile

import android.content.Context
import androidx.wear.protolayout.LayoutElementBuilders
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
import java.time.LocalDate
import java.time.LocalTime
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
    now: LocalTime = LocalTime.now(),
    today: LocalDate = LocalDate.now(),
    nowMillis: Long = System.currentTimeMillis()
): TileDisplayTexts {
    val kerahat = resolveEffectiveKerahat(data?.kerahat, data?.timestamp ?: nowMillis, nowMillis)
    val kerahatBadge = if (kerahat != null && kerahat.isCurrentlyKerahat) {
        "⚠️ " + getString(R.string.wear_kerahat_active) + " (-${kerahat.remainingMinutes}dk)"
    } else {
        null
    }

    val (text, subText) = if (data == null) {
        getString(R.string.wear_loading) to getString(R.string.wear_prayer_times)
    } else {
        val nextPrayer = calculateNextPrayer(data.prayers, now, today) ?: data.nextPrayer
        if (nextPrayer != null) {
            val remaining = calculateNextPrayer(data.prayers, now, today)?.remainingMinutes
                ?: nextPrayer.remainingMinutes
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

    val columnBuilder = LayoutElementBuilders.Column.Builder()

    if (texts.kerahatBadge != null) {
        columnBuilder.addContent(
            LayoutElementBuilders.Text.Builder()
                .setText(texts.kerahatBadge)
                .build()
        )
    }

    columnBuilder
        .addContent(
            LayoutElementBuilders.Text.Builder()
                .setText(texts.mainText)
                .build()
        )
        .addContent(
            LayoutElementBuilders.Text.Builder()
                .setText(texts.subText)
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
