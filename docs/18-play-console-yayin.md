# Google Play Console Yayın ve CI/CD Rehberi — Namaz Vakitleri 2.1.0

> Telefon + Wear OS aynı uygulama kaydı (paket: `co.gorkem.namaz`, aynı Upload Key).
> Son güncelleme: 30 Aralık 2026

## 1. Mevcut Yayın Durumu

- **Play Console hesabı:** Onaylı (kişisel hesap · satıcı hesabı değil · ücretsiz / reklamsız).
- **Uygulama paketi:** `co.gorkem.namaz` (Phone + Wear OS tek kayıt; Data Layer zorunluluğu).
- **Sürüm kodlama şeması:** `base = tag sayısı + 1` → Telefon `base * 10`, Wear OS `base * 10 + 1`.
  - v2.0.0: Telefon **`180`**, Wear OS **`181`** (manuel yükleme; `v2.0.0` tag'i yok).
  - v2.1.0 (18. tag → `base=19`): Telefon **`190`**, Wear OS **`191`** (`changelog 190.txt`).
- **Dahili test (Internal testing):** Telefon (`180`, kullanıcı indirme boyutu ~8.58 MB) ve Wear OS (`181`) yayında; `v2.1.0` tag'li release pipeline'ı `190/191` imzalı AAB'leri üretir ve `PLAY_SERVICE_ACCOUNT_JSON` tanımlıysa `internal` / `wear:internal` kanalına otomatik yükler.
- **Kapalı test (Closed testing - Alpha):** `180 (2.0.0)` 177 ülke ile Google Play incelemesinde (kişisel hesap için üretim öncesi 12 testçi / 14 gün kesintisiz opt-in şartı).

---

## 2. İmzalama ve Play App Signing

- **Upload Key:** `namaz-release.jks` (RSA 2048, geçerlilik: 2054, repo dışında güvenli yedekli; şifreler repoya asla yazılmaz).
  - **Alias:** `namaz`
  - **SHA-1:** `7E:FB:4D:04:6E:17:08:BC:27:84:28:CA:57:D1:83:6C:1B:94:90:07`
  - **SHA-256:** `5D:05:6B:BB:EE:CA:94:7F:25:2D:D5:3A:D9:E8:57:DD:B8:1D:A3:88:DC:6B:32:87:46:A5:5F:94:B5:C3:DE:D3`
- **Play App Signing:** Etkin. CI/CD AAB'leri Upload Key ile imzalar; Google Play son kullanıcı APK'larını kendi App Signing Key'iyle dağıtır.
- **Native debug sembolleri:** `app/build.gradle.kts` release bloğunda `ndk.debugSymbolLevel = "SYMBOL_TABLE"` tanımlı (MapLibre native sembol uyarısını giderir).
- **ABI stratejisi:**
  - Google Play AAB (`bundleRelease`): `-PallAbis=true` (tüm ABI'ler dahil; Play split delivery ile kullanıcıya yalnız gerekli ABI iner).
  - GitHub / IzzyOnDroid APK (`assembleRelease`): `arm64-v8a`, `armeabi-v7a` (27 MB; 30 MB sınırı altında).

---

## 3. Mağaza Girişi ve Politika Beyanları (Uygulanan Değerler)

| Bölüm | Seçim / Değer |
|-------|---------------|
| App name | `Namaz Vakitleri` / `Prayer Times` |
| Category | **Yaşam Tarzı (Lifestyle)** |
| Tags | Din / Takvim / Saat-Alarm / Yardımcı araçlar |
| Privacy Policy URL | `https://namaz.gorkem.co/privacy` |
| App access | Kısıtlama yok (hesap/giriş yok) |
| Ads | Hayır (reklam yok) |
| Content rating (IARC) | Everyone / PEGI 3 |
| Target audience | 13+ |
| **Data Safety** | Konum (Yaklaşık + Tam konum): Toplanıyor, aktarım sırasında şifreli (**Evet**), geçici işlenir (**Ephemeral: Evet**), isteğe bağlı (manuel şehir seçilebilir), amaç: yalnızca **Uygulama işlevselliği**. Hesap oluşturma yok, veri silme/MASA: Hayır. |
| **Tam ekran intent (`USE_FULL_SCREEN_INTENT`)** | Temel işlev: **Diğer** (yükleme sırasında önceden izin istenmez; inceleme risksiz geçer, Android 14+ kullanıcı isterse sistem ayarlarından açar). |
| **Kaldırılan hassas izinler** | `USE_EXACT_ALARM` (yalnızca `SCHEDULE_EXACT_ALARM` kullanılır), `ACCESS_BACKGROUND_LOCATION` (arka plan konum videosu/beyanı gerekmez), `REQUEST_INSTALL_PACKAGES` (güncelleme Play Store'da gizli; diğer kaynaklarda GitHub Releases açar). |
| **Wear OS Form Factor** | Aktif; standalone (`com.google.android.wearable.standalone=true`), ekran görüntüsü `fastlane/metadata/android/{tr-TR,en-US}/images/wearScreenshots/1.png`, gerçek Tile önizlemesi `wear/src/main/res/drawable-nodpi/tile_preview.png`. |

---

## 4. Otomatik CI/CD Sistemi (GitHub Actions → Google Play)

### 4.1 GitHub Secrets
| Secret | Amaç |
|--------|------|
| `KEYSTORE_BASE64` | Base64 kodlu `namaz-release.jks` (Upload Key) |
| `KEYSTORE_PASSWORD` | Keystore parolası |
| `KEY_ALIAS` | `namaz` |
| `KEY_PASSWORD` | Anahtar parolası |
| `PLAY_SERVICE_ACCOUNT_JSON` | Google Cloud Service Account JSON (`namaz-play-ci@namaz-play-ci.iam.gserviceaccount.com`, Play Console'da `Namaz Vakitleri` için Releases yetkili) |
| `CLOUDFLARE_API_TOKEN` *(opsiyonel)* | `namaz.gorkem.co` ve `version.json` otomatik Cloudflare Pages dağıtımı |
| `CLOUDFLARE_ACCOUNT_ID` *(opsiyonel)* | Cloudflare hesap kimliği |

### 4.2 Otomatik Sürüm Çıkışı (`.github/workflows/release.yml`)
Yeni sürüm yayınlamak için tek komut:
```bash
# Önce fastlane/metadata/android/{tr-TR,en-US}/changelogs/<N*10>.txt ekle
git tag -a v2.2.0 -m "Namaz Vakitleri 2.2.0"
git push origin v2.2.0
```
Pipeline sırayla şunları yapar:
1. `python3 scripts/check_string_mirror.py` ve `./gradlew test --no-daemon` doğrular.
2. İmzalı ARM APK'ları (`:app:assembleRelease :wear:assembleRelease`) ve tüm ABI'li AAB'leri (`:app:bundleRelease :wear:bundleRelease -PallAbis=true`) üretir (`Phone = tagCount * 10`, `Wear = tagCount * 10 + 1`).
3. 4 dosyayı GitHub Release'e yükler (`Namaz-<ver>-{app,wear}-release.{apk,aab}`).
4. Statik SEO sayfalarını ve `version.json`'ı `gh-pages`'e (ve secrets tanımlıysa Cloudflare Pages'e) yayınlar.
5. `PLAY_SERVICE_ACCOUNT_JSON` varsa `r0adkll/upload-google-play@v1` ile:
   - Phone AAB → `internal` (+ `app/.../mapping.txt` + `fastlane/metadata/android` changelog)
   - Wear AAB → `wear:internal` (+ `wear/.../mapping.txt` + `fastlane/metadata/android` changelog)

### 4.3 Manuel Kanal Seçmeli Deploy (`.github/workflows/play-deploy.yml`)
Tag atmadan doğrudan belirli bir Play kanalına göndermek için:
- GitHub → **Actions → Google Play Manual Deploy → Run workflow**
- Seçenekler: `track` (`internal` / `alpha` / `beta` / `production`), `deploy_phone`, `deploy_wear`, opsiyonel `version_name` ve `base_version_code`.

---

## 5. Kalan Yayın Takibi
- [x] Release keystore oluşturuldu ve GitHub Secrets eklendi
- [x] R8/ProGuard doğrulandı (`DistrictDb`, `AppBackup`, `VersionInfo` keep + Pixel 9 Pro gerçek cihaz testi)
- [x] Play Console uygulama kaydı, mağaza görselleri, Data Safety, IARC, Tam ekran intent tamamlandı
- [x] Dahili test: Phone (`180`) + Wear OS (`181`) yayında
- [x] Kapalı test (Alpha): `180` incelemeye gönderildi
- [x] Google Play CI/CD (`release.yml` + `play-deploy.yml` + `PLAY_SERVICE_ACCOUNT_JSON`) kuruldu
- [x] İlk tag'li release `v2.1.0` (29 Aralık 2026): GitHub Release'te imzalı `Namaz-2.1.0-{app,wear}-release.{apk,aab}`; Phone `190` / Wear `191`
- [ ] Kapalı test (Alpha) inceleme onayı → 12 testçi ile 14 gün kesintisiz opt-in → **Production** başvurusu
- [ ] IzzyOnDroid başvurusu (`docs/17-izzyondroid-yayin.md`)
