# 01 — Mimari ve Modüller

## 1. Genel Yapı

```
┌──────────────────────────────────────────────┐
│  UI Layer (Jetpack Compose / Wear Compose)   │  ui/screens, ui/components, ui/theme
│  ViewModel + UiState / StateFlow             │  ui/state, *ViewModel.kt
├──────────────────────────────────────────────┤
│  Domain Layer                                │
│  UseCase → Repository Interface              │  domain/usecase, domain/repository
│  Domain Models                               │  domain/model
│  Shared (:core, saf JVM)                     │  offline motor, hesap, kıble/güneş/hicri,
│                                              │  Aladhan DTO/API, Wear veri modeli
├──────────────────────────────────────────────┤
│  Data Layer                                  │
│  RepositoryImpl → API + Local                │  data/repository
│  Remote (Retrofit: Aladhan, Nominatim) + DTO │  data/remote
│  Local (Room v8 + DataStore Preferences)     │  data/local
│  Backup (JSON codec)                         │  data/backup
├──────────────────────────────────────────────┤
│  DI (Hilt) + Services + Util                 │  di/, service/, util/
└──────────────────────────────────────────────┘
```

Kurallar:
- Türkçe vakit alan adları: `imsak, gunes, ogle, ikindi, aksam, yatsi`.
- Kod yorumları proje konvansiyonu olarak kullanılmaz.
- `dynamicColor = false` zorunludur (Monet bypass).
- `:core` içine Android importu (`android.*`, `Context`, `Log`) girmez; platform kodu `app`/`wear` içinde kalır.
- Data katmanı service/widget sınıflarını çağırmaz; widget güncellemesi `NamazWidgetUpdater.update()` funnel'ından yapılır.

## 2. Modül Envanteri

| Modül | Kaynak | Paket kökü |
|-------|--------|-----------|
| `:app` | 150 Kotlin dosyası | `co.gorkem.namaz` |
| `:wear` | 32 Kotlin dosyası | `co.gorkem.namaz.wear` |
| `:core` | 16 Kotlin dosyası + `diyanet_offline_db.json` | `co.gorkem.namaz.core` |

## 3. `app` Modülü (`co.gorkem.namaz`)

### 3.1 Kök Dosyalar
| Dosya | Sorumluluk |
|-------|------------|
| `NamazApplication.kt` | `@HiltAndroidApp`, WorkManager `Configuration.Provider`, kanal oluşturma, periyodik konum worker'ı, pasif konum dinleyicisi, aktif widget varsa dakikalık tick'i yeniden zamanlama |
| `MainActivity.kt` | `@AndroidEntryPoint`, edge-to-edge, `NamazTheme { NamazApp() }` |
| `NamazApp.kt` | Navigation 3 `NavDisplay`, 4 sekmeli alt bar, onboarding geçişi, `CitySelection` bottom sheet sahnesi, `rememberAppTheme()` |
| `LocaleManager.kt` | SharedPreferences tabanlı dil yönetimi (`tr` varsayılan, `en`); `attachBaseContext` ile uygulanır |

### 3.2 Domain (`domain/`)
**Model:** `PrayerTime`, `PrayerName` (6 vakit, `@StringRes`), `LocationInfo` (`LocationInfo.DEFAULT` = İstanbul), `NetworkResult`, `LocationSearchResult`, `UserPreferences` + `RecentCity`, `Zikir`, `QadaPrayer`, `QadaHistoryEntry`, `AppBackup` (`BackupSettings`, `BackupZikir`), `SpecialDays` (2026-2028 kandil tablosu + guard testi).

**Repository arayüzleri:** `PrayerTimeRepository`, `ZikirRepository`, `UserPreferencesRepository`, `QadaRepository`.

**UseCase'ler:** `GetPrayerTimesUseCase`, `GetNextPrayerUseCase`, `GetPrayerDashboardUseCase` (periyot + 3 kerahat penceresi), `GetNamazTesbihatiUseCase`, `GetZikirsUseCase`, `ManageZikirUseCase`, `GetRamadanCountersUseCase`, `GetSpecialDayUseCase`, `GetQadaCountsUseCase`, `ToggleQadaUseCase`, `QadaDebtCalculator`, `IqamahCalculator`, `PrayerAlertResolver`, `BackupUseCase`, `QiblaUseCase` (core typealias).

### 3.3 Data (`data/`)
- **Uzak API:** `AladhanApiService` (`GET calendar/{year}/{month}?latitude&longitude&method&school`), `NominatimApiService` (`GET search?...&accept-language=tr`). Imsakiyem entegrasyonu yoktur.
- **Repository'ler:**
  - `PrayerTimeRepositoryImpl` (`@Singleton`): cache-first, ay tam mı kontrolü (`getMonthRecordCount`), Aladhan → hata/çevrimdışı/boşsa çevrimdışı Diyanet motoru (`calculateOffline`), `cleanupOldData(30)`, yerel ilçe arama + Nominatim fallback (`searchLocations`).
  - `ZikirRepositoryImpl`: DAO + domain mapper.
  - `QadaRepositoryImpl`: borç ekle/azalt/tamamla/geri al/geçmiş/toplu borç; `QadaHistoryDao? = null` opsiyonel parametresi testler içindir.
- **Room (`NamazDatabase`, v8):**
  - Entity'ler: `PrayerTimeEntity` (PK: `date`, `cityName`, `cacheMethod`, `cacheSchool`, `cacheDataSource`, `cacheDistrictId`), `ZikirEntity`, `QadaPrayerEntity`, `QadaHistoryEntity`.
  - DAO'lar: `PrayerTimeDao`, `ZikirDao`, `QadaPrayerDao`, `QadaHistoryDao`.
  - Migration'lar `NamazDatabaseMigrations.registry` içinde `MigrationSpec` listesiyle tanımlıdır (5→6 `qada_prayers`, 6→7 `prayer_times` yeniden oluşturma + `cacheDistrictId`, 7→8 `qada_history`). `exportSchema = true`; şemalar `app/schemas/`.
  - **Kural:** Yeni şema değişikliğinde `VERSION` artırılır, `MigrationSpec` eklenir, `NamazDatabaseMigrationTest` güncellenir; veri kaybına yol açan `fallbackToDestructiveMigration` kullanılmaz.
- **DataStore (`namaz_preferences`):** anahtarlar `UserPreferencesRepositoryImpl.Keys` içinde; başlıca varsayılanlar:

| Anahtar | Varsayılan |
|---------|------------|
| `notifications_enabled`, `notification_permission_requested`, `prayer_voice_enabled`, `ongoing_notification_enabled`, `prayer_silence_enabled` | `false` |
| `full_screen_alarm_enabled`, `iqamah_enabled` (dk `10`), `hijri_change_at_maghrib` | `true` |
| `notification_minutes_before` | `15` |
| `prayer_silence_minutes_before` / `prayer_silence_duration_minutes` | `0` / `15` |
| `hijri_offset_days` | `0` |
| `calculation_method` / `school` | `13` / `0` |
| `data_source` | `0` (okurken `1 → 0`; `use_local_calculation=true` ise aktif kaynak `2`) |
| `language` / `app_theme` | `tr` / `0` (11 tema: 0-10) |
| `prayer_alert_modes` | `{}` (vakit adı → mod: 0 Varsayılan, 1 Bildirim, 2 Ezan, 3 Sessiz) |
| `onboarding_completed` | manuel/otomatik konum doluysa `true`, değilse `false` |
| `manual_*`, `last_auto_*`, `recent_cities`, `last_update_check_ms` | boş / `[]` / `0` |

- **Yedek (`data/backup/BackupCodec.kt`):** JSON encode/decode; `schemaVersion=1`.

### 3.4 DI Modülleri (`di/`)
- `NetworkModule`: OkHttp (30 sn), Aladhan Retrofit, `@Named("nominatim")` ayrı OkHttp (User-Agent zorunlu) + Retrofit, `DiyanetOfflineEngine` sağlayıcısı.
- `RepositoryModule`: repository interface → impl bağlamaları.
- `RoomModule`: `NamazDatabase` + 4 DAO.
- `LocationModule`: `FusedLocationProviderClient`.

### 3.5 Service Katmanı (`service/`)
| Grup | Sınıflar |
|------|----------|
| Konum | `LocationTracker`, `LocationSyncWorker` (12 saat periyodik + expedited), `LocationPassiveReceiver`, `GeocoderHelper` |
| Widget | `NamazWidget`, `NamazMiniWidget`, `NamazListWidget`, `NamazWidgetFamily`, `WidgetLayout`, `WidgetAlarm`, `WidgetMinuteReceiver`, `NamazWidgetUpdater`, `NamazWidgetReceiver`, `NamazWidgetPrefs`, `NamazWidgetConfigureActivity` |
| Bildirim/Alarm | `NotificationHelper`, `PrayerNotificationScheduler`, `PrayerNotificationWorker`, `SpecialDayNotificationWorker`, `PrayerAlarmReceiver`, `PrayerAlarmActivity`, `PrayerAlarmActionReceiver`, `PrayerSilenceReceiver`, `NotificationBootReceiver`, `PrayerAudioPlayer`, `PrayerExtrasResolvers` |
| Wear | `WearSyncManager`, `WearActionListenerService`, `WearPrayerData` (core model typealias) |
| Sensör | `QiblaSensorManager` |

### 3.6 UI Katmanı (`ui/`)
- **Navigasyon:** `AppRoute` (Times, Zikirmatik, Qada, Qibla top-level; Calendar, Settings, CitySelection sub-route), `Navigator`, `NavigationState`, `BottomSheetSceneStrategy`.
- **Ekranlar:** `home` (HomeScreen/HomeViewModel), `onboarding` (OnboardingScreen/OnboardingViewModel), `qada` (KazaScreen/KazaViewModel/QadaPrayerRow), `qibla` (QiblaScreen/QiblaViewModel/QiblaMap), `zikirmatik` (ZikirmatikScreen/ZikirmatikViewModel/TesbihatFlow/ZikirCounter/ZikirProgressRing/ZikirmatikLogic/LongTesbihatSteps/NamazTesbihatiStep), `calendar`, `cityselection`, `settings` (SettingsScreen/ViewModel + Notification, Iqamah, PrayerAlert, Hijri, Language, Theme, Backup grupları + SystemHealthCard).
- **Bileşenler:** `PrayerHeroCard`, `RamadanCountdownRow`, `SpecialDayBanner`, `PrayerTimesList`, `PrayerIcon`, `CountdownTimer`, `QiblaCompass`, `QiblaDegreeDisplay`, `ZumrutComponents` (`OrnamentStar`, `SourceChipRow`), `ScreenStates`, `UpdateBanner`, `UpdateCheckButton`.
- **Tema:** `AppThemeSelection` (11 tema; 0-3 sistem açık/koyu takip eden dinamik çiftler, 4-10 sabit görünüm), `Theme.kt`, `Color.kt`, `PrayerColors.kt`, `Shape.kt`, `Type.kt`, `NamazMotion.kt`, `AppThemeUtils.kt`.
- **Util:** `DateTimeUtils`, `LocationMath`, `GreatCircleUtil`, `NotificationPermissionHelper`, `ContextExtensions`, `UpdateChecker` (indirme yapmaz; release sayfası URL'si üretir).

### 3.7 Manifest (`app/src/main/AndroidManifest.xml`)
- **İzinler:** `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `INTERNET`, `POST_NOTIFICATIONS`, `USE_FULL_SCREEN_INTENT`, `VIBRATE`, `SCHEDULE_EXACT_ALARM`, `ACCESS_NOTIFICATION_POLICY`, `RECEIVE_BOOT_COMPLETED`.
- **Bilinçli olarak yok:** `ACCESS_BACKGROUND_LOCATION`, `USE_EXACT_ALARM`, `REQUEST_INSTALL_PACKAGES` (Play politikası; v2.0'da kaldırıldı).
- **Bileşenler:** `NamazApplication`, `MainActivity` (LAUNCHER), 3 widget receiver'ı, `WidgetMinuteReceiver`, `PrayerAlarmReceiver`, `PrayerAlarmActivity` (showWhenLocked/turnScreenOn), `PrayerAlarmActionReceiver`, `PrayerSilenceReceiver`, `NotificationBootReceiver` (BOOT_COMPLETED/TIME_SET/TIMEZONE_CHANGED/MY_PACKAGE_REPLACED), `LocationPassiveReceiver`, `WearActionListenerService` (`/namaz_qada_action`), `NamazWidgetConfigureActivity`; `allowBackup="false"`.

## 4. `core` Modülü (`co.gorkem.namaz.core`)

| Dosya/Grup | Sorumluluk |
|------------|------------|
| `offline/DiyanetOfflineEngine.kt` + `resources/diyanet_offline_db.json` | 82 il / 973 ilçe Diyanet uyumlu çevrimdışı vakit motoru; artık yıllarda `signatureDayIndex()` ile non-leap indeks eşlemesi; il/ilçe arama |
| `calculator/CalculationMethod.kt`, `SolarCalculations.kt`, `PrayerTimeCalculator.kt` | Genel astronomik hesap (Diyanet açıları/offsetleri) |
| `QiblaUseCase.kt`, `QiblaDirection.kt`, `QiblaSolar.kt`, `QiblaSensorManager.kt` (stub) | Kıble kerterizi, güneş azimutu/gölge yönü; sensörün gerçek uygulaması platformdadır |
| `HijriDateAdjuster.kt`, `DateTimeUtils.kt` | Hicri gün ekleme, formatter ve hicri ay kısa adları |
| `AladhanApiService.kt`, `AladhanResponse.kt` | Aladhan Retrofit arayüzü ve DTO'ları |
| `WearPrayerData.kt` | Telefon ↔ Wear JSON modeli (`cityName`, `prayers`, `nextPrayer`, `kerahat`, `themeId`, `lat/lon`, `districtId`, `dataSource`, `date`, `timezone`, `method`, `school`, `isStandalone`, `qadaCounts`) |
| `GreatCircleUtil.kt`, `LocationMath.kt` | Harita hattı ve mesafe/10 km eşiği |

## 5. `wear` Modülü (`co.gorkem.namaz.wear`)

- **Kök:** `WearApplication`, `MainActivity`, `WearApp` (`SwipeDismissableNavHost`: `home`, `qibla`, `zikirmatik`, `qada`; `open_route` intent extra'sı ile başlangıç ekranı), `PrayerNameHelper`.
- **Veri:** `WearDataLayerService` (`OnDataChangedListener` + açılışta `dataItems` taraması; `/namaz_prayer_data` ve `/namaz_qada_data`; `/namaz_qada_action` mesajı), `QadaPendingQueue` (UUID'li işlem kuyruğu), `WearPrayerRepository` (Aladhan + çevrimdışı Diyanet fallback), `WearPrayerModel`, `QiblaSensorManager`, `WearNetworkModule`, `WearDataEntryPoint`.
- **UI:** `WearHomeScreen` (2×3 ızgara + `WearCountdownHero` + kerahat banner'ı + Kaza kısayolu), `WearQadaScreen`, `WearQiblaScreen` + `WearQiblaCompass` + `WearQiblaDegreeDisplay`, `WearZikirmatikScreen` + `WearNamazTesbihatiStep`, `WearTheme` (OLED siyah, 4 palet).
- **Tile + komplikasyon:** `PrayerTileService`; `PrayerComplicationService`, `PrayerCountdownComplicationService`, `HijriDateComplicationService`, `ComplicationUpdateReceiver`, `PrayerComplicationHelpers`, `ComplicationPreviewModel`.
- **Manifest:** `standalone=true`, izinler `FINE/COARSE_LOCATION`, `INTERNET`, `WAKE_LOCK`, `VIBRATE`, `RECEIVE_BOOT_COMPLETED`; `allowBackup="false"`.
