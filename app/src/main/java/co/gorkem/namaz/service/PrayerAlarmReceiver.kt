package co.gorkem.namaz.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val uniqueWorkName = intent.getStringExtra("unique_work_name")

        if (intent.hasExtra("special_day_type")) {
            val specialDayType = intent.getStringExtra("special_day_type") ?: return
            val date = intent.getStringExtra("date") ?: return
            val data = androidx.work.Data.Builder()
                .putString("special_day_type", specialDayType)
                .putString("date", date)
                .build()
            val request = OneTimeWorkRequestBuilder<SpecialDayNotificationWorker>()
                .setInputData(data)
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .addTag("special_day_notification")
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                uniqueWorkName ?: "special_day_$date",
                ExistingWorkPolicy.REPLACE,
                request
            )
            return
        }

        val prayerNameStr = intent.getStringExtra("prayer_name") ?: return
        val prayerTime = intent.getStringExtra("prayer_time") ?: return
        val cityName = intent.getStringExtra("city_name") ?: ""
        val notificationId = intent.getIntExtra("notification_id", 0)
        val isIqamah = intent.getBooleanExtra("is_iqamah", false)
        val workName = uniqueWorkName ?: if (isIqamah) "iqamah_alarm_$notificationId" else "prayer_alarm_$notificationId"

        val data = androidx.work.Data.Builder()
            .putString("prayer_name", prayerNameStr)
            .putString("prayer_time", prayerTime)
            .putString("city_name", cityName)
            .putInt("notification_id", notificationId)
            .putBoolean("is_iqamah", isIqamah)
            .build()

        val request = OneTimeWorkRequestBuilder<PrayerNotificationWorker>()
            .setInputData(data)
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .addTag(if (isIqamah) "iqamah_notification" else "prayer_notification")
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            workName,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}

fun schedulePrayerAlarm(
    context: Context,
    triggerAtMillis: Long,
    intent: Intent,
    requestCode: Int
) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val pendingIntent = PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    alarmManager.cancel(pendingIntent)
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    } catch (_: Exception) {
        try {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } catch (_: Exception) {
        }
    }
}

fun cancelPrayerAlarm(context: Context, requestCode: Int) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(context, PrayerAlarmReceiver::class.java)
    val pendingIntent = PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    alarmManager.cancel(pendingIntent)
}
