package co.gorkem.namaz.wear.complication

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import androidx.annotation.DrawableRes
import androidx.wear.watchface.complications.data.MonochromaticImage
import co.gorkem.namaz.wear.MainActivity
import co.gorkem.namaz.wear.data.WearNextPrayer
import co.gorkem.namaz.wear.data.WearPrayerItem
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class PrayerWindowProgress(
    val nextPrayer: WearNextPrayer,
    val elapsedMinutes: Long,
    val totalMinutes: Long
)

fun calculatePrayerWindowProgress(
    prayers: List<WearPrayerItem>,
    now: LocalTime = LocalTime.now(),
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault()
): PrayerWindowProgress? {
    if (prayers.isEmpty()) return null
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    val sorted = prayers.mapNotNull { prayer ->
        val time = runCatching { LocalTime.parse(prayer.time, timeFormatter) }.getOrNull()
        if (time == null) null else prayer to time
    }.sortedBy { it.second }

    if (sorted.isEmpty()) return null

    val nextIndex = sorted.indexOfFirst { (_, time) -> time.isAfter(now) }
    val prevDateTime: LocalDateTime
    val nextDateTime: LocalDateTime
    val nextItem: WearPrayerItem

    when {
        nextIndex > 0 -> {
            prevDateTime = LocalDateTime.of(today, sorted[nextIndex - 1].second)
            nextDateTime = LocalDateTime.of(today, sorted[nextIndex].second)
            nextItem = sorted[nextIndex].first
        }
        nextIndex == 0 -> {
            prevDateTime = LocalDateTime.of(today.minusDays(1), sorted.last().second)
            nextDateTime = LocalDateTime.of(today, sorted.first().second)
            nextItem = sorted.first().first
        }
        else -> {
            prevDateTime = LocalDateTime.of(today, sorted.last().second)
            nextDateTime = LocalDateTime.of(today.plusDays(1), sorted.first().second)
            nextItem = sorted.first().first
        }
    }

    val nowDateTime = LocalDateTime.of(today, now)
    val totalMinutes = Duration.between(prevDateTime, nextDateTime).toMinutes().coerceAtLeast(1L)
    val elapsedMinutes = Duration.between(prevDateTime, nowDateTime).toMinutes().coerceIn(0L, totalMinutes)
    val remainingMinutes = Duration.between(nowDateTime, nextDateTime).seconds.coerceAtLeast(0L) / 60L

    return PrayerWindowProgress(
        nextPrayer = WearNextPrayer(
            name = nextItem.name,
            time = nextItem.time,
            remainingMinutes = remainingMinutes,
            targetTimeMillis = nextDateTime.atZone(zone).toInstant().toEpochMilli()
        ),
        elapsedMinutes = elapsedMinutes,
        totalMinutes = totalMinutes
    )
}

fun buildMonochromaticImage(context: Context, @DrawableRes resId: Int): MonochromaticImage {
    return MonochromaticImage.Builder(
        image = Icon.createWithResource(context, resId)
    ).build()
}

fun buildComplicationTapAction(context: Context, requestCode: Int): PendingIntent {
    return PendingIntent.getActivity(
        context,
        requestCode,
        Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}
