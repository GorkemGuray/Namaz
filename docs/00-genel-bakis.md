# 00 — Genel Bakış

## 1. Ürün Tanımı

**Namaz Vakitleri**, Jetpack Compose + Clean Architecture + MVVM ile geliştirilmiş, konum bazlı çalışan açık kaynak (GPLv3) namaz vakti uygulamasıdır. Reklam, analitik, izleme ve hesap gerektirmez.

| Modül | Package | minSdk / target | Sorumluluk |
|-------|---------|-----------------|------------|
| `app/` (mobil) | `co.gorkem.namaz` | 24 / 36 | Vakitler, takvim, kıble + harita, tesbihat, kaza merkezi, ramazan, özel günler, 3 widget, alarm/bildirim, veri yedeği, Wear sync kaynağı |
| `wear/` (saat) | `co.gorkem.namaz` | 30 / 36 | Vakit ızgarası, kıble, tesbihat, kaza ekranı, Tile + 3 komplikasyon, Data Layer + standalone mod |
| `core/` (paylaşım) | `co.gorkem.namaz.core` | JVM only | Diyanet çevrimdışı motoru + veri tablosu, astronomik hesap motoru, kıble/güneş/hicri, Aladhan DTO/API, Wear veri modeli, ortak yardımcılar |

Ek bileşenler: `website/` tanıtım + canlı vakit sitesi (`namaz.gorkem.co`, Cloudflare Pages birincil / GitHub Pages yedek), `fastlane/` mağaza metadata'sı, `scripts/` E2E ve string mirror araçları.

> Kritik: Data Layer senkronizasyonu için `app` ve `wear` `applicationId` değeri aynıdır (`co.gorkem.namaz`); versionCode Phone `base * 10`, Wear `base * 10 + 1` şemasıyla ayrılır.

## 2. Özellik Özeti

### 2.1 Namaz Vakitleri ve Veri Kaynakları
- **Aladhan API (`dataSource=0`, varsayılan):** dünya geneli, koordinat bazlı; `method=13` (Diyanet) varsayılan. İnternet yoksa veya istek başarısızsa cihaz içi Diyanet motoruna düşer.
- **Diyanet Çevrimdışı (`dataSource=2`):** 82 il / 973 ilçe; `core/src/main/resources/diyanet_offline_db.json` (MIT lisanslı port). İnternet kullanmaz.
- Eski `dataSource=1` (Imsakiyem) v2.0'da kaldırıldı; okunurken `0`'a maplenir.
- Aylık vakitler Room'da önbelleklenir (anahtar: şehir + ilçe + ay + yıl + yöntem + mezhep + kaynak); 30 günden eski kayıtlar temizlenir.
- **Kerahat pencereleri:** Güneş doğuşu +45 dk, Öğle −45 dk, Akşam −45 dk; ana ekranda, widget'ta ve Wear'da gösterilir.
- **Hicri tarih:** ±3 gün düzeltme ve "akşam namazında günü değiştir" seçeneği (varsayılan açık). Hicri tarih widget'larda ve Wear komplikasyonunda da görünür.

### 2.2 Navigasyon ve Tasarım
- **4 sekmeli alt navigasyon:** Vakitler · Tesbihat · Kaza · Kıble (`AppRoute`).
- **Ayarlar** ve **Takvim**, Vakitler üst barından açılan alt ekranlardır; alt bar bu ekranlarda gizlenir.
- **İlk kurulum (onboarding)** akışı ve sayfa geçiş animasyonları (`NamazMotion`).
- **"Zümrüt & Kâğıt"** tasarım dili: zümrüt, kâğıt, pirinç paleti; Playfair Display başlıklar, Amiri Arapça.
- **11 tema:** Emerald Oasis (varsayılan), Sapphire Night, Amber Sands, Monochrome Platinum, Yumuşak Aydınlık, Tam Aydınlık, Saman Kâğıdı, Karanlık, Galaksi, Gün Batımı, Amber Gece. Sistem dinamik renkleri (Monet) devre dışıdır.
- **TR / EN** tam çeviri (470 string anahtarı, `scripts/check_string_mirror.py` denetimli).

### 2.3 Ana Ekran (Vakitler)
Hero kart (geri sayım + sıradaki vakit + ikamet + hicri tarih), kaynak çipi, kerahat banner'ı, özel gün banner'ı, 6 vakit listesi ve zikir kısayolu. Geri sayım her tick'te `System.currentTimeMillis()` ile yeniden hesaplanır; arka plandan dönüşte donma olmaz. Ramazan'da (hicri ay 9) sahur/iftar çift sayacı görünür.

### 2.4 Tesbihat
- **Kısa ve uzun Namaz Tesbihatı:** Diyanet rehberine uygun akış; Arapça, okunuş ve anlam.
- **Serbest Sayaç:** hedefli (33/99/100/1000) veya sınırsız; 33 boncuklu medallion halka, "Tur N", haptik geri bildirim.
- Wear'da dairesel ekrana optimize edilmiş karşılığı vardır.

### 2.5 Aylık Takvim
5 vakit + güneş sütunlu responsive tablo; bugün vurgusu; ay ileri/geri gezinme; gün detayı.

### 2.6 Kaza Merkezi
Ayrı Kaza sekmesi: 5 vakit (İmsak, Öğle, İkindi, Akşam, Yatsı; Güneş hariç), +/- sayacı, geri al, son hareketler, geçmiş kaydı (`qada_history`), "Kaç yıldır?" borç hesaplama (`QadaDebtCalculator`). Phone ↔ Wear iki yönlü senkron (`/namaz_qada_data` ve `/namaz_qada_action`).

### 2.7 Ayarlar
Konum, Sistem Sağlığı kartı, bildirimler (master + süre + ezan sesi + tam ekran alarm + sürekli geri sayım), ikamet sayacı, vakit başına uyarı modu ve sessize alma, hicri takvim, dil, veri kaynağı (`0`/`2`), hesaplama yöntemi (Aladhan kaynaklıyken), tema, mezhep (Aladhan kaynaklıyken), veri yedeği (JSON), yardım, güncelleme kontrolü ve hakkında.

### 2.8 Kıble
Manyetometre + ivmeölçer pusulası (sin/cos smoothing), histerezisli hizalanma (≤4° gir / ≥6.5° çık), ±5° titreşim + glow; sensör yoksa statik yön. **Güneşle Kıble** kartı (güneş azimutu/yüksekliği/bağıl açı) ve MapLibre üzerinde Kabe'ye zümrüt Great Circle hattı. Manuel şehir seçiliyken GPS beklenmez; GPS timeout 4 sn.

### 2.9 Alarm, Bildirim ve Rahatsız Etmeyin
- **Tam ekran alarm:** `PrayerAlarmActivity` kilit ekranı üzerinde; Durdur / Ertele (vakit penceresi bitimine 15 dk kala ertele yok).
- **Vakit başına uyarı modu:** Varsayılan / Bildirim / Ezan / Sessiz (`PrayerAlertResolver`).
- **Ezan sesi:** `R.raw.ezan` (CC0), ilk 10 saniyede kademeli ses artışı; Ayarlar'da "Sesi Dene".
- **İkamet sayacı ve bildirimi:** 5/10/15/20 dk; hero'da `Öğle • İkamet: 13:28`.
- **Namaz vaktinde sessize alma:** 0/5/10 dk önce başlar, 15/20/30/45 dk sürer; Rahatsız Etmeyin erişimi (`ACCESS_NOTIFICATION_POLICY`) isteğe bağlıdır, bitince önceki filtre geri yüklenir.
- **Sürekli Chronometer bildirimi** (isteğe bağlı) ve **cuma/kandil** sabah 09:00 bildirimleri.
- Zamanlama: `AlarmManager` (exact/inexact fallback) + acil `WorkManager` yedeği; boot/zaman dilimi değişiminde yeniden planlanır.

### 2.10 Widget Ailesi (Glance)
| Widget | Boyut | İçerik |
|--------|-------|--------|
| Ana | 2×2+ | Sıradaki vakit, saat, native Chronometer, hicri tarih, kerahat modu; otomatik/kompakt/geniş + ayar ekranı |
| Mini | 1×1 | Sıradaki vakit, saat, kalan süre, şehir, hicri tarih, kerahat rozeti |
| Günlük Liste | 4×4 | Şehir, sıradaki vakit ve günün 6 vakti; sıradaki satır vurgulu |

Geri countdown native `Chronometer` ile Launcher/SystemUI tarafından işletilir. Dakikalık `AlarmManager` tick'i (aktif widget varken), vakit geçiş alarmı ve reboot sonrası yeniden kurulum vardır.

### 2.11 Veri Yedeği
Ayarlar → Veri Yedeği: JSON dışa/içe aktarma (SAF dosya seçici, `schemaVersion=1`). Kapsam: tüm önemli ayarlar (tema, dil, bildirimler, veri kaynağı, konum, ikamet, uyarı modları, sessize alma, hicri düzeltme, akşamla gün değişimi) + kaza sayaçları + zikirler. Geri yüklemede kaza geçmişi temizlenir; eski v1 yedeklerle geriye dönük uyumludur.

### 2.12 Wear OS
- Data Layer protokolü: vakit, konum, `districtId`, `dataSource`, tema, dil, kerahat ve kaza sayıları.
- Bağımsız mod: telefon yoksa saat kendi GPS'i + GPS yoksa telefondan gelen son konum + Aladhan / çevrimdışı Diyanet ile çalışır.
- Ekranlar: 2×3 vakit ızgarası, Kıble, Zikirmatik (medallion), Kaza (`open_route=qada` deep link desteği).
- Tile + 3 komplikasyon: Vakit, geri sayım, hicri tarih.
- Kaza kuyruğu: işlem kimliği (UUID) + telefon tarafı son 100 kimlik dedupe ile tekrar güvenli senkron.

### 2.13 Uygulama İçi Güncelleme
`UpdateChecker` → `https://namaz.gorkem.co/version.json`; semantik sürüm karşılaştırması, haftada en fazla bir otomatik kontrol (`lastUpdateCheckMs`). Play Store kurulumunda otomatik banner gizlenir; manuel kontrolde Play Store açılır. GitHub/Izzy kurulumlarında "İndir" GitHub Releases sayfasını tarayıcıda açar (kendi kendine APK kurmaz).

## 3. Konfigürasyon

```
Gradle:      9.6.0
AGP:         9.4.0
Kotlin:      2.2.10
KSP:         2.2.10-2.0.2
DB:          v8 (Room, exportSchema=true)
Compose BOM: 2026.05.00
compileSdk / targetSdk: 36
app minSdk:  24
wear minSdk: 30
Java target: 11 (core library desugaring açık)
Sürüm:       2.1.0 (varsayılan; release CI tag'den override eder)
```

Ana bağımlılıklar (`gradle/libs.versions.toml`): Hilt 2.59.2, Retrofit 2.11.0, OkHttp 4.12.0, Gson 2.14.0, Coroutines 1.11.0, Navigation 2.9.8 / Navigation 3 1.0.0, play-services-location 21.3.0, DataStore 1.2.1, Room 2.8.4, WorkManager 2.11.2, Wear Compose Material 3 1.6.1 / Tiles 1.6.0 / Complications 1.3.0, play-services-wearable 20.0.1, Horologist 0.7.15, Glance 1.1.1, MapLibre Compose 0.12.1.

## 4. Kurulum ve Derleme

```bash
# Gereksinim: JDK 17 önerilir (CI JDK 17 kullanır; bytecode hedefi Java 11), Android SDK 36
git clone https://github.com/GorkemGuray/Namaz.git
cd Namaz

./gradlew assembleDebug          # app + wear + core
./gradlew :app:assembleDebug     # sadece mobil
./gradlew :wear:assembleDebug    # sadece wear
./gradlew :core:build            # sadece paylaşılan modül
./gradlew test                   # tüm birim testleri (50 dosya / 335 test)
./gradlew :app:lintDebug :wear:lintDebug
python3 scripts/check_string_mirror.py
```

Emülatör E2E testi: `scripts/e2e.sh` (ayrıntı ve seçenekler: [`15-test-ortami-ve-e2e.md`](15-test-ortami-ve-e2e.md)).

## 5. Kullanıcı Akışı (Uçtan Uca)

1. İlk açılış → onboarding; konum izni ve bildirim izni istenir. İzin varsa FusedLocation → Geocoder → koordinat → aktif veri kaynağı (Aladhan varsayılan, hata/çevrimdışıda Diyanet motoru). İzin yoksa manuel şehir seçimi (varsayılan İstanbul).
2. Ana ekran: hero kart, kaynak çipi, kerahat/özel gün banner'ları, vakit listesi.
3. Tesbihat: rehberli akış veya serbest sayaç (medallion).
4. Kaza: 5 vakit borç takibi, geri al, geçmiş, borç hesaplama.
5. Kıble: sensörlü pusula veya Güneşle Kıble + harita.
6. Takvim ve Ayarlar: Vakitler üst barından açılır.
7. Telefon → Wear Data Layer sync (vakit + konum + kaynak + tema + kerahat + kaza sayıları).
8. Wear standalone: saat kendi GPS'i / son bilinen konum / İstanbul varsayılanı.
