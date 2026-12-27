package co.gorkem.namaz.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import co.gorkem.namaz.MainActivity
import co.gorkem.namaz.R
import co.gorkem.namaz.LocaleManager
import co.gorkem.namaz.domain.model.PrayerName

object NotificationHelper {
    const val CHANNEL_ID = "namaz_prayer_times"
    const val VOICE_CHANNEL_ID = "namaz_prayer_times_voice"
    const val ONGOING_CHANNEL_ID = "namaz_ongoing_countdown"
    const val TEST_NOTIFICATION_ID = 8888
    const val ONGOING_NOTIFICATION_ID = 7777
    const val ACTION_SNOOZE = "co.gorkem.namaz.action.PRAYER_SNOOZE"
    const val ACTION_DISMISS = "co.gorkem.namaz.action.PRAYER_DISMISS"

    fun resolveNotificationChannelId(prayerVoiceEnabled: Boolean): String {
        return if (prayerVoiceEnabled) VOICE_CHANNEL_ID else CHANNEL_ID
    }

    fun getEzanSoundUriString(packageName: String): String {
        return "${ContentResolver.SCHEME_ANDROID_RESOURCE}://$packageName/${R.raw.ezan}"
    }

    fun getEzanSoundUri(context: Context): Uri {
        return Uri.parse(getEzanSoundUriString(context.packageName))
    }

    fun getChannelSoundUriString(packageName: String, channelId: String): String? {
        return if (channelId == VOICE_CHANNEL_ID) {
            getEzanSoundUriString(packageName)
        } else {
            null
        }
    }

    fun getSoundUriString(packageName: String, voiceEnabled: Boolean): String? {
        return if (voiceEnabled) getEzanSoundUriString(packageName) else null
    }

    fun getNotificationSoundUri(context: Context, voiceEnabled: Boolean): Uri? {
        return if (voiceEnabled) getEzanSoundUri(context) else null
    }

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val channel = NotificationChannel(
                CHANNEL_ID,
                LocaleManager.applyLocale(context).getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = LocaleManager.applyLocale(context).getString(R.string.notification_channel_desc)
                setShowBadge(true)
                setSound(null, null)
            }
            notificationManager.createNotificationChannel(channel)

            // Re-create voice channel if it previously existed without sound
            val existingVoiceChannel = notificationManager.getNotificationChannel(VOICE_CHANNEL_ID)
            if (existingVoiceChannel != null && existingVoiceChannel.sound == null) {
                notificationManager.deleteNotificationChannel(VOICE_CHANNEL_ID)
            }

            val soundUri = getEzanSoundUri(context)
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .build()

            val voiceChannel = NotificationChannel(
                VOICE_CHANNEL_ID,
                LocaleManager.applyLocale(context).getString(R.string.notification_channel_prayer_voice_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = LocaleManager.applyLocale(context).getString(R.string.notification_channel_prayer_voice_desc)
                setShowBadge(true)
                setSound(soundUri, audioAttributes)
            }
            notificationManager.createNotificationChannel(voiceChannel)

            val ongoingChannel = NotificationChannel(
                ONGOING_CHANNEL_ID,
                LocaleManager.applyLocale(context).getString(R.string.ongoing_notification_title),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            }
            notificationManager.createNotificationChannel(ongoingChannel)
        }
    }

    fun showPrayerNotification(
        context: Context,
        prayerName: PrayerName,
        prayerTime: String,
        cityName: String,
        notificationId: Int,
        voiceEnabled: Boolean = false,
        fullScreenEnabled: Boolean = false,
        windowEndAtMillis: Long = 0L,
        isIqamah: Boolean = false
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val localizedPrayerName = getNotificationPrayerName(context, prayerName)
        val title = if (isIqamah) {
            LocaleManager.applyLocale(context).getString(R.string.iqamah_notification_title_format, localizedPrayerName)
        } else {
            LocaleManager.applyLocale(context).getString(R.string.notification_title_format, localizedPrayerName)
        }
        val text = if (isIqamah) {
            LocaleManager.applyLocale(context).getString(R.string.iqamah_notification_text_format, prayerTime, cityName)
        } else {
            LocaleManager.applyLocale(context).getString(R.string.notification_text_format, prayerTime, cityName)
        }
        val bigText = if (isIqamah) text else LocaleManager.applyLocale(context).getString(R.string.notification_big_text_format, localizedPrayerName, prayerTime, cityName)

        val prayerColor = getPrayerColor(prayerName)
        val largeIconBitmap = getBitmapFromVectorDrawable(context, getIconResId(prayerName), prayerColor)

        val channelId = resolveNotificationChannelId(voiceEnabled)
        val actionIntent = Intent(context, PrayerAlarmActionReceiver::class.java).apply {
            putExtra(PrayerAlarmActionReceiver.EXTRA_PRAYER_NAME, prayerName.name)
            putExtra(PrayerAlarmActionReceiver.EXTRA_PRAYER_TIME, prayerTime)
            putExtra(PrayerAlarmActionReceiver.EXTRA_CITY_NAME, cityName)
            putExtra(PrayerAlarmActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            putExtra(PrayerAlarmActionReceiver.EXTRA_WINDOW_END_MS, windowEndAtMillis)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            notificationId * 10 + 1,
            Intent(actionIntent).setAction(ACTION_SNOOZE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val dismissPending = PendingIntent.getBroadcast(
            context,
            notificationId * 10 + 2,
            Intent(actionIntent).setAction(ACTION_DISMISS),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val snoozeLabel = LocaleManager.applyLocale(context).getString(R.string.notification_action_snooze)
        val dismissLabel = LocaleManager.applyLocale(context).getString(R.string.notification_action_dismiss)
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(getIconResId(prayerName))
            .setLargeIcon(largeIconBitmap)
            .setColor(prayerColor)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setShowWhen(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .addAction(0, snoozeLabel, snoozePending)
            .addAction(0, dismissLabel, dismissPending)
            .apply {
                if (voiceEnabled) {
                    setSilent(true)
                }
            }
        if (fullScreenEnabled && !isIqamah && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val fullScreenIntent = Intent(context, PrayerAlarmActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(PrayerAlarmActionReceiver.EXTRA_PRAYER_NAME, prayerName.name)
                putExtra(PrayerAlarmActionReceiver.EXTRA_PRAYER_TIME, prayerTime)
                putExtra(PrayerAlarmActionReceiver.EXTRA_CITY_NAME, cityName)
                putExtra(PrayerAlarmActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
                putExtra(PrayerAlarmActionReceiver.EXTRA_WINDOW_END_MS, windowEndAtMillis)
            }
            val fullScreenPending = PendingIntent.getActivity(
                context,
                notificationId * 10 + 3,
                fullScreenIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.setFullScreenIntent(fullScreenPending, true)
        }
        NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    }

    fun showTestPrayerNotification(context: Context) {
        showPrayerNotification(
            context = context,
            prayerName = PrayerName.OGLE,
            prayerTime = "13:05",
            cityName = LocaleManager.applyLocale(context).getString(R.string.test_notification_city),
            notificationId = TEST_NOTIFICATION_ID,
            voiceEnabled = true
        )
    }

    fun showOngoingPrayerNotification(
        context: Context,
        prayerName: PrayerName,
        prayerTime: String,
        targetTimeMillis: Long,
        cityName: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            7777,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val localizedPrayerName = getNotificationPrayerName(context, prayerName)
        val title = LocaleManager.applyLocale(context).getString(R.string.ongoing_notification_title)
        val text = LocaleManager.applyLocale(context).getString(R.string.ongoing_notification_text, localizedPrayerName, prayerTime)
        val notification = NotificationCompat.Builder(context, ONGOING_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setColor(getPrayerColor(prayerName))
            .setContentTitle(title)
            .setContentText(text)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setWhen(targetTimeMillis)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setContentIntent(pendingIntent)
            .build()
        NotificationManagerCompat.from(context).notify(ONGOING_NOTIFICATION_ID, notification)
    }

    fun cancelOngoingNotification(context: Context) {
        NotificationManagerCompat.from(context).cancel(ONGOING_NOTIFICATION_ID)
    }

    fun showSpecialDayNotification(
        context: Context,
        title: String,
        message: String,
        notificationId: Int = 9999
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setShowWhen(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    private fun getNotificationPrayerName(context: Context, prayerName: PrayerName): String {
        val resId = when (prayerName) {
            PrayerName.IMSAK -> R.string.notification_prayer_imsak
            PrayerName.GUNES -> R.string.notification_prayer_gunes
            PrayerName.OGLE -> R.string.notification_prayer_ogle
            PrayerName.IKINDI -> R.string.notification_prayer_ikindi
            PrayerName.AKSAM -> R.string.notification_prayer_aksam
            PrayerName.YATSI -> R.string.notification_prayer_yatsi
        }
        return LocaleManager.applyLocale(context).getString(resId)
    }

    private fun getPrayerColor(prayerName: PrayerName): Int {
        return when (prayerName) {
            PrayerName.IMSAK -> android.graphics.Color.parseColor("#1A3A5C")
            PrayerName.GUNES -> android.graphics.Color.parseColor("#D48820")
            PrayerName.OGLE -> android.graphics.Color.parseColor("#C4A000")
            PrayerName.IKINDI -> android.graphics.Color.parseColor("#B86030")
            PrayerName.AKSAM -> android.graphics.Color.parseColor("#9C3A3A")
            PrayerName.YATSI -> android.graphics.Color.parseColor("#3A2A6A")
        }
    }

    private fun getIconResId(prayerName: PrayerName): Int {
        return when (prayerName) {
            PrayerName.IMSAK -> R.drawable.ic_prayer_imsak
            PrayerName.GUNES -> R.drawable.ic_prayer_gunes
            PrayerName.OGLE -> R.drawable.ic_prayer_ogle
            PrayerName.IKINDI -> R.drawable.ic_prayer_ikindi
            PrayerName.AKSAM -> R.drawable.ic_prayer_aksam
            PrayerName.YATSI -> R.drawable.ic_prayer_yatsi
        }
    }

    private fun getBitmapFromVectorDrawable(context: Context, drawableId: Int, bgColor: Int): android.graphics.Bitmap? {
        val drawable = ContextCompat.getDrawable(context, drawableId) ?: return null
        
        val size = 120
        val bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
        }
        val radius = size / 2f
        canvas.drawCircle(radius, radius, radius, paint)
        
        val padding = 28
        drawable.setBounds(padding, padding, size - padding, size - padding)
        drawable.draw(canvas)
        
        return bitmap
    }
}
