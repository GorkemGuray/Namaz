# Namaz Vakitleri - Android & Wear OS Uygulaması

Sen uzman bir Android ve Wear OS uygulama geliştiricisisin. Bu proje konum bazlı çalışan, hem mobil hem de Wear OS desteği olan bir "Namaz Vakitleri" uygulamasıdır. Kodları yazarken Clean Architecture ve MVVM tasarım desenlerini kullan.

## Projenin Mevcut Durumu

Uygulama build alıp başarıyla derlenmektedir. Temel özellikler tamamlanmıştır.

### v2.0 Güncel Durum (Aralık 2026) — aşağıdaki eski satırların önüne geçer

- **v2.0 F19 (28 Ara 2026 — Play Console & Otomatik CI/CD):**
  - **R8/ProGuard:** `app/proguard-rules.pro` + `wear/proguard-rules.pro` içine `DistrictDb`, `AppBackup`, `BackupSettings`, `BackupZikir` ve top-level `co.gorkem.namaz.util.VersionInfo` keep kuralları eklendi; ölü kurallar temizlendi.
  - **Phone/Wear `versionCode` ayrımı:** Aynı `co.gorkem.namaz` paketi için `app` = `base * 10` (`180`), `wear` = `base * 10 + 1` (`181`); Fastlane changelogs `180.txt` olarak güncellendi. `app` release build'de `ndk.debugSymbolLevel = "SYMBOL_TABLE"` aktif; AAB'ler `-PallAbis=true` ile tüm ABI'leri, APK'lar ARM filtresini (`arm64-v8a`, `armeabi-v7a`, 27 MB) kullanır.
  - **Play politikası & hijyen:** `USE_EXACT_ALARM`, `ACCESS_BACKGROUND_LOCATION` ve ölü `FileProvider`/`file_paths.xml` kaldırıldı. `UpdateBanner` Play Store kurulumlarında (`com.android.vending`) otomatik gizlenir, manuel kontrolde Play Store'a gider. Wear'da `allowBackup="false"`, `WearNetworkModule` HTTP logu yalnız `BuildConfig.DEBUG` ve gerçek `drawable-nodpi/tile_preview.png` eklendi. `QadaPrayerDao.getLatestUndone` (`LIMIT 1`) ve 1000'lik chunk insert ile Kaza geri alma/toplu ekleme optimize edildi.
  - **İmzalama & Play Console:** Kalıcı Upload Key (`namaz-release.jks`, SHA-256 `5D:05:6B:BB:...:D3`) oluşturuldu ve `KEYSTORE_*` + `PLAY_SERVICE_ACCOUNT_JSON` (`namaz-play-ci@namaz-play-ci.iam.gserviceaccount.com`) GitHub Secrets'a yüklendi. Play Console'da Phone (`180`) + Wear OS (`181`) Dahili testte yayında; Kapalı test - Alpha (`180`, 177 ülke, Tam ekran intent: "Diğer") Google Play incelemesinde.
  - **Otomatik CI/CD:** `.github/workflows/release.yml` (`v*` tag'inde test + string mirror + imzalı APK/AAB + GitHub Release + Cloudflare Pages opsiyonel + `r0adkll/upload-google-play@v1` ile `internal` ve `wear:internal` + R8 `mapping.txt`) ve `.github/workflows/play-deploy.yml` (manuel kanal seçmeli tek tık deploy). Detay: `docs/18-play-console-yayin.md`.
- Sürüm **2.0.0**. Detay/ilerleme: `docs/14-v2-plan-ve-ilerleme.md`, odak planı: `docs/13-odakli-karsilastirma-ve-ozgun-tasarim-plani.md`.
- **Alt navigasyon 4 sekme:** Vakitler · Tesbihat · Kaza · Kıble (`AppRoute`: Times, Zikirmatik, Qada, Qibla top-level). Ayarlar (`Settings`) ve Takvim (`Calendar`) Vakitler üst bar ikonlarından açılan sub-route'lardır; alt bar sub-route'larda gizlenir.
- **Veri kaynağı:** Imsakiyem kaldırıldı. `dataSource=0` Aladhan (resmi API, `method=13` varsayılan; hata/offline'da Diyanet offline motora düşer), `dataSource=2` yalnız çevrimdışı Diyanet. Eski `1` okunurken `0`'a maplenir.
- **Offline Diyanet motoru:** `core/src/main/kotlin/co/gorkem/namaz/core/offline/DiyanetOfflineEngine.kt` + `core/src/main/resources/diyanet_offline_db.json` (82 il/973 ilçe, MIT, zencefilefendi reposu portu). Test: `core/src/test/.../DiyanetOfflineEngineTest.kt`. App ve Wear APK'ya paketlenir.
- **Kaza merkezi:** Ayrı Kaza sekmesi (`ui/screens/qada/KazaScreen.kt`, `KazaViewModel.kt`), Room `qada_history` (DB v8, migration 7→8), geri al, borç hesaplama (`QadaDebtCalculator`), 5 vakit (IMSAK, OGLE, IKINDI, AKSAM, YATSI; GUNES hariç). Eski `QadaSettingsGroup` Settings'ten kaldırıldı, dosya duruyor.
- **Tasarım dili "Zümrüt & Kâğıt":** Emerald Oasis token'ları kâğıt/zümrüt/pirinç paletiyle yenilendi (`ZumrutPalette`), Playfair Display başlıklar (Type.kt), `ui/components/ZumrutComponents.kt` (`OrnamentStar`, `SourceChipRow`), yeni `PrayerHeroCard`/`PrayerTimesList`.
- **Tesbihat:** `ZikirProgressRing` artık 33 boncuklu medallion + tur yayı + "Tur N"; serbest sayaç sınırsız/tur hesaplı; Wear serbest sayaç da boncuklu/tur sayarlı.
- **Alarm/bildirim:** `PrayerAlarmActivity` tam ekran kilit ekranı alarmı, `PrayerAlarmActionReceiver` (Durdur/Ertele, pencere bitimine 15 dk kala erteleme yok), `NotificationHelper` sürekli Chronometer bildirimi, `UserPreferences.fullScreenAlarmEnabled` (default true) + `ongoingNotificationEnabled` (default false), `USE_FULL_SCREEN_INTENT` izni.
- **Wear senkron:** `WearPrayerData.qadaCounts`, phone `WearSyncManager.syncQadaCounts` → `/namaz_qada_data`; watch `WearDataLayerService.sendQadaAction` → `/namaz_qada_action`; phone `WearActionListenerService` (manifest: MESSAGE_RECEIVED + wear scheme). Watch `WearQadaScreen` + `WearApp` "qada" route; WearHomeScreen'de "Kaza · toplam" butonu.
- **Dikkat:** `QadaRepositoryImpl` ikinci parametre `QadaHistoryDao? = null` (testler için); Hilt `RoomModule.provideQadaHistoryDao` sağlar. Diyanet motoru artık yıllarda `signatureDayIndex()` ile non-leap gün indeksine eşlenir (29 Şubat → 1 Mart indeksi).
- **Test ortamı:** `scripts/e2e.sh` (APK derle + emülatörleri başlat + kur + 16 adımlık telefon/Wear E2E; `SKIP_BUILD=1`, `--skip-wear`, `--skip-install`, `--keep-state`). Kılavuz ve manuel kontrol listesi: `docs/15-test-ortami-ve-e2e.md`. Varsayılan olarak uygulama verisini sıfırlar (`pm clear`) ve izinleri yeniden verir; ilk klavye stylus penceresini kapatır.
- **v2.0 F18:** Website v2.0 "Zümrüt & Kâğıt" teması (Playfair Display, emerald/paper/brass, koyu tema), içerik/link/footer düzeltmeleri, canonical şehir URL'leri, güncel `version.json` (v1.3.7).
- **v2.0 F17:** Site Cloudflare Pages projesi `namaz` (`namaz-8ks.pages.dev`) üzerinde yayında (`wrangler pages deploy website --project-name namaz --branch main`); `namaz.gorkem.co` custom domain eklendi (DNS CNAME `namaz` → `namaz-8ks.pages.dev` bekliyor). Site görselleri v2.0 ekran görüntüleriyle güncellendi.
- **v2.0 F16/17:** Özel alan adı `namaz.gorkem.co` Cloudflare Pages projesi `namaz` (`namaz-8ks.pages.dev`) üzerinde; tüm site URL/canonical/sitemap/robots ve `UpdateChecker.VERSION_JSON_URL` güncellendi. DNS CNAME `namaz` → `namaz-8ks.pages.dev` kullanıcı tarafından Cloudflare DNS paneline eklenecek (wrangler token'ında DNS yazma yetkisi yok). GitHub Pages yedek dağıtım (`gorkemguray.github.io/Namaz`) custom domain olmadan kalır.
- **v2.0 F15:** Play Console hazırlığı: release.yml AAB üretimi (`bundleRelease`) + 4 asset; varsayılan versionCode 18; TR/EN featureGraphic; `website/privacy.html` + `website/en/privacy.html`; `docs/18-play-console-yayin.md` (Data Safety, background location, full-screen/exact alarm, Wear form factor, closed testing). Release ABI filtresi `-PallAbis=true` ile kapatılabilir.
- **v2.0 F14:** IzzyOnDroid yayın hazırlığı: Fastlane metadata (`fastlane/metadata/android/{tr-TR,en-US}`), `PRIVACY.md`, `docs/17-izzyondroid-yayin.md`; `UpdateDownloader` + `REQUEST_INSTALL_PACKAGES` kaldırıldı (güncelleme GitHub Releases sayfasını açar); release ABI filtresi (arm64-v8a/armeabi-v7a, 27 MB). Not: release.yml `KEYSTORE_BASE64/KEYSTORE_PASSWORD/KEY_ALIAS/KEY_PASSWORD` secrets bekler; v2.0.0 tag'i ve gerçek keystore henüz yok.
- **v2.0 F13 (387 string anahtarı):** Repo temizliği (kök geçici dosyalar, `.idea`/araç klasörleri, ölü `QadaSettingsGroup` + eski `domain/calculator`), kullanılmayan 27 string temizliği, README yeniden yazımı, `docs/16-fdroid-yayin-hazirligi.md`.
- **v2.0 F8b:** Kuyruk idempotency: `PendingQadaAction` UUID'li liste, telefon `parseWearQadaBatch` + son 100 kimlik dedupe (`wear_qada_dedupe` SharedPreferences); telefon `wear.xml` `namaz_phone_app` capability + saat `CapabilityClient` dinleyicisiyle bağlantı gelince otomatik flush. Testler: `QadaPendingQueueTest`, `WearQadaPayloadParseTest`.
- **v2.0 F7b:** Veri yedeği F9–F11 ayarlarını da kapsıyor (`iqamahEnabled/Minutes`, `prayerAlertModes`, `prayerSilence*`, `hijriOffsetDays`); eski v1 yedeklerde `prayerAlertModes` null güvenli.
- **v2.0 F12 (414 string anahtarı):** Widget ailesi: mevcut ana widget'a ek **Mini (1×1)** (`NamazMiniWidget`) ve **Günlük Liste** (`NamazListWidget`), `NamazWidgetFamily.kt`, receiver'lar + `res/xml/namaz_{mini,list}_widget_info.xml`; dakikalık tick, updater ve geçiş alarmı üç widget'ı günceller. Test: `WidgetFamilyTest`; emülatör E2E 16/16, launcher'da üç widget ekleme + çizim doğrulandı (`build/e2e/widget_*.png`).
- **v2.0 F11 (409 string anahtarı):** Hicri tarih düzeltmesi: `UserPreferences.hijriOffsetDays` (-3..3), `core/.../HijriDateAdjuster.kt` (tabular hicri gün ekleme), Ayarlar `HijriSettingsGroup`, hero hicri tarihine uygulama; E2E Ayarlar'da Hicri takvim bölümünü doğruluyor (telefon E2E 11/11). Test: `HijriDateAdjusterTest`.
- **v2.0 F10 (406 string anahtarı):** Vakit başına uyarı modu (`prayerAlertModes`, `PrayerAlertResolver`: Varsayılan/Bildirim/Ezan/Sessiz), ikamet bildirimi (`iqamah_*` alarm/work), namaz vaktinde sessize alma (`prayerSilenceEnabled`/`prayerSilenceMinutesBefore`/`prayerSilenceDurationMinutes`, `PrayerSilenceReceiver` AlarmManager + `ACCESS_NOTIFICATION_POLICY`). Ayarlar'da `PrayerAlertSettingsGroup`; E2E Ayarlar'da Uyarı modu/sessize alma görünürlüğünü doğruluyor (telefon E2E 11/11). Testler: `PrayerAlertResolverTest`, `PrayerExtrasResolversTest`.
- **v2.0 F9:** İkamet sayacı: `UserPreferences.iqamahEnabled`/`iqamahMinutes` (7 yeni string anahtarı ile birlikte 391), `IqamahCalculator`, Ayarlar `IqamahSettingsGroup` (5/10/15/20 dk), Vakitler hero'sunda "Vakit • İkamet: HH:mm" satırı. Fiziksel/paired Wear sync testi ve gerçek cihaz testleri manuel not olarak `docs/14`/`docs/15`'te.
- **v2.0 F8:** Wear kaza senkron kuyruğu: `wear/.../data/QadaPendingQueue.kt` (`k:v` batch encode/merge), `WearDataLayerService` `pending_qada_actions` DataStore kalıcılığı + `flushPendingQada()` (bağlantı gelince tek batch mesaj), telefon `WearActionListenerService.parseWearQadaActions` (batch + eski pipe uyumu). Testler: `QadaPendingQueueTest`, `WearQadaPayloadParseTest`. Fiziksel/paired cihaz sync testi hâlâ manuel.
- **v2.0 F7:** Veri Yedeği (`BackupUseCase`, `BackupCodec`, `AppBackup`, Ayarlar → `BackupSettingsGroup`, JSON dışa/içe aktarma; schema v1) ve Güneşle Kıble (`core/.../QiblaSolar.kt`, `QiblaUiState` solar alanı, `QiblaScreen` kartı). Kıble manuel şehir seçiliyken GPS beklemez; GPS timeout 4 sn. Yeni ekran/bileşenler: `SystemHealthCard`, `BackupSettingsGroup`, `Alarmı Test Et`, `PrayerQadaComplicationService`.

### Build & Run

```bash
# Projeyi derle (app + wear)
./gradlew assembleDebug

# Sadece mobil
./gradlew :app:assembleDebug

# Sadece wear
./gradlew :wear:assembleDebug

# Test
./gradlew test
```

### Android CLI & Android Skills

Proje geliştirme sürecinde Android CLI (`android`) ve Android Skills (`https://github.com/android/skills`) kullanılmalıdır.

#### 1. Android CLI (`android` komutu)
Android CLI, Android araç zinciri ile çalışmayı kolaylaştıran resmi bir terminal arayüzüdür. Klasik adb veya emulator komutları yerine Android CLI komutları tercih edilmelidir:
- **Uygulamayı Çalıştırma / Yükleme:** `android run --debug` (derlenmiş APK'ları cihazda veya emülatörde başlatır).
- **Proje Analizi:** `android describe` (proje yapısını ve çıktı hedeflerini analiz eder).
- **Arayüz Analizi ve UI Hatalarını Giderme:** `android layout --pretty` (uygulamanın mevcut ekran düzenini JSON formatında verir. UI hatalarını görsel olarak incelemekten daha hızlıdır).
- **Ekran Görüntüsü Alma:** `android screen capture` (cihaz ekranını PNG olarak kaydeder).
- **Dokümantasyon Arama:** `android docs search <terimler>` (Diyanet API, konum servisleri veya diğer Android kütüphaneleri ile ilgili resmi dokümantasyonu arar).
- **Emülatör Yönetimi:** 
  - Listeleme: `android emulator list`
  - Başlatma: `android emulator start <cihaz-adi>`
  - Durdurma: `android emulator stop <cihaz-adi>`
- **SDK ve Paket Yönetimi:** `android sdk list --all` veya `android sdk install <paket>`
- **Skill Yönetimi:** `android skills list` veya `android skills add --skill=<skill-adi>`

Klasik yedek / doğrudan araçlar (gerekirse):
- `adb devices` (cihazları listeleme)
- `adb logcat` (logları izleme)
- `./gradlew connectedAndroidTest` (cihaz testlerini çalıştırma)

#### 2. Android Skills
Resmi Android en iyi pratiklerini takip etmek için Android Skills entegrasyonu kullanılır. Bir geliştirme görevi yaparken (özellikle yeni kütüphane eklerken, tema güncellerken veya mimari değişikliklerde) ilgili skill yönergeleri okunmalı ve birebir uygulanmalıdır.

**Mevcut / Kullanılabilir Önemli Skill'ler:**
- **`jetpack-compose-m3`:** Wear OS Compose Material3 bileşenleri ve temalama kuralları.
- **`styles`:** Compose Styles API entegrasyonu ve bileşen temalandırması.
- **`edge-to-edge`:** Durum çubuğu ve navigasyon çubuğu taşmalarını düzeltme, pencere içi boşluklar (insets) yönetimi.
- **`navigation-3`:** Jetpack Navigation 3 mimarisine geçiş ve sayfa geçiş yönetimi.
- **`r8-analyzer`:** R8/Proguard optimizasyon kuralları ve küçültme ayarları.
- **`testing-setup`:** Unit test ve UI test stratejisi oluşturma.
- **`migrate-xml-views-to-jetpack-compose`:** Eski görünüm yapılarını Jetpack Compose'a dönüştürme.
- **`appfunctions`:** Cihaz içi kısa yollar ve AI ajan entegrasyonları için AppFunctions tanımlama.
- **`verified-email`:** Credential Manager ile güvenli ve kolay kullanıcı doğrulama.

**Skill Kullanım Kuralı:** 
Eğer görev yukarıdaki konulardan biriyle ilgiliyse (örneğin; Wear OS'te Material 3 veya ekran kenarlarına taşma sorunları), kod yazmaya başlamadan önce kesinlikle ilgili `SKILL.md` dosyası (`file:///Users/gorkem/.gemini/config/skills/<skill-adı>/SKILL.md` veya plugin altındaki) `view_file` ile okunmalı ve oradaki kurallara sadık kalınmalıdır.


### Konfigürasyon

```
Gradle:      9.6.0
AGP:         9.4.0
Kotlin:      2.2.10
KSP:         2.2.10-2.0.2
DB:          v8
Compose BOM: 2026.05.00
compileSdk:  36
targetSdk:   36
app minSdk:  24
wear minSdk: 30
JDK:         11 (desugar enabled)
Java target: 11
```

### Dependencies (gradle/libs.versions.toml)

```
DI:          Hilt 2.59.2, hilt-navigation-compose 1.3.0, hilt-work 1.3.0
Network:     Retrofit 2.11.0, OkHttp 4.12.0, Gson 2.14.0
Coroutines:  1.11.0
Navigation:  2.9.8
Location:    play-services-location 21.3.0
DataStore:   1.2.1 (Preferences)
Room:        2.8.4
WorkManager: 2.11.2
Wear:        compose-material3 1.6.1, tiles-material 1.6.0, complications 1.3.0
Wearable:    play-services-wearable 20.0.1
Horologist:  0.7.15
Desugar:     2.1.5
Glance:      1.1.1 (Widget)
MapLibre:    0.12.1 (MapLibre Compose)
```

---

## API'lar

### İmsakiyem API (Namaz Vakitleri) — Diyanet Resmi Verisi
```
GET https://ezanvakti.imsakiyem.com/api/prayer-times/{districtId}/monthly
GET https://ezanvakti.imsakiyem.com/api/locations/search/districts?q={query}&countryId=2
```
- Diyanet İşleri Başkanlığı'nın resmi namaz vakitleri verisini kullanır.
- District ID bazlıdır. Türkiye için Diyanet'in ilçe ID'leri kullanılır (örn. Silivri=9548, Fatih=9549).
- Aylık endpoint ilgili ayın tüm günlerini döndürür.
- Hicri tarih bilgisi (`hijri_date`) response içinde gelir.
- Rate limit: 100 istek / 5 dakika.
- **İlçe arama**: `/api/locations/search/districts?q={ilçe adı}` ile ilçe ID'si bulunur.

### Aladhan API — Dünya Geneli Namaz Vakitleri (Varsayılan)
```
GET https://api.aladhan.com/v1/calendar/{year}/{month}?latitude={lat}&longitude={lon}&method={method}&school={school}
```
- Dünya genelinde koordinat bazlı namaz vakti hesaplamaları için kullanılır.
- Uygulama içinde varsayılan veri kaynağıdır.
- Diyanet hesaplama yöntemi için `method=13` parametresi gönderilir.

### Nominatim / OpenStreetMap (Şehir Arama) — Yedek
```
GET https://nominatim.openstreetmap.org/search?q={query}&format=json&addressdetails=1&limit=20&accept-language=tr
```
- CitySelectionScreen'te yedek olarak tutulur (Türkiye dışı aramalar için).
- `@Named("nominatim")` ile ayrı OkHttpClient + Retrofit instance (User-Agent header gerekli).

---

## Clean Architecture Katmanları

```
┌─────────────────────────────────────┐
│  UI Layer (Compose Screens)         │  <- ui/screens/, ui/components/
│  ViewModel + UiState                │  <- ui/state/HomeUiState.kt
├─────────────────────────────────────┤
│  Domain Layer                       │
│  UseCase → Repository Interface     │  <- domain/usecase/, domain/repository/
│  Domain Models                      │  <- domain/model/
├─────────────────────────────────────┤
│  Data Layer                         │
│  RepositoryImpl → API + Local       │  <- data/repository/
│  Remote (Retrofit) + DTO            │  <- data/remote/
│  Local (DataStore, Room)            │  <- data/local/
├─────────────────────────────────────┤
│  DI (Dagger Hilt)                   │  <- di/
│  Services (Location, Notification)  │  <- service/
└─────────────────────────────────────┘
```

---

## Proje Yapısı

### app/ (Mobil Modül) — `co.gorkem.namaz` — 124 Kotlin dosyası

```
app/
├── build.gradle.kts
├── proguard-rules.pro
└── src/main/
    ├── AndroidManifest.xml
    │   Permissions: ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION, ACCESS_BACKGROUND_LOCATION, INTERNET, POST_NOTIFICATIONS, VIBRATE, SCHEDULE_EXACT_ALARM, USE_EXACT_ALARM, REQUEST_INSTALL_PACKAGES (gerekçeli: uygulama içi APK kurulumu)
    │   @HiltAndroidApp NamazApplication, @AndroidEntryPoint MainActivity
    │   Widget: APPWIDGET_UPDATE receiver + configure activity + WorkManager init provider
    ├── java/co/gorkem/namaz/
    │   ├── NamazApp.kt                    # Root: Navigation 3 NavDisplay + 5-tab bar + CitySelection bottom-sheet sahnesi (E3). ui/navigation/: AppRoute (NavKey), Navigator, NavigationState, BottomSheetSceneStrategy
    │   ├── NamazApplication.kt            # @HiltAndroidApp, Configuration.Provider (HiltWorkerFactory), notification channel + worker schedule + passive location listener + WidgetMinuteReceiver reboot reschedule
    │   ├── MainActivity.kt                # @AndroidEntryPoint, edge-to-edge, LocaleManager.attachBaseContext
    │   ├── LocaleManager.kt               # i18n: SharedPreferences-based locale, activity recreate
    │   │
    │   ├── domain/
    │   │   ├── calculator/
    │   │   │   ├── SolarCalculations.kt      # Julian Day, solar declination, EoT, hour angle, UTC→local
    │   │   │   ├── PrayerTimeCalculator.kt   # @Singleton, Diyanet parametreleriyle 6 vakit hesaplama
    │   │   │   └── CalculationMethod.kt      # Fajr=-18°, Isha=-17°, Asr=1x shadow, offset'ler
    │   │   ├── model/
    │   │   │   ├── PrayerTime.kt          # data class: imsak, gunes, ogle, ikindi, aksam, yatsi + hicri + timezone
    │   │   │   ├── PrayerName.kt          # enum: IMSAK, GUNES, OGLE, IKINDI, AKSAM, YATSI (@StringRes)
    │   │   │   ├── LocationInfo.kt        # data class: lat, lon, city, district, districtId, timezone. DEFAULT=Istanbul
    │   │   │   ├── QiblaDirection.kt      # typealias → core.QiblaDirection (T-211)
    │   │   │   ├── NetworkResult.kt        # sealed: Success, Error, Loading (T-213'te data/remote'dan taşındı)
    │   │   │   ├── LocationSearchResult.kt # data class: şehir arama sonucu (T-212)
    │   │   │   ├── UserPreferences.kt      # data class: DataStore snapshot (T-213'te impl'dan ayrıldı)
    │   │   │   ├── Zikir.kt                # domain zikir modeli (T-213, Entity sızıntısı kapatıldı)
    │   │   │   ├── QadaPrayer.kt           # data class: kaza borcu (T-231)
    │   │   │   └── SpecialDays.kt          # kandil tarih tablosu 2026-2028 + SpecialDayType + guard test (T-233/E4)
    │   │   ├── repository/
    │   │   │   ├── PrayerTimeRepository.kt # interface: getPrayerTimes() → Flow<NetworkResult<>>, refreshPrayerTimes(), getActiveDataSource(), findDistrictId(), searchLocations() (T-212), cleanupOldData()
    │   │   │   ├── ZikirRepository.kt      # interface: domain Zikir modelleriyle CRUD (T-213)
    │   │   │   ├── UserPreferencesRepository.kt # interface: DataStore okuma/yazma kontratı (T-213)
    │   │   │   └── QadaRepository.kt       # interface: kaza borcu CRUD + sayaç flow (T-231)
    │   │   └── usecase/
    │   │       ├── GetNamazTesbihatiUseCase.kt # returns Namaz Tesbihati preset zikirs
    │   │       ├── GetNextPrayerUseCase.kt    # next prayer + remaining minutes
    │   │       ├── GetPrayerTimesUseCase.kt   # repository wrapper
    │   │       ├── GetPrayerDashboardUseCase.kt # PeriodType + kerahat windows + current period logic
    │   │       ├── GetZikirsUseCase.kt        # gets zikirs from repository
    │   │       ├── ManageZikirUseCase.kt      # CRUD & count/reset operations for custom/preset zikirs
    │   │       ├── QiblaUseCase.kt            # typealias → core.QiblaUseCase (T-211)
    │   │       ├── GetRamadanCountersUseCase.kt # sahur/iftar sayaçları, hicri ay 9 ise aktif (T-232)
    │   │       ├── GetSpecialDayUseCase.kt    # cuma/kandil tespiti (T-233)
    │   │       ├── ToggleQadaUseCase.kt       # kaza artır/azalt/toggle (T-231)
    │   │       └── GetQadaCountsUseCase.kt    # vakit bazında borç Flow<Map<PrayerName, Int>> (T-231)
    │   │
    │   ├── data/
    │   │   ├── remote/
    │   │   │   ├── api/
    │   │   │   │   ├── AladhanApiService.kt   # typealias → core (T-211)
    │   │   │   │   ├── ImsakiyemApiService.kt # Retrofit: GET monthly, search districts, states
    │   │   │   │   └── NominatimApiService.kt # Retrofit: GET search (OpenStreetMap geocoding)
    │   │   │   └── dto/
    │   │   │       ├── AladhanResponse.kt     # typealias → core (T-211)
    │   │   │       ├── ImsakiyemResponse.kt   # BaseResponse, DayPrayerDto, DistrictDto, HijriDateDto
    │   │   │       └── NominatimResponse.kt   # NominatimPlace, NominatimAddress
    │   │   ├── repository/
    │   │   │   ├── PrayerTimeRepositoryImpl.kt # @Singleton, API + Room cache, tek-sorgu cache-first akış (T-222), widget updater
    │   │   │   ├── ZikirRepositoryImpl.kt      # @Singleton, Room + domain mapper (T-213)
    │   │   │   └── QadaRepositoryImpl.kt       # @Singleton, kaza borcu CRUD (T-231)
    │   │   └── local/
    │   │       ├── room/
    │   │       │   ├── NamazDatabase.kt        # Room v6, entities [PrayerTime, Zikir, QadaPrayer], exportSchema=true, fallbackToDestructiveMigration(true)
    │   │       │   ├── PrayerTimeDao.kt        # Queries by city+month+year+method+school, deleteOlderThan
    │   │       │   ├── PrayerTimeEntity.kt     # date (PK), cityName, 6 prayer times, hijri fields, cacheSchool, cacheDataSource
    │   │       │   ├── PrayerTimeMappers.kt    # Entity ↔ domain mapper (T-200 kapsam genişlemesi)
    │   │       │   ├── ZikirDao.kt             # Queries for Zikir CRUD operations
    │   │       │   ├── ZikirEntity.kt          # Room Entity for Zikirs
    │   │       │   ├── ZikirMappers.kt         # Entity ↔ domain Zikir mapper (T-213)
    │   │       │   ├── QadaPrayerEntity.kt     # id, prayerName, dateMillis, isDone (T-231)
    │   │       │   └── QadaPrayerDao.kt        # CRUD + countByPrayer + getOldestUndone (T-231)
    │   │       └── datastore/
    │   │           ├── UserPreferencesRepository.kt # interface (T-213): okuma/yazma kontratı
    │   │           ├── UserPreferencesRepositoryImpl.kt # final class, non-null Context; setLastAutoLocation() widget tetiklemez
    │   │           └── UserPreferencesDataStore.kt  # preferencesDataStore extension
    │   │
    │   ├── di/
    │   │   ├── NetworkModule.kt       # @Module: OkHttp (logging, 30s), Retrofit instances for Aladhan, Imsakiyem, and Nominatim
    │   │   ├── RepositoryModule.kt    # @Module: binds repository interfaces (prayer, zikir, prefs, qada) to impl singletons
    │   │   ├── LocationModule.kt      # @Module: FusedLocationProviderClient
    │   │   └── RoomModule.kt          # @Module: NamazDatabase, PrayerTimeDao, ZikirDao, QadaPrayerDao singletons
    │   │
    │   ├── service/
    │   │   ├── LocationTracker.kt           # FusedLocationProviderClient, hasLocationPermission(), registerPassiveLocationListener()
    │   │   ├── LocationPassiveReceiver.kt   # BroadcastReceiver: PendingIntent-based displacement listener (10km), triggers LocationSyncWorker
    │   │   ├── LocationSyncWorker.kt        # @HiltWorker, periodic (12h) & on-demand (expedited) location sync, 10km significance check, API+widget+wear chain. Widget update always called (even on API failure).
    │   │   ├── GeocoderHelper.kt            # Reverse geocode: lat/lon → city/district name using Android Geocoder
    │   │   ├── NotificationHelper.kt        # Channels (prayer + voice) + showPrayerNotification/showSpecialDayNotification. resolveNotificationChannelId(voiceEnabled)
    │   │   ├── PrayerNotificationWorker.kt  # @HiltWorker, voice toggle'a göre kanal seçer + widget update
    │   │   ├── PrayerNotificationScheduler.kt # 6 vakit OneTime worker + resolveNotificationSchedules() saf hesaplama + special-day 09:00 worker (T-233)
    │   │   ├── SpecialDayNotificationWorker.kt # @HiltWorker, cuma/kandil sabah tebriği (T-233)
    │   │   ├── WearSyncManager.kt             # Sends prayer + location + districtId + dataSource + theme & kerahat to Wear via Data Client API
    │   │   ├── WearPrayerData.kt              # DTO: prayers/nextPrayer/kerahat/themeId/lat/lon/districtId/dataSource/timestamp + toJson/fromJson
    │   │   ├── QiblaSensorManager.kt          # SensorManager wrapper, accelerometer & magnetometer listener, smooth azimuth flow (Sin/Cos filtering)
    │   │   ├── NamazWidget.kt                 # GlanceAppWidget: render + transition alarm; in-memory ay cache (get/set/clearMemoryCache) — invalidation NamazWidgetUpdater.update() funnel'ında (T-222b)
    │   │   ├── WidgetLayout.kt                # Widget layout/state builder (T-214 parçalama)
    │   │   ├── WidgetAlarm.kt                 # Transition alarm zamanlama (T-214 parçalama)
    │   │   ├── NamazWidgetReceiver.kt         # GlanceAppWidgetReceiver: ACTION_PRAYER_TIME_TRANSITION handling, WidgetMinuteReceiver lifecycle
    │   │   ├── NamazWidgetConfigureActivity.kt # Widget layout selection
    │   │   ├── NamazWidgetPrefs.kt            # Widget-specific SharedPreferences (layout selection)
    │   │   ├── NamazWidgetUpdater.kt          # Updates all active Glance widgets on demand with Log.d/e error reporting
    │   │   └── WidgetMinuteReceiver.kt        # AlarmManager exact-minute tick: widget update + location change detection (lastLocation → getCurrentLocation with 5min backoff) → LocationSyncWorker trigger
    │   │
    │   ├── ui/
    │   │   ├── state/
    │   │   │   ├── HomeUiState.kt  # sealed: Loading, Success, Error, PermissionRequired
    │   │   │   └── QiblaUiState.kt # sealed: Loading, CompassActive, StaticDirection, Error, LocationRequired
    │   │   ├── theme/
    │   │   │   ├── Theme.kt       # NamazTheme(currentTheme), custom schemes, bypasses dynamic color
    │   │   │   ├── Color.kt       # AppThemeSelection enum + Color Palettes + Glance constants + PrayerTints
    │   │   │   ├── PrayerColors.kt # Atmospheric gradient brushes per prayer time
    │   │   │   ├── Shape.kt       # ExpressiveShapes, HeroCardShape, PillShape
    │   │   │   └── Type.kt        # ExpressiveTypography scale
    │   │   ├── theme/AppThemeUtils.kt # Helper for mapping theme selection to colors (e.g. for map view)
    │   │   ├── components/
    │   │   │   ├── PrayerHeroCard.kt       # Hero: countdown + ramazan çift sayaç (sahur/iftar) + location + period + hijri
    │   │   │   ├── RamadanCountdownRow.kt  # Sahur/iftar yan yana sayaç, CountdownTimer deseni (T-232)
    │   │   │   ├── SpecialDayBanner.kt     # Cuma/kandil banner, kerahat deseni (T-233)
    │   │   │   ├── PrayerTimesList.kt      # 6 prayer rows: period-aware coloring and highlights
    │   │   │   ├── PrayerIcon.kt           # PrayerName → ImageVector mapping
    │   │   │   ├── CountdownTimer.kt       # Realtime countdown calculations with System.currentTimeMillis()
    │   │   │   ├── QiblaCompass.kt         # Canvas compass: rotating inner dial, shortest path rotation, glow Ring, rotating Kaaba
    │   │   │   └── QiblaDegreeDisplay.kt   # Degree, cardinal indicators, calibration dots, alignment gradient overlay animations
    │   │   └── screens/
    │   │       ├── home/
    │   │       │   ├── HomeScreen.kt      # Dashboard: hero card -> special-day banner -> kerahat banner -> zikir button -> prayer list
    │   │       │   └── HomeViewModel.kt   # prayerTimesJob cancellation, settings reactive reload, ramadanCounters + specialDay akışları
    │   │       ├── calendar/
    │   │       │   ├── CalendarScreen.kt  # Monthly table calendar view, current day highlighted
    │   │       │   └── CalendarViewModel.kt # Observers preferences & loads monthly calendar times
    │   │       ├── cityselection/
    │   │       │   ├── CitySelectionScreen.kt    # Search (Nominatim / Imsakiyem), recent cities, GPS select
    │   │       │   └── CitySelectionViewModel.kt # Repository üzerinden arama (T-212, API import'u yok), 400ms debounce, TR-uppercase
    │   │       ├── settings/
    │   │       │   ├── SettingsScreen.kt    # İnce iskelet: grup bileşenleri + QadaSettingsGroup (T-214)
    │   │       │   ├── SettingsViewModel.kt # UserPreferences + qada sayaçları (T-231b)
    │   │       │   ├── NotificationSettingsGroup.kt # Master toggle + dakika + ezan sesi toggle & sesi dene (T-230/E1)
    │   │       │   ├── ThemeSettingsGroup.kt        # 11 tema seçici (T-214)
    │   │       │   ├── LanguageSettingsGroup.kt     # Dil seçici (T-214)
    │   │       │   └── QadaSettingsGroup.kt         # Kaza takibi sayaçları (T-231)
    │   │       ├── qibla/
    │   │       │   ├── QiblaScreen.kt      # Functional compass: sensor or static fallback, map switch
    │   │       │   ├── QiblaViewModel.kt   # Lifecycle-aware sensor/Compass flow controller
    │   │       │   └── QiblaMap.kt         # MapLibre offline geocoded Kaaba route drawer (emerald great-circle line)
    │   │       └── zikirmatik/
    │   │           ├── ZikirmatikScreen.kt # İnce iskelet (T-214 parçalama)
    │   │           ├── ZikirCounter.kt     # Serbest sayaç (T-214)
    │   │           ├── TesbihatFlow.kt     # Rehberli tesbihat akışı (T-214)
    │   │           ├── ZikirProgressRing.kt # İlerleme halkası (T-214)
    │   │           ├── ZikirmatikViewModel.kt # Manages current zikir, presets & custom zikirs, vibration triggers
    │   │           └── NamazTesbihatiStep.kt # Namaz Tesbihatı data class and list of steps
    │   │       └── qada/
    │   │           └── QadaPrayerRow.kt     # Vakit satırı: ikon + ad + +/- sayaç (T-231)
    │   │
    │   └── util/
    │       ├── ContextExtensions.kt            # Context extension properties (e.g. check permissions)
    │       ├── DateTimeUtils.kt               # Time conversion helpers
    │       ├── GreatCircleUtil.kt              # Computes path points on the globe along the shortest spherical distance (Great Circle)
    │       ├── LocationMath.kt                # Geolocation maths, distance checks between coordinates
    │       └── NotificationPermissionHelper.kt # Safe request & checker helpers for notifications
    │
    └── res/
        ├── values/strings.xml, values-en/strings.xml, themes.xml, colors.xml
        ├── drawable/ic_prayer_*.xml, ic_widget_settings.xml, ic_my_location.xml, ic_launcher_*.xml
        ├── layout/widget_chronometer.xml
        ├── mipmap-*/ic_launcher.webp, ic_launcher_round.webp
        └── xml/backup_rules.xml, data_extraction_rules.xml, namaz_widget_info.xml
```

### core/ (Paylaşılan Modül) — `co.gorkem.namaz.core` — 8 Kotlin dosyası (T-210/T-211)

```kotlin
// Saf JVM modülü (Android bağımlılığı YOK). app + wear implementation(project(":core")) ile kullanır.
core/src/main/kotlin/co/gorkem/namaz/core/
├── QiblaDirection.kt      # data class: bearing, cardinalDirection (app/wear typealias ile kullanır)
├── QiblaUseCase.kt        # bearing: lat/lon → Kaaba (21.4225, 39.8262)
├── QiblaSensorManager.kt  # STUB (hasMagnetometer()=false, emptyFlow) — gerçek sensör okuma platformda (app/wear kendi impl'ı)
├── AladhanApiService.kt   # Retrofit interface (method, school)
├── AladhanResponse.kt     # DTO'lar
├── GreatCircleUtil.kt     # Küresel hat noktaları
├── LocationMath.kt        # Mesafe / 10km eşik
└── DateTimeUtils.kt       # Formatter + hicri ay kısa adı (saf mantık; app'te Context wrapper'ı var)
core/src/test/kotlin/co/gorkem/namaz/core/QiblaUseCaseTest.kt
```

Kural: Android import'u (`android.*`, `Context`, `Log`) core'a giremez. Platforma özel kod app/wear'da kalır.

### wear/ (Wear OS Modül) — `co.gorkem.namaz.wear` — 29 Kotlin dosyası

```
wear/
├── build.gradle.kts
├── proguard-rules.pro
└── src/main/
    ├── AndroidManifest.xml
    │   standalone=true, tile + complication service declarations
    │   Permissions: FINE_LOCATION, COARSE_LOCATION, INTERNET, WAKE_LOCK
    │   uses-feature: android.hardware.type.watch
    ├── java/co/gorkem/namaz/wear/
    │   ├── WearApp.kt              # Root composable (WearTheme + SwipeDismissableNavHost: Home / Qibla / Zikirmatik)
    │   ├── WearApplication.kt      # @HiltAndroidApp
    │   ├── MainActivity.kt         # @AndroidEntryPoint ComponentActivity
    │   ├── PrayerNameHelper.kt     # Tek dosya: stringRes mapper + calculateNextPrayer + complication alarm (duplicate önceden birleştirildi)
    │   │
    │   ├── complication/
    │   │   ├── ComplicationUpdateReceiver.kt # BroadcastReceiver triggering watch-face complication updates
    │   │   ├── PrayerComplicationService.kt # ShortTextComplication displaying next prayer time & name
    │   │   └── PrayerCountdownComplicationService.kt # Dynamic ShortTextComplication displaying watch-face countdown
    │   │
    │   ├── di/
    │   │   ├── WearNetworkModule.kt    # @Module: OkHttp + Retrofit (Aladhan + Imsakiyem) + implementation(project(":core"))
    │   │   └── WearDataEntryPoint.kt   # @EntryPoint: DataLayerService, PrayerRepository (for Tile/Complications)
    │   │
    │   ├── data/
    │   │   ├── WearDataLayerService.kt    # DataClient listener + parsePrayerData() tek JSON-parse (T-221); disk cache + complication trigger
    │   │   ├── WearPrayerRepository.kt    # Standalone: dataSource'a göre Aladhan veya İmsakiyem (T-234)
    │   │   ├── WearPrayerModel.kt         # WearPrayerData + districtId/dataSource alanları (T-234 sync)
    │   │   ├── QiblaSensorManager.kt      # Platform sensör impl (core'daki stub kullanılmaz)
    │   │   └── remote/
    │   │       ├── api/
    │   │       │   └── ImsakiyemApiService.kt # monthly + searchDistricts (T-234)
    │   │       └── dto/
    │   │           └── PrayerTimesResponse.kt # Diyanet yanıtı + DistrictSearchResponse/DistrictDto (T-234)
    │   │   # NOT: QiblaDirection/QiblaUseCase/Aladhan* T-211b'de silindi → core'dan import edilir.
    │   │
    │   ├── ui/
    │   │   ├── WearViewModel.kt       # DataLayer collect → 2sn bekle → loadFromStandalone(); countdown YOK (T-220: composable'da currentTimeMillis tick)
    │   │   ├── WearQiblaViewModel.kt  # Qibla calculation, sensor, and location management ViewModel (core import'lu)
    │   │   ├── WearZikirmatikViewModel.kt # ViewModel managing Watch Zikirmatik tracking & resets
    │   │   ├── state/
    │   │   │   └── QiblaUiState.kt    # Compass state enum (CompassActive, StaticDirection, etc.)
    │   │   │
    │   │   ├── screens/
    │   │   │   ├── WearHomeScreen.kt  # Grid + WearCountdownHero (currentTimeMillis tick, T-220) + status header
    │   │   │   ├── WearQiblaScreen.kt # İnce iskelet (T-214)
    │   │   │   ├── WearQiblaCompass.kt # Canvas pusula (T-214)
    │   │   │   ├── WearQiblaDegreeDisplay.kt # Derece + hizalama göstergesi (T-214)
    │   │   │   ├── WearZikirmatikScreen.kt # Circular screen tapped tracking interface with progress circle & Namaz Tesbihati phases
    │   │   │   └── WearNamazTesbihatiStep.kt # Wear Namaz Tesbihatı data models and steps
    │   │   └── theme/
    │   │       ├── Theme.kt           # WearTheme (OLED-black color schemes synchronized with mobile theme ID)
    │   │       ├── Color.kt           # OLED-optimized high-contrast wear palettes
    │   │       └── Type.kt            # WearTypography scale
    │   │
    │   ├── tile/
    │   │   └── PrayerTileService.kt    # TileService: next prayer name, time, and remaining minutes
    │   │
    │   └── complication/
    │       └── (Services listed under complication/ package)
    │
    └── res/
        ├── values/strings.xml, values-en/strings.xml
        ├── drawable/ic_launcher_*.xml
        ├── mipmap-*/ic_launcher.webp, ic_launcher_round.webp
        └── xml/backup_rules.xml, data_extraction_rules.xml
```

---

## Kullanıcı Akışı

1. **İlk açılış** → Konum izni istenir
   - İzin verilirse: FusedLocationProviderClient → Geocoder → Konum Koordinatları → Aladhan API (Varsayılan) / Imsakiyem API (Diyanet) / Lokal Hesaplama
   - İzin verilmezse: CitySelectionScreen, varsayılan İstanbul/Silivri
2. **Ana ekran**: Hero card (geri sayım + sıradaki vakit + periyot) + kerahat banner + zikir butonu + 6 vakit listesi (uzun konum isimleri sadeleştirilmiş ve taşma sorunları giderilmiştir)
3. **Zikirmatik (Gelişmiş)**: Ana ekranda (Times) sağa kaydırarak (veya HomeScreen'deki zikir butonuna tıklayarak) ulaşılan; (a) **Kısa Namaz Tesbihatı** (sırasıyla duaları, Türkçe anlamlarını ve Arapçalarını gösteren, 33'lük tesbih çekimlerini adım adım rehberlikle yaptıran interaktif akış) ve (b) **Serbest Sayaç** (sınırsız veya 33, 99, 100, 1000 gibi hedefleri olan, ilerleme halkası ve titreşimli geri bildirimli sayaç) seçeneklerini barındıran gelişmiş zikir takip ekranı.
4. **Aylık Takvim**: Sol/sağ oklar ile ay bazlı ileri/geri geçiş yapılabilen, 5 günlük vakit + güneş sütunlarını barındıran, bulunulan günü vurgulayan responsive tablo ekranı
5. **Ayarlar**: Bildirim toggle + dakika seçimi (15/30/45) + ezan sesi toggle (T-230, voice kanal), veri kaynağı, hesaplama yöntemi, mezhep, tema (11 seçenek), dil, kaza takibi sayaçları (T-231)
6. **Şehir seçimi**: Seçilen veri kaynağına göre arama yapılır:
   - Aladhan API / Lokal Hesaplama için: Nominatim API ile dünya genelinde koordinat arama
   - İmsakiyem API için: İmsakiyem API ile ilçe arama (büyük/küçük harf ve Türkçe karakter desteğiyle)
   - Son seçilenler (max 5, JSON olarak DataStore'da)
7. **Kıble**: Sensör tabanlı pusula (magnetometer + accelerometer), gerçek zamanlı iğne, Kıble yayı, ±5° hizalanma titreşimi. Manyetometre yoksa statik yön + derece gösterimi. Ayrıca MapLibre entegrasyonu ile Kabe'ye giden çizgiyi haritada (zümrüt yeşili Great Circle hattıyla bina/sokak detayında) görselleştiren harita desteği.
8. **Wear senkronizasyonu**: Telefon Data Layer API ile wear'a vakit + konum (enlem/boylam) + districtId + dataSource + next prayer + kerahat + tema gönderir (T-234).
9. **Wear Kıble**: Wear OS ana ekranındaki "Kıble Bulucu" butonuna basarak ulaşılan, dairesel ekranlara optimize edilmiş, hizalandığında haptik titreşim ve visual glow parlaması veren canvas pusula. Sensör yoksa statik kıble yönü ve açısını gösterir.
10. **Wear Zikirmatik (Gelişmiş)**: Wear OS ana ekranındaki "Zikirmatik" butonundan ulaşılan; dairesel ekran kavislerine tam uyumlu, üst ve alt çakışmaları (TimeText ve sistem butonları) önleyecek şekilde optimize edilmiş; hem **Serbest Sayaç** (hedefli/sınırsız) hem de **Kısa Namaz Tesbihatı** (adım adım rehberli) akışlarını barındıran, dairesel ilerleme halkalı ve haptik titreşim geri bildirimli saat zikirmatik ekranı.
11. **Wear standalone**: Telefon yoksa saat standalone çalışır — dataSource'a göre Aladhan veya İmsakiyem (T-234). Konum zinciri: saat GPS → telefondan gelen son DataStore konumu → İstanbul DEFAULT (districtId 9548).
12. **Ezan sesi (T-230/E1)**: Ayarlardaki toggle ile bildirimler voice kanaldan (`VOICE_CHANNEL_ID`) gösterilir. CC0 lisanslı ezan kaydı `R.raw.ezan` ile ilk 10 saniye kademeli ses artışı (`PrayerAudioPlayer`) uygulanır; Ayarlar'da "Sesi dene" butonu bulunur.
13. **Kaza takibi (T-231)**: Ayarlar'da 6 vakit için +/- sayaç, Room'da kalıcı (`QadaPrayerEntity`), process kill sonrası korunur.
14. **Ramazan modu (T-232)**: Hicri ay 9 ise hero card'da sahur/iftar çift sayacı; diğer aylarda tek sayaç (regresyon yok).
15. **Cuma/kandil (T-233/E4)**: Özel gün sabah 09:00 tek seferlik bildirim + ana ekranda banner. Kandil listesi `SpecialDays.kt` içinde 2026-2028 tablosu — `SpecialDaysTest` guard testi ile denetlenir.

---

## Geliştirme Notları

### Konvansiyonlar
- Dilde Türkçe değişken isimleri kullanılmıştır (imsak, gunes, ogle, ikindi, aksam, yatsi).
- Code style: Yorum yok (AGENTS.md convention).

### Test Kuralları ve TDD (Test-Driven Development) Yaklaşımı
- **TDD İlkesi**: Herhangi bir iş mantığı (business logic), UseCase, ViewModel veya Repository geliştirmesine başlamadan önce **MUTLAKA** ilgili birim testleri (unit test) yazılmalı veya güncellenmelidir.
- **Her Değişiklikten Sonra Test**: Yapılan her kod değişikliği veya yeni özellik ekleme adımından sonra `./gradlew test` komutu çalıştırılarak tüm birim testlerinin başarıyla geçtiği doğrulanmalıdır. Testlerin geçmediği durumlarda hata düzeltilmeden bir sonraki adıma geçilemez.
- **Her Görev Commit ile Biter**: working tree şişirilmeyecek — her görev `git add -A` + anlamlı commit mesajı ile kapatılır, `git status` boş olmadan yeni göreve başlanmaz.
- **Zamana Bağımlı Testler**: Vakit hesaplama, countdown veya zaman hassasiyetli iş mantığı içeren UseCase veya Helper fonksiyonlarında, test edilebilirliği sağlamak için clock bağımlılığı (System time/LocalDate/LocalTime) dışarıdan opsiyonel parametre olarak alınmalı ve testlerde deterministik girdilerle doğrulanmalıdır.
- **Test Lokasyonları**:
  - Mobil modül iş mantığı testleri [app/src/test/](file:///Users/gorkem/Desktop/Android_Kurs/Namaz/app/src/test/) altında olmalıdır.
  - Wear OS modülü iş mantığı testleri [wear/src/test/](file:///Users/gorkem/Desktop/Android_Kurs/Namaz/wear/src/test/) altında olmalıdır.
  - Paylaşılan modül testleri [core/src/test/](file:///Users/gorkem/Desktop/Android_Kurs/Namaz/core/src/test/) altındadır.
- **Durum (Kas 2026)**: 30 test dosyası (app 23, wear 6, core 1). Detay: `docs/05-test-ve-kalite.md`.

### Tema
- 11 tema: Emerald Oasis (varsayılan), Sapphire Night, Amber Sands, Monochrome Platinum (0-3: sistemi takip eden dinamik çiftler) + Yumuşak Aydınlık, Tam Aydınlık, Saman Kâğıdı, Karanlık, Galaksi, Gün Batımı, Amber Gece (4-10: sistemden bağımsız fixed-look).
- Sistem dinamik renkleri (Monet) tamamen bypass edilir — `dynamicColor = false` zorunlu.
- `AppThemeSelection` enum'u DataStore'da `appTheme` (Int, 0-10) olarak saklanır.
- `NamazTheme(currentTheme: AppThemeSelection)` — `when` ile seçili temanın tam M3 `ColorScheme`'ini yükler.
- `rememberAppTheme()`: `NamazApp` seviyesinde DataStore'dan tema okur, `NamazTheme`'e geçirir.
- Widget senkronizasyonu: `themeToColorProviders()` ile `AppThemeSelection` → Glance `ColorProviders` birebir hex eşleme.
- `PrayerTints`: Her temada namaz vakitlerine özel yüzey tonlaması (surface/primaryContainer blend) korunur.
- Expressive shapes, typography scale (Theme.kt'te `NamazTheme` içinde `MaterialTheme`'e verilir).

### Çevrimdışı (Room)
- `PrayerTimeEntity`, `ZikirEntity`, `QadaPrayerEntity` cache'lenir. PrayerTime cache key: `cityName + month + year + method + school + cacheDataSource`.
- `NamazDatabase` version = 6. `exportSchema = true` (şemalar `app/schemas/` altında). `fallbackToDestructiveMigration(true)` korunur — v6'ya geçişte migration yazılmadı (bilinçli tercih, `docs/08` §4); v7+ için migration zorunlu.
- `cleanupOldData(30)` 30 günden eski veriyi siler.

### Bildirimler
- WorkManager `OneTimeWorkRequest` ile her vakit için ayrı worker (`resolveNotificationSchedules()` saf hesaplama, test edilebilir).
- Ezan sesi (T-230/E1): `NotificationHelper` iki kanal açar — `CHANNEL_ID` (sessiz) + `VOICE_CHANNEL_ID` (sesli, `setSound()` bağlı). `PrayerNotificationWorker` `prayerVoiceEnabled` toggle'ına göre seçer ve `PrayerAudioPlayer` ile ilk 10 saniye kademeli ses artışı sağlar.
- Özel gün (T-233): `SpecialDayNotificationWorker` + `special_day_{date}` work name ile sabah 09:00 tek seferlik bildirim. 6 vakit scheduler'ına dokunulmaz.
- `LocationSyncWorker`: 12 saatte bir periyodik ve konum değiştiğinde on-demand çalışır.
  - **On-demand işler `setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)` ile önceliklendirilir** — Doze modunda bile hemen çalışır.
  - 10km displacement limitiyle gereksiz ağ isteklerini keserek pil tasarrufu sağlar.
  - **Widget güncellemesi her zaman çağrılır** — API başarılı veya başarısız fark etmez, `NamazWidgetUpdater.update()` `isSuccess` bloğu dışındadır.
  - Wear senkronizasyonu sadece başarılı API sonucunda yapılır (`isSuccess` içinde).

### i18n
- `LocaleManager`: SharedPreferences tabanlı, `attachBaseContext` ile locale uygular.
- Dil değişikliği `activity.recreate()` ile yapılır (CompositionLocalProvider yaklaşımı çöktü).
- `values/strings.xml` (TR) ve `values-en/strings.xml` (EN) tam mirror.
- `PrayerName` enum'u `@StringRes` tutar, `stringResource()` ile çözülür.

### DataStore
- `UserPreferencesRepository` interface + `UserPreferencesRepositoryImpl` (T-213): standard Preferences DataStore keys. Data katmanı service bilmez — widget tetikleme UI/worker katmanında (`NamazWidgetUpdater` funnel).
- `recentCities`: Gson ile JSON string olarak saklanır (max 5, deduplicated).
- `dataSource`: Int. Hangi veri kaynağının aktif olduğunu belirtir (0: Aladhan API, 1: Imsakiyem API, 2: Lokal Hesaplama).
- `useLocalCalculation`: Boolean. Geriye uyumluluk için tutulur. Açıksa API kullanılmaz, lokal hesaplama yapılır.
- `appTheme`: Int (0-10, bkz. Tema). Her preference değişikliğinde widget otomatik güncellenir.
- `prayer_voice_enabled`: Boolean (T-230). Açık → voice kanal.
- **`setLastAutoLocation()` widget güncellemez** — konum değişikliğinde widget'ın yeni veri yüklenmeden boş/hatalı state'e geçmesini engellemek için `updateWidget()` çağrısı kaldırılmıştır. Widget güncellemesi sadece `refreshPrayerTimes()` başarıyla tamamlandıktan sonra `LocationSyncWorker` tarafından tetiklenir.

### HomeViewModel Race Condition
- `prayerTimesJob` takip edilir, yeni yükleme önceki job'ı iptal eder.
- Yeni load başladığında `_prayerTimes`, `_error`, `_nextPrayer`, `_dashboardData` sıfırlanır.
- `init` block `preferencesRepository.preferences` dinler; city/method/school değişince reload eder.
- `useMyLocation()`: sadece `clearManualCity()` çağırır, init block reload'u tetikler.

### Wear
- Hem Data Layer (telefon bağlıyken) hem standalone API (telefon yokken) çalışır.
- **Application ID Eşleşmesi**: Veri senkronizasyonu (Data Layer API) için mobil ve wear modüllerinin `applicationId` değeri `"co.gorkem.namaz"` olarak eşitlendi.
- **Senkronizasyon İyileştirmesi**: `WearDataLayerService` başlangıçta `dataItems` sorgulayarak telefondan gelen son verileri anında çeker. Standalone yüklemesi başlamadan önce 2 saniyelik DataLayer bekleme süresi eklendi ve standalone verisinin senkronize veriyi ezmesi engellendi.
- **Dinamik Tema (Premium OLED):** Telefon uygulamasında seçilen tema (Emerald, Sapphire, Amber, Monochrome), `themeId` aracılığıyla Wear OS uygulamasına anlık senkronize edilir. Wear OS tarafında siyah (OLED uyumlu) arka planlı özel `ColorScheme` paletleri bulunur.
- **Kompakt Premium Arayüz (Grid Layout):** Wear OS ana ekranında vakitler alt alta sıralanmak yerine 2x3'lük bir ızgara (Grid) şeklinde sunulur. `TransformingLazyColumn` ve `SurfaceTransformation` ile satır satır 3 boyutlu kavis efektleri korunmuştur. Sistem TimeText çakışmaları (overlap) engellenmiştir.
- **Standart Navigasyon (SwipeDismissableNavHost):** Eski `HorizontalPager` ve yan Chevron butonları kaldırılmıştır. Ekranlar arası geçişler Wear OS resmi standartlarına uygun olarak `SwipeDismissableNavHost` ile yönetilir; sola kaydırarak (swipe-to-dismiss) bir önceki ekrana dönülür.
- **Premium Wear OS Kıble Pusulası (Qibla Finder):** Mobil uygulamadaki 3 boyutlu, aydınlatmalı (glow), animasyonlu canvas tabanlı tasarım Wear OS'e entegre edilmiştir. Kabe'ye hizalandığında görsel ışık efektleri ve haptik titreşim devreye girer. Manyetometre yoksa statik modda çalışır.
- **Dil Desteği**: Telefondan (`HomeViewModel`) saate gönderilen veriler `LocaleManager` kullanılarak kullanıcının seçtiği dilde gönderilir.
- **Complication (Saat Formatı)**: `PrayerComplicationService` ShortText formatındadır. Vakit adı `title` alanına, saati ise `text` alanına ayrıldı.
- **Complication (Geri Sayım)**: Yeni eklenen `PrayerCountdownComplicationService` ile işletim sistemi düzeyinde (Native) çalışan, pil dostu dinamik geri sayım komplikasyonu sunulur (Örn: "İkindi", "1sa 30dk").
- **Complication Tetikleme**: Telefondan saate veya WorkManager/Alarm altyapısından tetiklenen durumlarda `ComplicationUpdateReceiver` (`ComplicationDataSourceUpdateRequester` aracılığıyla) komplikasyonun kadran üzerinde anında güncellenmesini sağlar.
- **Tile**: `PrayerTileService`, next prayer + remaining minutes.
- **Kerahat**: Telefon'dan Wear'a kerahat bilgisi sync edilir. `WearKerahatBanner` aktif/yaklaşıyor durumlarını kompakt bir tasarımla gösterir.
- **Duplicate temizliği (tamamlandı)**: Wear'daki `QiblaDirection/QiblaUseCase/Aladhan*` kopyaları T-211b'de silindi, `:core`'dan import edilir. `PrayerNameHelper` tek dosyada birleştirildi.
- **Standalone Diyanet (T-234)**: `WearPrayerRepository` dataSource'a göre Aladhan veya İmsakiyem kullanır. Konum zinciri: saat GPS → telefondan gelen son konum → İstanbul DEFAULT (districtId 9548).
- **Countdown (T-220)**: ViewModel'de polling yok; `WearCountdownHero` her tick'te `System.currentTimeMillis()` ile yeniden hesaplar.
- **Parse (T-221)**: `WearDataLayerService.parsePrayerData()` tek JSON-parse fonksiyonu.

### Kerahat Vakitleri
- 3 periyot: Güneş→Güneş+45dk (namaz kılınmaz), Öğle-45dk→Öğle (namaz kılınmaz), Akşam-45dk→Akşam (sadece farz-ı ikindi kılınabilir)
- `GetPrayerDashboardUseCase` aktif ve yaklaşan kerahat'ı hesaplar
- Banner: sadece "Kerahat Vakti" yazar (vakit ismi gösterilmez). Aktif (errorContainer) veya yaklaşan ≤60dk (tertiaryContainer)
- Fallback path'te de kerahat banner gösterilir
- Wear OS'a kerahat bilgisi sync edilir (`WearKerahatInfo`)

### API Parametreleri
- İmsakiyem API Diyanet'in resmi verisini kullanır. `method` ve `school` parametreleri gerekmez.
- Vakitler doğrudan Diyanet verisidir, lokal hesaplamadan farklı olarak ofset vb. ayarlara ihtiyaç duymaz.

### Lokal Hesaplama
- `domain/calculator/` paketi: Güneş konumu hesaplamaları + Diyanet'e uygun parametrelerle namaz vakitleri.
- **Parametreler**: Fajr=-18°, Isha=-17°, Asr=1x shadow (Standard, Hanefi değil), offset'ler.
- **Hibrit mod**: `UserPreferencesRepository.useLocalCalculation` ile kontrol. Açık → hep lokal. Kapalı → internet varsa API, yoksa otomatik lokal.
- **Test**: `PrayerTimeCalculatorTest` — İstanbul Mayıs, Ocak, Aralık, Haziran, Ankara için Diyanet resmi saatleriyle karşılaştırma (tolerans ±10dk).
- `PrayerTimeRepositoryImpl`: `shouldUseLocalCalculation()` ile ağ durumuna göre veri kaynağı seçimi. API yoksa/hatalıysa otomatik lokal'e fallback.

### Kıble Pusulası
- **QiblaUseCase**: Bearing formülü ile lat/lon → Kaabe yönü (21.4225°N, 39.8262°E). İstanbul→~151.6°, NYC→~58.5°, Sydney→~277.5°.
- **QiblaSensorManager**: SensorManager wrapper. TYPE_ACCELEROMETER + TYPE_MAGNETIC_FIELD. **Sin/Cos tabanlı azimuth smoothing** — açılar doğrudan smoothing yerine sin/cos komponentlerine ayrılıp smooth'lanır, böylece 360°→0° sarmalamasında (angle wrap) glitch oluşmaz. Smoothing faktörü: α=0.90 (daha yumuşak geçiş, daha az gürültü). `hasMagnetometer()` kontrolü. Sensör doğruluğu (`onAccuracyChanged`) + manyetik alan şiddeti takibi. ±20–70 μT aralığı dışı → bozulma uyarısı.
- **QiblaViewModel**: `collectAsStateWithLifecycle()` ile Flow dinleme. `onCleared()` ile otomatik sensor temizliği. Sensör doğruluk/kalibrasyon/manyetik verileri UI state'e aktarır.
- **QiblaCompass**: Referans pusula tasarımı. İç yüz (derece çizgileri, K/D/G/B etiketleri) cihaz yönüne göre döner, dış yüz sabit kalır. Kaaba simgesi `qiblaBearing - deviceAzimuth` açısında halka çevresinde döner. **En kısa yol rotasyonu**: `accumulatedAzimuth`/`accumulatedKaaba` değişkenleri ile açı farkı >180° durumunda ters yönde dönüş (shortest path). Spring animasyon: low stiffness (azimut) / medium bouncy (Kaaba). **Hizalama glow**: `alignedAlpha` interpolasyonu ile sürekli glow ring + radial gradient parlaması. Kaaba simgesi hizalıyken `1.0 + 0.2 * alignedAlpha` ile scale olur. Merkezde crosshair + seviye göstergesi. Canvas-only implementasyon.
- **QiblaDegreeDisplay**: Bearing + kardinal yön + sapma kartı. **Hizalı durumda arka plan overlay animasyonları**: Canvas tabanlı radial gradient sweep (2 trail beam), dönen arc çizgileri, orbital partikül dot'lar, breathing glow efekti. `AnimatedContent` ile durum metni (hizalı/sapma) geçişleri. **Sensör doğruluk göstergesi**: renkli dot + metin (İyi/Orta/Düşük/Kötü). Kalibrasyon/manyetik bozulma uyarıları inline error banner.
- **QiblaScreen**: Tam ekran, TopAppBar yok. 5 UI state: Loading/CompassActive/StaticDirection/Error/LocationRequired. **Histerezisli hizalama algılama**: ≤4° içinde aligned olur, ≤6.5° üstünde aligned'dan çıkar (flicker önler). 200ms gecikme ile state değişimi. ±5° hizalıyken titreşim.
- **Harita Görünümü**: MapLibre altyapısıyla (Raster tile) çevrimdışı Kabe haritası. `GreatCircleUtil` ile hesaplanan gerçek doğrusal hat `LineLayer` olarak zümrüt yeşili renkle çizilir. Kullanıcı "Konumuma Git" (18.0 zoom) butonuyla bina/sokak seviyesinde kıble yönünü fiziksel referanslarla eşleştirebilir.
- **Hybrid yaklaşım**: Manyetometre varsa tam pusula, yoksa statik yön + derece gösterimi.
- **Test**: `QiblaUseCaseTest` - 6 birim testi passing (Istanbul, NYC, Sydney, Kaabe, kardinal yönler).

### Türkçe Karakter Konum Arama Çözümü
- İmsakiyem API ilçe arama endpoint'inin (`api/locations/search/districts`) büyük/küçük harf ve Türkçe karakter hassasiyetinden kaynaklanan arama sorunları (`kırklareli`, `üsküdar`, `kadıköy` vb. yazılarak arama yapılamaması) çözülmüştür.
- `CitySelectionViewModel` ve `PrayerTimeRepositoryImpl` içindeki API çağrılarından önce arama terimleri `Locale.forLanguageTag("tr")` ile Türkçe kurallarına uygun olarak **BÜYÜK HARFE** dönüştürülür (`KIRKLARELİ` vb.).
- Eşleştirme aşamasında da isimlerin karşılaştırılması `lowercase(Locale.forLanguageTag("tr"))` ile yapılarak Türkçe karakterlerin tam eşleşmesi sağlanmıştır.

### Konum İsimleri Sadeleştirmesi ve Arayüz Düzeltmeleri
- Konum isimlerinin çok uzun olması durumunda `PrayerHeroCard` arayüzünün kayması ve bozulması engellenmiş, metin boyutları ve padding değerleri duyarlı hale getirilmiştir.
- Nominatim API'sinden gelen karmaşık ve çok uzun adres bilgileri sadeleştirilmiştir (ülke, eyalet vb. fazla detaylar elenerek sadece "Şehir, İlçe" veya "Şehir, Ülke" formatı korunmuştur).

### Geri Sayım ve Widget Senkronizasyonu
- **Gerçek Zamanlı Sayım**: App composable'ları (`CountdownTimer`, `CountdownDisplay`, `WearCountdownHero`) lokal decrement yerine `System.currentTimeMillis()` ile her tick'te hedef epoch millis'ten kalan saniyeyi yeniden hesaplar. Arka plana alınıp geri dönüldüğünde sayaç donma sorunu tamamen çözüldü.
- **Widget Native Chronometer**: Geri sayım, Glance `Text` yerine Android `Chronometer` widget'ı ile `AndroidRemoteViews` üzerinden render edilir. `SystemClock.elapsedRealtime()` tabanlı countdown mode (`setChronometerCountDown(true)`). Launcher/SystemUI süreci tarafından işletilir — uygulama uyurken %0 CPU, %0 wake lock, Doze/AppStandby geçirmez.
- **Widget Dakikalık Tick**: `WidgetMinuteReceiver` BroadcastReceiver, `AlarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC, ...)` ile her dakika başı `:00`'da tetiklenir. Her tick'te iki iş yapar:
  1. `NamazWidget().updateAll(context)` — widget geri sayımını günceller.
  2. `checkLocationChange(context)` — `FusedLocationClient.lastLocation` ile kaydedilen son konumu karşılaştırır.
     - `lastLocation` null ise `getCurrentLocation()` fallback (25sn timeout).
     - `getCurrentLocation()` başarısız olursa **5 dakika backoff** — pil koruması için GPS tekrar tekrar uyandırılmaz.
     - 10 km aşıldıysa `LocationSyncWorker.executeNow()` çağrılır.
  - `SCHEDULE_EXACT_ALARM` izni manifest'te tanımlı. API 33+ `canScheduleExactAlarms()` kontrolü, SecurityException fallback.
  - **Reboot sonrası**: `NamazApplication.onCreate()` aktif widget varsa `scheduleNextMinute()` ile yeniden zamanlar.
  - **Wear etkilenmez**: Tüm bu mekanizma sadece mobil modüldedir, wear Data Layer sync ile güncel veriyi alır.
- **Widget Kerahat Senkronizasyonu**: `NamazWidgetState` içinde `isKerahat`, `kerahatPrayerName`, `kerahatRemainingMinutes` alanları. `GetPrayerDashboardUseCase.execute()` ile mevcut domain mantığı widget state'e taşınır. Kerahat aktifken widget kartı `errorContainer` arka plan, `error` badge ile uyarı moduna geçer. Başlık "Kerahat Vakti • Şehir", kart içi "(Kerahat)" etiketi, Chronometer hedefi kerahat bitiş zamanına ayarlanır.
- **Widget Ay Cache (T-222/222b)**: Aynı ay/konum/yöntem için Room sorgusu tekrarlanmaz (in-memory). Invalidation tek funnel'dan: `NamazWidgetUpdater.update()` önce `NamazWidget.clearMemoryCache()` çağırır. Data katmanı service çağırmaz (T-213).
- **Glance Anlık Güncelleme**: DataStore veya veri değişikliklerinde `NamazWidgetUpdater` tüm aktif widget'ları `NamazWidget().update(context, glanceId)` ile anında günceller. Hatalar `Log.e(TAG, ...)` ile logcat'e yazılır (önceden sessiz `e.printStackTrace()` idi).

### Arka Plan Konum ve Widget Güncelleme Mimarisi

Konum değişikliği → veri yenileme → widget güncelleme zinciri üç bağımsız yedekli yolla çalışır:

#### Yol 1: `LocationPassiveReceiver` (PendingIntent tabanlı)
- `LocationTracker.registerPassiveLocationListener()`: 10km displacement, 15dk interval.
- `LocationPassiveReceiver.onReceive()` → `LocationSyncWorker.executeNow(lat, lon)`.
- **Kısıt**: `ACCESS_BACKGROUND_LOCATION` izni gerektirir. "Yalnızca uygulamayı kullanırken" seçildiğinde çalışmaz.

#### Yol 2: `LocationSyncWorker` (12 saatte bir periyodik)
- `NamazApplication.onCreate()` → `schedulePeriodic()`.
- `doWork()`: `getCurrentLocation()` → 10km kontrolü → `refreshPrayerTimes()` → widget + wear sync.
- **Pil**: `BATTERY_NOT_LOW` kısıtı. Sadece eksik veri varsa API çağrısı yapar.

#### Yol 3: `WidgetMinuteReceiver` (dakikada bir — en güvenilir)
- Her dakika `lastLocation` okur (bedava, önbellekten).
- 10 km aşılınca `LocationSyncWorker.executeNow(lat, lon)`.
- `lastLocation` null ise `getCurrentLocation()` fallback, 5dk backoff korumalı.
- **"Yalnızca uygulamayı kullanırken" izniyle de çalışır** — hiçbir özel arka plan izni gerektirmez.

#### Widget güncelleme zinciri (Worker sonrası)
```
setLastAutoLocation()           ← widget GÜNCELLEMEZ (erken güncelleme önlendi)
         ↓
refreshPrayerTimes() → API/local
         ↓
NamazWidgetUpdater.update()     ← her zaman çağrılır (isSuccess içinde değil)
         ↓
NamazWidget.provideGlance()     ← DB'den okur, widget'ı render eder
         ↓
schedulePrayerTransitionAlarm() ← sonraki vakit için alarm kurar
```

#### Batarya etki özeti
| Bileşen | Sıklık | Pil maliyeti |
|---------|--------|-------------|
| `lastLocation` okuma | Her dakika | ~0 (önbellek) |
| `getCurrentLocation()` | Sadece null + 5dk backoff | Düşük (nadiren) |
| `LocationSyncWorker` | Sadece 10km aşılınca | ~2-3 sn CPU + 1 HTTP |
| Dakikalık `AlarmManager` | Her dakika | İhmal edilebilir (RTC) |
| Widget `provideGlance()` | Dakikada bir + vakit geçişi | ~50ms CPU |

### Navigate
- `./gradlew :app:assembleDebug` (mobil), `./gradlew :wear:assembleDebug` (wear)

### Emülatörde Konum Testi
- **API 36 emülatörde `adb emu geo fix` çalışmaz** (OK döner ama konum güncellenmez).
- Alternatif — Mock Location Provider:
  ```bash
  adb shell appops set com.android.shell android:mock_location allow
  adb shell cmd location providers add-test-provider gps --requiresSatellite
  adb shell cmd location providers set-test-provider-enabled gps true
  adb shell cmd location providers set-test-provider-location gps --location 41.0082,28.9784
  ```
- Widget dakikalık tick'i manuel tetikleme (test için):
  ```bash
  adb shell am broadcast -a co.gorkem.namaz.WIDGET_MINUTE_TICK -n co.gorkem.namaz/.service.WidgetMinuteReceiver -f 0x10
  ```
- Logcat filtreleme: `adb logcat -d | grep -E "WidgetMinuteReceiver|NamazWidgetUpdater|LocationSyncWorker"`

### CI/CD Pipeline (GitHub Actions) & Deployment
Projede iki adet otomatik iş akışı (workflow) tanımlıdır:
- **1. Sadece Web Sitesi Dağıtımı (`deploy-website.yml`)**:
  - `website/**` yollarındaki dosyalar güncellenip `main` branch'ine `push` yapıldığında tetiklenir.
  - Sitenin barındırıldığı `GorkemGuray/Namaz` reposunun `gh-pages` branch'ini klonlar, mevcut `version.json` dosyasını koruyarak (yedekleyip geri yükleyerek) web sitesini günceller.
  - Bu sayede uygulamayı derlemeden site güncellenebilir.
- **2. Uygulama Sürümü & Otomatik Release (`release.yml`)**:
  - `v*` formatındaki tag'ler pushlandığında tetiklenir.
  - **Dynamic Versioning**: Tag adından `versionName` (`v1.2.3` -> `1.2.3`) ve tag sayısından `versionCode` türetilip Gradle derlemesine aktarılır.
  - **Artifacts & Releases**: Derlenen `Namaz-{versionName}-app-release.apk` ve `Namaz-{versionName}-wear-release.apk` dosyaları oluşturulan GitHub Release'e yüklenir.
  - **version.json Dağıtımı**: Otomatik olarak yeni sürümü, sürüm kodunu ve tag açıklamalarını içeren `version.json` dosyasını üretip, web sitesi ile birlikte `gh-pages` branch'ine pushlar.
- **Secrets**: Her iki workflow da repo bazındaki `RELEASE_REPO_TOKEN` secret'ını kullanır.

### Uygulama İçi Güncelleme Kontrolü
- **UpdateChecker** (`util/UpdateChecker.kt`): `https://namaz.gorkem.co/version.json` endpoint'inden JSON verisini okur, semantik versiyon karşılaştırması yapar (`isNewerThan`).
- **UpdateBanner** (`ui/components/UpdateBanner.kt`): Ana ekranda LazyColumn'ın ilk item'i olarak render edilir. İki mod: otomatik (haftada 1) ve manuel. Banner'da "İndir" butonu GitHub Releases sayfasını Intent ile açar.
- **UpdateCheckButton** (`ui/components/UpdateCheckButton.kt`): Ayarlar sayfasında manuel kontrol butonu.
- **Throttle**: `UserPreferencesRepository.lastUpdateCheckMs` ile haftada 1'den fazla otomatik kontrol yapılmaz.
- **Sürüm gösterimi**: `SettingsScreen` altında `BuildConfig.VERSION_NAME` ile `Namaz Vakitleri vX.Y.Z` yazar. `buildFeatures.buildConfig = true` etkin.

### Web Sitesi ve SEO (`website/`)

Tanıtım sitesi `namaz.gorkem.co` adresinde GitHub Pages üzerinden yayınlanır. **Hibrit prerendering** yaklaşımı kullanır: her şehir için statik HTML (title, meta, JSON-LD, OG etiketleri gömülü), vakit değerleri JS ile canlı doldurulur.

**Önemli dosyalar:**
- `website/index.html` + `website/en/index.html` — ana sayfalar
- `website/app.js` — SPA motoru (dinamik SEO, tema, API)
- `website/generate_static.py` — statik şehir sayfası üretici
- `website/sehir/{city}/index.html` — 976 TR şehir (generate_static.py ile üretilir)
- `website/en/city/{city}/index.html` — 983 EN şehir
- `website/sitemap_index.xml` → `sitemap-tr.xml` + `sitemap-en.xml`
- `website/robots.txt` — `sitemap_index.xml` referansı

**⚠️ Kritik adım — `generate_static.py`:**
Sitemap değişikliği, yeni şehir ekleme veya sayfa şablonu güncellemelerinden sonra **mutlaka** çalıştırılmalıdır:
```bash
python3 website/generate_static.py
```
Bu script sitemap'lerden şehir listesini okur, her şehir için benzersiz statik HTML üretir. CI/CD (`deploy-website.yml`) bu adımı otomatik yapmaz — manuel çalıştırılmalı veya CI/CD'ye eklenmelidir.

**URL yapısı (clean URL):** `/sehir/{city}/` ve `/en/city/{city}/` formatı. Eski `?sehir=X` URL'leri `app.js` içinde redirect ile yeni formata yönlendirilir.

**SEO özellikleri:** Her sayfada benzersiz title/description/h1, OG/Twitter Card etiketleri, JSON-LD (WebApplication + Place), hreflang, GA4, lazy loading resimler, sitemap index yapısı. Sahte `aggregateRating` JSON-LD'den kaldırılmıştır (Google manuel ceza riski).
