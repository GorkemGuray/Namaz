# IzzyOnDroid Yayın Hazırlığı ve Başvuru Rehberi

> Tarih: 30 Aralık 2026 · Yayınlanan sürüm: v2.1.0 (Phone `190` / Wear `191`) · Paket: `co.gorkem.namaz`
> Kaynak: https://izzyondroid.org/docs/general/AppInclusionPolicy/ ve https://apt.izzysoft.de/fdroid/index/info

IzzyOnDroid, F-Droid istemcileriyle kullanılabilen üçüncü taraf bir depodur; APK'ları **geliştiricinin kendi imzasıyla**, tercihen GitHub/GitLab/Codeberg **Releases/tag** varlıklarından alır ve otomatik güncelleme tarar. F-Droid ana deposundan farklı olarak izin verdiği ölçüde GMS gibi bileşenleri tolere edebilir; ancak izleme/reklam kabul etmez.

## 1. Uygunluk Durumu

| Kriter | Durum | Not |
|--------|:-----:|-----|
| Açık kaynak lisans | ✅ | GPLv3 (`LICENSE` canonical metin + `NOTICE`) |
| Herkese açık kaynak repo | ✅ | GitHub: `GorkemGuray/Namaz` |
| Benzersiz paket adı | ✅ | `co.gorkem.namaz` (telefon + Wear aynı paket — Data Layer zorunluluğu) |
| Reklam / analitik / izleme | ✅ | Yok; hesap yok |
| Fastlane metadata | ✅ | `fastlane/metadata/android/{tr-TR,en-US}`: başlık, kısa/uzun açıklama, ikon, 4 telefon + 1 saat ekran görüntüsü, changelog (`180.txt`, `190.txt`) |
| **Release key ile imzalı APK** | ✅ | Kalıcı `namaz-release.jks` oluşturuldu, GitHub Secrets (`KEYSTORE_*`) yüklendi; `v2.1.0` imzalı APK/AAB üretti |
| **Debuggable olmayan release APK** | ✅ | `assembleRelease` R8 minify + release signing; imzalı APK gerçek cihazda doğrulandı |
| **Kendi kendini güncelleme** | ✅ | `UpdateDownloader` ve `REQUEST_INSTALL_PACKAGES` kaldırıldı; "İndir" butonu GitHub Releases sayfasını tarayıcıda açar |
| APK boyutu (30 MB yumuşak sınır) | ✅ | Release APK ~27 MB (release'te yalnız `arm64-v8a` + `armeabi-v7a` MapLibre native kütüphaneleri); Wear APK ~5.5 MB |
| APK'lar GitHub Releases'te | ✅ | `v2.1.0`: `Namaz-2.1.0-app-release.apk` (ve `.aab`), `Namaz-2.1.0-wear-release.apk` (ve `.aab`) |
| Proprietary bileşenler | ⚠️ | `play-services-location` + `play-services-wearable` (temel işlev: konum + Wear senkronu). İzleme yok. Politikaya göre "temel işlev için gerekliyse tolere edilebilir"; başvuruda açıkça belirtilmeli. GMS olmayan cihazlarda konum/Wear API'leri çalışmaz (NonFreeDep). |
| Başvuru durumu | ⏳ | Henüz IzzyOnDroid issue'su açılmadı; aşağıdaki adımlarla yapılabilir |

## 2. Yapılan Hazırlıklar

- **Fastlane metadata:** `fastlane/metadata/android/tr-TR` ve `en-US` altında title, short_description, full_description, `images/icon.png`, `images/phoneScreenshots/1..4.png`, `images/wearScreenshots/1.png`, `changelogs/180.txt` + `changelogs/190.txt`.
- **Self-updater kaldırıldı:** `UpdateDownloader.kt` silindi, `REQUEST_INSTALL_PACKAGES` manifest'ten çıkarıldı; güncelleme bildirimi GitHub Releases sayfasını tarayıcıda açar (IzzyOnDroid "self-updater" kuralına uyum).
- **Release ABI filtresi:** `fdroid`/Izzy APK'sı arm cihazlara yönelik (`arm64-v8a`, `armeabi-v7a`) — 52 MB → 27 MB.
- **Release imzalama yolu:** `release.yml` `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` secret'larını kullanır; kalıcı `namaz-release.jks` oluşturuldu ve `v2.1.0` imzalı release APK/AAB ile GitHub Release'e yüklendi.

## 3. Yayın Adımları

### 3.1 Release keystore (bir kez) — ✅ tamamlandı
```bash
keytool -genkeypair -v -keystore namaz-release.jks -alias namaz \
  -keyalg RSA -keysize 2048 -validity 10000
base64 -i namaz-release.jks | pbcopy   # GitHub → Settings → Secrets → KEYSTORE_BASE64
```
GitHub Secrets'a eklenenler: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
> Keystore'u yedekle; kaybolursa mevcut kurulumlar güncellenemez. Repoya asla commit'lenmez (`.gitignore`).

### 3.2 Sürüm tag'i — ✅ `v2.1.0` yayınlandı
```bash
git tag -a v2.1.0 -m "Namaz Vakitleri 2.1.0"
git push origin v2.1.0
```
Workflow `versionName=2.1.0` ve `base=19` → Phone `versionCode=190`, Wear `191` üretir; `Namaz-2.1.0-app-release.apk` / `.aab` ve `Namaz-2.1.0-wear-release.apk` / `.aab` GitHub Release'e yüklenir.
> Changelog dosya adı `fastlane/.../changelogs/190.txt` (Phone versionCode) ile eşleşmelidir; sonraki tag'lerde tag sayısına göre güncellenir.

### 3.3 IzzyOnDroid başvurusu
1. https://codeberg.org/IzzyOnDroid/repodata/issues adresinde **yeni uygulama ekleme** şablonuyla issue aç.
2. Verilecek bilgiler:
   - Uygulama: Namaz Vakitleri · paket `co.gorkem.namaz` · lisans GPL-3.0-only
   - Kaynak: https://github.com/GorkemGuray/Namaz
   - APK: GitHub Releases `Namaz-*-app-release.apk` (telefon)
   - Kısa açıklama + kategori (Religion / Prayer times)
   - **İzin gerekçeleri:** Konum (yaklaşık/kesin) — vakitler/kıble ve şehir/ilçe çözümleme (arka plan konum izni istenmez; 10 km eşiği uygulanır), bildirimler (vakit/ikamet/özel gün hatırlatıcıları), kesin alarm (vakit zamanlama), tam ekran intent (alarm), Rahatsız Etmeyin erişimi (isteğe bağlı namaz vaktinde sessize alma), önyükleme (boot sonrası alarmları yeniden kurma)
   - **Proprietary bileşen açıklaması:** `play-services-location` ve `play-services-wearable` temel işlev (konum + Wear OS senkronu) için; reklam/analitik/izleme yok
   - **Wear APK notu:** `Namaz-*-wear-release.apk` aynı paket adını taşır (Data Layer zorunluluğu). Depo listelemesi telefon APK'sı içindir; Wear APK'sı GitHub Releases'ten ADB/sideload ile kurulur.
3. Otomatik güncelleme: tag'li release'lerdeki APK'lar taranır; yeni tag atıldıkça güncellenir. İlk indekslemeye kadar 1-2 hafta sürebilir.

## 4. Riskler / Notlar
- **AI politikası:** IzzyOnDroid, üretken AI ile yazılmış/vibe-coded uygulamalara karşı katı bir politika uyguluyor; kodun insan tarafından denetlenmiş, bakımlı bir proje olduğunun şeffaf şekilde açıklanması gerekir. Ret riski vardır.
- **GMS zorunluluğu:** GrapheneOS/microG'siz cihazlarda FusedLocation ve Wear Data Layer çalışmayabilir; depo anti-feature olarak "NonFreeDep" işaretleyebilir. Kalıcı çözüm için `fdroid`/libre flavor (bkz. `docs/16`).
- **Wear APK dağıtımı:** IzzyOnDroid/F-Droid istemcileri saate kurulum yapamaz; Wear APK'sı GitHub Releases (ADB/sideload) veya ileride Play/Galaxy Store üzerinden dağıtılır.
- **İmza kararlılığı:** Bundan sonraki tüm sürümler aynı release keystore ile imzalanmalı; IzzyOnDroid imza değişiminde güncellemeyi reddeder.
