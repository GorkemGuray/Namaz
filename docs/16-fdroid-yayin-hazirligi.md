# F-Droid Yayın Hazırlığı — Durum ve Plan

> Tarih: 30 Aralık 2026 · Güncel sürüm: 2.1.0 (v2.1.0 tag'i yayınlandı) · Lisans: GPLv3

Bu belge F-Droid (ana depo) yayını için mevcut durumu, engelleri ve yapılacak işleri özetler. F-Droid ana deposu için **henüz kod değişikliği (`fdroid` flavor) yapılmamıştır**; hazırlık tamamlananlar aşağıda ✅ ile işaretlidir.

## 1. Uygunluk Özeti

| Kriter | Durum | Not |
|--------|:-----:|-----|
| Açık kaynak lisans | ✅ | GPLv3 (`LICENSE` canonical metin + `NOTICE`) |
| Kaynak kodun tamamı açık | ✅ | GitHub: `GorkemGuray/Namaz` (app + wear + core + website) |
| Ücretli / reklam | ✅ | Reklam yok, ücret yok, hesap yok |
| İzinsiz ağ çağrısı | ✅ | Yalnızca Aladhan API + OpenStreetMap Nominatim + `namaz.gorkem.co/version.json` sürüm kontrolü |
| **Özgür olmayan bağımlılık** | ❌ | `play-services-location` (FusedLocation) ve `play-services-wearable` (Data Layer) Google Play Services'e bağlı |
| **Kendi kendini güncelleme** | ✅ | `UpdateDownloader` ve `REQUEST_INSTALL_PACKAGES` v2.0'da kaldırıldı; "İndir" GitHub Releases sayfasını tarayıcıda açar |
| MapLibre native `.so` | ⚠️ | MapLibre Compose AAR'ı prebuilt native kütüphane taşır; F-Droid tarayıcısı klonlanabilir kaynak doğrulaması isteyebilir |
| İmzalı release sürümü | ✅ | Kalıcı Upload Key + `release.yml` imzalı release APK/AAB üretir; `v2.1.0` GitHub Release'te yayınlandı |
| Sürüm etiketi | ✅ | `v2.1.0` (Phone `190` / Wear `191`) yayınlandı |
| Fastlane metadata | ✅ | `fastlane/metadata/android/{tr-TR,en-US}` — başlık, kısa/uzun açıklama, ikon, 4 telefon + 1 saat ekran görüntüsü, changelog |
| Gizlilik ilkesi | ✅ | `PRIVACY.md` + `website/privacy.html` + `website/en/privacy.html` (`namaz.gorkem.co/privacy`) |
| **`fdroid` flavor** | ❌ | GMS'siz konum + Wear'sız varyant henüz kodlanmadı (aşağıdaki plan) |

## 2. Teknik Engeller ve Çözüm Yolları

### 2.1 Google Play Services (en büyük engel)
F-Droid ana deposu **özgür olmayan bağımlılıkları** kabul etmez. Uygulamadaki GMS kullanımı:

- **Konum (telefon):** `app/.../di/LocationModule.kt`, `LocationTracker`, `LocationSyncWorker`, `WidgetMinuteReceiver`, `LocationPassiveReceiver` → `FusedLocationProviderClient`.
- **Wear (telefon ↔ saat):** `WearSyncManager`, `WearActionListenerService` (telefon) ve `WearDataLayerService`, `WearViewModel`, `WearQiblaViewModel` (saat) → `play-services-wearable` (Data Layer API / Node / Message / Capability).

**Önerilen yol — `fdroid` flavor'ı (fizibilite çalışması):**
1. `LocationProvider` arayüzü çıkarılır:
   - `gms` implementasyonu: mevcut FusedLocation (GitHub Releases sürümü).
   - `libre` implementasyonu: Android `LocationManager` (`PASSIVE_PROVIDER` / `NETWORK_PROVIDER` + `requestLocationUpdates`, 10 km eşiği ve 15 dk aralığı korunarak).
2. Wear senkronu F-Droid flavor'ında kapatılabilir:
   - Telefon uygulaması `fdroid` flavor'ında Wear modülü/servisleri olmadan derlenir (tek APK, saat senkronu ve Wear özellikleri yok).
   - Wear uygulaması ayrı bir F-Droid başvurusu olarak ya bırakılmaz ya da yalnızca Bluetooth/RFCOMM gibi GMS'siz bir protokole taşınır (büyük iş; v2 sonrası).
   - **Kullanıcıya dürüstlük:** F-Droid sürümünde Wear OS senkronu yoktur; tam deneyim GitHub Releases'te kalır.
3. `fdroid` flavor manifest'inde zaten bulunmayan `REQUEST_INSTALL_PACKAGES`/self-updater kapalı kalır; `UpdateChecker` yalnız sürüm notu/bağlantı gösterir.
4. MapLibre: F-Droid derleme sunucusu AAR içindeki native `.so` kütüphanelerini kabul ederse harita korunur; kabul edilmezse `fdroid` flavor'ında MapLibre yerine statik derece pusulası gösterilir (BuildConfig bayrağı).

### 2.2 F-Droid Metadata (Fastlane)
F-Droid, mağaza metnini uygulama deposundan okur. Gerekli yapı:

```
fastlane/metadata/android/
├── tr-TR/
│   ├── title.txt                 # "Namaz Vakitleri"
│   ├── short_description.txt     # ≤80 karakter
│   ├── full_description.txt
│   ├── video.txt                 # opsiyonel
│   └── images/phoneScreenshots/  # 1.png, 2.png, ... (min 2)
│       └── ... (wearScreenshots ayrı klasör)
└── en-US/
    └── ... aynı yapı
```

- Mevcut ekran görüntüleri: `website/app_screenshot_*.png`, `website/wear_screenshot_home.png` (gerekirse yeni fiziksel/emülatör çekimleri).
- F-Droid build tarifi **bu repoya değil** `fdroiddata` deposuna MR olarak girer; bu repoda yalnızca metadata ve sürüm tag'leri gerekir.

### 2.3 F-Droid Build Tarifi (taslak)
`fdroiddata` MR'ında `metadata/co.gorkem.namaz.yml` taslağı:

```yaml
Categories:
  - Religion
License: GPL-3.0-only
AuthorName: Görkem Güray
SourceCode: https://github.com/GorkemGuray/Namaz
IssueTracker: https://github.com/GorkemGuray/Namaz/issues
AutoName: Namaz Vakitleri

RepoType: git
Repo: https://github.com/GorkemGuray/Namaz.git

Builds:
  - versionName: 2.1.0
    versionCode: 190
    commit: v2.1.0
    subdir: app
    gradle:
      - fdroid
    prebuild: sed -i -e '/signingConfigs/,+6d' build.gradle.kts

AutoUpdateMode: Version
UpdateCheckMode: Tags
CurrentVersion: 2.1.0
CurrentVersionCode: 190
```

> Not: Yukarıdaki tarif taslaktır; `fdroid` flavor'ı ve imzalama düzeni netleşince güncellenmelidir. `prebuild` satırı gerçek Gradle yapısına göre doğrulanmalıdır. (Wear modülü de aynı paket adını taşıdığından F-Droid tarifinin `app` ve `wear` için ayrı ele alınması gerekir.)

## 3. Yapılacaklar Sırası

### Aşama 1 — Kod hazırlığı (F-Droid flavor)
- [ ] `LocationProvider` soyutlaması ve `libre` (LocationManager) implementasyonu
- [ ] `fdroid` product flavor'ı: Wear servisleri yok, `REQUEST_INSTALL_PACKAGES` zaten yok, güncelleme yönlendirmesi korunur
- [ ] MapLibre'nin flavor seçeneği (gerekirse statik pusulaya düşüş)
- [ ] F-Droid flavor için ayrı unit testler (`LocationProvider` seçimi, manifest izinleri)
- [x] Release imzalama düzeni (imzalı release, GitHub Secrets — v2.1.0 ile doğrulandı)

### Aşama 2 — Mağaza varlıkları
- [x] `fastlane/metadata/android/tr-TR` ve `en-US` (title, short/full description, ikon, 4 telefon + 1 saat ekran görüntüsü, changelog)
- [x] Gizlilik ilkesi sayfaları (`website/privacy.html` + `website/en/privacy.html`) ve README bağlantısı
- [x] Değişiklik günlüğü (`fastlane/.../changelogs/{versionCode}.txt` — 180, 190)
- [x] `PRIVACY.md`

### Aşama 3 — Yayın
- [x] Sürüm sürüm kontrolü: `v2.1.0` tag'i, CI imzalı APK/AAB, `version.json` (gh-pages)
- [ ] `fdroiddata` MR taslağı (buildserver denemesi için) — `fdroid` flavor öncesi hazır değil
- [ ] F-Droid ana deposu reddederse alternatif: **IzzyOnDroid** deposu (GMS bağımlılığına izin verir; `17`) veya libre flavor ile ana depo

## 4. Sonuç
- **Bugünkü tam sürüm:** GitHub Releases + Play Console (kapalı test) için hazır; GPLv3, açık kaynak, reklamsız. IzzyOnDroid başvurusu `17` içindeki adımlarla yapılabilir.
- **F-Droid ana deposu:** Teknik olarak mümkün ama `fdroid` flavor'ı (GMS'siz konum + Wear'sız + MapLibre fallback) gerekir. Bu, ayrı bir faz olarak planlanmalıdır.
