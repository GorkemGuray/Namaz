# F-Droid Yayın Hazırlığı — Durum ve Plan

> Tarih: 27 Aralık 2026 · Sürüm: 2.0.0 · Lisans: GPLv3

Bu belge F-Droid (ana depo) yayını için mevcut durumu, engelleri ve yapılacak işleri özetler.

## 1. Uygunluk Özeti

| Kriter | Durum | Not |
|--------|:-----:|-----|
| Açık kaynak lisans | ✅ | GPLv3 (`LICENSE`) |
| Kaynak kodun tamamı açık | ✅ | GitHub: `GorkemGuray/Namaz` (app + wear + core + website) |
| Ücretli / reklam | ✅ | Reklam yok, ücret yok, hesap yok |
| İzinsiz ağ çağrısı | ✅ | Yalnızca Aladhan API + OpenStreetMap Nominatim + GitHub sürüm kontrolü |
| **Özgür olmayan bağımlılık** | ❌ | `play-services-location` (FusedLocation) ve `play-services-wearable` (Data Layer) Google Play Services'e bağlı |
| **Kendi kendini güncelleme** | ❌ | `REQUEST_INSTALL_PACKAGES` + `UpdateDownloader` APK indirip kurucu açar; F-Droid depolama ilkeleriyle çelişir |
| MapLibre native `.so` | ⚠️ | MapLibre Compose Maven AAR'ı prebuilt native kütüphane taşır; F-Droid tarayıcısı klonlanabilir kaynak doğrulaması isteyebilir |
| İmzalı release sürümü | ⚠️ | Release workflow şu an debug APK üretiyor (keystore/secret yok) |
| Sürüm etiketi | ⚠️ | F-Droid sürüm izlemesi için hedef `v2.0.0` tag'i atılmalı |
| Fastlane metadata | ❌ | `fastlane/metadata/android/{tr-TR,en-US}/...` henüz yok |
| Gizlilik ilkesi | ❌ | F-Droid için zorunlu değil ama Play/mağaza kalitesi için eklenmeli |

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
3. `fdroid` flavor manifest'inden `REQUEST_INSTALL_PACKAGES` kaldırılır ve `UpdateChecker`/`UpdateDownloader` gizlenir (veya flavor'da devre dışı bırakılır).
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
  - versionName: 2.0.0
    versionCode: 200
    commit: v2.0.0
    subdir: app
    gradle:
      - fdroid
    prebuild: sed -i -e '/signingConfigs/,+6d' build.gradle.kts

AutoUpdateMode: Version
UpdateCheckMode: Tags
CurrentVersion: 2.0.0
CurrentVersionCode: 200
```

> Not: Yukarıdaki tarif `fdroid` flavor'ı ve imzalama düzeni netleşince güncellenmeli; `prebuild` satırı gerçek Gradle yapısına göre doğrulanmalı.

## 3. Yapılacaklar Sırası

### Aşama 1 — Kod hazırlığı (F-Droid flavor)
- [ ] `LocationProvider` soyutlaması ve `libre` (LocationManager) implementasyonu
- [ ] `fdroid` product flavor'ı: Wear servisleri yok, self-updater yok, `REQUEST_INSTALL_PACKAGES` yok
- [ ] MapLibre'nin flavor seçeneği (gerekirse statik pusulaya düşüş)
- [ ] F-Droid flavor için ayrı unit testler (`LocationProvider` seçimi, manifest izinleri)
- [ ] Release imzalama düzeni (debug değil, `signingConfig` ve GitHub Secrets)

### Aşama 2 — Mağaza varlıkları
- [ ] `fastlane/metadata/android/tr-TR` ve `en-US` (title, short/full description, 4+ telefon, 2+ saat ekran görüntüsü)
- [ ] Gizlilik ilkesi sayfası (`website/gizlilik.html` + EN) ve README bağlantısı
- [ ] Değişiklik günlüğü (`fastlane/.../changelogs/{versionCode}.txt`)

### Aşama 3 — Yayın
- [ ] Sürüm sürüm kontrolü: `v2.0.0` tag'i, CI imzalı APK, `version.json`
- [ ] `fdroiddata` MR taslağı (buildserver denemesi için)
- [ ] F-Droid ana deposu reddederse alternatif: **IzzyOnDroid** deposu (GMS bağımlılığına izin verir) veya libre flavor ile ana depo

## 4. Sonuç
- **Bugünkü tam sürüm:** GitHub Releases + (planlanan) IzzyOnDroid için hazır; GPLv3, açık kaynak, reklamsız.
- **F-Droid ana deposu:** Teknik olarak mümkün ama `fdroid` flavor'ı (GMS'siz konum + Wear'sız) ve self-updater'ın kapatılması gerekli. Bu, ayrı bir faz (~F13) olarak planlanmalı.
