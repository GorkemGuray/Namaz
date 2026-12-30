<div align="center">
  <img src="website/app_icon.png" width="128" height="128" alt="Namaz Vakitleri uygulama ikonu"/>
  <h1>Namaz Vakitleri</h1>
  <p><b>Android &amp; Wear OS için konum bazlı namaz vakitleri, kaza takibi, tesbihat ve kıble uygulaması</b></p>
  <p>Jetpack Compose · Clean Architecture · MVVM · GPLv3</p>

  [![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-%237F52FF?logo=kotlin)](https://kotlinlang.org)
  [![Compose](https://img.shields.io/badge/Compose%20BOM-2026.05-%234285F4?logo=jetpackcompose)](https://developer.android.com/compose)
  [![AGP](https://img.shields.io/badge/AGP-9.4.0-%233DDC84?logo=android)](https://developer.android.com/build)
  [![API](https://img.shields.io/badge/minSdk-24%20|%20targetSdk-36-brightgreen)](https://developer.android.com/tools/releases/platforms)
  [![Release](https://img.shields.io/github/v/release/GorkemGuray/Namaz)](https://github.com/GorkemGuray/Namaz/releases/latest)
  [![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
  [![Tests](https://img.shields.io/badge/tests-50%20files%20passing-success)](docs/05-test-ve-kalite.md)
</div>

---

## 📥 İndir

Hazır APK'lar her sürümde GitHub Actions tarafından derlenip yayınlanır:

- 📱 **Telefon:** [`Namaz-{sürüm}-app-release.apk`](https://github.com/GorkemGuray/Namaz/releases/latest)
- ⌚ **Akıllı saat:** [`Namaz-{sürüm}-wear-release.apk`](https://github.com/GorkemGuray/Namaz/releases/latest)

Uygulama içi güncelleme kontrolü yeni sürümü haber verir: ana ekrandaki banner veya **Ayarlar → Güncellemeleri Kontrol Et**.

> **Minimum gereksinim:** Android 7.0 (API 24+) telefon · Wear OS 4.0 (API 30+) saat.
> **IzzyOnDroid:** Başvuru hazırlığı tamamlandı; rehber [`docs/17-izzyondroid-yayin.md`](docs/17-izzyondroid-yayin.md). F-Droid ana deposu analizi için [`docs/16`](docs/16-fdroid-yayin-hazirligi.md). Gizlilik: [`PRIVACY.md`](PRIVACY.md) · yayında: https://namaz.gorkem.co/privacy.html · Play Console rehberi: [`docs/18`](docs/18-play-console-yayin.md).

---

## ✨ Özellikler

### 🕌 Namaz Vakitleri — İki Veri Kaynağı
| # | Kaynak | Kapsam | İnternet |
|---|--------|--------|:---:|
| 1 | **Aladhan API** *(varsayılan)* | Dünya geneli; internet yoksa çevrimdışı Diyanet motoruna düşer | ✓ |
| 2 | **Diyanet Çevrimdışı** | 82 il / 973 ilçe — cihaz içi Diyanet uyumlu motor (MIT portu) | ✗ |

- Aylık vakitler Room'da önbelleklenir; ay değişiminde otomatik yenilenir.
- Türkçe karakter / büyük-küçük harf duyarlı arama (`kırklareli`, `üsküdar`, `kadıköy`).
- **Kerahat vakitleri** (Güneş doğuşu +45 dk, Öğle −45 dk, Akşam −45 dk) hesaplanıp ana ekranda ve widget'ta gösterilir.

<p align="center">
  <img src="website/app_screenshot_home.png" width="230" alt="Ana ekran"/>
  <img src="website/app_screenshot_calendar.png" width="230" alt="Aylık takvim"/>
  <img src="website/app_screenshot_qibla.png" width="230" alt="Kıble pusulası"/>
  <img src="website/app_screenshot_zikirmatik.png" width="230" alt="Zikirmatik"/>
</p>

### 🧭 Navigasyon ve Tasarım
- **4 sekmeli alt navigasyon:** Vakitler · Tesbihat · Kaza · Kıble.
- **Ayarlar** ve **Takvim**, Vakitler üst barındaki ikonlardan açılan alt ekranlardır.
- **"Zümrüt & Kâğıt"** tasarım dili: zümrüt, kâğıt ve pirinç paleti; Playfair Display başlıklar.
- **11 tema:** Emerald Oasis (varsayılan), Sapphire Night, Amber Sands, Monochrome Platinum, Yumuşak Aydınlık, Tam Aydınlık, Saman Kâğıdı, Karanlık, Galaksi, Gün Batımı, Amber Gece. Sistem dinamik renkleri (Monet) devre dışıdır.
- **TR / EN** tam çeviri (470 string anahtarı mirror denetimli).
- **İlk kurulum (onboarding)** akışı ve yumuşak sayfa geçiş animasyonları.

### 🕋 Kıble
- **Gerçek manyetometre pusulası:** sin/cos tabanlı azimuth smoothing, 360°→0° sarmalama sorunu yok; histerezisli hizalanma (≤4° gir, ≥6.5° çık), ±5°'de titreşim + glow.
- **Güneşle Kıble:** güneş azimutu/yüksekliği ve gölge yönünden kıbleye göre dönüş açısı; manyetometresiz cihazda gündüz/gece kartı, pusulada çapraz kontrol satırı.
- **MapLibre harita:** Kabe'ye zümrüt Great Circle hattı.
- Manuel şehir seçiliyken GPS beklenmez; GPS için 4 sn timeout.

### 📿 Tesbihat, Kaza ve İbadet Takibi
- **Namaz Tesbihatı:** Diyanet rehberine uygun kısa ve uzun akış; Arapça, okunuş ve anlam.
- **Serbest Sayaç:** Hedefli (33/99/100/1000) veya sınırsız; 33 boncuklu medallion halka, "Tur N", haptik geri bildirim.
- **Kaza merkezi:** Ayrı Kaza sekmesi; 5 vakit (İmsak, Öğle, İkindi, Akşam, Yatsı — Güneş hariç), +/- sayacı, geri al, geçmiş kaydı, "Kaç yıldır?" borç hesaplama.
- **İkamet sayacı:** Ayarlar'dan açılır, 5/10/15/20 dk; Vakitler hero'sunda `Öğle • İkamet: 13:28`.
- **Hicri takvim düzeltmesi:** Ayarlar'dan ±3 gün kaydırma; hicri günün akşam ezanıyla ilerlemesi (varsayılan açık, kapatılabilir); ay/yıl sınırı doğru hesaplanır.
- **Ramazan modu:** Hicri 9. ayda sahur/iftar çift sayacı.
- **Cuma/kandil:** Sabah 09:00 bildirimi + ana ekranda banner.

### 🔔 Alarm, Bildirim ve Rahatsız Etmeyin
- **Tam ekran alarm:** Kilit ekranı üzerinde açılır; Durdur / Ertele (vakit bitimine 15 dk kala Ertele yok).
- **Vakit başına uyarı modu:** Varsayılan / Bildirim / Ezan / Sessiz. "Ezan" global ses kapalı olsa bile ses çalar.
- **Ezan sesi:** CC0 kayıt, ilk 10 saniyede kademeli yükselme; "Sesi Dene".
- **İkamet bildirimi:** İkamet saati geldiğinde ayrı bildirim.
- **Namaz vaktinde sessize alma:** Vakit öncesi (0/5/10 dk) ve süre (15/20/30/45 dk) seçilir; Rahatsız Etmeyin erişimi ile alarm penceresi başlar/önceki durum geri yüklenir.
- **Sürekli Chronometer bildirimi** (isteğe bağlı) ve **özel gün bildirimleri**.

### 📱 Widget Ailesi
| Widget | Boyut | İçerik |
|--------|-------|--------|
| **Ana widget** | 2×2+ | Sıradaki vakit, saat, native Chronometer, hicri tarih, kerahat modu; otomatik/kompakt/geniş + ayar ekranı |
| **Mini** | 1×1 | Sıradaki vakit, saat, kalan süre, şehir, hicri tarih, kerahat rozeti |
| **Günlük Liste** | 4×4 | Şehir, sıradaki vakit ve günün 6 vakti; sıradaki satır vurgulu |

- Geri sayım **native `Chronometer`** ile Launcher/SystemUI tarafından işletilir; uygulama uyurken %0 CPU / %0 wake lock.
- Dakikalık güncelleme, vakit geçişi alarmı ve reboot sonrası yeniden kurulum.

### 💾 Veri Yedeği
- **Ayarlar → Veri Yedeği**: JSON dışa/içe aktarma (SAF dosya seçici, schema v1).
- Kapsam: ayarlar (tema, dil, bildirimler, veri kaynağı, konum, ikamet, uyarı modları, sessize alma, hicri düzeltme ve akşamla gün değişimi) + kaza sayaçları + zikirler.
- Geri yüklemede onay diyaloğu ve özet; kaza geçmişi temizlenir; eski v1 yedeklerle geriye dönük uyumludur.

### ⌚ Wear OS
- **Senkron:** Vakit, konum, tema, dil, kaza sayıları Data Layer API ile iletilir; **işlem kimliği + telefon tarafı dedupe** ile tekrar güvenli kaza kuyruğu, bağlantı gelince otomatik gönderim.
- **Bağımsız mod:** Telefon yoksa saat kendi GPS'i ve seçili veri kaynağıyla çalışır.
- **Ekranlar:** 2×3 vakit ızgarası, Kıble, Zikirmatik (medallion), Kaza (`open_route=qada` deep link desteği), kerahat banner'ı.
- **Tile + komplikasyonlar:** Vakit, geri sayım ve hicri tarih komplikasyonları; telefonla senkron.
- **Kaza senkronu:** Saatte yapılan +/- işlemleri telefon yokken kuyruğa alınır, bağlantı gelince tekrar güvenli biçimde telefona iletilir.

### 🔋 Konum ve Pil Dostu Arka Plan
- **Pasif dinleyici:** 10 km yer değişimi / 15 dk aralık; yalnızca anlamlı hareketlerde uyanır (arka plan konum izniyle).
- **Dakikalık widget tick'i:** Önbellekteki `lastLocation` okunur (~0 pil); önbellek boşsa 5 dk backoff'lu dengeli güç isteği.
- **12 saatlik periyodik worker:** Pil düşük değilse çalışır; 10 km altında ağ isteği yapılmaz.
- **Uyarı:** Manuel şehir seçiliyse otomatik konum takibi durur; sahayı takip için "Konumumu Kullan" modu açık ve arka plan konum izni verilmiş olmalıdır.

### 💻 Teknik Kalite
- **50 test dosyası / 335 test** (app 33, wear 13, core 4) — TDD yaklaşımı, `./gradlew test`.
- **Dağıtım:** GitHub Releases (imzalı release APK'lar), Fastlane metadata (`fastlane/metadata/android/{tr-TR,en-US}`), IzzyOnDroid başvuru paketi; uygulama içi güncelleme tarayıcıda Releases sayfasını açar (kendi kendine APK kurmaz).
- **E2E emülatör testi:** 16 adım (telefon 11 + Wear 5) — `scripts/e2e.sh`, kılavuz [`docs/15`](docs/15-test-ortami-ve-e2e.md).
- **Lint kapısı:** `:app:lintDebug :wear:lintDebug` 0 error; string mirror denetimi (`scripts/check_string_mirror.py`).
- **Clean Architecture:** `:app` (Android + Compose), `:wear` (Wear OS), `:core` (saf JVM: kıble, güneş, hicri, Diyanet motoru, API/sabitler).
- **Veritabanı:** Room v8 (`prayer_time`, `zikir`, `qada_prayer`, `qada_history`), DataStore Preferences.

<p align="center">
  <img src="website/wear_screenshot_home.png" width="200" alt="Wear OS ana ekran"/>
</p>

---

## 🛠️ Kurulum ve Derleme

```bash
# Gereksinim: JDK 11+ (CI JDK 17 kullanır), Android SDK 36
git clone https://github.com/GorkemGuray/Namaz.git
cd Namaz

./gradlew assembleDebug        # Mobil + Wear OS + core
./gradlew :app:assembleDebug   # Sadece mobil
./gradlew :wear:assembleDebug  # Sadece Wear OS
./gradlew test                 # Tüm birim testleri
./gradlew :app:lintDebug :wear:lintDebug
python3 scripts/check_string_mirror.py
```

Emülatör E2E testi:

```bash
scripts/e2e.sh                 # Derle + emülatörleri başlat + kur + 16 adım
SKIP_BUILD=1 scripts/e2e.sh    # Mevcut APK'ları kullan
scripts/e2e.sh --skip-wear     # Sadece telefon (11 adım)
```

Ayrıntılı test kılavuzu ve fiziksel cihaz kontrol listesi: [`docs/15-test-ortami-ve-e2e.md`](docs/15-test-ortami-ve-e2e.md).

---

## 📐 Mimari

```
Namaz/
├── app/     Mobil uygulama (Jetpack Compose + Hilt + Room + Glance + MapLibre)
├── wear/    Wear OS uygulaması (Wear Compose + Tile + Complication)
├── core/    Saf JVM paylaşılan modül (Diyanet offline motoru, kıble/güneş/hicri, API DTO)
├── website/ Tanıtım sitesi + statik SEO şehir sayfaları (GitHub Pages)
├── scripts/ E2E test altyapısı ve string mirror denetimi
└── docs/    Mimari, veri akışı, test, roadmap ve oturum notları
```

```
┌─────────────────────────────────────┐
│  UI Layer (Compose)                 │  ui/screens, ui/components, ui/theme
│  ViewModel + UiState                │  ui/state, screens/*ViewModel
├─────────────────────────────────────┤
│  Domain Layer                       │  usecase (Iqamah, PrayerAlert, Backup,
│  Repository interfaces + Models     │  QiblaSolar, GetPrayerDashboard...)
├─────────────────────────────────────┤
│  Data Layer                         │  repository impl, Room, DataStore, Remote
├─────────────────────────────────────┤
│  Services / DI / Util               │  workers, alarms, widget, Wear sync
└─────────────────────────────────────┘
```

| Bileşen | Teknoloji |
|---------|-----------|
| UI | Jetpack Compose, Material 3, Wear Compose, Glance 1.1 |
| DI | Hilt 2.59.2 |
| Network | Retrofit 2.11, OkHttp 4.12, Gson 2.14 |
| Async | Coroutines 1.11, Flow |
| Yerel veri | Room 2.8.4 (v8), DataStore 1.2.1 |
| Arka plan | WorkManager 2.11.2, AlarmManager (exact-alarm fallback'li) |
| Konum | FusedLocationProviderClient 21.3 |
| Saat | Wear Compose Material 3 1.6, Horologist 0.7.15, play-services-wearable 20.0.1 |
| Harita | MapLibre Compose 0.12.1 |
| CI/CD | GitHub Actions: release (tag → APK + Release), website, string mirror |

Detaylar: [`docs/README.md`](docs/README.md) — mimari, veri kaynakları, arka plan/widget/bildirim zinciri, Wear protokolü, test envanteri, v2.0 ilerleme kaydı (`docs/14`) ve test ortamı (`docs/15`).

---

## 🤝 Katkıda Bulunma

1. Fork + branch (`feat/kisa-aciklama`).
2. TDD: önce/yanda test yazın; `./gradlew test` yeşil olmalı.
3. `./gradlew :app:lintDebug :wear:lintDebug` ve `python3 scripts/check_string_mirror.py` geçmeli.
4. Her görev tek commit ile biter, `git status` temiz bırakılır.
5. Yorum satırı proje konvansiyonu olarak kullanılmaz; yeni stringler `values/strings.xml` + `values-en/strings.xml` olarak eklenir.
6. Pull request açın. Güvenlik açığı bildirimi için [`SECURITY.md`](SECURITY.md) akışını kullanın; gizlilik için [`PRIVACY.md`](PRIVACY.md).

## 📄 Lisans

Bu proje **GNU General Public License v3.0 (GPLv3)** ile lisanslanmıştır — bkz. [LICENSE](LICENSE).

Özetle: kullanabilir, değiştirebilir ve dağıtabilirsiniz; dağıttığınız her türev çalışmanın kaynak kodu da GPLv3 olarak açık olmalıdır.

Çevrimdışı Diyanet motoru, MIT lisanslı [zencefilefendi](https://github.com/zencefilefendi) veri/motor portundan türetilmiştir; üçüncü taraf atıfları [`NOTICE`](NOTICE) dosyasında, lisans geçmişi [`docs/14-v2-plan-ve-ilerleme.md`](docs/14-v2-plan-ve-ilerleme.md) içinde tutulur.

## 🌐 Tanıtım Sitesi

[`website/`](website/) — GitHub Pages: her şehir için statik SEO sayfaları (hibrit prerendering) + canlı vakit sorgulama. Detay: [`docs/06-website-seo-cicd.md`](docs/06-website-seo-cicd.md).
