# 07 — Geliştirme Planı (Roadmap)

> İlke: her faz TDD ile (önce test), her görev commit ile biter, her faz sonunda `./gradlew assembleDebug + test` ve `check_string_mirror.py` yeşil. Mimari: Clean + MVVM + Hilt + `:core` korunur.

## Tamamlanan Fazlar

### Kasım 2026 — Temel Olgunlaşma (T-200 → T-234) ✅
| Faz | İşler | Durum |
|-----|-------|-------|
| **A — Risksiz temizlik** | T-200 string'ler, T-201 TR-locale, T-202 build borcu | ✅ |
| **B — Mimari** | T-210 `:core` modülü, T-211 taşıma, T-211b wear dedup, T-212 CitySelection repo, T-213 domain/data ayrışması, T-214 dosya parçalama | ✅ |
| **C — Performans** | T-220 wear polling kaldırma, T-221 tek parse, T-222 widget sorgu+log, T-222b cache invalidation | ✅ |
| **D — Yeni özellikler** | T-230 ezan sesi, T-231/231b kaza takibi, T-232 ramazan, T-233 cuma/kandil, T-234 wear Diyanet | ✅ |

İcra detayları (arşiv): [`09-icra-plani-ve-kontrol.md`](09-icra-plani-ve-kontrol.md).

### Faz E — Takip İşleri ✅
- E1 gerçek ezan sesi (CC0 kayıt + 10 sn ses artışı) ✅
- E2 R8/ProGuard kuralları ve release küçültme doğrulaması ✅
- E3 Navigation 3 geçişi ✅
- E4 2026-2028 kandil tablosu + `SpecialDaysTest` guard ✅
- E5 edge-to-edge + Wear Tile kerahat uyarısı ✅
- E6 TR/EN string mirror CI workflow ✅
- E7 `generate_static.py` CI adımı ✅

### Aralık 2026 — v2.0.0 (F1–F19) ✅
- **F1** 4 sekmeli navigasyon + "Zümrüt & Kâğıt" tasarım sistemi
- **F2** Kaza merkezi + Room v8 `qada_history`
- **F3** Tesbihat medallion/tur sayacı
- **F4** Tam ekran alarm, bildirim aksiyonları, sürekli Chronometer bildirimi
- **F5** Wear kaza senkronu, `WearQadaScreen`, komplikasyon/tile yenileme
- **F6** E2E test altyapısı (`scripts/e2e.sh` + `e2e_test.py`), Sistem Sağlığı kartı
- **F7/F7b** JSON veri yedeği, Güneşle Kıble, kıble konum düzeltmeleri
- **F8/F8b** Wear kaza kuyruğu (UUID + telefon dedupe + capability ile otomatik flush)
- **F9** İkamet sayacı ve bildirimi
- **F10** Vakit başına uyarı modu + namaz vaktinde sessize alma
- **F11** Hicri tarih ±3 gün düzeltme
- **F12** Widget ailesi: ana + Mini (1×1) + Günlük Liste (4×4)
- **F13** Repo temizliği, README, ölü kod/string temizliği
- **F14** IzzyOnDroid hazırlığı (Fastlane, PRIVACY.md, self-updater kaldırıldı)
- **F15** Play Console hazırlığı (AAB, feature graphic, gizlilik sayfaları, Data Safety)
- **F16/F17** `namaz.gorkem.co` özel alan adı + Cloudflare Pages
- **F18** Website v2.0 teması ve içerik düzeltmeleri
- **F19** R8 keep kuralları, Phone/Wear versionCode ayrımı, imzalı release, Play CI/CD

Detay: [`14-v2-plan-ve-ilerleme.md`](14-v2-plan-ve-ilerleme.md).

### Aralık 2026 — v2.1.0 ✅
- Onboarding akışı ve sayfa geçiş animasyonları (`NamazMotion`)
- Hicri günün akşam ezanıyla ilerlemesi ayarı (`hijriChangeAtMaghrib`, varsayılan açık, yedeke dahil)
- Widget'larda hicri tarih satırı
- Yenilenen Wear komplikasyonları + yeni Hicri Tarih komplikasyonu (3 komplikasyon)
- İngilizce arayüz düzeltmeleri (pusula yönleri, tesbihat başlığı, şehir araması)
- Sürüm `2.1.0` / Phone `190` · Wear `191`; tag `v2.1.0` GitHub Release + Play internal (secret tanımlıysa) yayını

## Sonraki Aday İşler (öncelik sırasız)

| Aday | Not |
|------|-----|
| Fiziksel/paired cihaz turu | Kilit ekranı alarm, sessize alma penceresi, planlı bildirim/ezan, Wear Data Layer kuyruğu, tüm komplikasyon/tile ve karanlık/EN görsel turu (bkz. `15` §6) |
| F-Droid ana deposu | GMS'siz `fdroid` flavor (LocationManager + Wear'sız + MapLibre fallback); plan `16` |
| IzzyOnDroid başvurusu | `v2.1.0` release asset'leri hazır; başvuru adımları `17` |
| Play production | Kapalı test onayı + 12 testçi/14 gün şartı sonrası üretim başvurusu; `18` |
| Kaza özet tablosu | Çok büyük yıllarda satır sayısını azaltmak için vakit başına `count` kolonu (opsiyonel) |
| Website canlı `version.json` senkronu | Cloudflare Pages deploy secret'larının/dağıtımının periyodik doğrulanması |
