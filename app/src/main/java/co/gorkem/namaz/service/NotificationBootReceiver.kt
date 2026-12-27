package co.gorkem.namaz.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@EntryPoint
@InstallIn(SingletonComponent::class)
interface NotificationEntryPoint {
    fun prayerNotificationScheduler(): PrayerNotificationScheduler
}

class NotificationBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
                    if (WidgetMinuteReceiver.hasActiveWidgets(appContext)) {
                        WidgetMinuteReceiver.scheduleNextMinute(appContext)
                    }
                }
                val entryPoint = EntryPointAccessors.fromApplication(
                    appContext,
                    NotificationEntryPoint::class.java
                )
                entryPoint.prayerNotificationScheduler().rescheduleFromCache(cancelExisting = true)
            } catch (_: Exception) {
            } finally {
                pendingResult.finish()
            }
        }
    }
}
