package co.gorkem.namaz.domain.usecase

import co.gorkem.namaz.data.backup.BackupCodec
import co.gorkem.namaz.domain.model.AppBackup
import co.gorkem.namaz.domain.model.BackupSettings
import co.gorkem.namaz.domain.model.BackupZikir
import co.gorkem.namaz.domain.model.PrayerName
import co.gorkem.namaz.domain.model.Zikir
import co.gorkem.namaz.domain.repository.QadaRepository
import co.gorkem.namaz.domain.repository.UserPreferencesRepository
import co.gorkem.namaz.domain.repository.ZikirRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class BackupUseCase @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val qadaRepository: QadaRepository,
    private val zikirRepository: ZikirRepository
) {
    private val qadaPrayers = listOf(
        PrayerName.IMSAK,
        PrayerName.OGLE,
        PrayerName.IKINDI,
        PrayerName.AKSAM,
        PrayerName.YATSI
    )

    suspend fun export(appVersion: String): AppBackup {
        val prefs = preferencesRepository.preferences.first()
        val counts = qadaRepository.getQadaCounts().first()
        val zikirs = zikirRepository.getAllZikirs().first()
        return AppBackup(
            schemaVersion = BackupCodec.CURRENT_SCHEMA_VERSION,
            exportedAtMillis = System.currentTimeMillis(),
            appVersion = appVersion,
            settings = BackupSettings(
                notificationsEnabled = prefs.notificationsEnabled,
                notificationMinutesBefore = prefs.notificationMinutesBefore,
                prayerVoiceEnabled = prefs.prayerVoiceEnabled,
                fullScreenAlarmEnabled = prefs.fullScreenAlarmEnabled,
                ongoingNotificationEnabled = prefs.ongoingNotificationEnabled,
                calculationMethod = prefs.calculationMethod,
                school = prefs.school,
                dataSource = if (prefs.dataSource == 2 || prefs.useLocalCalculation) 2 else 0,
                language = prefs.language,
                appTheme = prefs.appTheme,
                manualCityName = prefs.manualCityName,
                manualDistrictName = prefs.manualDistrictName,
                manualDistrictId = prefs.manualDistrictId,
                manualLatitude = prefs.manualLatitude,
                manualLongitude = prefs.manualLongitude,
                manualTimezone = prefs.manualTimezone,
                iqamahEnabled = prefs.iqamahEnabled,
                iqamahMinutes = prefs.iqamahMinutes,
                prayerAlertModes = prefs.prayerAlertModes,
                prayerSilenceEnabled = prefs.prayerSilenceEnabled,
                prayerSilenceMinutesBefore = prefs.prayerSilenceMinutesBefore,
                prayerSilenceDurationMinutes = prefs.prayerSilenceDurationMinutes,
                hijriOffsetDays = prefs.hijriOffsetDays,
                hijriChangeAtMaghrib = prefs.hijriChangeAtMaghrib
            ),
            qadaCounts = qadaPrayers.associate { prayer ->
                prayer.name to (counts[prayer] ?: 0)
            },
            zikirs = zikirs.map { zikir ->
                BackupZikir(
                    title = zikir.title,
                    targetCount = zikir.targetCount,
                    currentCount = zikir.currentCount,
                    isNamazTesbihati = zikir.isNamazTesbihati,
                    currentPhase = zikir.currentPhase
                )
            }
        )
    }

    suspend fun exportJson(appVersion: String): String = BackupCodec.encode(export(appVersion))

    suspend fun importJson(json: String): Result<AppBackup> {
        return BackupCodec.decode(json).mapCatching { backup ->
            restore(backup)
            backup
        }
    }

    suspend fun restore(backup: AppBackup) {
        val settings = backup.settings
        preferencesRepository.setNotificationMinutesBefore(settings.notificationMinutesBefore.coerceIn(0, 60))
        preferencesRepository.setPrayerVoiceEnabled(settings.prayerVoiceEnabled)
        preferencesRepository.setFullScreenAlarmEnabled(settings.fullScreenAlarmEnabled)
        preferencesRepository.setOngoingNotificationEnabled(settings.ongoingNotificationEnabled)
        preferencesRepository.setCalculationMethod(settings.calculationMethod)
        preferencesRepository.setSchool(settings.school)
        preferencesRepository.setDataSource(if (settings.dataSource == 2) 2 else 0)
        preferencesRepository.setLanguage(settings.language)
        preferencesRepository.setAppTheme(settings.appTheme)
        if (settings.manualCityName.isNotBlank()) {
            preferencesRepository.setManualCity(
                name = settings.manualCityName,
                districtName = settings.manualDistrictName,
                latitude = settings.manualLatitude,
                longitude = settings.manualLongitude,
                districtId = settings.manualDistrictId
            )
            if (settings.manualTimezone.isNotBlank()) {
                preferencesRepository.updateManualTimezone(settings.manualTimezone)
            }
        } else {
            preferencesRepository.clearManualCity()
        }
        preferencesRepository.setNotificationsEnabled(settings.notificationsEnabled)
        preferencesRepository.setIqamahEnabled(settings.iqamahEnabled)
        preferencesRepository.setIqamahMinutes(settings.iqamahMinutes.coerceIn(0, 60))
        val modes = settings.prayerAlertModes ?: emptyMap()
        PrayerName.values().forEach { prayer ->
            preferencesRepository.setPrayerAlertMode(prayer.name, (modes[prayer.name] ?: 0).coerceIn(0, 3))
        }
        preferencesRepository.setPrayerSilenceEnabled(settings.prayerSilenceEnabled)
        preferencesRepository.setPrayerSilenceMinutesBefore(settings.prayerSilenceMinutesBefore.coerceIn(0, 30))
        preferencesRepository.setPrayerSilenceDurationMinutes(settings.prayerSilenceDurationMinutes.coerceIn(5, 60))
        preferencesRepository.setHijriOffsetDays(settings.hijriOffsetDays.coerceIn(-3, 3))
        preferencesRepository.setHijriChangeAtMaghrib(settings.hijriChangeAtMaghrib ?: true)

        qadaRepository.deleteAll()
        qadaRepository.clearHistory()
        qadaPrayers.forEach { prayer ->
            val count = (backup.qadaCounts[prayer.name] ?: 0).coerceIn(0, 1_000_000)
            if (count > 0) qadaRepository.addQada(prayer.name, count)
        }

        zikirRepository.getAllZikirs().first().forEach { existing ->
            zikirRepository.deleteZikir(existing)
        }
        backup.zikirs.forEach { saved ->
            zikirRepository.insertZikir(
                Zikir(
                    title = saved.title,
                    targetCount = saved.targetCount.coerceAtLeast(0),
                    currentCount = saved.currentCount.coerceAtLeast(0),
                    isNamazTesbihati = saved.isNamazTesbihati,
                    currentPhase = saved.currentPhase.coerceIn(0, 2)
                )
            )
        }
    }
}
