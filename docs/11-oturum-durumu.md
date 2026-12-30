# 11 — Oturum Durumu ve Devam Notları (Hafıza Ankacı)

> **Arşiv notu (30 Aralık 2026):** Bu doküman tarihsel planlama/analiz kaydıdır; güncel durum ve teknik ayrıntılar için `README.md`, `docs/00`–`docs/08` ve `docs/14`–`docs/18` dosyalarına bakın.


> Bu dosya context özetlenirse/oturum kesilirse kaldığımız yeri ve kuralları hatırlatmak için tutulur. İş bitince güncellenir.

## Güncel Durum — v2.0.0 (Aralık 2026)

> Detaylı v2 planı, tamamlananlar, bilinen sınırlamalar ve dosya haritası: **`docs/14-v2-plan-ve-ilerleme.md`**

- **Sürüm:** 2.0.0 (`app` + `wear` build.gradle fallback `versionName`/`versionCode` güncellendi; release CI etiketiyle override eder).
- **Alt navigasyon (4 sekme):** Vakitler · Tesbihat · Kaza · Kıble. Ayarlar Vakitler üst barındaki dişli ikonu, Takvim takvim ikonu ile açılır; alt bar sub-route'larda gizlenir; her ikisinde geri oku vardır.
- **Veri kaynağı:** Imsakiyem tamamen kaldırıldı. `0 = Aladhan (çevrimdışı Diyanet yedekli)`, `2 = Diyanet Çevrimdışı`; eski `1` okunurken `0`'a maplenir.
- **Offline motor:** `:core/offline/DiyanetOfflineEngine.kt` + `core/src/main/resources/diyanet_offline_db.json` (82 il / 973 ilçe, MIT). App ve Wear APK'ya paketlenir. Testler yeşil.
- **Kaza:** Yeni Kaza sekmesi, Room v8 `qada_history` defteri, geri al snackbar'ı, tek adımlı borç hesaplama, `QadaDebtCalculator`. 5 vakit (imsak, öğle, ikindi, akşam, yatsı).
- **Tesbihat:** Medallion sayaç (33 boncuk + tur yayı), serbest sayaçta tur sayımı; kısa/uzun rehberli akış korunur.
- **Tasarım:** "Zümrüt & Kâğıt" — yeni Emerald token'ları, Playfair Display başlıklar, pirinç süsleme (`OrnamentStar`), `SourceChipRow`.
- **Alarm/Bildirim:** Tam ekran `PrayerAlarmActivity` (kilit ekranı, Durdur/Ertele, pencere sonu kontrolü), bildirim aksiyonları, sürekli Chronometer bildirimi, iki yeni ayar anahtarı.
- **Wear:** Offline Diyanet, kaza ekranı + telefonla iki yönlü senkron (`/namaz_qada_data`, `/namaz_qada_action`), medallion/tur sayacı, güncel tema token'ları.
- **Doğrulama:** `./gradlew test`, `:app:assembleDebug`, `:wear:assembleDebug`, `:app:lintDebug`, `:wear:lintDebug` (0 error), `scripts/check_string_mirror.py` yeşil.
- **F8 Wear kaza kuyruğu:** `QadaPendingQueue` + `WearDataLayerService` `pending_qada_actions` kuyruğu ve otomatik flush; telefon batch payload parser. Birim testli; fiziksel/paired cihaz senkron doğrulaması kaldı.
- **F10 uyarı deneyimi:** Vakit başına uyarı modu (Varsayılan/Bildirim/Ezan/Sessiz), ikamet bildirimi ve namaz vaktinde sessize alma (AlarmManager + Rahatsız Etmeyin erişimi); Ayarlar'da yeni bölüm + E2E görünürlük kontrolü.
- **F11 hicri düzeltme:** `HijriDateAdjuster` (core) + `hijriOffsetDays` ayarı + Ayarlar'da Hicri takvim bölümü; hero hicri tarihi kaydırılıyor.
- **F12 widget ailesi:** Ana widget + Mini (1×1) + Günlük Liste sağlayıcıları, ortak güncelleme (tick/updater/geçiş alarmı), `WidgetFamilyTest`. Launcher'da ekleme fiziksel/emülatör manuel.
- **E2E test ortamı:** `scripts/e2e.sh` / `scripts/e2e_test.py` ile telefon+Wear emülatöründe 16 adımlık uçtan uca test (16/16 geçti); kılavuz `docs/15-test-ortami-ve-e2e.md`. Yeni: Veri Yedeği/Geri Yükleme (JSON + SAF), Güneşle Kıble kartı (`QiblaSolar`), kıble manuel konum/GPS timeout düzeltmesi, Sistem Sağlığı kartı, Alarmı Test Et, Wear Kaza komplikasyonu + `open_route=qada` deep link, artık yıl düzeltmesi.
- **Kaldığı yer / sonraki işler:** `docs/14` "Sonraki Agent İçin Notlar" bölümü (artık yıl motor sınırı, kaza sync kuyruğu, emülatör görsel doğrulama, opsiyonel kaza komplikasyonu).

## Güncel Durum
- Son yayın: **v1.3.7** (UI-1..UI-4 kod işleri; imzalı release, sha256, lint 0 error)
- Branch: `main`, uzak repo: `https://github.com/GorkemGuray/Namaz.git`
- Emülatörler mevcut (başlatılmadı): `Medium_Phone_API_36.1`, `Wear_OS_XL_Round`
- GitHub secrets tanımlı: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`, `RELEASE_REPO_TOKEN`
- Keystore repo dışında (temp): `/private/var/folders/n6/jm85vyzj3bd7vy3l5v2r8x9w0000gn/T/opencode/namaz-release.jks`
- Build komutları:
  - `./gradlew test`
  - `./gradlew :app:assembleRelease :wear:assembleRelease`
  - `./gradlew :app:lintDebug :wear:lintDebug` (şu an 0 error)
  - `python3 scripts/check_string_mirror.py`
- Yayın: `git tag -a vX.Y.Z -m "..." && git push origin main && git push origin vX.Y.Z` → `.github/workflows/release.yml` otomatik release + gh-pages.

## Tamamlanan Fazlar
- v1.3.0: veri/senkron/Wear/timezone düzeltmeleri
- v1.3.1: imzalı R8 release, SHA256 güncelleme, exact bildirim alarmları, gizlilik
- v1.3.2: Wear lokal hesap, bağımsız arka plan yenileme, özel zikir UI, özel gün alarmları
- v1.3.3: **Faz UI-1** — derin UI/UX incelemesi + kritik UX/izin/boş-hata/Qibla/Wear düzeltmeleri
- v1.3.4: **Faz UI-2** — ortak durum bileşenleri, Calendar/Home/Zikirmatik/Settings cilası, zikir persistence + onay/∞, tema semantics, Wear Tile click/semantics, komplikasyon lokalizasyonu, erişilebilirlik
- v1.3.5: **Faz UI-3** — Qada azaltma onayı + 44dp hedefler, tema mirror/nav bar tint, Qibla sensör lifecycle, Tesbihat Türkçe içerik notu
- v1.3.6: **Faz UI-4 kod işleri** — LocalPrayerContext wiring, Calendar gün detayı, Qada toplu sıfırlama, HomeUiState ölü kod silme, tema kontrast testi + Gün Batımı düzeltmesi
- v1.3.7: **UI-4 kapanış** — Settings Yardım bölümü, Wear tile padding/tipografi stilleri, Wear tema kontrast testi
- Detaylı bulgu ve plan: `docs/10-ui-ux-derin-inceleme-ve-plan.md`

## Kalan bakım/asset işleri (kod blokeri yok)
1. Tam Tesbihat EN çevirisi (şimdilik EN cihazlarda Türkçe içerik notu gösteriliyor) ve istenirse ek diller.
2. Compose screenshot/altyapı testleri ve website ekran görüntülerinin emülatörden (`Medium_Phone_API_36.1`, `Wear_OS_XL_Round`) yenilenmesi.
3. Wear dil tercihinin telefon uygulamasından saate taşınması.
4. Release pipeline notu: v1.3.7 push edildi; CI tamamlanınca release asset + version.json doğrulanmalı.

## UI-2 Tamamlananlar (v1.3.4)
- `ScreenStates.kt` ortak Error/Empty/Loading/StatusChip bileşenleri; Calendar'da kullanıldı.
- Calendar: Bugün butonu, retry/empty, ay değişiminde scroll, erişilebilir oklar.
- Home: dismissible bildirim açma kartı, top-level fade navigasyon geçişleri.
- Zikirmatik: DataStore persistence (mod/tesbihat/vakit/adım/sayaç/seçili zikir), silme/sıfırlama onay diyaloğu, `∞` hedefsiz gösterim, ring semantics.
- Settings: Hakkında + gizlilik özeti, tema seçici RadioButton semantics + seçili ikon açıklaması.
- QiblaCompass Canvas semantics; Wear Home ikon çift okuma düzeltmesi; Wear Qibla kompas semantics.
- Wear Tile click action (MainActivity) + semantics/contentDescription; komplikasyon preview’leri lokalize; `UPDATE_PERIOD_SECONDS` 600→1800.
- Lint 0 error, testler yeşil, TR/EN 309 string anahtarı eşleşiyor.

## Bilinen Kalan İşler (UI-2/3/4)
- Tesbihat içeriğinin tam İngilizce karşılığı veya açık “Türkçe içerik” etiketi.
- `LocalPrayerContext` ölü özelliği: ya bağlanmalı ya kaldırılmalı.
- Theme startup flash, nav bar icon tint.
- Wear tile gerçek preview görseli, komplikasyon preview’leri.
- Compose screenshot test altyapısı, website görsellerinin güncel UI’dan üretilmesi.
- Qada onay/undo, Calendar gün detayı, Settings alt sayfalar.

## Kurallar / Tercihler
- TDD benzeri ilerle: değişiklikten sonra `./gradlew test`, release build ve commit.
- Her görev commit ile biter; `git status` temiz bırakılır.
- Dokümanları (`docs/10`, `docs/11`) her düzeltme grubunda güncelle.
- Proje konvansiyonu: yorum satırı yazma (mevcut istisnalar hariç), 400 satır üstü yeni dosya açma.
- README/AGENTS/CI dosyalarındaki release APK adları `-app-release.apk` / `-wear-release.apk` olarak güncel.