# Namaz Vakitleri — Dokümantasyon İndeksi

> Son güncelleme: 30 Aralık 2026 · Güncel sürüm: **v2.1.0** (Telefon `190` / Wear `191`)
> Doğrulanan durum: `./gradlew test` yeşil (50 test dosyası, 335 `@Test`), `scripts/check_string_mirror.py` yeşil (470 anahtar × TR/EN).
> Proje kökü: depo kökü (`README.md` yanındaki `docs/` klasörü).

Bu klasör mimari, veri akışı, arka plan servisleri, Wear OS, test, yayın ve web sitesi bilgilerini tek bir tutarlı dokümantasyon setinde toplar. Tek doğruluk kaynağı her zaman koddur; doküman ile kod çelişirse kod esastır ve doküman aynı commit içinde güncellenmelidir.

## Güncel Dokümanlar (Aralık 2026)

| Dosya | İçerik |
|-------|--------|
| [`00-genel-bakis.md`](00-genel-bakis.md) | Ürün tanımı, özellik özeti, konfigürasyon, kurulum ve uçtan uca akış |
| [`01-mimari-ve-moduller.md`](01-mimari-ve-moduller.md) | Clean Architecture katmanları, `app`/`wear`/`core` envanteri, Room v8, DataStore, DI, servisler, manifest |
| [`02-veri-kaynaklari-ve-akisi.md`](02-veri-kaynaklari-ve-akisi.md) | İki veri kaynağı (Aladhan + çevrimdışı Diyanet), cache, fallback, şehir arama, güncelleme endpoint'i |
| [`03-arka-plan-konum-widget-bildirim.md`](03-arka-plan-konum-widget-bildirim.md) | Konum yolları, widget ailesi ve güncelleme zinciri, bildirim/alarm/sessize alma |
| [`04-wear-os.md`](04-wear-os.md) | Wear OS ekranları, Data Layer protokolü, kaza kuyruğu, standalone mod, Tile ve 3 komplikasyon |
| [`05-test-ve-kalite.md`](05-test-ve-kalite.md) | TDD kuralı, 50 dosyalık test envanteri, komutlar, lint/string mirror, E2E |
| [`06-website-seo-cicd.md`](06-website-seo-cicd.md) | `website/` yapısı, SEO, statik sayfa üretimi, GitHub Actions iş akışları |
| [`07-gelistirme-plani-roadmap.md`](07-gelistirme-plani-roadmap.md) | Tamamlanan fazlar (T-200 → v2.1.0) ve kısa vadeli aday işler |
| [`08-bilinen-sorunlar-tech-debt.md`](08-bilinen-sorunlar-tech-debt.md) | Bilinen sınırlamalar, kalan doğrulamalar ve teknik borç |
| [`14-v2-plan-ve-ilerleme.md`](14-v2-plan-ve-ilerleme.md) | v2.0/v2.1 sürüm ilerleme kaydı (F0–F19, v2.1.0 notları ve bilinen sınırlamalar) |
| [`15-test-ortami-ve-e2e.md`](15-test-ortami-ve-e2e.md) | Emülatör E2E test ortamı, 16 adımlık senaryo, manuel kontrol listesi, fiziksel test notları |
| [`16-fdroid-yayin-hazirligi.md`](16-fdroid-yayin-hazirligi.md) | F-Droid ana deposu uygunluk analizi ve `fdroid` flavor planı |
| [`17-izzyondroid-yayin.md`](17-izzyondroid-yayin.md) | IzzyOnDroid uygunluk durumu ve başvuru adımları |
| [`18-play-console-yayin.md`](18-play-console-yayin.md) | Google Play Console kaydı, veri güvenliği, imzalama ve otomatik Play dağıtımı |

## Arşiv / Tarihsel Dokümanlar

Aşağıdaki dosyalar karar ve planlama geçmişini korur; güncel durum tarif etmezler. Başlarında arşiv notu bulunur.

- [`09-icra-plani-ve-kontrol.md`](09-icra-plani-ve-kontrol.md) — T-200 → T-234 icra planı (tamamlandı)
- [`10-ui-ux-derin-inceleme-ve-plan.md`](10-ui-ux-derin-inceleme-ve-plan.md) — UI/UX incelemesi ve UI-1..4 planı
- [`11-oturum-durumu.md`](11-oturum-durumu.md) — v2.0 oturum hafıza notu
- [`12-rakip-analizi-ve-yol-haritasi.md`](12-rakip-analizi-ve-yol-haritasi.md) — rakip uygulama analizi
- [`13-odakli-karsilastirma-ve-ozgun-tasarim-plani.md`](13-odakli-karsilastirma-ve-ozgun-tasarim-plani.md) — odaklı ürün/tasarım kararları
- [`archive/CI-CD-PLAN.md`](archive/CI-CD-PLAN.md) — eski CI/CD planı (güncel akış `06` ve `.github/workflows/`)
- [`superpowers/`](superpowers/) — Haziran 2026 tarihli eski plan/spec notları

## Nasıl Okunmalı

1. Projeye yeni başlayan: `README.md` → `00` → `01` → `02`.
2. Veri/vakit hesaplama veya çevrimdışı motor üzerinde çalışan: `02` + `core/src/main/kotlin/.../offline/DiyanetOfflineEngine.kt`.
3. Widget / konum / bildirim hatası çözen: `03`.
4. Saat tarafı: `04`.
5. Test yazan veya release hazırlayan: `05` → `15` → `06` → `18`.
6. Ne yapacağını planlayan: `07` + `08`.

## Doğruluk Notu (30 Aralık 2026)

- Modül kaynak sayıları: `app` 150 Kotlin dosyası, `wear` 32 Kotlin dosyası, `core` 16 Kotlin dosyası + `diyanet_offline_db.json` (82 il / 973 ilçe).
- Veritabanı: Room `v8` (`prayer_time`, `zikir`, `qada_prayer`, `qada_history`), şemalar `app/schemas/`.
- Veri kaynağı: `0 = Aladhan API` (hata/çevrimdışıda Diyanet çevrimdışı motora düşer), `2 = yalnız Diyanet çevrimdışı`; eski `1` değeri okunurken `0`'a maplenir. Imsakiyem entegrasyonu v2.0'da kaldırılmıştır.
- Manifest izinleri: telefon `FINE/COARSE_LOCATION`, `INTERNET`, `POST_NOTIFICATIONS`, `USE_FULL_SCREEN_INTENT`, `VIBRATE`, `SCHEDULE_EXACT_ALARM`, `ACCESS_NOTIFICATION_POLICY`, `RECEIVE_BOOT_COMPLETED`; saat `FINE/COARSE_LOCATION`, `INTERNET`, `WAKE_LOCK`, `VIBRATE`, `RECEIVE_BOOT_COMPLETED`.
- Sürüm: `versionName` varsayılanı `2.1.0`; `versionCode` şeması `base * 10` (Telefon) / `base * 10 + 1` (Wear). Son tag `v2.1.0` → `190` / `191`.
