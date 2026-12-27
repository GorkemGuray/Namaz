package co.gorkem.namaz.domain.usecase

import co.gorkem.namaz.domain.model.PrayerName

object PrayerAlertResolver {
    const val MODE_DEFAULT = 0
    const val MODE_NOTIFICATION = 1
    const val MODE_ADHAN = 2
    const val MODE_SILENT = 3

    data class ResolvedAlert(
        val shouldNotify: Boolean,
        val voiceEnabled: Boolean
    )

    fun resolve(
        prayerName: PrayerName,
        alertModes: Map<String, Int>,
        globalVoiceEnabled: Boolean
    ): ResolvedAlert {
        return when (alertModes[prayerName.name] ?: MODE_DEFAULT) {
            MODE_SILENT -> ResolvedAlert(shouldNotify = false, voiceEnabled = false)
            MODE_NOTIFICATION -> ResolvedAlert(shouldNotify = true, voiceEnabled = false)
            MODE_ADHAN -> ResolvedAlert(shouldNotify = true, voiceEnabled = true)
            else -> ResolvedAlert(shouldNotify = true, voiceEnabled = globalVoiceEnabled)
        }
    }
}
