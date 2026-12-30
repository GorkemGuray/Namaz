# 08 — Bilinen Sınırlamalar ve Teknik Borç

> Son güncelleme: 30 Aralık 2026 (v2.1.0). Bu dosya yalnızca **açık** maddeleri listeler; kapatılan işler `07` ve `14` ilerleme kayıtlarındadır.

## Ürün / Platform Sınırlamaları

1. **Arka plan konum:** `ACCESS_BACKGROUND_LOCATION` Play politikası nedeniyle manifest'te yoktur. Pasif konum dinleyicisi (`LocationPassiveReceiver`), 12 saatlik periyodik worker ve aktif widget varken çalışan dakikalık tick en iyi çaba (best-effort) prensibiyle çalışır; OS arka plan kısıtları nedeniyle konum güncellemesi uygulama açılana kadar gecikebilir. Manuel şehir seçiliyken otomatik konum takibi tamamen durur.
2. **Yurt dışı çevrimdışı doğrulama:** Diyanet çevrimdışı motoru yalnızca Türkiye'nin 82 il / 973 ilçesi için resmi veriyle kalibre edilmiştir. Yurt dışında Aladhan birincil kaynaktır; çevrimdışı kalındığında astronomik fallback (Diyanet açıları/offsetleri) kullanılır ve yerel otorite takvimiyle farklılık gösterebilir.
3. **Kandil tablosu 2028 sonuna kadar doludur:** `SpecialDays.kt` tablosu 2026-2028 Diyanet resmi günlerini içerir; `SpecialDaysTest` mevcut + sonraki yılı denetler. 2028'de 2029 verileri eklenmelidir (tablo bitince test kırmızı olur).
4. **Tam ekran alarm politikası:** `USE_FULL_SCREEN_INTENT` manifest'te alarm gerekçesiyle beyan edilir; Google Play incelemesinde gerekçe güncel tutulmalı, kullanıcı ayardan kapatabilir.
5. **Kaza veri modeli:** Her borç bir satır (`qada_prayers`); 80 yıllık toplu borç 146.000 satır ekleyebilir. 1000'lik chunk insert ve `getLatestUndone` (`LIMIT 1`) optimizasyonları vardır; çok büyük toplu eklemelerde ileri iş olarak vakit başına `count` özet tablosu düşünülebilir.

## Ertelenen Doğrulamalar

6. **Fiziksel / paired cihaz testleri (release öncesi yapılmalı):**
   - Telefon ↔ Wear gerçek Data Layer senkronu (kaza kuyruğu uçtan uca, tema/dil) — son temiz paired test henüz tamamlanmadı.
   - Planlı vakit bildirimi + ezan sesi + ikamet bildirimi gerçek zamanında; sessize alma penceresinin başlangıç/bitiş anı.
   - Kilit ekranı tam ekran alarm + erteleme davranışı.
   - Günlük Liste widget'ı fiziksel launcher'da; widget kaldırma sonrası alarm iptali.
   - Wear tile/komplikasyonlar, zikirmatik, kıble ekranları; 11 tema + karanlık + İngilizce görsel tur.
   - Ayrıntılı kontrol listesi ve 27 Aralık 2026 fiziksel test notları: [`15-test-ortami-ve-e2e.md`](15-test-ortami-ve-e2e.md) §6.
7. **Instrumentation testi yok:** Kalite kapısı 50 dosyalık JVM unit testleri + emülatör E2E script'i (`scripts/e2e_test.py`, macOS/Android CLI gerektirir) + lint + string mirror'a dayanır. CI'da E2E koşulmaz.

## Yayın / Operasyon

8. **Google Play kapalı test → üretim:** `v2.0.0` (180/181) dahili test + kapalı test incelemesi süreci devam ediyor; 12 testçi / 14 gün kesintisiz opt-in şartı tamamlanmadan production başvurusu yapılamaz. `v2.1.0` (190/191) tag'i ile release pipeline çalıştı; Play'e yükleme `PLAY_SERVICE_ACCOUNT_JSON` secret'ına bağlıdır. Güncel durum: [`18-play-console-yayin.md`](18-play-console-yayin.md).
9. **F-Droid ana deposu:** GMS (`play-services-location`, `play-services-wearable`) ve MapLibre native kütüphaneleri engel; `fdroid` flavor çalışması yapılmadı ve ek depo yayını planlanmıyor. Dağıtım GitHub Releases + Google Play üzerindendir. Analiz referansı: [`16-fdroid-yayin-hazirligi.md`](16-fdroid-yayin-hazirligi.md).
10. **Cloudflare Pages / canlı `version.json` — kısmen çözüldü:** 30 Aralık 2026'da `namaz.gorkem.co` hâlâ `1.3.7` gösteriyordu; nedeni GitHub Secrets'ta `CLOUDFLARE_API_TOKEN`'ın hiç tanımlı olmamasıydı (workflow'daki CF adımı sessizce atlanıyordu, `gh-pages` ise `2.1.0` idi). O gün manuel `wrangler pages deploy` ile canlı site `2.1.0`'a alındı, `CLOUDFLARE_ACCOUNT_ID` secret'ı eklendi ve workflow'lara eksik secret uyarısı eklendi. **Kalan iş (sonraya bırakıldı — 30 Aralık 2026 kullanıcı notu):** `CLOUDFLARE_API_TOKEN` (Account → Cloudflare Pages → Edit) GitHub Secrets'a eklenmeli; aksi halde sonraki release'lerde custom alan adı yine manuel deploy ister. `website/app.js` fallback sürümü ve ana sayfa yer tutucuları `2.1.0` yapıldı.
11. **Repo lisans algılama — çözüldü:** `LICENSE` canonical GNU GPLv3 metniyle değiştirildi, proje telif/lisans bildirimi ve üçüncü taraf atıfları [`NOTICE`](../NOTICE) dosyasına taşındı. GitHub lisans sınıflandırması `GPL-3.0` olarak algılanmalıdır.

## Düşük Öncelikli Teknik Borç

13. **`QiblaSensorManager` core'da stub:** Gerçek sensör uygulaması app/wear içindedir; sin/cos smoothing matematiği ileride saf fonksiyon olarak `:core`'a taşınabilir.
14. **API 36 emülatör konumu:** `adb emu geo fix` çalışmaz; mock provider adımları her test oturumunda uygulanır (bkz. `05` §4).
15. **Wear fontları:** Playfair/Amiri yalnızca app'tedir; Wear boyut için sistem fontu kullanır. İstenirse Wear'a özel font eklenebilir.
16. **E2E varsayılanları:** E2E varsayılan TR telefon + EN saat, Emerald temasıyla koşar; diğer tema/dil kombinasyonları manuel tur gerektirir.
