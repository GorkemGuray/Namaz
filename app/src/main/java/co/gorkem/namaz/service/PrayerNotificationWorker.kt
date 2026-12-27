package co.gorkem.namaz.service

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import co.gorkem.namaz.domain.model.PrayerName
import co.gorkem.namaz.domain.repository.UserPreferencesRepository
import co.gorkem.namaz.domain.usecase.PrayerAlertResolver
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

@HiltWorker
class PrayerNotificationWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val notificationScheduler: PrayerNotificationScheduler,
    private val userPreferencesRepository: UserPreferencesRepository
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prayerNameStr = inputData.getString("prayer_name") ?: return Result.failure()
        val prayerTime = inputData.getString("prayer_time") ?: return Result.failure()
        val cityName = inputData.getString("city_name") ?: ""
        val notificationId = inputData.getInt("notification_id", 0)

        val prayerName = try {
            PrayerName.valueOf(prayerNameStr)
        } catch (e: IllegalArgumentException) {
            return Result.failure()
        }

        val prefs = userPreferencesRepository.preferences.first()
        val isIqamah = inputData.getBoolean("is_iqamah", false)
        val resolved = PrayerAlertResolver.resolve(prayerName, prefs.prayerAlertModes, prefs.prayerVoiceEnabled)
        val voiceEnabled = if (isIqamah) false else resolved.voiceEnabled
        val windowEnd = inputData.getLong("window_end_ms", 0L)

        if (!isIqamah && !resolved.shouldNotify) {
            runCatching { notificationScheduler.rescheduleFromCache(cancelExisting = false) }
            return Result.success()
        }

        NotificationHelper.showPrayerNotification(
            context = applicationContext,
            prayerName = prayerName,
            prayerTime = prayerTime,
            cityName = cityName,
            notificationId = notificationId,
            voiceEnabled = voiceEnabled,
            fullScreenEnabled = if (isIqamah) false else prefs.fullScreenAlarmEnabled,
            windowEndAtMillis = windowEnd,
            isIqamah = isIqamah
        )

        NamazWidgetUpdater.update(applicationContext)

        runCatching { notificationScheduler.rescheduleFromCache(cancelExisting = false) }

        if (voiceEnabled) {
            runCatching {
                PrayerAudioPlayer.playWithRampSuspended(applicationContext)
            }
        }

        return Result.success()
    }
}
