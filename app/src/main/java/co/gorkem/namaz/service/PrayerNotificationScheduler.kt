package co.gorkem.namaz.service

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import co.gorkem.namaz.data.local.datastore.UserPreferencesRepository
import co.gorkem.namaz.data.local.datastore.activeDataSource
import co.gorkem.namaz.data.local.datastore.getLocationInfo
import co.gorkem.namaz.data.local.room.PrayerTimeDao
import co.gorkem.namaz.data.local.room.toDomainModel
import co.gorkem.namaz.domain.model.PrayerName
import co.gorkem.namaz.domain.model.PrayerTime
import co.gorkem.namaz.domain.model.SpecialDay
import co.gorkem.namaz.domain.usecase.GetSpecialDayUseCase
import co.gorkem.namaz.util.DateTimeUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class PrayerNotificationSchedule(
    val prayerName: PrayerName,
    val prayerTime: String,
    val targetDateTime: ZonedDateTime,
    val delayMillis: Long,
    val uniqueWorkName: String,
    val notificationId: Int,
    val windowEndAtMillis: Long = 0L
)

data class SpecialDayNotificationSchedule(
    val specialDay: SpecialDay,
    val targetDateTime: ZonedDateTime,
    val delayMillis: Long,
    val uniqueWorkName: String
)

fun resolveSpecialDayNotificationSchedule(
    date: LocalDate,
    specialDay: SpecialDay,
    now: ZonedDateTime
): SpecialDayNotificationSchedule? {
    val target = ZonedDateTime.of(date, LocalTime.of(9, 0), now.zone)
    if (!target.isAfter(now)) return null
    return SpecialDayNotificationSchedule(
        specialDay = specialDay,
        targetDateTime = target,
        delayMillis = Duration.between(now, target).toMillis(),
        uniqueWorkName = "special_day_${date.format(DateTimeUtils.DATE_FORMATTER)}"
    )
}

enum class NotificationReplanOutcome { SCHEDULED, NEEDS_REFRESH, DISABLED }

fun resolveNotificationSchedules(
    prayerTimes: List<PrayerTime>,
    minutesBefore: Int,
    now: ZonedDateTime
): List<PrayerNotificationSchedule> {
    val today = now.toLocalDate()
    return listOf(today, today.plusDays(1)).flatMapIndexed { dayOffset, targetDate ->
        val dayData = prayerTimes.find { it.date == targetDate.format(DateTimeUtils.DATE_FORMATTER) }
            ?: return@flatMapIndexed emptyList()
        val prayersOfDay = dayData.getAllPrayers()
        prayersOfDay.mapIndexedNotNull { index, (name, timeStr) ->
            val prayerLocalTime = try {
                LocalTime.parse(timeStr, DateTimeUtils.TIME_FORMATTER)
            } catch (e: Exception) {
                null
            } ?: return@mapIndexedNotNull null
            val target = ZonedDateTime.of(targetDate, prayerLocalTime, now.zone).minusMinutes(minutesBefore.toLong())
            if (!target.isAfter(now)) return@mapIndexedNotNull null

            val windowEnd = run {
                val nextTime = if (index + 1 < prayersOfDay.size) {
                    runCatching { LocalTime.parse(prayersOfDay[index + 1].second, DateTimeUtils.TIME_FORMATTER) }.getOrNull()
                } else {
                    val nextDay = prayerTimes.find { it.date == targetDate.plusDays(1).format(DateTimeUtils.DATE_FORMATTER) }
                    nextDay?.getAllPrayers()?.firstOrNull()?.second?.let {
                        runCatching { LocalTime.parse(it, DateTimeUtils.TIME_FORMATTER) }.getOrNull()
                    }
                } ?: return@run 0L
                val endDate = if (index + 1 < prayersOfDay.size) targetDate else targetDate.plusDays(1)
                ZonedDateTime.of(endDate, nextTime, now.zone).toInstant().toEpochMilli()
            }

            PrayerNotificationSchedule(
                prayerName = name,
                prayerTime = timeStr,
                targetDateTime = target,
                delayMillis = Duration.between(now, target).toMillis(),
                uniqueWorkName = "prayer_${name.name}_${targetDate.format(DateTimeUtils.DATE_FORMATTER)}",
                notificationId = (dayOffset + 1) * 100 + index,
                windowEndAtMillis = windowEnd
            )
        }
    }
}

@Singleton
class PrayerNotificationScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prayerTimeDao: PrayerTimeDao,
    private val preferencesRepository: UserPreferencesRepository,
    private val getSpecialDayUseCase: GetSpecialDayUseCase
) {

    fun schedulePrayerNotifications(
        prayerTimes: List<PrayerTime>,
        minutesBefore: Int,
        cityName: String,
        iqamahEnabled: Boolean = false,
        iqamahMinutes: Int = 10,
        silenceEnabled: Boolean = false,
        silenceMinutesBefore: Int = 0,
        silenceDurationMinutes: Int = 15
    ) {
        val zone = prayerTimes.firstOrNull { it.timezone.isNotBlank() }
            ?.let { DateTimeUtils.zoneIdOrDefault(it.timezone) }
            ?: java.time.ZoneId.systemDefault()
        val now = ZonedDateTime.now(zone)
        resolveNotificationSchedules(prayerTimes, minutesBefore, now)
            .forEach { schedule ->
                scheduleSingleNotification(
                    prayerName = schedule.prayerName,
                    prayerTime = schedule.prayerTime,
                    cityName = cityName,
                    delayMillis = schedule.delayMillis,
                    triggerAtMillis = schedule.targetDateTime.toInstant().toEpochMilli(),
                    notificationId = schedule.notificationId,
                    uniqueWorkName = schedule.uniqueWorkName,
                    windowEndAtMillis = schedule.windowEndAtMillis
                )
            }
        if (iqamahEnabled) {
            resolveIqamahSchedules(prayerTimes, iqamahMinutes, now).forEach { schedule ->
                scheduleIqamahNotification(schedule, cityName)
            }
        }
        if (silenceEnabled) {
            resolvePrayerSilenceWindows(prayerTimes, silenceMinutesBefore, silenceDurationMinutes, now)
                .forEach { window ->
                    val code = window.uniqueName.hashCode()
                    PrayerSilenceReceiver.schedule(context, window.startMillis, PrayerSilenceReceiver.ACTION_START, code)
                    PrayerSilenceReceiver.schedule(context, window.endMillis, PrayerSilenceReceiver.ACTION_END, code + 1)
                }
        }
        scheduleSpecialDayReminders(ZonedDateTime.now())
    }

    private fun scheduleIqamahNotification(schedule: IqamahSchedule, cityName: String) {
        val inputData = androidx.work.Data.Builder()
            .putString("prayer_name", schedule.prayerName.name)
            .putString("prayer_time", schedule.iqamahTime)
            .putString("city_name", cityName)
            .putInt("notification_id", schedule.notificationId)
            .putBoolean("is_iqamah", true)
            .build()
        val workRequest = OneTimeWorkRequestBuilder<PrayerNotificationWorker>()
            .setInitialDelay(schedule.delayMillis, TimeUnit.MILLISECONDS)
            .addTag("iqamah_notification")
            .setInputData(inputData)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            schedule.uniqueWorkName,
            ExistingWorkPolicy.REPLACE,
            workRequest
        )
        val alarmIntent = android.content.Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra("prayer_name", schedule.prayerName.name)
            putExtra("prayer_time", schedule.iqamahTime)
            putExtra("city_name", cityName)
            putExtra("notification_id", schedule.notificationId)
            putExtra("unique_work_name", schedule.uniqueWorkName)
            putExtra("is_iqamah", true)
        }
        schedulePrayerAlarm(
            context = context,
            triggerAtMillis = schedule.targetDateTime.toInstant().toEpochMilli(),
            intent = alarmIntent,
            requestCode = schedule.uniqueWorkName.hashCode()
        )
    }

    suspend fun rescheduleFromCache(cancelExisting: Boolean = true): NotificationReplanOutcome {
        val prefs = preferencesRepository.preferences.first()
        if (!prefs.notificationsEnabled) return NotificationReplanOutcome.DISABLED

        val location = prefs.getLocationInfo()
        val zone = DateTimeUtils.zoneIdOrDefault(location.timezone)
        val today = LocalDate.now(zone)
        val tomorrow = today.plusDays(1)
        val dataSource = prefs.activeDataSource

        val todayRows = prayerTimeDao.getPrayerTimesForMonth(
            cityName = location.cityName,
            districtId = location.districtId,
            month = today.monthValue,
            year = today.year,
            method = prefs.calculationMethod,
            school = prefs.school,
            dataSource = dataSource
        )
        val allRows = if (tomorrow.monthValue != today.monthValue || tomorrow.year != today.year) {
            todayRows + prayerTimeDao.getPrayerTimesForMonth(
                cityName = location.cityName,
                districtId = location.districtId,
                month = tomorrow.monthValue,
                year = tomorrow.year,
                method = prefs.calculationMethod,
                school = prefs.school,
                dataSource = dataSource
            )
        } else {
            todayRows
        }

        if (allRows.isEmpty()) return NotificationReplanOutcome.NEEDS_REFRESH

        if (cancelExisting) {
            cancelAllNotifications()
        }

        schedulePrayerNotifications(
            prayerTimes = allRows.map { it.toDomainModel() },
            minutesBefore = prefs.notificationMinutesBefore,
            cityName = location.cityName,
            iqamahEnabled = prefs.iqamahEnabled,
            iqamahMinutes = prefs.iqamahMinutes,
            silenceEnabled = prefs.prayerSilenceEnabled,
            silenceMinutesBefore = prefs.prayerSilenceMinutesBefore,
            silenceDurationMinutes = prefs.prayerSilenceDurationMinutes
        )

        val tomorrowKey = tomorrow.format(DateTimeUtils.DATE_FORMATTER)
        return if (allRows.any { it.date == tomorrowKey }) {
            NotificationReplanOutcome.SCHEDULED
        } else {
            NotificationReplanOutcome.NEEDS_REFRESH
        }
    }

    fun cancelAllNotifications() {
        WorkManager.getInstance(context).cancelAllWorkByTag("prayer_notification")
        WorkManager.getInstance(context).cancelAllWorkByTag("iqamah_notification")
        WorkManager.getInstance(context).cancelAllWorkByTag("special_day_notification")
        val today = LocalDate.now()
        for (offset in -1L..2L) {
            val date = today.plusDays(offset).format(DateTimeUtils.DATE_FORMATTER)
            PrayerName.values().forEach { name ->
                val workName = "prayer_${name.name}_${date}"
                cancelPrayerAlarm(context, workName.hashCode())
                val iqamahName = "iqamah_${name.name}_$date"
                cancelPrayerAlarm(context, iqamahName.hashCode())
                val silenceName = "silence_${name.name}_$date"
                PrayerSilenceReceiver.cancel(context, silenceName.hashCode())
                PrayerSilenceReceiver.cancel(context, silenceName.hashCode() + 1)
            }
            cancelPrayerAlarm(context, "special_day_${date}".hashCode())
        }
    }

    fun scheduleSpecialDayNotification(
        date: LocalDate,
        specialDay: SpecialDay,
        now: ZonedDateTime = ZonedDateTime.now()
    ) {
        val schedule = resolveSpecialDayNotificationSchedule(date, specialDay, now) ?: return

        val workRequest = OneTimeWorkRequestBuilder<SpecialDayNotificationWorker>()
            .setInitialDelay(schedule.delayMillis, TimeUnit.MILLISECONDS)
            .addTag("special_day_notification")
            .setInputData(
                androidx.work.Data.Builder()
                    .putString("special_day_type", specialDay.type.name)
                    .putString("date", date.format(DateTimeUtils.DATE_FORMATTER))
                    .build()
            )
            .setConstraints(
                Constraints.Builder()
                    .setRequiresBatteryNotLow(false)
                    .build()
            )
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            schedule.uniqueWorkName,
            ExistingWorkPolicy.REPLACE,
            workRequest
        )

        val alarmIntent = android.content.Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra("special_day_type", specialDay.type.name)
            putExtra("date", date.format(DateTimeUtils.DATE_FORMATTER))
            putExtra("unique_work_name", schedule.uniqueWorkName)
        }
        schedulePrayerAlarm(
            context = context,
            triggerAtMillis = schedule.targetDateTime.toInstant().toEpochMilli(),
            intent = alarmIntent,
            requestCode = schedule.uniqueWorkName.hashCode()
        )
    }

    fun scheduleSpecialDayReminders(now: ZonedDateTime = ZonedDateTime.now()) {
        listOf(now.toLocalDate(), now.toLocalDate().plusDays(1)).forEach { date ->
            val specialDay = getSpecialDayUseCase(date)
            if (specialDay != null) {
                scheduleSpecialDayNotification(date, specialDay, now)
            }
        }
    }

    private fun scheduleSingleNotification(
        prayerName: PrayerName,
        prayerTime: String,
        cityName: String,
        delayMillis: Long,
        triggerAtMillis: Long,
        notificationId: Int,
        uniqueWorkName: String,
        windowEndAtMillis: Long = 0L
    ) {
        val inputData = androidx.work.Data.Builder()
            .putString("prayer_name", prayerName.name)
            .putString("prayer_time", prayerTime)
            .putString("city_name", cityName)
            .putInt("notification_id", notificationId)
            .putLong("window_end_ms", windowEndAtMillis)
            .build()

        val workRequest = OneTimeWorkRequestBuilder<PrayerNotificationWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .addTag("prayer_notification")
            .setInputData(inputData)
            .setConstraints(
                Constraints.Builder()
                    .setRequiresBatteryNotLow(false)
                    .build()
            )
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            uniqueWorkName,
            ExistingWorkPolicy.REPLACE,
            workRequest
        )

        val alarmIntent = android.content.Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra("prayer_name", prayerName.name)
            putExtra("prayer_time", prayerTime)
            putExtra("city_name", cityName)
            putExtra("notification_id", notificationId)
            putExtra("unique_work_name", uniqueWorkName)
        }
        schedulePrayerAlarm(
            context = context,
            triggerAtMillis = triggerAtMillis,
            intent = alarmIntent,
            requestCode = uniqueWorkName.hashCode()
        )
    }
}
