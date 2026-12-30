# 10 — Derin UI/UX İncelemesi ve Ürün Bütünlüğü Planı

> **Arşiv notu (30 Aralık 2026):** Bu doküman tarihsel planlama/analiz kaydıdır; güncel durum ve teknik ayrıntılar için `README.md`, `docs/00`–`docs/08` ve `docs/14`–`docs/18` dosyalarına bakın.


> Durum: Faz UI-1, UI-2, UI-3, UI-4 kod işleri tamamlandı (Ara 2026); yalnızca içerik/asset/otomasyon bakım işleri kaldı. Kaynak kod incelemesi, lint raporu, ekran görüntüleri ve iki bağımsız UI/UX taraması esas alınmıştır.

## 1. Teşhis

Uygulamanın görsel temeli güçlü (11 tema, gradient hero, özel pusula, tesbihat akışı, widget/Wear komplikasyonları). “Olmamış” hissinin nedeni tek bir eksik özellik değil; **uç durumlar, ilk kullanım, tutarlılık, erişilebilirlik, yerelleştirme ve Wear etkileşimi** birikimidir.

Kök nedenler:
1. Ortak ekran kabuğu ve bileşen kütüphanesi eksik; her ekranın kendi padding/shape/TopAppBar dili var.
2. Mutlu yol önceliklendirilmiş; hata/boş/çevrimdışı/izin reddi/büyük yazı tipi/TalkBack durumları yarım.
3. Ürün hikâyesi ve şeffaflık zayıf: veri kaynağı, konum fallback’i, çevrimdışı durum ve son güncelleme kullanıcıya net söylenmiyor.
4. Kopya ve içerik tek elden geçmemiş; Türkçe/İngilizce karışık, geliştirici dili ve bozuk string’ler var.
5. Wear bağımsız bir ürün gibi tasarlanmamış; geri jesti, round-screen inset, dokunma hedefleri ve tile deneyimi ikinci sınıf.

## 2. Bulgu Envanteri ve Durum

### P0 — Güveni kıran / akışı bozanlar

| # | Bulgu | Kanıt | Durum |
|---|-------|-------|-------|
| P0-1 | Arka plan konum izni her açılışta soruluyor; “Ayarlara Git” gerçek sistem ayarına gitmiyor | `HomeViewModel`, `HomeScreen` | ✅ UI-1 |
| P0-2 | İlk kullanım izin duvarı; atlanınca sessiz İstanbul; kullanıcıya varsayılan konum söylenmiyor | `HomeScreen`, `HomeViewModel` | ✅ UI-1 (varsayılan konum banner’ı + manuel şehir CTA) |
| P0-3 | Qibla konum seçildikten sonra yenilenmiyor; başlıksız ekran | `QiblaViewModel`, `QiblaScreen` | ✅ UI-1 |
| P0-4 | Bildirim izni Ayarlar açılınca otomatik soruluyor; bildirim varsayılan açık | `NotificationSettingsGroup`, `UserPreferences` | ✅ UI-1 |
| P0-5 | Home boş/hata durumları çıkmaz; görünmeyen banner item’ları boşluk bırakıyor | `HomeScreen` | ✅ UI-1 |
| P0-6 | Şehir arama boş durumu `\ankara\` copy hatası; ağ hatası “sonuç yok” görünüyor; sheet içinde iç içe Scaffold | `strings.xml`, `CitySelection*` | ✅ UI-1 |
| P0-7 | Wear Zikirmatik HorizontalPager geri swipe jestini engelliyor | `WearZikirmatikScreen` | ✅ UI-1 (pager kaldırıldı, sekmeli geçiş + ScreenScaffold) |
| P0-8 | Wear Qibla sessiz İstanbul fallback’i; `LocationRequired` hiç kullanılmıyor | `WearQiblaViewModel` | ✅ UI-1 |
| P0-9 | Wear geri sayım komplikasyonu önceki vakit adını gösteriyor | `PrayerCountdownComplicationService` | ✅ UI-1 |
| P0-10 | Qibla titreşimi API 24–25’te çökebiliyor (lint NewApi) | `QiblaScreen` | ✅ UI-1 |

### P1 — Görünür kalite / tutarlılık

| # | Bulgu | Kanıt | Durum |
|---|-------|-------|-------|
| P1-1 | Tema örnek metni bozuk quote’lar içeriyor | `strings.xml` | ✅ UI-1 |
| P1-2 | Hero kartı boş tıklanabilir; açık gradient üzerinde beyaz metin kontrastı düşük | `PrayerHeroCard` | ✅ UI-1 (scrim, dead click kaldırıldı) |
| P1-3 | Qibla harita sheet’i başlıksız/kapatmasız; FAB açıklamaları yanlış; MapView destroy sızıntısı | `QiblaScreen`, `QiblaMap` | ✅ UI-1 |
| P1-4 | Tesbihat/Zikir/Update/Qibla hardcoded Türkçe metinler; compass K/D/G/B sabit | `TesbihatFlow`, `ZikirCounter`, `Update*`, `QiblaCompass` | ✅ UI-1 (chrome metinleri) |
| P1-5 | LocaleManager sadece Activity’ye uygulanıyor; bildirim/hata/seed zikirler uygulama dilini yok sayıyor | `NotificationHelper`, repo, `ZikirmatikViewModel` | ✅ UI-1 (temel çağrılar) |
| P1-6 | Wear kaynak/freshness yalnızca 4dp nokta; hata/boş durumda buton yok | `WearHomeScreen` | ✅ UI-1 (etiket + saat + retry butonu) |
| P1-7 | Wear yön işareti yok; kalibrasyon sadece ikon | `WearQiblaScreen`, `WearQiblaDegreeDisplay` | ✅ UI-1 |
| P1-8 | Wear dokunma hedefleri 28–32dp; çift CTA; `labelSmall` 10sp | `WearZikirmatikScreen`, `Type.kt` | ✅ UI-1 (hedefler büyütüldü, çift CTA kaldırıldı, 12sp) |
| P1-9 | Settings’te konum bölümü yok; Diyanet seçiliyken method/school aktif | `SettingsScreen` | ✅ UI-1 |
| P1-10 | Qada açıklaması yok; geri alma/onay yok | `QadaSettingsGroup` | ✅ UI-3 (açıklama + azaltma onayı + 44dp hedefler); toplu sıfırlama UI-4 |
| P1-11 | Home dışı ekranlarda boş/hata durumları (Calendar vb.) | `CalendarScreen` | ✅ UI-2 (Calendar retry/empty/today + ortak durum bileşenleri) |
| P1-12 | Tesbihat içeriği tamamen Türkçe; zikir state persistence yok | `LongTesbihatSteps`, `TesbihatFlow`, VM | ✅ UI-2/UI-3 (persistence, onay, ∞, EN locale’de Türkçe içerik notu); tam EN çeviri UI-4 |
| P1-13 | Tema geçişi, LocalPrayerContext ölü, hardcoded renkler | `Theme.kt`, `PrayerColors.kt` | ✅ UI-3/4: tema mirror + nav bar tint; `LocalPrayerContext` NamazApp/HomeScreen’e bağlandı; 11 tema 4.5:1 kontrast testi eklendi (Gün Batımı onPrimary düzeltildi) |
| P1-14 | Wear tile düz metin, tıklama yok; komplikasyon preview’leri lokalize değil | `PrayerTileService`, complication services | ✅ UI-2 (click + semantics + lokalize preview/erişilebilirlik + 1800s period); Tiles Material görsel cilası UI-4 |

### P2 — Polish / teknik

- Bottom nav geçişleri ağır yatay slide; tab re-selection scroll-to-top yok. ✅ UI-2 (üst seviye sekmeler fade geçiyor)
- Zikirmatik onay/undo, `/ 0` gösterimi, mod rotation persistence. ✅ UI-2 (silme/sıfırlama onayı, ∞, `rememberSaveable` yerine DataStore persistence)
- Update akışında ilerleme çubuğu/sürüm notu gösterimi yok. 🟡 UI-3
- Website ekran görüntüleri güncel UI ile uyuşmuyor. 🟡 UI-4
- Lint hataları: 9 → 0 (NewApi, Crossfade, receiver flag, permission, locale). ✅ UI-1
- Dead code: `HomeUiState`, ikinci Home fallback branch, widget eski tema string’leri. 🟡 UI-3

## 3. Faz Planı

### Faz UI-1 — Güven ve hızlı kazanımlar (✅ bu commit)
- Copy/quote düzeltmeleri, Home hata/boş/loading + retry, hero scrim/dead click, banner boşlukları.
- İzin akışı (persist dismissal, sistem ayarına yönlendirme, manuel şehir CTA, varsayılan konum banner’ı).
- Bildirim varsayılanı + otomatik prompt kaldırma + satır toggle.
- CitySelection sheet düzeltmeleri, hata durumu, IME, izin akışı, çoklu ilçe sonucu.
- Qibla başlığı, tercih değişiminde yenileme, harita sheet’i, API guard, erişilebilir açıklamalar.
- Wear Zikirmatik geri jesti, Qibla fallback/yön/kalibrasyon, komplikasyon başlığı, kaynak/freshness, retry/boş durum, dokunma hedefleri.

### Faz UI-2 — Tasarım sistemi ve ekran cilası (✅ büyük bölümü bu commit)
- ✅ Ortak `ErrorState`, `EmptyState`, `LoadingState`, `StatusChip` bileşenleri (`ui/components/ScreenStates.kt`); Calendar'da kullanıldı.
- ✅ Home: bildirim açma kartı (dismissible), üst seviye sekme geçişleri fade/crossfade, Calendar/Home durum cilası.
- ✅ Calendar: “Bugün” butonu, retry/empty durumları, ay değişiminde scroll davranışı, erişilebilir ay okları, format string’i.
- ✅ Zikirmatik: DataStore ile ekran modu/tesbihat modu/vakit/adım/sayaç/seçili zikir persistence; silme/sıfırlama onay diyaloğu; hedefsiz sayaçta `∞`; zikir halkası TalkBack semantiği.
- ✅ Settings: Hakkında + gizlilik özeti; tema seçici `selectable`/RadioButton semantiği ve seçili ikon açıklaması.
- ✅ Qibla pusula Canvas semantiği; Wear Qibla sky/komplikasyon açıklamaları; Wear Home ikon çift okuma düzeltmesi.
- ✅ Wear Tile: uygulamayı açan click action + semantics/contentDescription; komplikasyon preview’leri lokalize; `UPDATE_PERIOD_SECONDS` 600→1800.
- ✅ UI-3: Qada azaltma onayı + dokunma hedefi; tema SharedPreferences mirror ile startup flash azaltma; navigation bar icon tint; Qibla sensörü lifecycle ON_START/ON_STOP ile durduruluyor; Tesbihat Türkçe içerik notu (EN locale); Update/Release notları.
- ✅ UI-4 (bu tur): Calendar gün detayı bottom sheet; Qada toplu sıfırlama + onay; `HomeUiState` ölü kodu silindi; `LocalPrayerContext` gerçekten bağlandı; 11 tema için 4.5:1 kontrast unit testi ve Gün Batımı kontrast düzeltmesi; UpdateBanner manuel kontrolde sürüm notu.
- ✅ UI-4 ek: Settings Yardım/SSS bölümü; Wear tile padding + tipografi stilleri; ayrı Wear tema kontrast testi; Qada/Calendar/LocalPrayerContext tamamlandı.
- 🟡 Kalanlar yalnızca bakım/asset: tam Tesbihat EN çevirisi (şimdilik Türkçe içerik notu ile kapsamlandı), website ekran görüntülerinin emülatörden yenilenmesi, Compose screenshot CI otomasyonu, Wear dil senkronizasyonu.

### Faz UI-3 — Erişilebilirlik, yerelleştirme, içerik
- Tüm hardcoded UI string’leri kaynaklara taşıma; TR/EN parity CI; Tesbihat içeriği için TR/EN ayrımı veya açık dil etiketi.
- TalkBack semantiği (pusula, zikir halkası, vakit satırları, komplikasyonlar); renk dışı durum göstergeleri; font scale testleri.
- Dead code temizliği, state persistence.

### Faz UI-4 — Wear ürünleştirme ve kalite kapıları
- Tiles Material ile tile yenileme (tap action, preview, semantics, tema renkleri).
- Komplikasyon preview’leri, `UPDATE_PERIOD_SECONDS` optimizasyonu, Wear dil senkronizasyonu.
- Compose screenshot testleri (11 tema × light/dark × font scale, Wear small/large round), website görselleri.

## 4. Değişen Ana Dosyalar (UI-1)

- Telefon: `HomeScreen.kt`, `HomeViewModel.kt`, `PrayerHeroCard.kt`, `CitySelectionScreen.kt`, `CitySelectionViewModel.kt`, `PrayerTimeRepository*.kt`, `QiblaScreen.kt`, `QiblaViewModel.kt`, `QiblaMap.kt`, `QiblaCompass.kt`, `SettingsScreen.kt`, `NotificationSettingsGroup.kt`, `UpdateBanner.kt`, `UpdateCheckButton.kt`, `UpdateDownloader.kt`, `TesbihatFlow.kt`, `ZikirCounter.kt`, `ZikirmatikViewModel.kt`, `CalendarScreen.kt`, `NotificationHelper.kt`, `UserPreferences*.kt`, `strings.xml` (TR/EN)
- Wear: `WearZikirmatikScreen.kt`, `WearZikirmatikViewModel.kt`, `WearQiblaScreen.kt`, `WearQiblaViewModel.kt`, `WearQiblaDegreeDisplay.kt`, `WearHomeScreen.kt`, `WearViewModel.kt`, `PrayerCountdownComplicationService.kt`, `Type.kt`, `strings.xml` (TR/EN)