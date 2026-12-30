# Namaz Vakitleri — Geliştirici ve Agent Rehberi

Bu dosya, projede çalışan geliştiriciler ve AI ajanları için güncel çalışma kurallarını ve mimari özetini içerir. Ayrıntılı teknik dokümanlar `docs/` altındadır; tek doğruluk kaynağı koddur.

## Projenin Güncel Durumu (30 Aralık 2026)

- **Ürün:** Konum bazlı Namaz Vakitleri, kaza takibi, tesbihat ve kıble uygulaması — Android + Wear OS. Reklamsız/izlemesiz, hesap gerektirmez, GPLv3.
- **Sürüm:** `2.1.0` — son tag `v2.1.0` (Phone `versionCode=190`, Wear `191`).
- **Modüller:** `:app` (150 Kotlin dosyası), `:wear` (32), `:core` (16 + `diyanet_offline_db.json`) — saf JVM.
- **Navigasyon (app):** 4 alt sekme — Vakitler · Tesbihat · Kaza · Kıble. Ayarlar ve Takvim, Vakitler üst barından açılan sub-route'lardır. İlk açılışta onboarding vardır.
- **Veri kaynağı:** `0 = Aladhan API` (varsayılan; `method=13`; hata/çevrimdışıda çevrimdışı Diyanet motoruna düşer), `2 = yalnız Diyanet Çevrimdışı` (82 il / 973 ilçe). Imsakiyem v2.0'da kaldırıldı; eski `1` okunurken `0`'a maplenir. `use_local_calculation=true` → aktif kaynak `2`.
- **Veritabanı:** Room `v8` (`prayer_times`, `zikirs`, `qada_prayers`, `qada_history`), `exportSchema=true`, şemalar `app/schemas/`. Migration'lar `NamazDatabaseMigrations.registry` içinde `MigrationSpec` listesi.
- **Stringler:** TR `values/strings.xml` + EN `values-en/strings.xml`, 470 anahtar (mirror zorunlu).
- **Testler:** 50 test dosyası / 335 `@Test` (app 33/222, wear 13/78, core 4/35).
- **Bileşenler:** 3 Glance widget (Ana 2×2+, Mini 1×1, Günlük Liste 4×4), tam ekran alarm + sürekli Chronometer bildirimi, JSON veri yedeği (SAF, `schemaVersion=1`), Wear Data Layer + bağımsız mod + UUID'li kaza kuyruğu, Tile + 3 komplikasyon (Vakit, Geri Sayım, Hicri Tarih), MapLibre kıble haritası, Güneşle Kıble.
- **Manifest izinleri:** app → `FINE/COARSE_LOCATION`, `INTERNET`, `POST_NOTIFICATIONS`, `USE_FULL_SCREEN_INTENT`, `VIBRATE`, `SCHEDULE_EXACT_ALARM`, `ACCESS_NOTIFICATION_POLICY`, `RECEIVE_BOOT_COMPLETED`; wear → `FINE/COARSE_LOCATION`, `INTERNET`, `WAKE_LOCK`, `VIBRATE`, `RECEIVE_BOOT_COMPLETED`.
  - **Kaldırılmıştır (geri eklemeyin):** `ACCESS_BACKGROUND_LOCATION`, `USE_EXACT_ALARM`, `REQUEST_INSTALL_PACKAGES`, `FileProvider`. Güncelleme akışı APK indirmez, GitHub Releases/Play sayfasını açar.

## Zorunlu Kurallar

1. **TDD:** İş mantığından (UseCase/ViewModel/Repository/yardımcı) önce unit test yazılır/güncellenir. Değişiklik sonrası `./gradlew test` yeşil olmalıdır.
2. **Commit:** Her görev tek anlamlı commit ile kapanır; çalışma ağacı temiz bırakılır (`git add -A && git commit`).
3. **Yorum yok:** Proje konvansiyonu olarak kodda yorum satırı kullanılmaz (gerekli KDoc/teknik istisnalar hariç).
4. **Stringler:** Kullanıcıya görünen metinler hardcoded yazılmaz; TR ve EN birlikte eklenir. `python3 scripts/check_string_mirror.py` ve lint geçmelidir.
5. **Türkçe adlandırma:** Domain alanları `imsak, gunes, ogle, ikindi, aksam, yatsi`; görünen Türkçe karakter karşılaştırmaları `Locale.forLanguageTag("tr")` ile yapılır.
6. **Zaman:** Zamana bağlı mantık saat/tarih parametresi dışarıdan alınabilir olmalı (`now: LocalTime = ...`), testler deterministik olmalıdır. Saat dilimi hesapları `LocationInfo.timezone` üzerinden yapılır.
7. **Veri katmanı sınırı:** Repository/DataStore katmanı widget/service sınıflarını çağırmaz; widget güncellemesi `NamazWidgetUpdater.update()` funnel'ından yapılır.
8. **DB migration:** Şema değişikliğinde `NamazDatabase.VERSION` artırılır, `MigrationSpec` eklenir, `NamazDatabaseMigrationTest` güncellenir; veri kaybettiren destructive migration kullanılmaz.
9. **Güvenlik:** Keystore, parola, servis hesabı JSON'u, `local.properties`, `.wrangler/` vb. asla commit'lenmez. Gizli değerler yalnızca GitHub Secrets'tan `env` ile geçirilir. Güvenlik açığı bildirimi `SECURITY.md` akışıyla yapılır.
10. **Doküman senkronu:** Davranış/izin/sürüm/test sayısı değiştiyse ilgili `README.md` / `docs/*` aynı görevde güncellenir.

## Build, Test, Lint

```bash
./gradlew assembleDebug                    # app + wear + core
./gradlew :app:assembleDebug
./gradlew :wear:assembleDebug
./gradlew test                             # 50 dosya / 335 test
./gradlew :app:lintDebug :wear:lintDebug   # 0 error beklenir
python3 scripts/check_string_mirror.py     # 470 anahtar TR/EN eşleşmesi
scripts/e2e.sh                             # emülatör E2E (16 adım); --skip-wear, SKIP_BUILD=1, --skip-install
```

- JDK 17 önerilir (CI JDK 17; bytecode hedefi Java 11 + core library desugaring).
- Gradle 9.6.0, AGP 9.4.0, Kotlin 2.2.10, KSP 2.2.10-2.0.2, Compose BOM 2026.05.00, compile/targetSdk 36, minSdk app 24 / wear 30.

## Mimari Haritası

```
app/src/main/java/co/gorkem/namaz/
├── NamazApplication, MainActivity, NamazApp, LocaleManager
├── domain/      model, repository (interface), usecase (iş mantığı)
├── data/        remote (Aladhan, Nominatim DTO/API), repository impl,
│                local/room (v8), local/datastore, backup/BackupCodec
├── di/          NetworkModule, RepositoryModule, RoomModule, LocationModule
├── service/     konum, 3 widget, alarm/bildirim, Wear sync, ses, sensör
├── ui/          navigation (Navigation 3 + AppRoute), screens, components, theme, state
└── util/        DateTimeUtils, LocationMath, GreatCircleUtil, UpdateChecker, izin yardımcıları

core/src/main/kotlin/co/gorkem/namaz/core/
├── offline/DiyanetOfflineEngine.kt + resources/diyanet_offline_db.json
├── calculator/  (Diyanet açı/offsetleriyle astronomik hesap)
├── QiblaUseCase, QiblaDirection, QiblaSolar, HijriDateAdjuster
├── AladhanApiService, AladhanResponse, WearPrayerData
└── DateTimeUtils, GreatCircleUtil, LocationMath

wear/src/main/java/co/gorkem/namaz/wear/
├── WearApp (home/qibla/zikirmatik/qada), MainActivity, WearApplication
├── data/        WearDataLayerService, QadaPendingQueue, WearPrayerRepository
├── complication/ Prayer, PrayerCountdown, HijriDate + UpdateReceiver
├── tile/        PrayerTileService
├── di/          WearNetworkModule, WearDataEntryPoint
└── ui/          WearHomeScreen, WearQadaScreen, WearQibla*, WearZikirmatik*, theme
```

Detaylı açıklamalar: `docs/README.md` indeksinden başlayın. Özellikle:
- `docs/01-mimari-ve-moduller.md`, `docs/02-veri-kaynaklari-ve-akisi.md`
- `docs/03-arka-plan-konum-widget-bildirim.md`, `docs/04-wear-os.md`
- `docs/05-test-ve-kalite.md`, `docs/06-website-seo-cicd.md`, `docs/08-bilinen-sorunlar-tech-debt.md`
- Yayın: `docs/18-play-console-yayin.md` (F-Droid uygunluk analizi yalnızca referans: `docs/16`)

## Kritik Uygulama Notları

- **Çevrimdışı Diyanet:** `DiyanetOfflineEngine.times(...)` ilçe verisini bulursa Diyanet deltalarını uygular, bulamazsa astronomik hesaba düşer; artık yıllarda `signatureDayIndex()` 29 Şubat sonrasını non-leap indeksine eşler. Kurallar TR'ye göre kalibre; yurt dışında Aladhan birincildir.
- **Cache anahtarı:** `cityName + cacheDistrictId + cacheMonth + cacheYear + cacheMethod + cacheSchool + cacheDataSource`; çevrimdışı fallback `dataSource=2` altında yazılır, Aladhan cache'i ezilmez. `cleanupOldData(30)` 30 günden eski kayıtları siler.
- **Kıble:** Sensör (app/wear `QiblaSensorManager`) + sin/cos smoothing; histerezis ≤4° gir / ≥6.5° çık; manuel şehir seçiliyken GPS beklenmez, GPS timeout 4 sn. Güneşle Kıble hesabı `:core/QiblaSolar.kt`.
- **Bildirim/alarm:** `PrayerNotificationScheduler` WorkManager + `AlarmManager` (exact/inexact fallback) planlar; `PrayerAlarmReceiver` acil work'e çevirir; `PrayerAlertResolver` vakit başına modu (Varsayılan/Bildirim/Ezan/Sessiz) çözer. Sessize alma `PrayerSilenceReceiver` ile DND filtresi uygular/geri alır. Ezan sesi `PrayerAudioPlayer` ilk 10 saniye kademeli.
- **Widget:** `NamazWidgetUpdater.update()` önce `NamazWidget.clearMemoryCache()` çağırır, sonra 3 widget türünü günceller. `WidgetMinuteReceiver` yalnız aktif widget varken dakikalık tick atar; native `Chronometer` kullanılır; `resolveAlarmStrategy` exact/inexact seçer.
- **Wear sync:** Telefon→saat `/namaz_prayer_data` (`prayer_json`) ve `/namaz_qada_data` (`qada_json`); saat→telefon `/namaz_qada_action` (UUID'li batch). Telefon `WearActionListenerService` son 100 kimliği `wear_qada_dedupe` ile dedupe eder. Saat `CapabilityClient` + `namaz_phone_app` capability'siyle kuyruğu otomatik boşaltır.
- **Wear komplikasyonları:** `PrayerComplicationService`, `PrayerCountdownComplicationService`, `HijriDateComplicationService` (3 adet). Manifest izinleri `BIND_TILE_PROVIDER`/`BIND_COMPLICATION_PROVIDER` korunmalıdır.
- **Locale/i18n:** `LocaleManager` SharedPreferences (`locale_prefs/language`, varsayılan `tr`); dil değişiminde `activity.recreate()`. Wear verisi kullanıcının diline göre lokalize edilir.
- **Website:** `website/generate_static.py` şehir/sitemap değişikliklerinden sonra mutlaka çalıştırılır (CI otomatik çalıştırır); çıktılar commit'e dahildir. `namaz.gorkem.co` Cloudflare Pages birincil, `gh-pages` yedek.
- **Release:** Tag `vX.Y.Z` push'u `release.yml`'i tetikler: test/mirror kapısı → imzalı ARM APK + all-ABI AAB → GitHub Release → gh-pages/opsiyonel Cloudflare → opsiyonel Play internal. `versionCode`: Phone `(tagCount+1)*10`, Wear `+1`. Fastlane changelog `fastlane/.../changelogs/<phoneVersionCode>.txt`.

## Android CLI ve Skill'ler

- Android aracı varsa tercih edin: `android describe`, `android run --debug`, `android layout --pretty`, `android screen capture`, `android emulator list/start/stop`, `android docs search <terim>`. Gerekirse `adb devices`, `adb logcat`, `adb shell`.
- Görevle ilgili Android skill yönergeleri (Wear Compose Material 3, edge-to-edge, Navigation 3, R8, Compose test vb.) varsa kod yazmadan önce okunmalı ve uygulanmalıdır.
- API 36 emülatörde `adb emu geo fix` çalışmaz; `05` §4'teki mock provider adımlarını kullanın.
