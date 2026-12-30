# 14 — v2.0/v2.1 Uygulama Planı ve İlerleme Takibi

> Son güncelleme: 30 Aralık 2026 · Güncel sürüm: **v2.1.0** (Phone `190` / Wear `191`)
> Bu dosya, v2.0/v2.1 sürümlerinde başka bir agent'ın/katkıcının kaldığı yerden devam edebilmesi için tutulan ilerleme kaydıdır. F1–F19 v2.0.0 dönemini, F20 v2.1.0 dönemini belgeler.
> **Tarihsel not:** Aşağıdaki F1–F19 maddelerinden bazı ayrıntılar sonraki sürümlerde değişti: örneğin Wear'da artık 3 komplikasyon vardır (Vakit, Geri Sayım, Hicri Tarih); `PrayerQadaComplicationService` kaldırıldı. Güncel teknik durum için `00`–`08` dokümanlarına bakın.

## Kararlar

- **Ürün ekseni:** Namaz vakitleri + namaz/kaza takibi + namaz tesbihatı + kıble. Kur'an/hadis/kütüphane/Namaz Mektebi kapsam dışı.
- **Alt navigasyon (4 sekme):** **Vakitler · Tesbihat · Kaza · Kıble**. Ayarlar, Vakitler üst barındaki dişli (⚙) ikonundan; Takvim, üst bardaki takvim ikonundan açılır. Bu iki ekran alt sekme değildir, geri oku ile Vakitler'e döner.
- **Veri kaynağı:** Imsakiyem tamamen kaldırıldı. Online: **Aladhan resmi API** (`method=13` varsayılan). Offline: **Diyanet Offline Motoru** (zencefilefendi reposu, MIT) `:core` Kotlin portu. Kaynaklar: `0 = Aladhan (çevrimdışı Diyanet yedekli)`, `2 = Yalnız çevrimdışı Diyanet`. Eski `dataSource=1` okunurken `0`'a maplenir; yazarken `0/2`'ye normalize edilir.
- **Wear:** Offline Diyanet DB'si (`core/src/main/resources/diyanet_offline_db.json`) `:core` üzerinden hem app hem wear APK'ya paketlenir (APK içinde doğrulandı). Wear bağımsız çalışır; kaza verileri Data Layer ile iki yönlü senkronlanır.
- **Tasarım dili:** "Zümrüt & Kâğıt" — koyu zümrüt, sıcak kâğıt, pirinç/altın vurgu; Playfair Display başlık + Amiri Arapça; mevcut 11 tema korunur, Emerald Oasis bu dile rafine edildi.
- **Kaza borcu hesaplama:** Tek adım, tek soru: "Kaç yıldır?" → 5 vakit × yıl × 365 öneri → tek dokunuşla borca ekle. "Tahmini kolaylık, dini hüküm değildir" notu.
- **Sürüm:** 2.0.0 (app + wear `build.gradle.kts` varsayılan `versionName`/`versionCode`).

## Tamamlananlar

### F0 — Veri Kaynağı Geçişi ve Offline Motor ✅
- [x] `core/src/main/kotlin/co/gorkem/namaz/core/offline/DiyanetOfflineEngine.kt`
- [x] `core/src/main/resources/diyanet_offline_db.json` (82 il / 973 ilçe, 2.2 MB, MIT)
- [x] `core/src/test/.../DiyanetOfflineEngineTest.kt` (11 test: vektörler, artık gün/non-leap imza eşlemesi, arama, normalize, fallback, yurtdışı)
- [x] **Artık yıl düzeltmesi:** `signatureDayIndex()` artık yılda Mart–Aralık günlerini non-leap takvim gününe eşler; 29 Şubat → 1 Mart indeksi. 2028-03-02 / 03-06 vektör testleri eklendi.
- [x] Imsakiyem silindi: app + wear API servis/DTO/DI/string referansları
- [x] `PrayerTimeRepositoryImpl` → Aladhan + offline Diyanet; `DiyanetOfflineEngine` Hilt provider
- [x] Şehir arama: önce yerel Diyanet ilçe araması, yoksa Nominatim (çevrimdışı TR araması çalışır)
- [x] Wear `WearPrayerRepository` → Aladhan + offline Diyanet fallback; Imsakiyem yok
- [x] Veri kaynağı migration: okurken `1 → 0`, yazarken sadece `0/2`
- [x] `SourceChipRow` (Vakitler): "Aladhan • çevrimdışı yedekli" / "Diyanet • çevrimdışı" + yenile

### F1 — Navigasyon ve Tasarım Sistemi ✅
- [x] `AppRoute.Qada` eklendi; alt navigasyon 4 sekme (Times, Zikirmatik, Qada, Qibla)
- [x] Settings/Calendar sub-route; alt bar sadece üst seviye sekmelerde görünür
- [x] Vakitler üst barı: Takvim + Ayarlar ikonları; Ayarlar/Takvim'e geri oku eklendi
- [x] "Zümrüt & Kâğıt": `EmeraldTokens` yenilendi (kâğıt yüzeyler, zümrüt, pirinç), `ZumrutPalette`, `PrayerColors` uyumlandı
- [x] Tipografi: Playfair Display başlıklar (headline + titleLarge), Amiri Arapça korunur
- [x] `ZumrutComponents.kt`: `OrnamentStar`, `SourceChipRow`
- [x] `PrayerHeroCard`: süsleme yıldızı, pirinç ayraç, sıradaki vakit saati, yeni hiyerarşi
- [x] `PrayerTimesList`: kâğıt kart + ince çerçeve
- [x] Wear Emerald tema token'ları yenilendi (OLED siyah zemin + pirinç/zümrüt)

### F2 — Kaza Merkezi ✅
- [x] `QadaHistoryEntity` + `QadaHistoryDao` (Room tablo `qada_history`, DB v8, migration 7→8)
- [x] `QadaRepositoryImpl`: `addQada`, `completeQada`, `getHistory`, `undoComplete`, `undoAdd`, `addDebtToAll`; batch insertAll
- [x] `QadaDebtCalculator` (1..80 yıl × 365 gün × 5 vakit) + test
- [x] `KazaViewModel` (5 vakit: IMSAK, OGLE, IKINDI, AKSAM, YATSI; imsak=Fajr, güneş hariç)
- [x] `KazaScreen`: toplam borç hero'su, satırlar, tek dokunuş +/−, snackbar "Geri Al", son hareketler, tüm geçmiş sheet'i, borç hesaplama sheet'i, menüden tümünü sıfırla
- [x] `KazaViewModel` → `WearSyncManager.syncQadaCounts` ile saate kaza sayıları gönderilir
- [x] `WearActionListenerService` (app): saatten gelen `/namaz_qada_action` mesajını işler, güncel sayıları saate geri yollar

### F3 — Tesbihat Yeniden Tasarımı ✅
- [x] `ZikirProgressRing` → **Medallion**: 33 boncuk halkası, tur yayı, basınca ölçeklenme, ortada büyük sayaç, hedef ve "Tur N"
- [x] Adım sayaçlarında tur/hedef haptiği (`nextCount % target == 0`)
- [x] Serbest sayaçta sınırsız sayım + tur hesabı; 232dp madalyon
- [x] Tesbihat başlığı "Tesbihat" (nav) olarak sabitlendi; mod sekmeleri pill

### F4 — Alarm / Bildirim ✅
- [x] `PrayerAlarmActivity`: kilit ekranı üzerinde tam ekran alarm (Durdur / 10 dk Ertele / son şans), geri tuşu kapatmaz
- [x] `PrayerAlarmActionReceiver`: bildirim aksiyonları Durdur/Ertele; erteleme vakit penceresi bitimine 15 dk kalmışsa engellenir
- [x] Bildirim aksiyonları (`addAction`) + `setFullScreenIntent` (Android Q+)
- [x] `windowEndAtMillis` hesabı `resolveNotificationSchedules`'ta (sıradaki vakit / ertesi gün imsak)
- [x] `NotificationHelper.showOngoingPrayerNotification` (native Chronometer geri sayım) + `cancelOngoingNotification`
- [x] `UserPreferences`: `fullScreenAlarmEnabled` (varsayılan açık), `ongoingNotificationEnabled` (varsayılan kapalı)
- [x] Ayarlar'da iki yeni switch; HomeViewModel sıradaki vakit değişince sürekli bildirimi günceller
- [x] Manifest: `USE_FULL_SCREEN_INTENT`, alarm activity/receiver, Wear mesaj servisi

### F5 — Wear Bütünleşik Deneyim ✅
- [x] Wear offline Diyanet (Aladhan hata/offline fallback), `WearPrayerRepositoryTest` güncellendi
- [x] `WearDataLayerService`: `/namaz_qada_data` dinleme + DataStore cache + `sendQadaAction` (MessageClient `/namaz_qada_action`) + iyimser yerel güncelleme
- [x] `WearViewModel`: `qadaCounts`, `updateQada`
- [x] `WearQadaScreen`: toplam borç + 5 vakit +/− (en az 38dp hedef), senkron ipucu
- [x] `WearApp`: `qada` route; WearHomeScreen'de "Kaza · toplam" butonu
- [x] Wear Zikirmatik serbest sayaç: 33 boncuklu medalyon, tur sayacı ("Tur N"), hedef döngüsü artık sınırsız sayım
- [x] Core `WearPrayerData.qadaCounts` alanı + parse desteği
- [x] **Kaza komplikasyonu:** `PrayerQadaComplicationService` (ShortText/LongText "Kaza Borcu" + toplam); dokununca `open_route=qada` deep link ile doğrudan Kaza ekranı açılır (`WearApp` initialRoute)
- [x] Kaza qada sayaçları güncellenince komplikasyon/tile yenileme isteği (`requestComplicationUpdate`)
- [x] `WearQadaScreen` dokunma hedefleri 40dp'ye çıkarıldı

### F6 — Kalite / Sürüm ✅
- [x] Sürüm 2.0.0 (app + wear)
- [x] `./gradlew test` yeşil (app + wear + core; yeni testler dahil)
- [x] `./gradlew :app:assembleDebug :wear:assembleDebug` yeşil
- [x] `./gradlew :app:lintDebug :wear:lintDebug` 0 error
- [x] `python3 scripts/check_string_mirror.py` → 357+ anahtar eşleşiyor
- [x] APK'larda `diyanet_offline_db.json` varlığı doğrulandı (app + wear)
- [x] **Emülatör görsel doğrulaması:** `Medium_Phone_API_36.1` (temiz kurulum + veri sıfırlama) ve `Wear_OS_XL_Round` — Vakitler, Tesbihat (medallion), Kaza (+/-, hesap sheet'i), Kıble, Takvim (geri oku), Ayarlar (geri oku, yeni switch'ler), çevrimdışı Diyanet kaynağı, Wear Home/Kaza/deep-link; ekran görüntüleriyle kontrol edildi.
- [x] Görsel turda düzeltilenler: Tesbihat başlığı "Tesbihat", Hero geri sayım alt etiketi satır altına alındı (`CountdownDisplay` Column), "15 dakika önce" boşluğu, Qada komplikasyonu
- [x] **Otomatik E2E test ortamı:** `scripts/e2e_test.py` + `scripts/e2e.sh` (emülatör başlatma, APK kurulumu, 15 adımlık telefon+Wear uçtan uca test, ekran görüntüleri `build/e2e/`, logcat FATAL kontrolü) — **15/15 geçti** (temiz veriyle, tekrarlanabilir)
- [x] **Sistem Sağlığı kartı** (Ayarlar): bildirim izni / kesin alarm izni / pil optimizasyonu durumu + sistem ayarına yönlendirme (`SystemHealthCard.kt`)
- [x] **Alarmı Test Et** butonu (tam ekran alarmı anında açar); bildirim ayar satırları tüm satıra tıklanabilir (`toggleable`)
- [x] Test kılavuzu: `docs/15-test-ortami-ve-e2e.md`

### F7 — Veri Yedeği ve Güneşle Kıble ✅
- [x] **Veri Yedeği / Geri Yükleme:** `AppBackup` modeli, `BackupCodec` (JSON, schema v1), `BackupUseCase` (ayarlar + kaza sayaçları + zikirler; geri yüklemede kaza geçmişi temizlenir, zikirler yeniden yazılır, dil değişirse ekran yeniden oluşturulur), `BackupSettingsGroup` (SAF ile dışa/içe aktarma + onay diyaloğu + özet), Ayarlar'a "Veri Yedeği" bölümü
- [x] `BackupUseCaseTest` (codec roundtrip/geçersiz şema, export, import + durum uygulama) — 4 test
- [x] **Güneşle Kıble:** `:core/QiblaSolar.kt` (güneş azimut/yükseklik, gölge yönü, bağıl dönüş açısı) + 7 test; `QiblaUiState` solar alanı; `QiblaViewModel` solar hesaplama; `QiblaScreen` güneş kartı ve pusula modunda güneş çapraz kontrol satırı (TR/EN)
- [x] **Kıble konum hatası düzeltmesi:** Manuel şehir seçiliyken GPS beklemek yerine doğrudan manuel konum kullanılır; GPS yoksa en fazla 4 sn beklenir, kayıtlı otomatik konuma düşer
- [x] E2E: Şehir seçimi (Silivri) sonrası Kıble güneş yönlendirmesi ve Ayarlar Veri Yedeği butonları doğrulanıyor (16/16 geçti, son çalıştırma 27 Ara 2026)
- [x] **Kıble render düzeltmeleri:** Crossfade artık her sensör ölçümünde yeniden başlamıyor (state `kind` ile gruplanıyor); pusula ölçümleri canlı güncelleniyor, ekran boş kalmıyor. Konum yüklenirken LoadJob iptali + manuel şehir önceliği; manyetometre varsa ilk durum Loading'de takılmıyor.
- [x] `app/schemas/.../8.json` üretildi (Room schema export)

### F8 — Wear Kaza Senkron Kuyruğu ✅ (kod + birim testleri)
- [x] `QadaPendingQueue` (wear): vakit başına delta birleştirme (net 0 → kaldır), `k:v` biçiminde seri hale getirme; 5 birim testi
- [x] Wear `WearDataLayerService`: `pending_qada_actions` DataStore kalıcılığı; `flushPendingQada()` (Mutex, tek düğüme tek batch mesaj, başarıda snapshot temizleme, başarısızlıkta kuyruk korunur); `startListening` ve telefon verisi gelince otomatik flush; gelen kaza sayıları bekleyen delta ile birleştirilerek gösterilir
- [x] Telefon `WearActionListenerService`: batch payload (`IMSAK:2,AKSAM:-1`) + eski `prayer|delta` uyumluluğu; `parseWearQadaActions` saf fonksiyon + 3 test
- [x] Düzeltme: Wear `dataItems` başlangıç taramasında `/namaz_qada_data` dalı iç içe yanlış koşuldaydı; artık kaza verisi de açılışta okunuyor
- [ ] **Kalan doğrulama:** Fiziksel cihaz veya paired emülatör ile telefon↔Wear gerçek Data Layer senkron testi (emülatörler paired değil; birim testleri ve kuyruk mantığı hazır)

### F9 — İkamet Vakti Göstergesi ✅
- [x] `UserPreferences.iqamahEnabled` / `iqamahMinutes` (DataStore anahtarları; varsayılan kapalı / 10 dk)
- [x] `IqamahCalculator` (vakit + dakika, 0..60 sınırlama, gece sarması) + 3 test
- [x] Ayarlar'da **İkamet sayacı** bölümü: açma switch'i + 5/10/15/20 dk seçenekleri (`IqamahSettingsGroup`)
- [x] Vakitler hero'sunda aktif/kuşlukta sıradaki vaktin **"Öğle • İkamet: 13:23"** satırı
- [x] E2E: Ayarlar'da ikamet toggle/süre seçenekleri ve Vakitler hero'sunda "İkamet:" doğrulaması

### F10 — Vakit Başına Uyarı Modu + Sessize Alma ✅
- [x] `UserPreferences`: `prayerAlertModes` (vakit→mod JSON), `prayerSilenceEnabled`, `prayerSilenceMinutesBefore` (0/5/10), `prayerSilenceDurationMinutes` (15/20/30/45)
- [x] `PrayerAlertResolver`: Varsayılan (global ezan ayarı) / Bildirim / Ezan / Sessiz; `PrayerNotificationWorker` moda göre bildirim/ezan/sessiz davranır (sessizde bildirim ve ses atlanır)
- [x] İkamet bildirimi: `iqamahEnabled` açıkken 5 vakit için `iqamah_*` work/alarm + `%s İkamet Vakti` bildirimi (`NotificationHelper` `isIqamah`); GÜNEŞ hariç
- [x] Namaz vaktinde sessize alma: `resolvePrayerSilenceWindows` + `PrayerSilenceReceiver` (AlarmManager ile `INTERRUPTION_FILTER_NONE`, bitişte önceki filtre geri yüklenir); `ACCESS_NOTIFICATION_POLICY` izni ve Ayarlar'da "Erişim ver" butonu
- [x] Ayarlar → **Uyarı modu** (`PrayerAlertSettingsGroup`): 5 vakit için dropdown (Varsayılan/Bildirim/Ezan/Sessiz), sessize alma switch + öncesi/süre çipleri
- [x] Testler: `PrayerAlertResolverTest` (2), `PrayerExtrasResolversTest` (4: ikamet/ sessizlik planlama)
- [x] E2E: Ayarlar'da Uyarı modu + sessize alma bölümü görünürlük kontrolü (telefon E2E 11/11 geçti; sessize alma davranışı fiziksel cihazda manuel test)

### F11 — Hicri Tarih Düzeltmesi ✅
- [x] `core/.../HijriDateAdjuster.kt`: hicri tarihe ±3 gün ekleme (ay/yıl sınırı geçişleri, tabular hicri takvim); 6 birim testi (`HijriDateAdjusterTest`)
- [x] `UserPreferences.hijriOffsetDays` (DataStore, -3..3); Ayarlar → **Hicri takvim** bölümü (`HijriSettingsGroup`, -3..+3 çipleri)
- [x] Vakitler hero'sundaki hicri tarih ayarlanan gün kadar kaydırılarak gösterilir
- [x] E2E: Ayarlar'da Hicri takvim bölümü görünürlük kontrolü (telefon E2E 11/11 geçti)

### F12 — Widget Ailesi ✅
- [x] Yeni widget sağlayıcıları: **Mini (1×1)** (`NamazMiniWidget` / `namaz_mini_widget_info.xml`, sıradaki vakit + saat + kalan süre + şehir, kerahat rozeti) ve **Günlük Liste** (`NamazListWidget` / `namaz_list_widget_info.xml`, şehir + sıradaki vakit + günün 6 vakti, sıradaki satır vurgulu)
- [x] `NamazMiniWidgetReceiver`, `NamazListWidgetReceiver`; `WidgetMinuteReceiver` dakikalık tick'te üç widget türünü de günceller; `hasActiveWidgets` üç sağlayıcıyı kapsar; `onDisabled` yalnızca hiç widget kalmadıysa dakikalık alarmı iptal eder
- [x] `NamazWidgetUpdater` ve vakit geçiş alarmı (`NamazWidgetReceiver`) üç widget türünü birlikte günceller
- [x] `buildWidgetListRows` saf yardımcı + `WidgetFamilyTest` (2 test)
- [x] Mevcut ana widget (2×2+, otomatik/kompakt/geniş + ayar ekranı) korunur
- [x] Telefon E2E regresyonu: 11/11 geçti (tam telefon+Wear E2E 16/16)
- [x] Emülatörde launcher doğrulaması (27 Ara 2026): üç widget da seçicide ayrı etiketlerle göründü (manifest `android:label`), ana ekrana eklendi ve doğru çizildi: ana widget (kerahat + Chronometer), Mini 1×1 (kerahat rozeti, sıradaki vakit/saat/kalan süre/şehir), Günlük Liste (şehir, sıradaki vakit, 6 vakit, sıradaki satır vurgulu). Mini min boyutu 40dp yapılarak launcher'da gerçekten 1×1 gösterilmesi sağlandı. Ekran görüntüleri `build/e2e/widget_*.png`.

### F7b — Yedek kapsamı genişletme (fiziksel test bulgusu) ✅
- [x] `BackupSettings` artık `iqamahEnabled`, `iqamahMinutes`, `prayerAlertModes`, `prayerSilenceEnabled`, `prayerSilenceMinutesBefore`, `prayerSilenceDurationMinutes`, `hijriOffsetDays` alanlarını içeriyor; eski v1 yedeklerde `prayerAlertModes` null güvenli.
- [x] `BackupUseCase.restore` bu ayarları geri yüklüyor ve yedekte olmayan uyarı modlarını varsayılana (0) çeviriyor.
- [x] `BackupUseCaseTest` codec roundtrip + import restore yeni alanlarla genişletildi.

### Fiziksel cihaz testi (27 Ara 2026) — özet
- ✅ Telefon: kurulum, Vakitler/Tesbihat/Kaza/Takvim, gerçek manyetometreli kıble, ikamet, uyarı modu, DND erişimi + sessize alma UI, hicri ±, tam ekran test alarmı, yedek dışa/içe aktarma (yeni alanlar + eski v1 uyumluluğu), ana + mini widget ekleme/çizim.
- ✅ Wear: telefon→saat vakit senkronu, telefon→saat ve saat→telefon kaza senkronu, Qada deep link.
- ⚠️ F8 çevrimdışı kuyruk fiziksel testi sahte uçak modu senaryosunda beklenmeyen ek kaza sayıları gösterdi; temiz tekrar testi gerekli (ayrıntı `docs/15` §6).
- ❌ Kalan manuel: planlı bildirim/ezan zamanı, sessize alma penceresi, fiziksel Günlük Liste widget'ı, Wear tile/komplikasyon/zikirmatik/kıble, tema/EN turu.
- Fiziksel testte bulunan eksik düzeltildi: yedek JSON F9–F11 ayarlarını da kapsıyor (F7b).

### F8b — Kuyruk güvenliği ve bağlantı tetiklemesi ✅
- [x] Kuyruk artık delta-map yerine **işlem listesi** (`PendingQadaAction(id, prayerName, delta)`): her dokunuşta UUID üretilir, başarılı gönderimde yalnızca gönderilen kimlikler kuyruktan düşer.
- [x] Telefon tarafı `parseWearQadaBatch`: `id,prayer,delta;...` biçimini parse eder; eski `prayer|delta` ve `prayer:delta` biçimleri uyumlu kalır.
- [x] Telefon `WearActionListenerService`: son 100 işlem kimliği SharedPreferences'te tutulur; aynı kimlik tekrar gelirse uygulanmaz (retry/duplicate güvenliği).
- [x] Telefon `res/values/wear.xml` ile `namaz_phone_app` capability'si yayınlanıyor; saat `CapabilityClient` dinleyicisi + ilk `getCapability` ile telefon erişilebilir olunca kuyruğu otomatik boşaltıyor.
- [x] Testler: `QadaPendingQueueTest` (6) + `WearQadaPayloadParseTest` (5) + tüm kapılar yeşil.
- [ ] Fiziksel paired cihazda temiz kuyruk testi hâlâ gerekli (saat adb bağlanınca).

### F13 — Repo temizliği, README ve F-Droid analizi ✅
- [x] Kök dizindeki geçici dosyalar kaldırıldı: `aar_contents.txt`, `classes_dump.txt`, `jars.txt`, `compass.jpeg`, `kerahat.jpg`, `test_maplibre.gradle`, `scratch/`
- [x] IDE/araç klasörleri git'ten çıkarıldı ve `.gitignore` genişletildi: `.idea/`, `.agents/`, `.codegraph/`, `.commandcode/`, `scratch/`
- [x] Ölü kod silindi: `QadaSettingsGroup.kt`, eski `domain/calculator/` (PrayerTimeCalculator, SolarCalculations, CalculationMethod + testleri) — Diyanet çevrimdışı motoru bunların yerini almıştı
- [x] Kullanılmayan 27 string anahtarı TR/EN'den temizlendi (414 → 387 anahtar, mirror yeşil)
- [x] README v2.0 özellikleriyle baştan yazıldı (49 test dosyası, 4 sekme, F9–F12, widget ailesi, Wear kuyruğu, pil/konum, test komutları)
- [x] `docs/16-fdroid-yayin-hazirligi.md`: GPLv3 uygun, GMS (`play-services-location`, `play-services-wearable`) ve self-updater engelleri, `fdroid` flavor planı, Fastlane metadata ve `fdroiddata` tarif taslağı

### F14 — Fastlane metadata, gizlilik ve self-updater kaldırma ✅
- [x] Dağıtım politikası incelemesi: geliştirici imzalı release APK, izin gerekçeleri, proprietary bileşen notu
- [x] `UpdateDownloader` kaldırıldı + `REQUEST_INSTALL_PACKAGES` izni silindi; güncelleme bildirimi artık GitHub Releases sayfasını tarayıcıda açar
- [x] Fastlane metadata: `fastlane/metadata/android/{tr-TR,en-US}` — başlık, kısa/uzun açıklama, ikon, 4 telefon + 1 saat ekran görüntüsü, `changelogs/180.txt`
- [x] Release ABI filtresi (`arm64-v8a`, `armeabi-v7a`) → release APK 52 MB → 27 MB
- [x] Imzalı release build geçici test keystore ile doğrulandı (imzalı, debug değil, R8 minify başarılı)
- [x] `PRIVACY.md` gizlilik politikası eklendi
- [ ] Üçüncü taraf depo yayını: **vazgeçildi**; dağıtım yalnızca GitHub Releases + Google Play

### F15 — Play Console yayın hazırlığı ✅
- [x] `release.yml`: imzalı APK'lara ek olarak **AAB** (`bundleRelease`) üretimi ve Release'e yükleme (`Namaz-*-app-release.aab`, `Namaz-*-wear-release.aab`)
- [x] Varsayılan sürüm `versionCode=18` / `versionName=2.0.0` (tag sayısı 18 ile uyumlu); changelog 18
- [x] Play mağaza görseli: TR/EN `featureGraphic.png` (1024×500); mevcut ikon + 4 telefon + 1 saat ekran görüntüsü Fastlane altında
- [x] Herkese açık gizlilik politikası sayfaları: `website/privacy.html` (TR) + `website/en/privacy.html` (EN) → `https://namaz.gorkem.co/privacy.html`
- [x] `docs/18-play-console-yayin.md`: uygulama oluşturma, mağaza metinleri, Data Safety, arka plan konum videosu/beyanı, tam ekran/kesin alarm gerekçesi, Wear OS form factor, 12 testçi/14 gün kapalı test planı ve davet metni
- [x] Release build `-PallAbis=true` bayrağıyla emülatör R8 testine hazır hale getirildi

### F16 — Özel alan adı: namaz.gorkem.co ✅ (kod tarafı)
- [x] `website/CNAME` kaldırıldı → Cloudflare Pages birincil; GitHub Pages yedek dağıtım (`gorkemguray.github.io/Namaz`) custom domain olmadan kalır
- [x] Website, canonical/hreflang/OG/JSON-LD, robots.txt, sitemap ve 1959 statik şehir sayfası yeni alana göre güncellendi (`generate_static.py` yeniden çalıştırıldı)
- [x] `UpdateChecker` sürüm kontrolü `https://namaz.gorkem.co/version.json`
- [x] README, PRIVACY.md, Play/website dokümanları yeni URL'lere güncellendi (privacy: `https://namaz.gorkem.co/privacy.html`)
- [ ] Kullanıcı adımları: Cloudflare DNS → CNAME `namaz` → `namaz-8ks.pages.dev` (proxied); Play privacy URL `https://namaz.gorkem.co/privacy.html`

### F17 — Cloudflare Pages deploy + güncel site görselleri ✅
- [x] Site görselleri v2.0 ekran görüntüleriyle yenilendi (telefon: Vakitler, Takvim, Kıble, Tesbihat; saat: ana ekran) — `website/*.png|webp` + `fastlane` ekran görüntüleri
- [x] Cloudflare Pages projesi `namaz` oluşturuldu ve `wrangler pages deploy website --project-name namaz --branch main` ile deploy edildi (`namaz-8ks.pages.dev`)
- [x] `namaz.gorkem.co` custom domain Pages projesine eklendi (API, durum: pending) — DNS CNAME kaydı `namaz` → `namaz-8ks.pages.dev` kullanıcı tarafından Cloudflare DNS panelinden eklenecek (wrangler OAuth token'ında DNS yazma yetkisi yok)

### F17 doğrulama (27 Ara 2026)
- [x] `https://namaz.gorkem.co/` canlı (HTTP 200, canonical `namaz.gorkem.co`, Cloudflare Pages)
- [x] Yeni v2.0 görselleri canlıda (app_screenshot_home.webp yerelle birebir aynı)
- [x] `https://namaz.gorkem.co/privacy.html` → `/privacy` (308 clean URL) çalışıyor; TR/EN gizlilik sayfaları yayında
- [ ] `namaz.gorkem.co/version.json` şu an eski `1.0.4` — v2.0.0 tag release'inden sonra güncellenmeli; Cloudflare Pages manuel/CI deploy ile `website/` yeniden yüklenmeli (gh-pages güncellemesi Cloudflare'i otomatik beslemiyor)

### F18 — Site v2.0.0 "Zümrüt & Kâğıt" teması ve içerik düzeltmeleri ✅
- [x] `style.css` Sapphire Night (mavi/terracotta) → **Zümrüt & Kâğıt** (Paper `#FAF5EC`, Emerald `#145B48`, EmeraldDeep `#0E3B32`, Brass `#8A6523`/`#C9A15A`, Ink, koyu zümrüt gece teması) + Playfair Display başlıklar
- [x] Kırık `/Namaz/` logo linkleri (`/`, `/en/`) düzeltildi; statik şehir sayfası şablonu ve sitemap sayfaları güncellendi
- [x] Eski içerik temizliği: İmsakiyem/matematiksel motor metinleri Aladhan + çevrimdışı Diyanet (82 il/973 ilçe), Kaza, ikamet, widget ailesi, Wear kuyruğu, Güneşle Kıble, JSON yedek, GPLv3 ile güncellendi
- [x] Footer lisans hatası düzeltildi (GPLv3 açık kaynak + Gizlilik + Kaynak Kodu linkleri); TR/EN gizlilik sayfaları yeni paletle yenilendi
- [x] `app.js` canonical şehir URL'leri `/sehir/{city}/` ve `/en/city/{city}/` düzeltildi; fallback sürüm 1.3.7; `version.json` güncel release (v1.3.7) ile yenilendi

### F19 — Yayın Sertleştirme, Play Console Yayını & Otomatik CI/CD ✅ (28 Ara 2026)
- [x] **R8/ProGuard kritik düzeltmeler:** `DistrictDb` (app+wear), `AppBackup`/`BackupSettings`/`BackupZikir` ve top-level `co.gorkem.namaz.util.VersionInfo` keep kuralları eklendi; ölü `service.WearPrayerData**` temizlendi.
- [x] **Phone/Wear `versionCode` ayrımı:** Aynı paket (`co.gorkem.namaz`) için Phone `base * 10` (`180`), Wear `base * 10 + 1` (`181`); Fastlane changelogs `180.txt`. `app` release `ndk.debugSymbolLevel = "SYMBOL_TABLE"`.
- [x] **Play politikası & hijyen:** `USE_EXACT_ALARM`, `ACCESS_BACKGROUND_LOCATION` ve ölü `FileProvider`/`file_paths.xml` kaldırıldı; Play kurulumunda `UpdateBanner` otomatik gizlenir; Wear `allowBackup="false"`, `WearNetworkModule` HTTP logu `BuildConfig.DEBUG` ile sınırlandı, gerçek `drawable-nodpi/tile_preview.png` eklendi.
- [x] **Kaza SQL optimizasyonu:** `QadaPrayerDao.getLatestUndone` (`LIMIT 1`) + 1000'lik chunk insert (`QadaRepositoryImpl`).
- [x] **İmzalama & cihaz testi:** Kalıcı `namaz-release.jks` Upload Key oluşturuldu, `KEYSTORE_*` secrets yüklendi; imzalı `app-release.apk` (`180`, R8 açık) Pixel 9 Pro'da doğrulandı (0 hata).
- [x] **Play Console:** Phone (`180`) + Wear OS (`181`) Dahili testte yayında; Kapalı test - Alpha (`180`, 177 ülke, Tam ekran intent: "Diğer") incelemeye gönderildi.
- [x] **CI/CD:** `release.yml` (test/mirror kapısı, ARM APK + all-ABI AAB, opsiyonel Cloudflare Pages, `r0adkll/upload-google-play@v1` ile `internal` + `wear:internal` + R8 `mapping.txt`) + `play-deploy.yml` (manuel kanal seçmeli deploy) + `PLAY_SERVICE_ACCOUNT_JSON` secret'ı eklendi. Detay: `docs/18-play-console-yayin.md`.

## F20 — v2.1.0: Onboarding, Hicri Tarih Komplikasyonu ve İyileştirmeler ✅ (29-30 Aralık 2026)

- [x] **Onboarding:** `ui/screens/onboarding/OnboardingScreen.kt` + `OnboardingViewModel.kt`; ilk açılışta tanıtım, izinler, kaynak seçimi ve konum yönlendirmesi; `onboarding_completed` tercih anahtarı; `NamazMotion` ile sayfa geçiş animasyonları.
- [x] **Hicri günün akşamla ilerlemesi:** `hijriChangeAtMaghrib` tercihi (varsayılan `true`), `HijriDateAdjuster` güncellemesi, Ayarlar → Hicri takvim anahtarı, yedek kapsamı ve testler.
- [x] **Widget'larda Hicri tarih:** ana widget, Mini ve Günlük Liste'de hicri tarih satırı (`NamazWidget.kt`, `WidgetLayout.kt`, `WidgetFamily`, `WidgetLayoutResolutionTest`).
- [x] **Wear komplikasyonları yenilendi:** `PrayerComplicationService`, `PrayerCountdownComplicationService`, `HijriDateComplicationService` (3 komplikasyon); önizleme modelleri ve testleri (`HijriDateComplicationTest`, `PrayerComplicationPreviewTest`, `PrayerWindowProgressTest`).
- [x] **İngilizce arayüz düzeltmeleri:** pusula yönleri, tesbihat başlığı, şehir araması; TR/EN string mirror 470 anahtar.
- [x] **CI/CD ve sürüm:** `release.yml` / `play-deploy.yml` / `deploy-website.yml` sertleştirme ve düzeltmeleri; `v2.1.0` tag'i (29 Aralık 2026), GitHub Release'te 4 asset (`Namaz-2.1.0-{app,wear}-release.{apk,aab}`), `versionCode` 190/191, `fastlane/.../changelogs/190.txt`.
- [x] **Test durumu:** 50 test dosyası, 335 `@Test` (app 33/222, wear 13/78, core 4/35); `./gradlew test` ve string mirror yeşil.

## Sonraki Agent İçin Notlar / Bilinen Sınırlamalar

> Güncel ve bakımlı liste [`08-bilinen-sorunlar-tech-debt.md`](08-bilinen-sorunlar-tech-debt.md) içindedir. Aşağıdaki kısa notlar tarihsel bağlamı korur.

1. **Artık yıl:** `signatureDayIndex()` leap yılların Mart–Aralık günlerini non-leap indeksine eşler. Farklı ilçelerde resmi Diyanet takvimiyle geniş doğrulama ileride yapılmalı.
2. **Yurt dışı offline:** Offline motor yalnızca Türkiye ilçeleri için birebir kalibre. Diğer ülkelerde Aladhan online birincil; çevrimdışı fallback astronomik yaklaşımdır.
3. **Tam ekran alarm Play politikası:** `USE_FULL_SCREEN_INTENT` alarm/hatırlatıcı gerekçesiyle manifest'te; Play Console gerekçesi güncel tutulmalı, kullanıcı ayardan kapatabilir.
4. **Kaza sync kuyruğu:** Saatte bekleyen işlemler UUID'li `pending_qada_actions` kuyruğunda tutulup bağlantı gelince batch mesajla gönderiliyor (birim testli). Fiziksel/paired cihazla uçtan uca doğrulama hâlâ yapılmalı.
5. **Kaza veri modeli:** Her borç 1 satır (`qada_prayers`). 80 yıllık borç hesaplama 146.000 satır ekler; 1000'lik chunk insert yapılıyor, çok büyük yıllar yavaş olabilir. İleri iş: vakit başına `count` kolonlu özet tablo.
6. **Wear komplikasyon/tile:** 3 komplikasyon (Vakit, Geri Sayım, Hicri Tarih) + tile mevcut; kaza bilgisi komplikasyonda yoktur, Wear'da Kaza ekranı butonla/deep link ile açılır.
7. **Wear fontları:** Playfair/Amiri sadece app'te; Wear sistem fontu kullanıyor (boyut için).
8. **Ertelenen fiziksel cihaz testleri:** Telefon↔Wear gerçek Data Layer senkronu, planlı bildirim/ezan/ikamet, sessize alma penceresi, kilit ekranı alarm, widget turu, karanlık/EN görsel turu release öncesi yapılmalı.

## Hızlı Doğrulama Komutları

```bash
./gradlew test
./gradlew :app:assembleDebug :wear:assembleDebug
./gradlew :app:lintDebug :wear:lintDebug
python3 scripts/check_string_mirror.py
```

## Değişen / Eklenen Ana Dosyalar

**Yeni (F12):** `service/NamazWidgetFamily.kt`, `res/xml/namaz_mini_widget_info.xml`, `res/xml/namaz_list_widget_info.xml`, test: `WidgetFamilyTest.kt`.

**Yeni (F11):** `core/.../HijriDateAdjuster.kt`, `core/src/test/.../HijriDateAdjusterTest.kt`, `ui/screens/settings/HijriSettingsGroup.kt`.

**Yeni (F10):** `PrayerAlertResolver.kt`, `PrayerExtrasResolvers.kt`, `PrayerSilenceReceiver.kt`, `PrayerAlertSettingsGroup.kt`, test: `PrayerAlertResolverTest.kt`, `PrayerExtrasResolversTest.kt`.

**Yeni (F9):** `IqamahCalculator.kt`, `IqamahCalculatorTest.kt`, `IqamahSettingsGroup.kt`.

**Yeni (F7):** `domain/model/AppBackup.kt`, `data/backup/BackupCodec.kt`, `domain/usecase/BackupUseCase.kt`, `ui/screens/settings/BackupSettingsGroup.kt`, `core/.../QiblaSolar.kt`, `core/src/test/.../QiblaSolarTest.kt`, `app/src/test/.../BackupUseCaseTest.kt`, `ui/screens/settings/SystemHealthCard.kt`, `wear/.../PrayerQadaComplicationService.kt`, `scripts/e2e.sh`, `scripts/e2e_test.py`, `docs/15-test-ortami-ve-e2e.md`.

**Yeni:** `core/.../offline/DiyanetOfflineEngine.kt`, `core/src/main/resources/diyanet_offline_db.json`, `core/src/test/.../DiyanetOfflineEngineTest.kt`, `QadaHistoryEntity.kt`, `QadaHistoryEntry.kt`, `QadaDebtCalculator.kt`, `KazaScreen.kt`, `KazaViewModel.kt`, `ZumrutComponents.kt`, `PrayerAlarmActivity.kt`, `PrayerAlarmActionReceiver.kt`, `WearActionListenerService.kt`, `WearQadaScreen.kt`, `app/schemas/.../8.json`, `QadaDebtCalculatorTest.kt`.

**Silinen:** app/wear `ImsakiyemApiService.kt`, `ImsakiyemResponse.kt`, wear `PrayerTimesResponse.kt`.

**Önemli güncellemeler:** `NamazApp.kt`, `AppRoute.kt`, `HomeScreen.kt`, `HomeViewModel.kt`, `PrayerHeroCard.kt`, `PrayerTimesList.kt`, `PrayerTimeRepositoryImpl.kt`, `QadaRepositoryImpl.kt`, `NotificationHelper.kt`, `PrayerNotificationScheduler.kt`, `PrayerNotificationWorker.kt`, `WearSyncManager.kt`, `WearDataLayerService.kt`, `WearPrayerRepository.kt`, `WearHomeScreen.kt`, `WearViewModel.kt`, `WearZikirmatik*`, `Color.kt`, `Type.kt`, `PrayerColors.kt`, `ZikirProgressRing.kt`, `SettingsScreen.kt`, `NotificationSettingsGroup.kt`, iki dilde `strings.xml`, `app/wear build.gradle.kts`.
