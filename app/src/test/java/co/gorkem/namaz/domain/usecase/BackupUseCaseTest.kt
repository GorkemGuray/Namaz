package co.gorkem.namaz.domain.usecase

import co.gorkem.namaz.data.backup.BackupCodec
import co.gorkem.namaz.domain.model.AppBackup
import co.gorkem.namaz.domain.model.BackupSettings
import co.gorkem.namaz.domain.model.BackupZikir
import co.gorkem.namaz.domain.model.PrayerName
import co.gorkem.namaz.domain.model.QadaHistoryEntry
import co.gorkem.namaz.domain.model.QadaPrayer
import co.gorkem.namaz.domain.model.UserPreferences
import co.gorkem.namaz.domain.model.Zikir
import co.gorkem.namaz.domain.repository.QadaRepository
import co.gorkem.namaz.domain.repository.UserPreferencesRepository
import co.gorkem.namaz.domain.repository.ZikirRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupUseCaseTest {

    private val prefs = FakePrefsRepository()
    private val qada = FakeQadaRepository()
    private val zikir = FakeZikirRepository()
    private val useCase = BackupUseCase(prefs, qada, zikir)

    @Test
    fun codec_roundTrip_preservesBackupData() {
        val backup = AppBackup(
            appVersion = "2.0.0",
            settings = BackupSettings(
                language = "en",
                appTheme = 7,
                dataSource = 2,
                manualCityName = "İstanbul",
                manualDistrictName = "Silivri",
                iqamahEnabled = true,
                iqamahMinutes = 15,
                prayerAlertModes = mapOf("IMSAK" to 3, "OGLE" to 2),
                prayerSilenceEnabled = true,
                prayerSilenceMinutesBefore = 5,
                prayerSilenceDurationMinutes = 20,
                hijriOffsetDays = -2,
                hijriChangeAtMaghrib = false
            ),
            qadaCounts = mapOf("IMSAK" to 12, "AKSAM" to 3),
            zikirs = listOf(BackupZikir(title = "Sübhanallah", targetCount = 33, currentCount = 7))
        )
        val decoded = BackupCodec.decode(BackupCodec.encode(backup)).getOrThrow()
        assertEquals("2.0.0", decoded.appVersion)
        assertEquals("en", decoded.settings.language)
        assertEquals(7, decoded.settings.appTheme)
        assertEquals(2, decoded.settings.dataSource)
        assertEquals("Silivri", decoded.settings.manualDistrictName)
        assertTrue(decoded.settings.iqamahEnabled)
        assertEquals(15, decoded.settings.iqamahMinutes)
        assertEquals(3, decoded.settings.prayerAlertModes?.get("IMSAK"))
        assertTrue(decoded.settings.prayerSilenceEnabled)
        assertEquals(5, decoded.settings.prayerSilenceMinutesBefore)
        assertEquals(20, decoded.settings.prayerSilenceDurationMinutes)
        assertEquals(-2, decoded.settings.hijriOffsetDays)
        assertEquals(false, decoded.settings.hijriChangeAtMaghrib)
        assertEquals(12, decoded.qadaCounts["IMSAK"])
        assertEquals(1, decoded.zikirs.size)
        assertEquals(7, decoded.zikirs.first().currentCount)
    }

    @Test
    fun codec_invalidJsonOrUnsupportedSchema_fails() {
        assertTrue(BackupCodec.decode("{invalid").isFailure)
        assertTrue(BackupCodec.decode("{}").isFailure)
        assertTrue(BackupCodec.decode("""{"schemaVersion":99}""").isFailure)
    }

    @Test
    fun exportJson_capturesSettingsQadaAndZikirs() = runTest {
        prefs.state.value = prefs.state.value.copy(
            appTheme = 3,
            language = "en",
            dataSource = 2,
            fullScreenAlarmEnabled = false
        )
        qada.counts[PrayerName.IMSAK.name] = 5
        zikir.zikirs.value = listOf(Zikir(title = "Elhamdülillah", targetCount = 33, currentCount = 4))

        val json = useCase.exportJson("2.0.0")
        val backup = BackupCodec.decode(json).getOrThrow()

        assertEquals("2.0.0", backup.appVersion)
        assertEquals(3, backup.settings.appTheme)
        assertEquals("en", backup.settings.language)
        assertEquals(2, backup.settings.dataSource)
        assertFalse(backup.settings.fullScreenAlarmEnabled)
        assertEquals(5, backup.qadaCounts["IMSAK"])
        assertEquals(0, backup.qadaCounts["YATSI"])
        assertEquals(1, backup.zikirs.size)
        assertEquals(4, backup.zikirs.first().currentCount)
    }

    @Test
    fun importJson_restoresSettingsQadaZikirsAndClearsHistory() = runTest {
        prefs.state.value = prefs.state.value.copy(appTheme = 0, language = "tr")
        qada.counts[PrayerName.OGLE.name] = 40
        qada.historyCleared = false
        zikir.zikirs.value = listOf(Zikir(id = 9, title = "Eski zikir", targetCount = 33, currentCount = 0))

        val backup = AppBackup(
            appVersion = "2.0.0",
            settings = BackupSettings(
                notificationsEnabled = true,
                notificationMinutesBefore = 30,
                prayerVoiceEnabled = true,
                fullScreenAlarmEnabled = false,
                ongoingNotificationEnabled = true,
                calculationMethod = 3,
                school = 1,
                dataSource = 2,
                language = "en",
                appTheme = 7,
                manualCityName = "Ankara",
                manualDistrictName = "Çankaya",
                manualDistrictId = "Ankara|Çankaya",
                manualLatitude = 39.93,
                manualLongitude = 32.85,
                manualTimezone = "Europe/Istanbul",
                iqamahEnabled = true,
                iqamahMinutes = 20,
                prayerAlertModes = mapOf("AKSAM" to 2),
                prayerSilenceEnabled = true,
                prayerSilenceMinutesBefore = 10,
                prayerSilenceDurationMinutes = 30,
                hijriOffsetDays = 3,
                hijriChangeAtMaghrib = false
            ),
            qadaCounts = mapOf("IMSAK" to 3, "OGLE" to 2, "AKSAM" to 1),
            zikirs = listOf(
                BackupZikir(title = "Sübhanallah", targetCount = 33, currentCount = 9),
                BackupZikir(title = "Namaz Tesbihatı", targetCount = 33, isNamazTesbihati = true)
            )
        )

        val restored = useCase.importJson(BackupCodec.encode(backup)).getOrThrow()

        assertEquals("en", restored.settings.language)
        assertEquals(7, prefs.state.value.appTheme)
        assertEquals("en", prefs.state.value.language)
        assertEquals(2, prefs.state.value.dataSource)
        assertEquals(30, prefs.state.value.notificationMinutesBefore)
        assertFalse(prefs.state.value.fullScreenAlarmEnabled)
        assertTrue(prefs.state.value.ongoingNotificationEnabled)
        assertEquals("Ankara", prefs.state.value.manualCityName)
        assertTrue(prefs.state.value.iqamahEnabled)
        assertEquals(20, prefs.state.value.iqamahMinutes)
        assertEquals(2, prefs.state.value.prayerAlertModes["AKSAM"])
        assertEquals(0, prefs.state.value.prayerAlertModes["IMSAK"] ?: 0)
        assertTrue(prefs.state.value.prayerSilenceEnabled)
        assertEquals(10, prefs.state.value.prayerSilenceMinutesBefore)
        assertEquals(30, prefs.state.value.prayerSilenceDurationMinutes)
        assertEquals(3, prefs.state.value.hijriOffsetDays)
        assertFalse(prefs.state.value.hijriChangeAtMaghrib)
        assertEquals("Çankaya", prefs.state.value.manualDistrictName)
        assertTrue(qada.historyCleared)
        assertEquals(3, qada.counts[PrayerName.IMSAK.name])
        assertEquals(2, qada.counts[PrayerName.OGLE.name])
        assertEquals(1, qada.counts[PrayerName.AKSAM.name])
        assertEquals(0, qada.counts[PrayerName.YATSI.name] ?: 0)
        assertEquals(2, zikir.zikirs.value.size)
        assertEquals("Sübhanallah", zikir.zikirs.value[0].title)
        assertEquals(9, zikir.zikirs.value[0].currentCount)
        assertTrue(zikir.zikirs.value[1].isNamazTesbihati)
    }

    @Test
    fun importJson_oldBackupWithoutMaghribToggle_defaultsToEnabled() = runTest {
        prefs.state.value = prefs.state.value.copy(hijriChangeAtMaghrib = false)
        val backup = AppBackup(
            settings = BackupSettings(hijriOffsetDays = 1),
            qadaCounts = emptyMap(),
            zikirs = emptyList()
        )
        val json = BackupCodec.encode(backup).replace("\"hijriChangeAtMaghrib\": null,", "")

        useCase.importJson(json).getOrThrow()

        assertTrue(prefs.state.value.hijriChangeAtMaghrib)
    }

    private class FakePrefsRepository : UserPreferencesRepository {
        val state = MutableStateFlow(UserPreferences())
        override val preferences: Flow<UserPreferences> = state

        override suspend fun setNotificationsEnabled(enabled: Boolean) { state.value = state.value.copy(notificationsEnabled = enabled) }
        override suspend fun setNotificationPermissionRequested(requested: Boolean) { state.value = state.value.copy(notificationPermissionRequested = requested) }
        override suspend fun setNotificationMinutesBefore(minutes: Int) { state.value = state.value.copy(notificationMinutesBefore = minutes) }
        override suspend fun setPrayerVoiceEnabled(enabled: Boolean) { state.value = state.value.copy(prayerVoiceEnabled = enabled) }
        override suspend fun setFullScreenAlarmEnabled(enabled: Boolean) { state.value = state.value.copy(fullScreenAlarmEnabled = enabled) }
        override suspend fun setOngoingNotificationEnabled(enabled: Boolean) { state.value = state.value.copy(ongoingNotificationEnabled = enabled) }
        override suspend fun setCalculationMethod(method: Int) { state.value = state.value.copy(calculationMethod = method) }
        override suspend fun setSchool(school: Int) { state.value = state.value.copy(school = school) }
        override suspend fun setUseLocalCalculation(enabled: Boolean) { state.value = state.value.copy(useLocalCalculation = enabled) }
        override suspend fun setDataSource(source: Int) { state.value = state.value.copy(dataSource = if (source == 2) 2 else 0) }
        override suspend fun setLanguage(language: String) { state.value = state.value.copy(language = language) }
        override suspend fun setAppTheme(theme: Int) { state.value = state.value.copy(appTheme = theme) }
        override suspend fun setManualCity(name: String, districtName: String, latitude: Double, longitude: Double, districtId: String) {
            state.value = state.value.copy(
                manualCityName = name,
                manualDistrictName = districtName,
                manualLatitude = latitude,
                manualLongitude = longitude,
                manualDistrictId = districtId
            )
        }
        override suspend fun clearManualCity() {
            state.value = state.value.copy(manualCityName = "", manualDistrictName = "", manualDistrictId = "", manualLatitude = 0.0, manualLongitude = 0.0)
        }
        override suspend fun clearRecentCities() {}
        override suspend fun setLastAutoLocation(name: String, districtName: String, latitude: Double, longitude: Double, districtId: String, timezone: String) {}
        override suspend fun updateManualTimezone(timezone: String) { state.value = state.value.copy(manualTimezone = timezone) }
        override suspend fun setLastUpdateCheck() {}
        override suspend fun setIqamahEnabled(enabled: Boolean) { state.value = state.value.copy(iqamahEnabled = enabled) }
        override suspend fun setIqamahMinutes(minutes: Int) { state.value = state.value.copy(iqamahMinutes = minutes) }
        override suspend fun setPrayerAlertMode(prayerName: String, mode: Int) {
            val current = state.value.prayerAlertModes.toMutableMap()
            if (mode == 0) current.remove(prayerName) else current[prayerName] = mode
            state.value = state.value.copy(prayerAlertModes = current)
        }
        override suspend fun setPrayerSilenceEnabled(enabled: Boolean) { state.value = state.value.copy(prayerSilenceEnabled = enabled) }
        override suspend fun setPrayerSilenceMinutesBefore(minutes: Int) { state.value = state.value.copy(prayerSilenceMinutesBefore = minutes) }
        override suspend fun setPrayerSilenceDurationMinutes(minutes: Int) { state.value = state.value.copy(prayerSilenceDurationMinutes = minutes) }
        override suspend fun setHijriOffsetDays(days: Int) { state.value = state.value.copy(hijriOffsetDays = days) }
        override suspend fun setHijriChangeAtMaghrib(enabled: Boolean) { state.value = state.value.copy(hijriChangeAtMaghrib = enabled) }
    }

    private class FakeQadaRepository : QadaRepository {
        val counts = mutableMapOf<String, Int>()
        var historyCleared = false
        private val all = MutableStateFlow<List<QadaPrayer>>(emptyList())

        override fun getAll(): Flow<List<QadaPrayer>> = all
        override fun getByPrayer(prayerName: String): Flow<List<QadaPrayer>> = all
        override fun getCountByPrayer(prayerName: String): Flow<Int> = MutableStateFlow(counts[prayerName] ?: 0)
        override fun getQadaCounts(): Flow<Map<PrayerName, Int>> = MutableStateFlow(
            PrayerName.values().associateWith { counts[it.name] ?: 0 }
        )
        override suspend fun getById(id: Long): QadaPrayer? = null
        override suspend fun insert(qada: QadaPrayer): Long = 0
        override suspend fun update(qada: QadaPrayer) {}
        override suspend fun delete(qada: QadaPrayer) {}
        override suspend fun toggleQada(id: Long) {}
        override suspend fun addQada(prayerName: String, count: Int) {
            counts[prayerName] = (counts[prayerName] ?: 0) + count
        }
        override suspend fun completeQada(prayerName: String) {
            counts[prayerName] = ((counts[prayerName] ?: 0) - 1).coerceAtLeast(0)
        }
        override suspend fun deleteAll() = counts.clear()
        override fun getHistory(limit: Int): Flow<List<QadaHistoryEntry>> = MutableStateFlow(emptyList())
        override suspend fun clearHistory() { historyCleared = true }
    }

    private class FakeZikirRepository : ZikirRepository {
        val zikirs = MutableStateFlow<List<Zikir>>(emptyList())
        private var nextId = 1
        override fun getAllZikirs(): Flow<List<Zikir>> = zikirs
        override fun getNamazTesbihati(): Flow<Zikir?> = MutableStateFlow(zikirs.value.firstOrNull { it.isNamazTesbihati })
        override suspend fun insertZikir(zikir: Zikir): Long {
            val assignedId = if (zikir.id == 0) nextId++ else zikir.id
            zikirs.value = zikirs.value + zikir.copy(id = assignedId)
            return assignedId.toLong()
        }
        override suspend fun updateZikir(zikir: Zikir) { zikirs.value = zikirs.value.map { if (it.id == zikir.id) zikir else it } }
        override suspend fun deleteZikir(zikir: Zikir) { zikirs.value = zikirs.value.filterNot { it.id == zikir.id } }
        override suspend fun updateCountAndPhase(id: Int, count: Int, phase: Int) {}
        override suspend fun incrementCount(id: Int) {}
        override suspend fun decrementCount(id: Int) {}
        override suspend fun updateZikirDetails(id: Int, title: String, targetCount: Int) {
            zikirs.value = zikirs.value.map {
                if (it.id == id) it.copy(title = title, targetCount = targetCount) else it
            }
        }
    }
}
