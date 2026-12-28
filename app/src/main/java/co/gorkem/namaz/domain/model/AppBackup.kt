package co.gorkem.namaz.domain.model

data class BackupSettings(
    val notificationsEnabled: Boolean = false,
    val notificationMinutesBefore: Int = 15,
    val prayerVoiceEnabled: Boolean = false,
    val fullScreenAlarmEnabled: Boolean = true,
    val ongoingNotificationEnabled: Boolean = false,
    val calculationMethod: Int = 13,
    val school: Int = 0,
    val dataSource: Int = 0,
    val language: String = "tr",
    val appTheme: Int = 0,
    val manualCityName: String = "",
    val manualDistrictName: String = "",
    val manualDistrictId: String = "",
    val manualLatitude: Double = 0.0,
    val manualLongitude: Double = 0.0,
    val manualTimezone: String = "",
    val iqamahEnabled: Boolean = false,
    val iqamahMinutes: Int = 10,
    val prayerAlertModes: Map<String, Int>? = null,
    val prayerSilenceEnabled: Boolean = false,
    val prayerSilenceMinutesBefore: Int = 0,
    val prayerSilenceDurationMinutes: Int = 15,
    val hijriOffsetDays: Int = 0,
    val hijriChangeAtMaghrib: Boolean? = null
)

data class BackupZikir(
    val title: String,
    val targetCount: Int,
    val currentCount: Int = 0,
    val isNamazTesbihati: Boolean = false,
    val currentPhase: Int = 0
)

data class AppBackup(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val appVersion: String = "",
    val settings: BackupSettings = BackupSettings(),
    val qadaCounts: Map<String, Int> = emptyMap(),
    val zikirs: List<BackupZikir> = emptyList()
)
