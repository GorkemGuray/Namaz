package co.gorkem.namaz.wear.complication

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester

class ComplicationUpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val services = listOf(
            PrayerComplicationService::class.java,
            PrayerCountdownComplicationService::class.java,
            HijriDateComplicationService::class.java
        )
        for (service in services) {
            try {
                ComplicationDataSourceUpdateRequester.create(
                    context = context,
                    complicationDataSourceComponent = ComponentName(context, service)
                ).requestUpdateAll()
            } catch (_: Exception) {
                // Ignore
            }
        }
    }
}
