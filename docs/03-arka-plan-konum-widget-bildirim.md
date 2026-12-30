# 03 — Arka Plan: Konum, Widget, Bildirim

## 1. Konum Mekanizmaları

Manifest'te `ACCESS_BACKGROUND_LOCATION` **yoktur** (Play politikası gereği v2.0'da kaldırıldı). Bu nedenle arka plan konum erişimi işletim sisteminin ön plan/arka plan kurallarına tabidir; uygulama aşağıdaki 3 yolu birlikte kullanır:

| Yol | Mekanizma | Tetikleyici | Not |
|-----|-----------|-------------|-----|
| 1. `WidgetMinuteReceiver` | Dakikalık `AlarmManager` tick'i (yalnız aktif widget varken) | `lastLocation` 10 km'den fazla değiştiyse `LocationSyncWorker.executeNow` | Önbellek boşsa 5 sn `getCurrentLocation` fallback + 5 dk backoff |
| 2. `LocationSyncWorker` | 12 saatlik periyodik `CoroutineWorker`, `BATTERY_NOT_LOW` | Zamanlanmış veya `executeNow` (expedited, `RUN_AS_NON_EXPEDITED_WORK_REQUEST`) | Konum → Geocoder → `districtId` → eksik ay/vakit yenileme → bildirim planı → Wear sync + widget |
| 3. `LocationPassiveReceiver` | `FusedLocation` PendingIntent (15 dk aralık, 10 km yer değişimi) | Sistem konum güncellemesi | `LocationTracker.registerPassiveLocationListener()`; arka planda teslim OS kısıtlarına bağlıdır |

- Manuel şehir seçiliyken otomatik konum kontrolü yapılmaz (`manualCityName.isNotEmpty()` → worker ve widget tick atlar).
- `LocationTracker.getCurrentLocation()` 15 sn zaman aşımı kullanır; izin yoksa `null` döner.
- `WidgetMinuteReceiver` yalnızca aktif widget varsa dakikalık alarmı sürdürür; son widget kaldırıldığında `cancelMinuteUpdates()` çağrılır. Reboot sonrası `NamazApplication.onCreate()` yeniden zamanlar.
- `executeNow` çağrıları `setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)` kullanır.

## 2. Widget Ailesi ve Güncelleme Zinciri

### Widget Türleri (Glance)
| Sınıf | Boyut | Özellik |
|-------|-------|---------|
| `NamazWidget` | 2×2+ | Sıradaki vakit, saat, native Chronometer, hicri tarih, kerahat modu; otomatik/kompakt/geniş layout + ayar ekranı (`NamazWidgetConfigureActivity`) |
| `NamazMiniWidget` | 1×1 | Sıradaki vakit, saat, kalan süre, şehir, hicri tarih, kerahat rozeti |
| `NamazListWidget` | 4×4 | Şehir + günün 6 vakti; sıradaki satır vurgulu |

- Widget state saf yardımcılarla üretilir: `WidgetLayout`, `WidgetAlarm`, `NamazWidgetFamily` (`buildWidgetListRows`).
- Geri sayım `AndroidRemoteViews` + native `Chronometer` ile render edilir (`SystemClock.elapsedRealtime()` tabanlı); launcher/SystemUI işletir.
- `WidgetMinuteReceiver` her tick'te üç widget türünü de `updateAll` ile yeniler.

### Güncelleme Zinciri
```
Konum ≥10 km değişti / vakit yenilendi / ayar değişti
  → setLastAutoLocation()             [widget GÜNCELLENMEZ]
  → refreshPrayerTimes()              [Aladhan veya çevrimdışı Diyanet]
  → NamazWidgetUpdater.update()       [önce clearMemoryCache(), sonra 3 widget türü]
  → NamazWidget.provideGlance()       [in-memory ay cache, Room tekrar okunmaz]
  → WidgetAlarm / schedulePrayerTransitionAlarm() [sonraki vakit/kerahat geçişi]
  → WearSyncManager.syncData()        [yalnız başarılı yenilemede]
```

- **Ay cache invalidation:** Tek giriş noktası `NamazWidgetUpdater.update()`; data katmanı widget bilmez.
- **Kerahat:** `GetPrayerDashboardUseCase` çıktısı widget state'ine taşınır; kerahat aktifken `errorContainer` kart + `error` badge, Chronometer hedefi kerahat bitişi.
- **Dakikalık alarm stratejisi:** `resolveAlarmStrategy(apiLevel, canScheduleExact, exactAttemptFailed)` → API < 31 veya izin varsa `setExactAndAllowWhileIdle`, yoksa `setAndAllowWhileIdle` (inexact fallback). `AlarmStrategyResolutionTest` ile test edilir.

## 3. Bildirim ve Alarm Sistemi

### Zamanlama
- `PrayerNotificationScheduler.schedulePrayerNotifications(times, minutesBefore, cityName, iqamahEnabled, iqamahMinutes, silenceEnabled, silenceMinutesBefore, silenceDurationMinutes)`:
  - 6 vakit için `OneTimeWorkRequest` (unique `prayer_{NAME}_{date}`, tag `prayer_notification`) + `PrayerAlarmReceiver` üzerinden `AlarmManager` exact/inexact alarm (`schedulePrayerAlarm`).
  - İkamet açıksa GÜNEŞ hariç 5 vakit için `iqamah_*` işleri ve alarmları.
  - Sessize alma açıksa pencere başlangıç/bitiş alarmları (`PrayerSilenceReceiver`).
  - Cuma/kandil için sabah 09:00 tek seferlik `SpecialDayNotificationWorker` (`special_day_{date}`).
- `PrayerAlarmReceiver`: alarmı acil `WorkManager` işine çevirir (`PrayerNotificationWorker` / `SpecialDayNotificationWorker`).
- `NotificationBootReceiver`: `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, `MY_PACKAGE_REPLACED` sonrası planı yeniler.
- `resolveNotificationSchedules()` ve `resolveIqamahSchedules()` / `resolvePrayerSilenceWindows()` saf fonksiyonlardır; birim testlidir.

### Çalışma Anı
- `PrayerNotificationWorker`:
  - `PrayerAlertResolver.resolve(prayerName, prayerAlertModes, prayerVoiceEnabled)` → `shouldNotify` / `voiceEnabled` (Varsayılan / Bildirim / Ezan / Sessiz).
  - Sessizse bildirim üretmez, planı arka planda yeniler.
  - `NotificationHelper.showPrayerNotification(...)` → kanal (voice/normal), tam ekran intent (`fullScreenAlarmEnabled`), aksiyonlar (Durdur/Ertele).
  - Ezan sesi açıksa `PrayerAudioPlayer.playWithRampSuspended()` ilk 10 saniyede kademeli ses artışı yapar.
- `NotificationHelper` kanalları: normal bildirim kanalı + `VOICE_CHANNEL_ID` (ezan sesi bağlı). Sürekli Chronometer bildirimi (`showOngoingPrayerNotification`) isteğe bağlıdır (`ongoingNotificationEnabled`).
- `PrayerAlarmActivity`: kilit ekranı üzerinde tam ekran alarm (Durdur / Ertele; vakit penceresi bitimine 15 dk kala erteleme engellenir).
- `PrayerAlarmActionReceiver`: bildirim aksiyonlarını işler.
- **Sessize alma:** `PrayerSilenceReceiver`, `ACCESS_NOTIFICATION_POLICY` izni varsa pencere başında `INTERRUPTION_FILTER_NONE` uygular, önceki filtreyi `prayer_silence_prefs` içinde saklar ve bitişte geri yükler.
- Release log hijyeni: `BuildConfig.DEBUG` guard'lı loglar; HTTP body logging release'te kapalıdır.

## 4. Hata Ayıklama

```bash
adb logcat -d | grep -E "WidgetMinuteReceiver|NamazWidgetUpdater|LocationSyncWorker"

# Widget dakikalık tick'ini manuel tetikleme
adb shell am broadcast -a co.gorkem.namaz.WIDGET_MINUTE_TICK \
  -n co.gorkem.namaz/.service.WidgetMinuteReceiver -f 0x10
```

Emülatör konum mock'u için [`05-test-ve-kalite.md`](05-test-ve-kalite.md) §4'e bakın.
