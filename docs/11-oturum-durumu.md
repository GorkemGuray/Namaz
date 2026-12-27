# 11 — Oturum Durumu ve Devam Notları (Hafıza Ankacı)

> Bu dosya context özetlenirse/oturum kesilirse kaldığımız yeri ve kuralları hatırlatmak için tutulur. İş bitince güncellenir.

## Güncel Durum
- Son yayın: **v1.3.4** (UI-1 + UI-2 düzeltmeleri; imzalı release, sha256, lint 0 error)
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
- Detaylı bulgu ve plan: `docs/10-ui-ux-derin-inceleme-ve-plan.md`

## Şimdi: Faz UI-3 (sıradaki)
Öncelikler:
1. Tesbihat içeriği için tam EN çeviri veya açıkça “Türkçe içerik” etiketi; kalan hardcoded UI string taraması + CI gate.
2. `LocalPrayerContext` / PrayerTints ölü özelliğini bağlama veya temizleme; tema startup flash ve nav bar icon tint.
3. Qada onay/undo + reset, Calendar gün detayı, Settings alt sayfalar / yardım / gizlilik detayı.
4. Qibla sensör yaşam döngüsü (arka planda durdurma), kalibrasyon rehberi.
5. Compose screenshot/altyapı testleri, font scale ve 11 tema kontrast kontrolleri.
6. Faz UI-4: Website screenshot güncellemesi (emülatör `Medium_Phone_API_36.1`, `Wear_OS_XL_Round`), Wear tile Tiles Material görsel cilası, Wear dil senkronizasyonu.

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
