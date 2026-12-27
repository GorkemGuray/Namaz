# IzzyOnDroid Yayın Hazırlığı ve Başvuru Rehberi

> Tarih: 27 Aralık 2026 · Sürüm hedefi: v2.0.0 · Paket: `co.gorkem.namaz`
> Kaynak: https://izzyondroid.org/docs/general/AppInclusionPolicy/ ve https://apt.izzysoft.de/fdroid/index/info

IzzyOnDroid, F-Droid istemcileriyle kullanılabilen üçüncü taraf bir depodur; APK'ları **geliştiricinin kendi imzasıyla**, tercihen GitHub/GitLab/Codeberg **Releases/tag** varlıklarından alır ve otomatik güncelleme tarar. F-Droid ana deposundan farklı olarak izin verdiği ölçüde GMS gibi bileşenleri tolere edebilir; ancak izleme/reklam kabul etmez.

## 1. Uygunluk Durumu

| Kriter | Durum | Not |
|--------|:-----:|-----|
| Açık kaynak lisans | ✅ | GPLv3 (`LICENSE`) |
| Herkese açık kaynak repo | ✅ | GitHub: `GorkemGuray/Namaz` |
| Benzersiz paket adı | ✅ | `co.gorkem.namaz` (telefon + Wear aynı paket — Data Layer zorunluluğu) |
| Reklam / analitik / izleme | ✅ | Yok; hesap yok |
| Fastlane metadata | ✅ | `fastlane/metadata/android/{tr-TR,en-US}`: başlık, kısa/uzun açıklama, ikon, 4 telefon + 1 saat ekran görüntüsü, changelog |
| **Release key ile imzalı APK** | ⚠️ | Workflow hazır (`release.yml` + `KEYSTORE_*` secrets), ancak gerçek keystore ve secrets henüz oluşturulmadı |
| **Debuggable olmayan release APK** | ✅ | `assembleRelease` R8 minify + release signing; test keystore ile doğrulandı |
| **Kendi kendini güncelleme** | ✅ | `UpdateDownloader` ve `REQUEST_INSTALL_PACKAGES` kaldırıldı; "İndir" butonu GitHub Releases sayfasını tarayıcıda açar |
| APK boyutu (30 MB yumuşak sınır) | ✅ | Release APK 27 MB (release'te yalnız `arm64-v8a` + `armeabi-v7a` MapLibre native kütüphaneleri); Wear APK 5.4 MB |
| APK'lar GitHub Releases'te | ⚠️ | v2.0.0 tag'i ve ilk imzalı release atılmalı |
| Proprietary bileşenler | ⚠️ | `play-services-location` + `play-services-wearable` (temel işlev: arka plan konum + Wear senkronu). İzleme yok. Politikaya göre "temel işlev için gerekliyse tolere edilebilir"; başvuruda açıkça belirtilmeli. GMS olmayan cihazlarda konum/Wear API'leri çalışmaz (non-free dependency). |

## 2. Yapılan Hazırlıklar

- **Fastlane metadata:** `fastlane/metadata/android/tr-TR` ve `en-US` altında title, short_description, full_description, `images/icon.png`, `images/phoneScreenshots/1..4.png`, `images/wearScreenshots/1.png`, `changelogs/18.txt`.
- **Self-updater kaldırıldı:** `UpdateDownloader.kt` silindi, `REQUEST_INSTALL_PACKAGES` manifest'ten çıkarıldı; güncelleme bildirimi GitHub Releases sayfasını tarayıcıda açar (IzzyOnDroid "self-updater" kuralına uyum).
- **Release ABI filtresi:** `fdroid`/Izzy APK'sı arm cihazlara yönelik (`arm64-v8a`, `armeabi-v7a`) — 52 MB → 27 MB.
- **Release imzalama yolu:** `release.yml` `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` secret'larını kullanır; release build test keystore ile doğrulandı (APK imzalı, debug değil).

## 3. Yayın Adımları

### 3.1 Release keystore (bir kez)
```bash
keytool -genkeypair -v -keystore namaz-release.jks -alias namaz \
  -keyalg RSA -keysize 2048 -validity 10000
base64 -i namaz-release.jks | pbcopy   # GitHub → Settings → Secrets → KEYSTORE_BASE64
```
GitHub Secrets'a ekle: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
> Keystore'u yedekle; kaybolursa mevcut kurulumlar güncellenemez.

### 3.2 Sürüm tag'i
```bash
git tag -a v2.0.0 -m "Namaz Vakitleri 2.0.0"
git push origin v2.0.0
```
Workflow `versionName=2.0.0` ve `versionCode=<tag sayısı>` (mevcut 17 tag + yeni = 18) üretir; `Namaz-2.0.0-app-release.apk` ve `Namaz-2.0.0-wear-release.apk` GitHub Release'e yüklenir.
> Changelog dosya adı `fastlane/.../changelogs/18.txt` versionCode 18'e denk gelir; tag sayısı değişirse dosyayı yeniden adlandır.

### 3.3 IzzyOnDroid başvurusu
1. https://codeberg.org/IzzyOnDroid/repodata/issues adresinde **yeni uygulama ekleme** şablonuyla issue aç.
2. Verilecek bilgiler:
   - Uygulama: Namaz Vakitleri · paket `co.gorkem.namaz` · lisans GPL-3.0-only
   - Kaynak: https://github.com/GorkemGuray/Namaz
   - APK: GitHub Releases `Namaz-*-app-release.apk` (telefon)
   - Kısa açıklama + kategori (Religion / Prayer times)
   - **İzin gerekçeleri:** Konum + arka plan konum (vakitler/kıble, 10 km eşikli pasif takip), bildirimler (vakit hatırlatıcıları), kesin alarm (vakit zamanlama), Rahatsız Etmeyin erişimi (isteğe bağlı namaz vaktinde sessize alma)
   - **Proprietary bileşen açıklaması:** `play-services-location` ve `play-services-wearable` temel işlev (arka plan konum + Wear OS senkronu) için; reklam/analitik/izleme yok
   - **Wear APK notu:** `Namaz-*-wear-release.apk` aynı paket adını taşır (Data Layer zorunluluğu). Depo listelemesi telefon APK'sı içindir; Wear APK'sı GitHub Releases'ten ADB/sideload ile kurulur.
3. Otomatik güncelleme: tag'li release'lerdeki APK'lar taranır; yeni tag atıldıkça güncellenir. İlk indekslemeye kadar 1-2 hafta sürebilir.

## 4. Riskler / Notlar
- **AI politikası:** IzzyOnDroid, üretken AI ile yazılmış/vibe-coded uygulamalara karşı katı bir politika uyguluyor; kodun insan tarafından denetlenmiş, bakımlı bir proje olduğunun şeffaf şekilde açıklanması gerekir. Ret riski vardır.
- **GMS zorunluluğu:** GrapheneOS/microG'siz cihazlarda FusedLocation ve Wear Data Layer çalışmayabilir; depo anti-feature olarak "NonFreeDep" işaretleyebilir. Kalıcı çözüm için `fdroid`/libre flavor (bkz. `docs/16`).
- **Wear APK dağıtımı:** IzzyOnDroid/F-Droid istemcileri saate kurulum yapamaz; Wear APK'sı GitHub Releases (ADB/sideload) veya ileride Play/Galaxy Store üzerinden dağıtılır.
- **İmza kararlılığı:** Bundan sonraki tüm sürümler aynı release keystore ile imzalanmalı; IzzyOnDroid imza değişiminde güncellemeyi reddeder.
