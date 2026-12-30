# 04 — Wear OS

## 1. Genel

- Kaynak: `wear/src/main/java/co/gorkem/namaz/wear/` — 32 Kotlin dosyası.
- Kök: `WearApplication` (`@HiltAndroidApp`), `MainActivity`, `WearApp`.
- Navigasyon: `SwipeDismissableNavHost` rotaları `home`, `qibla`, `zikirmatik`, `qada`. `MainActivity` intent'ine `open_route` extra'sı verilirse doğrudan o ekran açılır (ör. `--es open_route qada`).
- `applicationId` mobil ile aynıdır (`co.gorkem.namaz`) — Data Layer için zorunlu. VersionCode Wear'da `base * 10 + 1`'dir.
- `implementation(project(":core"))`: Diyanet çevrimdışı motoru, Aladhan API/DTO, `WearPrayerData`, kıble/güneş/hicri hesapları paylaşılır. `data/QiblaSensorManager.kt` platform sensör uygulamasıdır.
- Manifest: `standalone=true`, izinler `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `INTERNET`, `WAKE_LOCK`, `VIBRATE`, `RECEIVE_BOOT_COMPLETED`; `allowBackup="false"`; `android.hardware.type.watch`.

## 2. Telefon → Wear Senkronizasyonu

- `WearSyncManager` (`app`) → `Wearable.DataClient`:
  - `/namaz_prayer_data` (`prayer_json`, `timestamp`): vakitler + konum + `districtId` + `dataSource` + sıradaki vakit + kerahat + tema + tarih + saat dilimi + method/school + `isStandalone=false`.
  - `/namaz_qada_data` (`qada_json`): kaza sayaçları.
- Veri modeli `:core/WearPrayerData.kt`: `cityName`, `prayers` (`WearPrayerItem(name, time)`), `nextPrayer` (`WearNextPrayer(name, time, remainingMinutes, targetTimeMillis)`), `kerahat` (`WearKerahatInfo`), `themeId`, lat/lon, `timestamp`, `districtId`, `dataSource`, `date`, `timezone`, `method`, `school`, `isStandalone`, `qadaCounts`. `fromJson` ArrayMap-toleranslı ve eksik alanlarda güvenli varsayılanlıdır.
- `WearDataLayerService`:
  - Başlangıçta `dataItems` taramasıyla son veriyi alır (`/namaz_prayer_data`, `/namaz_qada_data`), açılışta ~2 sn bekler; standalone verisi senkron veriyi ezmez.
  - `OnDataChangedListener` ile güncellemeleri `wear_prayer_prefs` DataStore'a yazar, komplikasyon/tile yenileme isteği gönderir.
  - Parse tek fonksiyonda: `parsePrayerData()`.
  - Telefon capability'si `namaz_phone_app` (telefon `res/values/wear.xml`); saat `CapabilityClient` ile telefon erişilebilir olunca bekleyen kaza kuyruğunu otomatik boşaltır.

## 3. Saat → Telefon Kaza Kuyruğu

- `QadaPendingQueue`: her dokunuşu `PendingQadaAction(id: UUID, prayerName, delta)` olarak tutar; aynı vakitteki ardışık deltaları eritir (net 0 → kaldır), `id,prayer,delta;...` biçiminde seri hale getirir.
- `WearDataLayerService`:
  - İyimser yerel güncelleme + `pending_qada_actions` DataStore kalıcılığı.
  - `flushPendingQada()` Mutex ile tek seferde tek batch `MessageClient.sendMessage(node, "/namaz_qada_action", payload)` gönderir; başarıda yalnız gönderilen kimlikleri düşer, hata durumunda kuyruk korunur.
- `WearActionListenerService` (`app`, manifest `MESSAGE_RECEIVED` + `wear://*/namaz_qada_action`):
  - `parseWearQadaBatch` yeni biçim + eski `prayer|delta` / `prayer:delta` uyumluluğu.
  - Son 100 işlem kimliğini `wear_qada_dedupe` SharedPreferences'inde tutar; aynı kimlik tekrar uygulanmaz.
  - Uygulama sonrası güncel sayıları `/namaz_qada_data` ile saate geri yollar.

## 4. Standalone Mod

- `WearPrayerRepository.loadStandalone(...)`:
  - `dataSource == 2` (veya ağ yok / Aladhan boş veya hatalı) → `DiyanetOfflineEngine.timesForDistrict` (districtId `il|ilçe`) veya `times(...)` fallback.
  - `dataSource == 0` → Aladhan API; hata/çevrimdışıda çevrimdışı motora düşer.
- Konum zinciri: saat GPS'i → telefondan gelen son DataStore konumu (`districtId` dahil) → İstanbul DEFAULT (Silivri / `districtId` 9548).
- `WearViewModel`: DataLayer collect → 2 sn bekle → gerekirse `loadFromStandalone()`; geri sayım ViewModel'de polling yapmaz, `WearCountdownHero` composable'ı `System.currentTimeMillis()` ile her tick yeniden hesaplar.
- `WearNetworkModule`: OkHttp (HTTP body logu yalnız `BuildConfig.DEBUG`), Aladhan Retrofit; çevrimdışı motor `:core`'dan gelir.

## 5. Ekranlar

- **`WearHomeScreen`:** `TransformingLazyColumn`, 2×3 vakit ızgarası, başlık/veri durumu, `WearCountdownHero`, kerahat banner'ı, Kıble / Zikirmatik / Kaza (`Kaza · toplam`) kısayolları. TimeText çakışması `ListHeader`/inset kurallarıyla önlenir.
- **`WearQiblaScreen`:** `WearQiblaViewModel`; öncelik manuel/telefon koordinatı → saat GPS → İstanbul. Manyetometre varsa `CompassActive` (canvas pusula, glow, dönen Kabe, hizalanmada haptik), yoksa `StaticDirection`. `WearQiblaCompass` + `WearQiblaDegreeDisplay`.
- **`WearZikirmatikScreen`:** rehberli tesbihat + serbest sayaç (33 boncuklu medallion, tur sayacı, hedef döngüsü sınırsız); durum `wear_zikir_prefs` DataStore'da kalıcıdır.
- **`WearQadaScreen`:** toplam borç + 5 vakit +/- (40 dp hedef), senkron ipucu.
- **Tema:** OLED siyah zeminli 4 palet (`themeId` telefondan senkronlanır); sistem fontu kullanılır.

## 6. Tile ve Komplikasyonlar

- **`PrayerTileService`** (Horologist `SuspendingTileService`): sıradaki vakit adı + saati + kalan dakika; kerahat aktifken kompakt uyarı; veri yoksa örnek önizleme.
- **`PrayerComplicationService`:** sıradaki vakit / vakit penceresi (`SHORT_TEXT`, `LONG_TEXT`, `RANGED_VALUE`, `MONOCHROMATIC_IMAGE`); veri yoksa "Yükleniyor..." yerine bağımsız mod etiketi ve 5 dk'lık güncelleme alarmı.
- **`PrayerCountdownComplicationService`:** native `TimeDifferenceComplicationText` geri sayım (OS işletir).
- **`HijriDateComplicationService`:** hicri gün/ay/yıl; ayar ve akşamla gün değişimi tercihi uygulanır.
- **`ComplicationUpdateReceiver`:** boot, paket güncelleme, tarih ve saat dilimi değişiminde üç komplikasyonu yeniler.
- EPG/AndroidX complication izinleri manifest'te `BIND_TILE_PROVIDER` / `BIND_COMPLICATION_PROVIDER` ile korunur.
