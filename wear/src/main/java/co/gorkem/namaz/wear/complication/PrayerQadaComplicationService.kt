package co.gorkem.namaz.wear.complication

import android.app.PendingIntent
import android.content.Intent
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import co.gorkem.namaz.wear.MainActivity
import co.gorkem.namaz.wear.R
import co.gorkem.namaz.wear.di.WearDataEntryPoint
import dagger.hilt.EntryPoints

class PrayerQadaComplicationService : SuspendingComplicationDataSourceService() {

    private val entryPoint by lazy {
        EntryPoints.get(applicationContext, WearDataEntryPoint::class.java)
    }

    private val qadaNames = listOf("IMSAK", "OGLE", "IKINDI", "AKSAM", "YATSI")

    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        return build(type, 12, getString(R.string.wear_qada_complication_label))
    }

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData {
        val counts = entryPoint.dataLayerService.qadaCounts.value
        val total = qadaNames.sumOf { counts[it] ?: 0 }
        return build(request.complicationType, total, getString(R.string.wear_qada_complication_label))
    }

    override fun onComplicationActivated(complicationInstanceId: Int, type: ComplicationType) {}
    override fun onComplicationDeactivated(complicationInstanceId: Int) {}

    private fun build(type: ComplicationType, total: Int, title: String): ComplicationData {
        val tapIntent = PendingIntent.getActivity(
            this,
            202,
            Intent(this, MainActivity::class.java).apply {
                putExtra("open_route", "qada")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val titleText = PlainComplicationText.Builder(text = title).build()
        val text = PlainComplicationText.Builder(text = total.toString()).build()
        val contentDesc = PlainComplicationText.Builder(text = "$title $total").build()
        return when (type) {
            ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(
                text = text,
                contentDescription = contentDesc
            )
                .setTitle(titleText)
                .setTapAction(tapIntent)
                .build()
            else -> ShortTextComplicationData.Builder(
                text = text,
                contentDescription = contentDesc
            )
                .setTitle(titleText)
                .setTapAction(tapIntent)
                .build()
        }
    }
}
