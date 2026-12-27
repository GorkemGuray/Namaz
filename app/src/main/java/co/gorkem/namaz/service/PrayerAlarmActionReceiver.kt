package co.gorkem.namaz.service

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class PrayerAlarmActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        if (action == NotificationHelper.ACTION_DISMISS) {
            PrayerAudioPlayer.stop()
            if (notificationId >= 0) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(notificationId)
            }
            return
        }
        if (action == NotificationHelper.ACTION_SNOOZE) {
            PrayerAudioPlayer.stop()
            if (notificationId >= 0) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(notificationId)
            }
            val windowEnd = intent.getLongExtra(EXTRA_WINDOW_END_MS, 0L)
            val now = System.currentTimeMillis()
            if (windowEnd > 0L && windowEnd - now < SNOOZE_MIN_REMAIN_MS) return
            val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: return
            val prayerTime = intent.getStringExtra(EXTRA_PRAYER_TIME) ?: return
            val cityName = intent.getStringExtra(EXTRA_CITY_NAME) ?: ""
            val triggerAt = now + SNOOZE_DELAY_MS
            val workName = "snooze_${prayerName}_${triggerAt}"
            val alarmIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                putExtra("prayer_name", prayerName)
                putExtra("prayer_time", prayerTime)
                putExtra("city_name", cityName)
                putExtra("notification_id", notificationId)
                putExtra("window_end_ms", windowEnd)
                putExtra("unique_work_name", workName)
            }
            schedulePrayerAlarm(
                context = context.applicationContext,
                triggerAtMillis = triggerAt,
                intent = alarmIntent,
                requestCode = workName.hashCode()
            )
        }
    }

    companion object {
        const val EXTRA_NOTIFICATION_ID = "notification_id"
        const val EXTRA_PRAYER_NAME = "prayer_name"
        const val EXTRA_PRAYER_TIME = "prayer_time"
        const val EXTRA_CITY_NAME = "city_name"
        const val EXTRA_WINDOW_END_MS = "window_end_ms"
        const val SNOOZE_DELAY_MS = 10 * 60 * 1000L
        const val SNOOZE_MIN_REMAIN_MS = 15 * 60 * 1000L
    }
}
