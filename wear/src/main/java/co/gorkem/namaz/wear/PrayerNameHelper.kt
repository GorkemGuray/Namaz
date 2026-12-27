package co.gorkem.namaz.wear

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import co.gorkem.namaz.wear.complication.ComplicationUpdateReceiver
import co.gorkem.namaz.wear.data.WearNextPrayer
import co.gorkem.namaz.wear.data.WearPrayerItem
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

fun prayerNameStringRes(name: String): Int? {
    return when (name) {
        "IMSAK" -> R.string.prayer_imsak
        "GUNES" -> R.string.prayer_gunes
        "OGLE" -> R.string.prayer_ogle
        "IKINDI" -> R.string.prayer_ikindi
        "AKSAM" -> R.string.prayer_aksam
        "YATSI" -> R.string.prayer_yatsi
        else -> null
    }
}

fun prayerNameFromEnum(context: Context, name: String): String {
    val res = prayerNameStringRes(name)
    return if (res != null) context.getString(res) else name
}

@Composable
fun prayerNameFromEnum(name: String): String {
    val res = prayerNameStringRes(name)
    return if (res != null) stringResource(res) else name
}

fun getPreviousPrayer(name: String): String {
    return when (name) {
        "IMSAK" -> "YATSI"
        "GUNES" -> "IMSAK"
        "OGLE" -> "GUNES"
        "IKINDI" -> "OGLE"
        "AKSAM" -> "IKINDI"
        "YATSI" -> "AKSAM"
        else -> name
    }
}

fun safeZoneId(timezone: String?): ZoneId {
    return runCatching { ZoneId.of(timezone.orEmpty()) }.getOrDefault(ZoneId.systemDefault())
}

fun calculateNextPrayer(
    prayers: List<WearPrayerItem>,
    now: LocalTime = LocalTime.now(),
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault()
): WearNextPrayer? {
    if (prayers.isEmpty()) return null
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    val parsed = prayers.mapNotNull { prayer ->
        val time = try {
            LocalTime.parse(prayer.time, timeFormatter)
        } catch (_: Exception) {
            null
        }
        if (time == null) null else prayer to time
    }
    if (parsed.isEmpty()) return null
    val sorted = parsed.sortedBy { it.second }

    var next = sorted.firstOrNull { (_, time) -> time.isAfter(now) }
    var targetDate = today
    if (next == null) {
        next = sorted.first()
        targetDate = today.plusDays(1)
    }

    val (nextItem, nextTime) = next
    val targetDateTime = LocalDateTime.of(targetDate, nextTime)
    val remainingSecs = java.time.Duration.between(LocalDateTime.of(today, now), targetDateTime).seconds.coerceAtLeast(0)
    val remainingMinutes = remainingSecs / 60

    return WearNextPrayer(
        name = nextItem.name,
        time = nextItem.time,
        remainingMinutes = remainingMinutes,
        targetTimeMillis = targetDateTime.atZone(zone).toInstant().toEpochMilli()
    )
}

fun resolveEffectiveKerahat(
    kerahat: co.gorkem.namaz.wear.data.WearKerahatInfo?,
    syncedAtMillis: Long,
    nowMillis: Long = System.currentTimeMillis()
): co.gorkem.namaz.wear.data.WearKerahatInfo? {
    if (kerahat == null) return null
    val elapsedMinutes = ((nowMillis - syncedAtMillis) / 60_000L).coerceAtLeast(0L)
    val remaining = kerahat.remainingMinutes - elapsedMinutes
    if (remaining <= 0L) return null
    return kerahat.copy(remainingMinutes = remaining)
}

fun scheduleComplicationUpdateAlarm(context: Context, triggerTimeMillis: Long, requestCode: Int = 999) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(context, ComplicationUpdateReceiver::class.java)
    val pendingIntent = PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    // Cancel any existing alarm before scheduling a new one
    alarmManager.cancel(pendingIntent)

    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTimeMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTimeMillis,
                    pendingIntent
                )
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerTimeMillis,
                pendingIntent
            )
        }
    } catch (e: Exception) {
        // Fallback to inexact alarm if exact permission is not granted or throws SecurityException
        alarmManager.set(
            AlarmManager.RTC_WAKEUP,
            triggerTimeMillis,
            pendingIntent
        )
    }
}

