# 08 — Bilinen Sorunlar ve Teknik Borç

## ✅ Kapatılanlar

### 1. Duplicate `PrayerNameHelper` (Wear) — ✅ ÇÖZÜLDÜ
- Tek dosyada birleştirildi (`wear/PrayerNameHelper.kt`: mapper + calculateNextPrayer + complication alarm).

### 2. Wear Hardcoded Fallback — ✅ ÇÖZÜLDÜ (T-234)
- `loadFromStandalone()` artık GPS → son DataStore konumu (`districtId` dahil) → İstanbul DEFAULT (9548) zincirini kullanır. `WearPrayerRepository` dataSource'a göre Aladhan veya İmsakiyem çağırır.

### 3. CI-CD-PLAN.md Güncel Değil — ✅ ÇÖZÜLDÜ (T-103)
- Wear `applicationId`, JDK (CI 17 / yerel 11+, bytecode Java 11), `versionCode` (tag sayısı), README rozetleri gerçekle eşitlendi.

### 4. Wear ↔ App Duplicate Kod — ✅ ÇÖZÜLDÜ (T-211/211b)
- `QiblaDirection/QiblaUseCase/Aladhan*` `:core`'a taşındı, wear kopyaları silindi.

### 5. `UserPreferencesSerializer` Ölü Kod — ✅ ÇÖZÜLDÜ (T-105)
- 23 Mayıs 2026'da silindi, referans kalmadı.

### 6. CitySelection API İhlali — ✅ ÇÖZÜLDÜ (T-212)
- ViewModel artık `ApiService` görmüyor; arama `PrayerTimeRepository` üzerinden.

### 7. Domain/Data Ters Bağımlılık — ✅ ÇÖZÜLDÜ (T-213)
- `NetworkResult` domain'de, `ZikirEntity` domain'e sızmıyor, Data katmanı service çağırmıyor.

### 11. Kandil Tablosu ve Otomasyonu — ✅ ÇÖZÜLDÜ (E4)
- `java.time.chrono.HijrahChronology` (Umm al-Qura) spike testi yapıldı. Diyanet İşleri Başkanlığı'nın hilal/ru'yet ve kandil gecesi hesaplama kriterleri ile Umm al-Qura hesaplaması arasında ±1 gün tutarsızlık olduğu tespit edildi (ör. 2026 Kadir gecesi 0 gün fark, Miraç ve Berat 1 gün fark).
- Resmi Diyanet takvimi tablosu korundu, 2028 yılı resmi kandil tarihleri eklendi.
- `SpecialDaysTest` guard testi eklendi: içinde bulunulan yıl + sonraki yıl için 5 kandilin tamamının çözümlenebilir olması şart koşuldu. Tablo biterse test kırmızı olur (sessiz hata engellendi). Yıllık bakım artık guard test ile denetlenmektedir.

### 9. `generate_static.py` CI Entegrasyonu — ✅ ÇÖZÜLDÜ (E7)
- `deploy-website.yml` ve `release.yml` workflow'larında website kopyalanmadan önce `python3 website/generate_static.py` adımı bağlandı; sitemap ve statik sayfaların eskimesi riski önlendi.

### 12. EN/TR String Mirror Denetimi — ✅ ÇÖZÜLDÜ (E6)
- `.github/workflows/string-mirror-check.yml` ve `scripts/check_string_mirror.py` eklendi; TR/EN string XML dosyaları arasındaki anahtar uyumu CI'da zorunlu kılındı.

## P1 — Kısa Vadede

### 8. Room Migration Stratejisi (v7)
- `NamazDatabase` v7, `exportSchema=true`, şemalar `app/schemas/` altında. v5→v6 ve v6→v7 migration'ları registry'ye kaydedildi; `prayer_times` tablosu `cacheDistrictId` anahtarıyla yeniden oluşturuluyor.
- **Kural:** v8+ şema değişikliğinde migration + test zorunlu.

### 10. Complication/Tile Null-State — ✅ ÇÖZÜLDÜ
- Bayat önbellek artık "Yükleniyor..." yerine Bağımsız mod etiketiyle gösteriliyor; tarih alanı ve günlük telefon senkronizasyonu eklendi.

## Faz F — Kapatılan Kritik Düzeltmeler (Ara 2026)

- Çevrimdışı lokal hesap resmi cache'i ezmiyor; lokal veriler ayrı `dataSource=2` altında saklanıyor, hicri alanlar korunuyor.
- Cache anahtarına `districtId` eklendi (Room v7 migration).
- Konum saat dilimi geri sayım, bildirim, widget ve Wear senkronuna uygulandı.
- Telefon→Wear protokolü `:core` WearPrayerData'ya taşındı; enum vakit adları + date/timezone/method/school/activeDataSource gönderiliyor, eski JSON uyumlu, 30 saniyelik tekrarlı sync engellendi.
- Wear tile ve komplikasyonları kalan dakika/kerahat değerlerini canlı hesaplıyor; standalone sonucu kalıcılaştırılıyor, tile/komplikasyonlara ulaşıyor, runtime konum izni ve boot alarm kurtarma eklendi.
- Zikirmatik serbest sayaç/özel zikir ekranı bağlandı; hızlı dokunuş sayaç kaybı giderildi.
- Veri kaynağı/dil değişimi Home+widget+Wear'ı yeniliyor; ay ve gün geçişi otomatik yeniden yükleniyor.
- Güncelleme JSON alanları düzeltildi, release'te HTTP body log kapatıldı, Qibla kayıtlı konum fallback'i ve sensör yaşam döngüsü düzeltildi.

## Faz G — Yayın ve Güvenilirlik Sertleştirmesi (Ara 2026)

- Release build'ler artık imzalı ve R8 minified (`assembleRelease`); keystore GitHub Secrets üzerinden CI'a aktarılır.
- Güncelleme akışı `app-release.apk` indiriyor ve `version.json` içindeki SHA-256 ile indirilen APK'yı doğruluyor; indirme dinleyicisi sızıntısı giderildi.
- Namaz bildirimleri için `AlarmManager` (exact/inexact fallback) + `PrayerAlarmReceiver` eklendi; WorkManager yedek olarak korunuyor, boot/zaman değişikliğinde yeniden planlanıyor.
- Yedekleme kuralları konum/tercih verilerini dışlayacak şekilde kapatıldı; release HTTP body logları kapalı.
- Widget dakikalık tick konum timeout'u 5 sn'ye indirildi, on-demand worker `KEEP` politikasına alındı.
- Wear tarafında saat dilimi geri sayım/komplikasyon hesaplarına uygulandı, kıble/zikirmatik metinleri string kaynaklarına taşındı, kıble hysteresis + retry eklendi.

## Faz H — Kalan Özellik ve Bağımsız Mod Tamamlama (Ara 2026)

- Astronomik hesap motoru (`CalculationMethod`, `SolarCalculations`, `PrayerTimeCalculator`) `:core` modülüne taşındı; app typealias ile kullanıyor.
- Wear bağımsız modda `dataSource=2` artık gerçek lokal hesaplama yapıyor; method/mezhep/saat dilimi uygulanıyor.
- Tile/komplikasyon verisi bayat veya yoksa Wear arka planda 15 dakikalık throttle ile bağımsız veri yeniliyor ve sonucu kalıcılaştırıp tile/komplikasyonları güncelliyor.
- Telefon Zikirmatik ekranına zikir ekleme/silme diyaloğu eklendi.
- Özel gün (cuma/kandil) bildirimleri de AlarmManager + acil WorkManager yedeği ile zamanlanıyor; boot/zaman değişikliklerinde yenileniyor.
- Yeni Wear lokal hesap testi eklendi (193 test).

## P2 — İzlenmeli

- School default'u DataStore'da 0 (Şafii). Lokal motor doküman notu eskiden Hanefi varsayımı yazıyordu — tek kaynak DataStore'dur, çelişki giderildi (02 §2.1).
- API 36 mock-konum zorunluluğu (`adb emu geo fix` çalışmaz) — bkz. `05` §4.
- `QiblaSensorManager` core'da stub, platformda gerçek impl — bilinçli ayrım; saf smoothing matematiğini core'a taşıma fırsatı duruyor.
- `REQUEST_INSTALL_PACKAGES` Play politika incelemesi gerektirir — gerekçe manifest'te yazılı, release öncesi tekrar değerlendirilmeli.
- `SpecialDayNotificationWorker` kademeli ses yok; ezan sesi vakit bildirimlerinde kademeli olarak hazır (07/E1).
