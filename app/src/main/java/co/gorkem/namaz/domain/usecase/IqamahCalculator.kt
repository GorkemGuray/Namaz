package co.gorkem.namaz.domain.usecase

import java.time.LocalTime

object IqamahCalculator {
    fun iqamahTime(prayerTime: LocalTime, minutes: Int): LocalTime {
        return prayerTime.plusMinutes(minutes.coerceIn(0, 60).toLong())
    }
}
