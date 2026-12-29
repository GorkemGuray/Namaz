package co.gorkem.namaz.wear.complication

import android.app.PendingIntent
import android.content.Context
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.CountDownTimeReference
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.RangedValueComplicationData
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.data.TimeDifferenceComplicationText
import androidx.wear.watchface.complications.data.TimeDifferenceStyle
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import co.gorkem.namaz.wear.R
import co.gorkem.namaz.wear.di.WearDataEntryPoint
import co.gorkem.namaz.wear.prayerNameFromEnum
import co.gorkem.namaz.wear.safeZoneId
import co.gorkem.namaz.wear.scheduleComplicationUpdateAlarm
import co.gorkem.namaz.wear.tile.DisplaySource
import co.gorkem.namaz.wear.tile.ResolvedDisplay
import co.gorkem.namaz.wear.tile.resolveDisplayData
import dagger.hilt.EntryPoints
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class PrayerCountdownComplicationService : SuspendingComplicationDataSourceService() {

    private val entryPoint by lazy {
        EntryPoints.get(applicationContext, WearDataEntryPoint::class.java)
    }

    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        return resolveCountdownComplicationPreview(this, type)
    }

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        val tapIntent = buildComplicationTapAction(this, 102)
        val data = kotlinx.coroutines.withTimeoutOrNull(2000L) {
            entryPoint.dataLayerService.getLatestPrayerData()
        }

        val resolved = resolveDisplayData(
            live = data,
            cached = data,
            nowMillis = System.currentTimeMillis()
        )

        if (resolved.source == DisplaySource.EMPTY) {
            scheduleComplicationUpdateAlarm(this, System.currentTimeMillis() + 5 * 60 * 1000L, 1002)
            return buildPlaceholderData(request.complicationType, tapIntent)
        }

        return buildData(request.complicationType, resolved, tapIntent)
            ?: buildPlaceholderData(request.complicationType, tapIntent)
    }

    override fun onComplicationActivated(complicationInstanceId: Int, type: ComplicationType) {}
    override fun onComplicationDeactivated(complicationInstanceId: Int) {}

    private fun buildPlaceholderData(type: ComplicationType, tapAction: PendingIntent): ComplicationData? {
        val placeholder = PlainComplicationText.Builder(text = "--").build()
        val title = PlainComplicationText.Builder(text = getString(R.string.wear_prayer)).build()
        val contentDesc = PlainComplicationText.Builder(text = getString(R.string.wear_countdown_label)).build()
        val icon = buildMonochromaticImage(this, R.drawable.ic_complication_countdown)

        return when (type) {
            ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(
                text = placeholder,
                contentDescription = contentDesc
            )
                .setTitle(title)
                .setMonochromaticImage(icon)
                .setTapAction(tapAction)
                .build()

            ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(
                text = PlainComplicationText.Builder(getString(R.string.wear_loading)).build(),
                contentDescription = contentDesc
            )
                .setTitle(PlainComplicationText.Builder(getString(R.string.wear_prayer_times)).build())
                .setMonochromaticImage(icon)
                .setTapAction(tapAction)
                .build()

            ComplicationType.RANGED_VALUE -> RangedValueComplicationData.Builder(
                value = 0f,
                min = 0f,
                max = 100f,
                contentDescription = contentDesc
            )
                .setText(placeholder)
                .setTitle(title)
                .setMonochromaticImage(icon)
                .setTapAction(tapAction)
                .build()

            else -> null
        }
    }

    private fun buildData(
        type: ComplicationType,
        resolved: ResolvedDisplay,
        tapAction: PendingIntent
    ): ComplicationData? {
        val data = resolved.data ?: return null
        val zone = safeZoneId(data.timezone)
        val now = LocalTime.now(zone)
        val today = LocalDate.now(zone)

        val progress = calculatePrayerWindowProgress(data.prayers, now, today, zone)
        val nextPrayer = progress?.nextPrayer ?: data.nextPrayer ?: return null

        scheduleComplicationUpdateAlarm(this, nextPrayer.targetTimeMillis, 1002)

        val targetInstant = Instant.ofEpochMilli(nextPrayer.targetTimeMillis)
        val timeDiffText = TimeDifferenceComplicationText.Builder(
            style = TimeDifferenceStyle.SHORT_DUAL_UNIT,
            countDownTimeReference = CountDownTimeReference(targetInstant)
        ).build()

        val prayerLabel = prayerNameFromEnum(this, nextPrayer.name)
        val icon = buildMonochromaticImage(this, R.drawable.ic_complication_countdown)
        val contentDesc = PlainComplicationText.Builder(
            text = "$prayerLabel ${nextPrayer.time}"
        ).build()

        return when (type) {
            ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(
                text = timeDiffText,
                contentDescription = contentDesc
            )
                .setTitle(PlainComplicationText.Builder(prayerLabel).build())
                .setMonochromaticImage(icon)
                .setTapAction(tapAction)
                .build()

            ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(
                text = timeDiffText,
                contentDescription = contentDesc
            )
                .setTitle(PlainComplicationText.Builder("$prayerLabel \u00B7 ${nextPrayer.time}").build())
                .setMonochromaticImage(icon)
                .setTapAction(tapAction)
                .build()

            ComplicationType.RANGED_VALUE -> {
                val maxVal = (progress?.totalMinutes ?: 100L).toFloat().coerceAtLeast(1f)
                val currentVal = (progress?.elapsedMinutes ?: 0L).toFloat().coerceIn(0f, maxVal)
                RangedValueComplicationData.Builder(
                    value = currentVal,
                    min = 0f,
                    max = maxVal,
                    contentDescription = contentDesc
                )
                    .setText(timeDiffText)
                    .setTitle(PlainComplicationText.Builder(prayerLabel).build())
                    .setMonochromaticImage(icon)
                    .setTapAction(tapAction)
                    .build()
            }

            else -> null
        }
    }
}

fun resolveCountdownComplicationPreviewTexts(
    type: ComplicationType,
    getString: (Int) -> String
): ComplicationPreviewModel? {
    val aksam = getString(R.string.prayer_aksam)
    val shortCountdown = getString(R.string.wear_preview_countdown_short)
    val longCountdown = getString(R.string.wear_preview_countdown)
    return when (type) {
        ComplicationType.SHORT_TEXT -> ComplicationPreviewModel(
            type = type,
            text = shortCountdown,
            title = aksam,
            isStaticText = true
        )
        ComplicationType.LONG_TEXT -> ComplicationPreviewModel(
            type = type,
            text = longCountdown,
            title = "$aksam \u00B7 20:28",
            isStaticText = true
        )
        ComplicationType.RANGED_VALUE -> ComplicationPreviewModel(
            type = type,
            text = shortCountdown,
            title = aksam,
            isStaticText = true,
            value = 70f,
            min = 0f,
            max = 100f
        )
        else -> null
    }
}

fun resolveCountdownComplicationPreview(
    context: Context,
    type: ComplicationType
): ComplicationData? {
    val model = resolveCountdownComplicationPreviewTexts(type) { context.getString(it) } ?: return null
    val contentDesc = PlainComplicationText.Builder(text = context.getString(R.string.wear_countdown_label)).build()
    val icon = buildMonochromaticImage(context, R.drawable.ic_complication_countdown)

    return when (type) {
        ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(
            text = PlainComplicationText.Builder(model.text).build(),
            contentDescription = contentDesc
        )
            .setTitle(PlainComplicationText.Builder(model.title).build())
            .setMonochromaticImage(icon)
            .build()

        ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(
            text = PlainComplicationText.Builder(model.text).build(),
            contentDescription = contentDesc
        )
            .setTitle(PlainComplicationText.Builder(model.title).build())
            .setMonochromaticImage(icon)
            .build()

        ComplicationType.RANGED_VALUE -> RangedValueComplicationData.Builder(
            value = model.value,
            min = model.min,
            max = model.max,
            contentDescription = contentDesc
        )
            .setText(PlainComplicationText.Builder(model.text).build())
            .setTitle(PlainComplicationText.Builder(model.title).build())
            .setMonochromaticImage(icon)
            .build()

        else -> null
    }
}
