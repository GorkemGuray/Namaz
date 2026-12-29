package co.gorkem.namaz.wear.complication

import android.content.Context
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.MonochromaticImageComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import co.gorkem.namaz.core.DateTimeUtils
import co.gorkem.namaz.wear.R
import co.gorkem.namaz.wear.scheduleComplicationUpdateAlarm
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.util.Locale

data class HijriDateDisplay(
    val day: Int,
    val monthNumber: Int,
    val year: Int,
    val shortMonth: String,
    val fullMonth: String,
    val shortText: String,
    val shortTitle: String,
    val longText: String
)

fun resolveHijriDateDisplay(
    today: LocalDate = LocalDate.now(),
    locale: Locale = Locale.getDefault(),
    monthNames: Array<String>
): HijriDateDisplay {
    val hijrah = HijrahDate.from(today)
    val day = hijrah.get(ChronoField.DAY_OF_MONTH)
    val monthNumber = hijrah.get(ChronoField.MONTH_OF_YEAR)
    val year = hijrah.get(ChronoField.YEAR)
    val shortMonth = DateTimeUtils.getShortHijriMonth(monthNumber, locale)
    val fullMonth = monthNames.getOrElse(monthNumber - 1) { shortMonth }

    return HijriDateDisplay(
        day = day,
        monthNumber = monthNumber,
        year = year,
        shortMonth = shortMonth,
        fullMonth = fullMonth,
        shortText = day.toString(),
        shortTitle = shortMonth,
        longText = "$day $fullMonth $year"
    )
}

fun resolveHijriComplicationPreviewTexts(
    type: ComplicationType,
    getString: (Int) -> String
): ComplicationPreviewModel? {
    val label = getString(R.string.wear_hijri_date_label)
    return when (type) {
        ComplicationType.SHORT_TEXT -> ComplicationPreviewModel(
            type = type,
            text = "15",
            title = getString(R.string.wear_preview_hijri_short_month),
            isStaticText = true
        )
        ComplicationType.LONG_TEXT -> ComplicationPreviewModel(
            type = type,
            text = getString(R.string.wear_preview_hijri_long),
            title = label,
            isStaticText = true
        )
        ComplicationType.MONOCHROMATIC_IMAGE -> ComplicationPreviewModel(
            type = type,
            text = "",
            title = label,
            isStaticText = true
        )
        else -> null
    }
}

fun resolveHijriComplicationPreview(
    context: Context,
    type: ComplicationType
): ComplicationData? {
    val model = resolveHijriComplicationPreviewTexts(type) { context.getString(it) } ?: return null
    val contentDesc = PlainComplicationText.Builder(text = context.getString(R.string.wear_hijri_date_label)).build()
    val icon = buildMonochromaticImage(context, R.drawable.ic_complication_hijri)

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

        ComplicationType.MONOCHROMATIC_IMAGE -> MonochromaticImageComplicationData.Builder(
            monochromaticImage = icon,
            contentDescription = contentDesc
        ).build()

        else -> null
    }
}

class HijriDateComplicationService : SuspendingComplicationDataSourceService() {

    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        return resolveHijriComplicationPreview(this, type)
    }

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val locale = resources.configuration.locales[0] ?: Locale.getDefault()
        val monthNames = resources.getStringArray(R.array.wear_hijri_months)
        val display = resolveHijriDateDisplay(today, locale, monthNames)

        val nextMidnightMillis = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        scheduleComplicationUpdateAlarm(this, nextMidnightMillis, 1003)

        val tapIntent = buildComplicationTapAction(this, 103)
        val icon = buildMonochromaticImage(this, R.drawable.ic_complication_hijri)
        val contentDesc = PlainComplicationText.Builder(
            text = "${getString(R.string.wear_hijri_date_label)} ${display.longText}"
        ).build()

        return when (request.complicationType) {
            ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(
                text = PlainComplicationText.Builder(display.shortText).build(),
                contentDescription = contentDesc
            )
                .setTitle(PlainComplicationText.Builder(display.shortTitle).build())
                .setMonochromaticImage(icon)
                .setTapAction(tapIntent)
                .build()

            ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(
                text = PlainComplicationText.Builder(display.longText).build(),
                contentDescription = contentDesc
            )
                .setTitle(PlainComplicationText.Builder(getString(R.string.wear_hijri_date_label)).build())
                .setMonochromaticImage(icon)
                .setTapAction(tapIntent)
                .build()

            ComplicationType.MONOCHROMATIC_IMAGE -> MonochromaticImageComplicationData.Builder(
                monochromaticImage = icon,
                contentDescription = contentDesc
            )
                .setTapAction(tapIntent)
                .build()

            else -> null
        }
    }

    override fun onComplicationActivated(complicationInstanceId: Int, type: ComplicationType) {}
    override fun onComplicationDeactivated(complicationInstanceId: Int) {}
}
