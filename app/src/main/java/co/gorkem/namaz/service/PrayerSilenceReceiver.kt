package co.gorkem.namaz.service

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class PrayerSilenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (!manager.isNotificationPolicyAccessGranted) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        when (intent.action) {
            ACTION_START -> {
                if (prefs.getInt(KEY_PREVIOUS_FILTER, -1) == -1) {
                    prefs.edit().putInt(KEY_PREVIOUS_FILTER, manager.currentInterruptionFilter).apply()
                }
                runCatching { manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE) }
            }
            ACTION_END -> {
                val previous = prefs.getInt(KEY_PREVIOUS_FILTER, NotificationManager.INTERRUPTION_FILTER_ALL)
                runCatching { manager.setInterruptionFilter(previous) }
                prefs.edit().remove(KEY_PREVIOUS_FILTER).apply()
            }
        }
    }

    companion object {
        const val ACTION_START = "co.gorkem.namaz.ACTION_PRAYER_SILENCE_START"
        const val ACTION_END = "co.gorkem.namaz.ACTION_PRAYER_SILENCE_END"
        private const val PREFS_NAME = "prayer_silence_prefs"
        private const val KEY_PREVIOUS_FILTER = "previous_filter"

        fun schedule(context: Context, triggerAtMillis: Long, action: String, requestCode: Int) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager ?: return
            val pendingIntent = android.app.PendingIntent.getBroadcast(
                context,
                requestCode,
                Intent(context, PrayerSilenceReceiver::class.java).setAction(action),
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                } else {
                    alarmManager.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                }
            }
        }

        fun cancel(context: Context, requestCode: Int) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager ?: return
            val pendingIntent = android.app.PendingIntent.getBroadcast(
                context,
                requestCode,
                Intent(context, PrayerSilenceReceiver::class.java),
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)
        }
    }
}
