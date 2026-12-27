package co.gorkem.namaz.service

import co.gorkem.namaz.domain.model.PrayerName
import co.gorkem.namaz.domain.model.PrayerTime
import co.gorkem.namaz.util.DateTimeUtils
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime

data class IqamahSchedule(
    val prayerName: PrayerName,
    val prayerTime: String,
    val iqamahTime: String,
    val targetDateTime: ZonedDateTime,
    val delayMillis: Long,
    val uniqueWorkName: String,
    val notificationId: Int
)

fun resolveIqamahSchedules(
    prayerTimes: List<PrayerTime>,
    iqamahMinutes: Int,
    now: ZonedDateTime
): List<IqamahSchedule> {
    val safeMinutes = iqamahMinutes.coerceIn(0, 60)
    val today = now.toLocalDate()
    return listOf(today, today.plusDays(1)).flatMapIndexed { dayOffset, targetDate ->
        val dayData = prayerTimes.find { it.date == targetDate.format(DateTimeUtils.DATE_FORMATTER) }
            ?: return@flatMapIndexed emptyList()
        dayData.getAllPrayers().mapIndexedNotNull { index, (name, timeStr) ->
            if (name == PrayerName.GUNES) return@mapIndexedNotNull null
            val prayerLocal = runCatching { LocalTime.parse(timeStr, DateTimeUtils.TIME_FORMATTER) }.getOrNull()
                ?: return@mapIndexedNotNull null
            val target = ZonedDateTime.of(targetDate, prayerLocal, now.zone).plusMinutes(safeMinutes.toLong())
            if (!target.isAfter(now)) return@mapIndexedNotNull null
            val dateKey = targetDate.format(DateTimeUtils.DATE_FORMATTER)
            IqamahSchedule(
                prayerName = name,
                prayerTime = timeStr,
                iqamahTime = target.toLocalTime().format(DateTimeUtils.TIME_FORMATTER),
                targetDateTime = target,
                delayMillis = Duration.between(now, target).toMillis(),
                uniqueWorkName = "iqamah_${name.name}_$dateKey",
                notificationId = (dayOffset + 1) * 100 + 50 + index
            )
        }
    }
}

data class PrayerSilenceWindow(
    val prayerName: PrayerName,
    val startMillis: Long,
    val endMillis: Long,
    val uniqueName: String
)

fun resolvePrayerSilenceWindows(
    prayerTimes: List<PrayerTime>,
    minutesBefore: Int,
    durationMinutes: Int,
    now: ZonedDateTime
): List<PrayerSilenceWindow> {
    val before = minutesBefore.coerceIn(0, 30)
    val duration = durationMinutes.coerceIn(5, 60)
    val today = now.toLocalDate()
    return listOf(today, today.plusDays(1)).flatMap { targetDate ->
        val dayData = prayerTimes.find { it.date == targetDate.format(DateTimeUtils.DATE_FORMATTER) }
            ?: return@flatMap emptyList()
        dayData.getAllPrayers().mapNotNull { (name, timeStr) ->
            if (name == PrayerName.GUNES) return@mapNotNull null
            val prayerLocal = runCatching { LocalTime.parse(timeStr, DateTimeUtils.TIME_FORMATTER) }.getOrNull()
                ?: return@mapNotNull null
            val start = ZonedDateTime.of(targetDate, prayerLocal, now.zone).minusMinutes(before.toLong())
            val end = start.plusMinutes(duration.toLong())
            if (!end.isAfter(now)) return@mapNotNull null
            PrayerSilenceWindow(
                prayerName = name,
                startMillis = start.toInstant().toEpochMilli(),
                endMillis = end.toInstant().toEpochMilli(),
                uniqueName = "silence_${name.name}_${targetDate.format(DateTimeUtils.DATE_FORMATTER)}"
            )
        }
    }
}
