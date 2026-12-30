# 12 — Rakip Uygulama Analizi ve Ürün Yol Haritası

> **Arşiv notu (30 Aralık 2026):** Bu doküman tarihsel planlama/analiz kaydıdır; güncel durum ve teknik ayrıntılar için `README.md`, `docs/00`–`docs/08` ve `docs/14`–`docs/18` dosyalarına bakın.


> Tarih: Aralık 2026 · Kapsam: `example apps/` içindeki 3 uygulama · Amaç: kendi uygulamamıza (Namaz Vakitleri) alınabilecek özellikleri, iyileştirme alanlarını ve öncelikli planı çıkarmak.
>
> Bu doküman bir inceleme ve planlama çıktısıdır; uygulama kodunda değişiklik yapılmamıştır.

## 0. İncelenen Paketler ve Yöntem

| # | Uygulama | Paket | Sürüm | Boyut | Teknoloji | Kaynak |
|---|----------|-------|-------|-------|-----------|--------|
| 1 | **Mihrab** | `com.prayer_times` | 2.47.0 (353) | ~124 MB APK (universal) | React Native 0.89 + native Kotlin | Açık kaynak (AGPL-3.0) — `Mihrab-main/` |
| 2 | **Prayer Times (Hisab)** | `com.reworewo.prayertimes` | 3.8.3 (742) | ~15.9 MB XAPK | Native Kotlin + XML Views, Room, Retrofit, Gson, EventBus, Play Billing, Firebase | Kapalı kaynak (APK analizi) |
| 3 | **Kur'an Kütüphanesi** | `com.quran.library` | 3.4.8 (348) | ~80 MB XAPK | Flutter (Dart AOT) + native Kotlin dua modülü | Kapalı kaynak (APK analizi) |

Yapılan incelemeler:
- APK/XAPK açma, `aapt badging`, manifest izin/component envanteri (`apktool`).
- Java/Kotlin katmanı için `jadx` ile decompile; sınıf, string, servis ve receiver analizi.
- Flutter uygulamasında `libapp.so` string taraması + `flutter_assets` envanteri + native Kotlin `com.quran.library.prayer` sınıfları.
- Mihrab için doğrudan GitHub kaynak ağacı, `ARCHITECTURE.md`, `docs/features.md`, `docs/prayer-times-sources.md`, `docs/design/principles.md`, test ve native Android modülleri.
- Kendi uygulamamız için `AGENTS.md`, `docs/07`, `docs/08`, `docs/10`, `docs/11` ve `:core` hesap motoru karşılaştırması.

---

## 1. Uygulama Profilleri

### 1.1 Mihrab — `com.prayer_times` v2.47.0

**Konum:** "Namaz + İslami yaşam rehberi" (namaz vakitleri, kıble, Kur'an, hadis, zikir, dua, oruç, günlük). Çok geniş kapsam ama vakit doğruluğu ve güvenilirliği ürünün çekirdeği.

**Öne çıkanlar:**
- **Vakit doğruluğu:** `mihrab-methods` ile 28 otorite (Diyanet Türkiye + yurt dışı, Umm al-Qura, Kemenag, Habous, Wifaqul Ulama, vb.) için **0 dakika sapma** iddiası; 83,7 milyon vakit doğrulanmış. 24 hesap yöntemi + kullanıcının kendi Fajr/İsha açıları. Yüksek enlem kuralları (açı oranı, gecenin ortası, 1/7), rakım düzeltmesi, per-vakit dakika offset'i, Hanefi/Şafii/Maliki/Hanbeli Asr, Umm al-Qura Ramazan İsha'sı, Maliki ikinci vakitler (ihtiyari/daruri), gece işaretleri (İslami gece yarısı, gecenin son üçte biri, İsha sonrası ilk üçte bir).
- **Kaynak şeffaflığı:** Hesaplanan yedek devreye girdiğinde kullanıcıya söyler; veri kaynağı istatistik paneli, kaynak atfı, "Automatic" seçimi; ülke dışında seçili yöntemin AlAdhan'a düşmesi.
- **Bildirim/alarm:** 17+ ezan kaydı + kullanıcı kendi sesini import edebilir; vakit başına "ezan / düz bildirim / sessiz" modu; **tam ekran alarm** (kilit ekranı üzerinde), erteleme süresi **vakit penceresi bitmeden** kalan süreye göre kısıtlanır ("son şans" bildirimi); ezanın silent/vibrate modunda alarm sesi olarak çalması; vakit öncesi hatırlatma; **ikamet geri sayımı + ikamet bildirimi**; namaz vakti DND (Jumuah'a özel süre); bildirimden "Log prayer" aksiyonu.
- **Live Activity:** Android 16 durum çubuğu chip'i, sürekli bildirimde 3 tasarım (geri sayım, zaman çizelgesi, ilerleme çubuğu) — native Chronometer / progress style.
- **Widget'lar:** 3 boyut namaz widget'ı + Log Today (streak/practice graph), Hijri, tesbih, okuma; ezandan sonra "12:34 since Dhuhr" sayım yukarı modu; vakit başına renk, dinamik renk, ayarlanabilir arka plan opaklığı, metin rengi, şehir/geri sayım/günün vakitlerini gösterme; widget kendi ayarını tutar.
- **Konum:** Kayıtlı konumlar (otomatik konum alternatifi değil, ikisi birlikte), arka planda gerçek yer değişimi algılama (opt-in), ay görünümünde koordinat yerine şehir adı.
- **Hicri/Ramazan:** Hicri tarihin Maghrib'de dönmesi, standart/Endonezya (NU/Muhammadiyah)/yayınlanan düzeltmeler, yerel Ramazan ilanı akışı, Ramazan sayacı, kandil/özel günler, oruç takibi + kaza oruç borcu, mazeret günleri (excused days), sahur/imsak/iftar/tek geceler bildirimleri, bayram tebriği.
- **Namaz günlüğü:** Vaktinde/geç/missed/kaza + not, pratik ısı haritası (5 vakit × gün), streak, toplu doldurma/geçmişe kayıt, sünnet/revatib takibi, jam' seçeneği.
- **Kıble:** Canlı pusula + sinyal gücü + "telefonu sabit tut" uyarısı + güneşle çapraz kontrol; pusula yoksa açı; "sağa 32° dön" yönlendirmesi.
- **Paylaşım:** Aylık takvim sayfasını görsel veya PDF (QR ile) paylaşma.
- **Diğerleri:** Namaz öncesi/sonrası dua kütüphanesi, zikir hatırlatıcıları (Cuma Al-Kahf, gece Al-Mulk, sabah/akşam zikirleri), Kur'an (Madinah mushaf, tecvid, 59 kari, hıfz, hatim), hadis, kütüphane, senkronizasyon (QR ile eşleşen cihazlar arası, şifreli dosya klasörü), yedekleme/geri yükleme, 13 dil + RTL.
- **Tasarım/UX:** "Calm before clever" ilkeleri; tabular rakamlar; Sky teması (saate göre gökyüzü + gerçek ay evresi/güneş konumu); Minimal mod; Material You + özel tema; ikon seçenekleri; ilk açılış rehberi (kullanıcının kendi vakitleriyle örnek); "What's new" sayfası; veri kaynağı atfı tek dokunuşta.
- **Mühendislik:** 1.000+ test dosyası (~9.000 test çağrısı), a11y scan, locale parity/RTL testi, DST/geri sayım/alarm hata senaryoları, sağlayıcı devre kesici + retry/jitter, p40 güvenlik/şifreli konum saklama, baseline profile.

**Zayıf yönleri / dikkat:** AGPL-3.0 (kod kopyalanamaz; fikirler yeniden yazılmalı), kapsam çok geniş ve React Native kaynaklı ağır APK (~124 MB universal), Wear OS uygulaması yok (iOS watch + Garmin var).

---

### 1.2 Prayer Times (Hisab) — `com.reworewo.prayertimes` v3.8.3

**Konum:** Olgun, widget ve alarm odaklı native Android namaz uygulaması. 60+ dil, Pro abonelik/satın alma, reklamsız değilse de Google servisleri yoğun.

**Öne çıkanlar:**
- **Hesaplama:** 6 temel yöntem (Karachi, ISNA, MWL, Egypt, Umm al-Qura, Moonsighting) + bölgesel (Kemenag, JAKIM, MUIS, **Diyanet**, UOIF) + otomatik (saat dilimine göre) + özel açılar; yüksek enlem (açı, gecenin ortası, 1/7); Duha, Imsak, Jumuah özel saati; **Shafaq** (Abyad/Ahmer/Genel) ile İsha; Ramazan İsha'sı; manuel dakika düzeltmeleri; **rakım** (otomatik Geonames / manuel).
- **Statik tarife (CSV import):** Cami/dernek veya Diyanet basılı takvimini CSV olarak yükleyip kullanma; yıl/yıl yönetimi; "şu an kullanımda" göstergesi.
- **Konum:** Arama (Google Places/ArcGIS), manuel koordinat, zaman dilimi seçimi, **vakit öncesi otomatik konum güncelleme** (foreground service + tam bildirim), arka plan izni ile konum takibi, harita üzerinde işaretçi sürükleyerek kıble yönü.
- **Bildirim/alarm:** Vakit başına ön hatırlatma (X dk önce) + vakit bildirimi; **iki aşamalı ton/medya**; "ezanı rastgele çal/playlist" (Pro); 15+ adhan indirme (jukehost) ve kendi ses dosyası; **tam ekran bildirim** (kilit ekranı, süre, stil); flip-to-stop (telefonu yüzüstü çevirme sensörü); kademeli ses artışı; alarm timeout; ses tuşları; alarm/sessiz akışı; **Auto Silent / DND** vakit başına ayrı başlangıç + süre + Jumuah özel; bildirim otomatik temizleme / sabitleme; cihazı uyandırma.
- **Kişisel ajanda:** Tekrarlayan hatırlatıcılar (belirli günler, her X gün, bir kez), **namaz vaktine göre önce/sonra** konumlandırma (ör. Fajr'dan 30 dk önce), özel ton/DND/sessiz mod, "Upcoming alarms".
- **Widget'lar (5 tip):** Mini 1×1, yatay tam, dikey tam, minimalist tarih+konum, dijital saat; **widget editörü**: yazı tipi/boyut/kalınlık, hizalama, arka plan şekli/opaklık, metin renkleri, vurgu rengi (mevcut/sıradaki), konum/tarih/geri sayım/vakit görünürlüğü, tema entegrasyonu; yeniden yapılandırılabilir, kilit ekranı desteği (`keyguard`), önizleme görseli; **bildirim çubuğunda sürekli vakit/geri sayım bildirimi**.
- **Hızlı erişim:** Uygulama kısayolları (Sessize al 30 dk / 1 sa / 6 sa, Auto silent), **Quick Settings tile** (sıradaki vakit).
- **Hicri/takvim:** Umm al-Qura, Malezya (JAKIM), Endonezya (Kemenag) hicri kaynakları; manuel ±3 gün düzeltme; **Maghrib'de hicri gün değişimi**; aylık takvim + yatay tam ekran; önemli günler (Aşure, Arefe, kandiller, Ramazan 10 günleri, bayramlar, Recep/Şaban/Ramazan başlangıcı) ve bildirimleri; kandil/olay ekleme (Room).
- **Kıble:** Pusula + kalibrasyon rehberi (3 eksende hareket animasyonu), manyetik alan/doğruluk göstergesi, **Google Maps üzerinde kıble yönü ve işaretçi sürükleme**.
- **Cami bulucu:** Yakındaki camiler (Google Places/Esri).
- **Wear:** DataLayer köprüsü, watch resource'ları.
- **Diğer:** Pro satın alma (rastgele ezan/playlist), Google Play Billing, Crashlytics/Analytics, `baseline.prof` (başlangıç profili), DKMA uyum yardımı, 60+ dil, RTL, 15.9 MB boyut.

**Zayıf yönleri:** Kapalı kaynak; AD_ID + Firebase Analytics/Crashlytics + Google Maps/Places bağımlılığı ve ağaç dışı veri paylaşımı; Pro kilitli özellikler; Wear deneyimi telefon köprüsü seviyesinde (bizim bağımsız Wear'ımız geride değil, önde).

---

### 1.3 Kur'an Kütüphanesi — `com.quran.library` v3.4.8

**Konum:** Flutter tabanlı, Kur'an merkezli kapsamlı bir İslami içerik uygulaması; namaz modülü native Kotlin ile ayrı ve güçlü.

**Öne çıkanlar (namaz çevresi):**
- **Namaz vakitleri:** Ayrı ekran, imsakiye, **"Namaz vakitlerini gizle"** (gizlilik/tereddüt modu), sabit bildirim (sıradaki vakit), **widget** (boyut ayarlanabilir).
- **Namaz Mektebi:** 77 ses kaydı (`assets/audio/prayer_school`) ile adım adım sesli/görsel namaz öğrenme içeriği; "Namazda okunanlar"; abdest ve namaz duaları (Hanefi/Şafii ayrımıyla cenaze duaları, kunut, sure başlangıçları vb.).
- **Kaza takibi:** Sadece sayaç değil; **"Namaz Borcu Hesapla"** (borç hesaplama), kaza defteri (`kaza-v1`, senkron anahtarı), özel kaza kalemleri ekleme/çıkarma.
- **Kandil/takvim:** Regaib, Miraç, Berat, Kadir, Mevlid "uzak kandiller" dahil; Ramazan başlangıcı, bayramlar, arefe, aşure; hatim takibi.
- **Kıble (native köprü):** Pusula + **güneş gölgesiyle kıble** (`QiblaSolarAbsence`, `shadowFacingQibla`) — pusula sensörü yoksa/bozuksa güneş azimutuna göre gölge yönünden kıble tayini; cihaz duruşu/doğruluk durumu.
- **Native alarm motoru (`com.quran.library.prayer`):**
  - Vakit başına `PrayerAlertRule`: iki seviye — **lead (vakit öncesi)** ve **on-time**; her biri için ton, mod (`alarm` / bildirim / `silent`), **alarm sürerken tekrar çalma**; Cuma için ayrı kural.
  - `PrayerSilenceConfig` / `PrayerSilenceWindow`: vakit başına sessize alma penceresi (offset + süre), Cuma ayrı.
  - **Tam ekran alarm activity** (`PrayerAlertAlarmActivity`): kilit ekranı üstünde, ekranı açar, 10 dakika sonra otomatik kapanır, tek büyük "Durdur" butonu, ses tuşuyla kapatma.
  - `PrayerAlertPlaybackService`: AudioFocus + foreground media playback, bildirimden durdurma; `PrayerCountdownService`: her ekran açılışında kalan süreye adaptif tick (3sn→5dk) ile **sürekli geri sayım bildirimi**.
  - `PrayerPayload`: vakit etiketleri, hicri gün offset'i, Maghrib sonrası hicri gün kayması, günlük vakitler.
- **Zikirmatik ve dualar:** çok kapsamlı dua/ayet kütüphanesi, zikirmatik, Kur'an okuma (Tarteel/kelime anlamı, 32 kdata veri paketi ~24 MB, tefsir/meal, hatim, hafızlık), Firebase bildirimleri.
- **Boyut:** 80 MB XAPK; içeriğin büyük kısmı Kur'an verisi ve sesler.

**Zayıf yönleri:** Kapalı kaynak; dev boyut; Firebase Auth/Messaging/Analytics + AD_ID izni; Wear OS yok; namaz tarafı içerikle iç içe, sade bir "namaz uygulaması" deneyimi değil.

---

## 2. Karşılaştırma Matrisi

| Yetenek | Bizim uygulama | Mihrab | Prayer Times | Kur'an Kütüphanesi |
|---|---|---|---|---|
| Diyanet resmi vakitleri | İmsakiyem API + Room cache | ✅ cihaz içi, 0 dk sapma | ✅ yöntem olarak | ✅ (vakit modülü mevcut) |
| Çevrimdışı güvenilir hesap | Basit local motor (tek yöntem) | ✅ 24 yöntem + yüksek enlem + rakım + offset | ✅ 11+ yöntem, yüksek enlem, rakım | ✅ |
| Kaynak şeffaflığı / fallback bildirimi | Kısmi | ✅ | ✅ | ➖ |
| Statik tarife / CSV import | ❌ | ❌ (hazır tablolar var) | ✅ | ➖ |
| Kayıtlı konumlar | Son 5 şehir | ✅ | ✅ + manuel koordinat/zaman dilimi | ➖ |
| Rakım düzeltmesi | ❌ | ✅ | ✅ otomatik/manuel | ➖ |
| Vakit öncesi hatırlatma | ✅ (15/30/45 dk toplu) | ✅ vakit başına | ✅ vakit başına + kişisel | ✅ lead + on-time |
| Tam ekran alarm (kilit ekranı) | ❌ | ✅ | ✅ | ✅ |
| Vakit başına mod/ton | ❌ (tek kanal) | ✅ | ✅ | ✅ (alarm/bildirim/sessiz) |
| Erteleme (vakit bitimine saygılı) | ❌ | ✅ | ✅ | ✅ (lead tekrar) |
| Namaz vakti DND / auto-silent | ❌ | ✅ | ✅ vakit + Cuma | ✅ vakit + Cuma penceresi |
| İkamet geri sayımı | ❌ | ✅ | ➖ (özel Jumuah) | ➖ |
| Sessiz devamlı geri sayım bildirimi | ❌ | ✅ Live Activity | ✅ notification bar | ✅ foreground service |
| Widget çeşitliliği/özelleştirme | 1 tip + tema | ✅ çoklu + ayar | ✅ 5 tip + editör | ✅ 1 tip |
| Ezandan sonra sayım yukarı | ❌ | ✅ | ➖ | ➖ |
| Quick Settings tile / kısayol | ❌ | ➖ | ✅ | ➖ |
| Kıble pusulası | ✅ gelişmiş canvas + harita | ✅ + güneş çaprazı + yönlendirme | ✅ + harita sürükleme + kalibrasyon | ✅ + güneş gölgesi |
| Aylık takvim paylaşımı (görsel/PDF/QR) | ❌ | ✅ | ➖ (paylaşım metni) | ➖ |
| Hicri düzeltme / Maghrib geçişi | Sadece Diyanet tablosu | ✅ çok kaynak + ilan | ✅ 3 kaynak + ±3 + Maghrib | ✅ offset + Maghrib |
| Kaza takibi | Basit sayaç | ✅ günlük + borç | ➖ | ✅ defter + **borç hesaplama** |
| Namaz günlüğü / streak / grafik | ❌ | ✅ | ➖ | ➖ |
| Namaz öğrenme içeriği | Tesbihat var | ❌ (dua var) | ➖ | ✅ Namaz Mektebi (sesli) |
| Dua kütüphanesi | ❌ (tesbihat içinde sınırlı) | ✅ 100+ | ➖ | ✅ kapsamlı |
| Ramazan / kandil | ✅ sayaç + banner + bildirim | ✅ ilan + oruç + sahur | ✅ kandil bildirimi | ✅ kandil + hatim |
| Wear OS (bağımsız + tile + komp.) | ✅ güçlü | ❌ (Garmin var) | ⚠️ köprü | ❌ |
| Tema/estetik | 11 tema | ✅ Sky + Material You + ikon | ✅ renk özelleştirme | ✅ |
| Gizlilik (izleme yok) | ✅ | ✅ | ❌ Firebase/AD_ID | ❌ Firebase/AD_ID |
| Yedekleme/geri yükleme | ❌ (backup kapalı) | ✅ + P2P sync | ✅ | ✅ |
| Test/CI olgunluğu | 30 test dosyası | ✅ ~1.000 dosya | Bilinmiyor + baseline prof | Bilinmiyor |
| Uygulama boyutu | ~50.9 MB release | ~124 MB universal | ~15.9 MB | ~80 MB |

İşaretler: ✅ var · ⚠️ kısmi · ➖ yok/ilgisiz · ❌ yok.

---

## 3. Bizim İçin En Değerli Fikirler

### 3.1 Doğruluk ve çevrimdışı güven (en yüksek etki)
Mihrab'ın `mihrab-methods` kütüphanesi **MPL-2.0** lisanslı ve **Kotlin portu** mevcut (JS/Python/Swift/Kotlin/Dart). Mihrab uygulaması AGPL olsa da bu kütüphane ayrı lisanslı ve doğrudan kullanılabilir (MPL dosyalarındaki değişiklikler MPL altında paylaşılmalı, lisans/NOTICE eklenmeli).
- Diyanet için cihaz içi **0 dakika sapma** sertifikalı hesap (Türkiye ilçe noktaları + yurtdışı 8.318 nokta + düzeltme listesi) → İmsakiyem API'ye bağımlılık ve rate limit azalır, internet yokken bile resmi saatler tutar.
- Yüksek enlem kuralları, rakım, per-vakit offset, otomatik yöntem seçimi, Umm al-Qura Ramazan İsha'sı.
- Kaynak şeffaflığı: "Diyanet (hesaplandı)" / "İmsakiyem" / "AlAdhan" etiketi, son güncelleme, yedek devreye girince açık uyarı.
- Test vectors: mihrab-methods test vektörleriyle İstanbul/Ankara/Silivri + yurtdışı şehirler; mevcut `PrayerTimeCalculatorTest` genişletilir.

### 3.2 Bildirim ve alarmı üst seviyeye çıkarmak
Bizimkiler şu an basit vakit bildirimi + ezan sesi. Rakiplerde olan:
- **Tam ekran alarm** (kilit ekranı üzerinde açılan Compose Activity, ekranı uyandırır, büyük Durdur/Ertele/Okudum butonları; 10 dk sonra otomatik kapanır).
- **Vakit başına mod**: ezan / bildirim / sessiz / alarm; vakit öncesi hatırlatma süresi vakit başına; ton/ezan seçimi (birden fazla ezan kaydı, kullanıcı sesi import).
- **Erteleme (snooze)** seçenekleri (5/10/15/30 dk) fakat vakit penceresi bitimine göre kısıtlanır; pencere bitmeden "son şans" bildirimi.
- **İkamet sayacı** (vakit + kullanıcının girdiği dakika) ve ikamet bildirimi.
- **Namaz vakti DND** (vakit başlangıcından X dk önce/sonra Y dk; Cuma ayrı) — `ACCESS_NOTIFICATION_POLICY` ile.
- **Sessiz devamlı geri sayım bildirimi** (native `Chronometer` ile pil dostu; widget'ta zaten kullandığımız desen) + Android 16 promoted ongoing / Live Activity benzeri.
- Bildirim aksiyonu: **"Okudum" → günlük/kaza sayacına işle**, "Ertele", "Sessize al".
- Uygulama kısayolları (Sessize al 30dk/1sa/6sa) ve **Quick Settings Tile** (sıradaki vakit / kerahat).

### 3.3 Widget ve ana ekran yüzeyleri
- 4–5 widget tipi: mini 1×1, yatay 4×1, dikey 2×3, minimalist tarih+konum, ajanda/günlük vakit listesi.
- Per-widget ayar: şehir/konum, hicri tarih, geri sayım, günün vakitleri, vurgu rengi, arka plan opaklığı/şekli, tema (app/dinamik/glass), yazı boyutu; **canlı önizleme + yeniden yapılandırma**.
- **Ezandan sonra sayım yukarı**: "12 dk önce ezan okundu" modu (opt-in).
- Kilit ekranı widget kategorisi (destekleyen cihazlarda `keyguard`) ve widget tıklama davranışları (vakit listesine git, sessize al).

### 3.4 Kıble deneyimini tamamlamak
- Mihrab: "sağa 32° dön" yönlendirmesi, sinyal gücü, "telefonu sabit tut" uyarısı, güneşle çapraz kontrol.
- Kur'an Kütüphanesi: **güneş gölgesiyle kıble** (pusula yoksa/bozuksa güneş azimutu + gölge yönü; evrensel, pil dostu).
- Prayer Times: 3 eksende kalibrasyon animasyonu, haritada işaretçiyi sürükleyerek konum seçme.
- Bizde zaten güçlü canvas pusula + MapLibre harita var; bu 3 fikir mevcut deneyimi belirgin iyileştirir.

### 3.5 Takvim, hicri ve paylaşım
- Aylık takvimi **görsel/PDF olarak paylaşma + QR** (aile, cami panosu, arkadaş).
- Hicri manuel düzeltme (±3), **Maghrib'de hicri gün değişimi**, kaynak seçimi (Diyanet tablosu/Umm al-Qura) ve bunun şeffaf gösterimi.
- Cuma satırı vurgusu, kandil/bayram/arefe/ramazan günleri takvimde ve bildirimlerde; Ramazan imsakiyesi.
- **Statik tarife / CSV import** (cami veya basılı takvim: `vakitler.csv` → Room; birden çok tarife, yıl aralığı, aktif tarife seçimi). Bu, Türkiye'de "bizim cami takvimi farklı" sorununu çözer ve rakipte olmayan bir fark yaratır.

### 3.6 Konum ve kişiselleştirme
- **Kayıtlı konumlar** (isimli, koordinat + saat dilimi + rakım; otomatik konumla birlikte yaşayabilir).
- Çevrimdışı şehir veritabanı (rakiplerde şifreli varlık olarak var; bize ~1–2 MB sıkıştırılmış global/TR liste yeterli) + mevcut API araması; internet yokken arama çalışır.
- Rakım (manuel + gerektiğinde otomatik) ve saat dilimi override.
- Manuel koordinat girişi.

### 3.7 Kaza, günlük ve namaz içeriği
- **Kaza borcu hesaplama** (başlangıç yaşı/tarihi, özel gün çıkarımları, kullanıcının onayladığı kalemler; dini hüküm vermeden "hesap aracı" diliyle) + mevcut sayaçların gelişmiş deftere dönüşmesi, işlem geçmişi, yedekleme.
- İsteğe bağlı **namaz günlüğü** (vaktinde/geç/kaza + pratik grafiği/streak), bildirimden "Okudum" hızlı kaydı; sünnet/ revatib takibi ayrı katman.
- **Namaz Mektebi**: adım adım görsel + sesli namaz rehberi (abdest, kılınış, sureler, dualar); mevcut Tesbihat'ı tamamlar, rakipteki en Beğenilen içerik. İçerik lisansı bize ait/izinli olmalı (kopyalanamaz).
- **Dua kütüphanesi** (namaz sonrası, sabah/akşam, Cuma) ve Cuma Al-Kahf, gece Al-Mulk gibi hafif hatırlatıcılar (opt-in).

### 3.8 Güvenilirlik, yedekleme ve gizlilik
- **Arka plan sağlık merkezi**: bildirim izni, tam alarm izni, pil optimizasyonu, son yenileme, son alarm durumu; tek dokunuşla sistem ayarına gitme; "test bildirimi/test alarmı"; OEM bazlı statik DKMA rehberi (API'ye gerek yok, çevrimdışı liste). Rakiplerin "bildirimler çalışmıyor" sihirbazı gibi.
- **Yedekleme/geri yükleme**: ayarlar, kaza, zikirler, tesbihat durumu, kayıtlı konumlar, tarifeler için JSON export/import (isteğe bağlı şifreli). Android Auto Backup ile hassas verileri dışarıda bırakma ayarı korunur.
- Gizlilik bizim avantajımız: Firebase/Analytics/Ads/AD_ID eklemeyelim; MapLibre ve kendi API'lerimizle devam.
- **Baseline Profile + startup Macrobenchmark** (Prayer Times'ta `baseline.prof` var; Mihrab'da `androidBaselineProfile.test.ts`); soğuk açılış süresi ölçümü.
- **Compose screenshot testleri**, font scale 1.3×/2×, TalkBack, RTL; test sayısını vakit/alarm/DST/geri sayım etrafında artırma; string mirror CI zaten var.
- Boyut: Play AAB/ABI split, R8 zaten aktif; MapLibre'ın boyut maliyetini APK Analyzer ile ölçme; per-ABI GitHub release APK'ları.

### 3.9 UX / tasarım ödünçleri
- Tabular rakamlar (geri sayım/vakitlerde titremesin).
- **Sky teması**: saate göre gökyüzü + güneş/ay konumu — mevcut 11 temaya ek opt-in "Gökyüzü" teması olarak hafif bir sürüm.
- **Minimal mod** (ana ekranda sadece gökyüzü/geri sayım/vakit adı; yukarı kaydırınca vakitler).
- İlk kullanımda kullanıcının kendi vakitleriyle canlı yöntem/konum önizlemesi.
- "What's new" / sürüm notu sayfası (UpdateBanner'ı tamamlar), veri kaynağı şeffaflık paneli, tek dokunuşla yenile.
- Erişilebilirlik: sayaç/vakit gridlerinde `fontScale` sınırlama, semantik başlıklar, renk dışı durum kodları.

---

## 4. Yol Haritası (Önceliklendirilmiş)

> Not: AGENTS kuralları gereği her iş TDD ile (önce test) yapılır, her görev commit ile kapanır; `:core` saf JVM kuralı korunur.

### Faz R1 — Doğruluk ve Çevrimdışı Güven (P0)
| ID | İş | Kaynak | Yaklaşım | Kabul Kriteri |
|----|----|--------|----------|----------------|
| R1-1 | `mihrab-methods` Kotlin portunu `:core`'a entegre et | Mihrab | MPL-2.0 lisans dosyası + Kotlin portu; adaptör `PrayerTimeCalculator` arkasında; Diyanet + temel yöntemler | İstanbul/Ankara/Silivri 2026 test vektörlerinde 0 dk sapma; offline 1 ay üretim |
| R1-2 | Kaynak seçimi + fallback şeffaflığı | Mihrab | `DataSource`: Imsakiyem / AlAdhan / Diyanet-yerel / Statik tarife; UI'da kaynak + "hesaplandı" etiketi + son güncelleme | Kullanıcı hangi kaynağın kullanıldığını tek bakışta görür; fallback'te uyarı |
| R1-3 | Yüksek enlem, rakım, per-vakit offset, otomatik yöntem | Mihrab / Prayer Times | Ayarlar sayfası + `:core` hesap parametreleri | Yüksek enlem tanımlı; offset -10..+10 dk; testler |
| R1-4 | Arka plan sağlık merkezi | Prayer Times | İzin/optimizasyon durum kartı, test bildirimi, DKMA çevrimdışı rehber | Her izin eksikliğinde uygun sistem ayarına yönlendirir |

### Faz R2 — Alarm ve Bildirim Devrimi (P0)
| ID | İş | Kaynak | Yaklaşım | Kabul Kriteri |
|----|----|--------|----------|----------------|
| R2-1 | Tam ekran namaz alarmı | Mihrab / Prayer Times / Kur'an Ktp. | Compose Activity, `showWhenLocked`/`turnScreenOn`, Durdur/Ertele/Okudum, 10 dk timeout; full-screen intent izni | Kilit ekranında açılır; geri tuşu kapatmaz; sesi durdurur |
| R2-2 | Vakit başına uyarı kuralları | Kur'an Ktp. / Prayer Times | `PrayerAlertRule`: mod (ezan/bildirim/sessiz/alarm), ön hatırlatma, ton; Cuma kuralı | 6 vakit ayrı ayrı yapılandırılır; testler |
| R2-3 | Erteleme + pencere bitimi | Mihrab | `snoozeWindow` mantığı: kalan süreye göre seçenekler, "son şans" | Fajr-İsha penceresi dışına erteleme yok |
| R2-4 | İkamet sayacı + bildirimi | Mihrab | Vakit + kullanıcı dakikası; Jumuah ayrı | Geri sayım doğru; opsiyonel bildirim |
| R2-5 | DND / auto-silent pencereleri | Prayer Times / Kur'an Ktp. | `ACCESS_NOTIFICATION_POLICY`; vakit başına offset+süre; Cuma ayrı; geri açma | DND açılıp süre sonunda kapanır |
| R2-6 | Sessiz devamlı geri sayım bildirimi | Mihrab / Kur'an Ktp. | Native `Chronometer` notification; Android 16 promoted ongoing denemesi | Pil ölçümü: tick yok, OS sayar |
| R2-7 | Hızlı erişim | Prayer Times | App Shortcuts (sessize al 30dk/1sa/6sa), QS tile (sıradaki vakit/kerahat) | Kısayol tile'dan çalışır |

### Faz R3 — Deneyim Farkı (P1)
| ID | İş | Kaynak | Yaklaşım | Kabul Kriteri |
|----|----|--------|----------|----------------|
| R3-1 | Widget ailesi + editör | Prayer Times / Mihrab | 4-5 tip; per-widget ayar; canlı önizleme; count-up-after-adhan | Aynı anda farklı ayarlı 2 widget; tema senkronu |
| R3-2 | Aylık takvim paylaşımı | Mihrab | Görsel/PDF + QR; TR/EN; mevcut CalendarScreen kompozisyonundan | Paylaşılan görselde ay + konum + vakitler okunur |
| R3-3 | Hicri geliştirmeleri | Prayer Times / Mihrab | ±3 düzeltme, Maghrib geçişi, Jumuah/Ramazan/kandil işaretleri; SpecialDays tablosu korunur | Guard testi; kullanıcı değişimi anında her yerde |
| R3-4 | Kıble üstü | Mihrab / Kur'an Ktp. / Prayer Times | "Sağa X° dön", güneşle çapraz + gölge modu, kalibrasyon animasyonu, haritada sürükleme | Pusulasız cihazda güneş modu çalışır |
| R3-5 | Kayıtlı konumlar + çevrimdışı arama + rakım | Mihrab / Prayer Times | Room + DataStore; bundled şehir listesi; manuel koordinat; rakım | Uçak modunda arama ve konum değiştirme |
| R3-6 | Statik tarife CSV import | Prayer Times | Parser + Room + aktif tarife; örnek CSV indir/şablon | 365 günlük geçerli CSV yüklenir; bozuk satır raporu |
| R3-7 | Yedekleme/geri yükleme | Mihrab / Kur'an Ktp. | JSON export/import (opsiyonel şifreli), sürüm alanı | Cihaz değişiminde tüm veri geri yüklenir |

### Faz R4 — İçerik ve Bağlılık (P2)
| ID | İş | Kaynak | Yaklaşım | Kabul Kriteri |
|----|----|--------|----------|----------------|
| R4-1 | Kaza defteri + borç hesaplama | Kur'an Ktp. | Sayaçları deftere çevir; başlangıç tarihi/yaş, hariç tutulan günler, özel kalemler; "hesap aracı" dili | Geçmişe dönük düzeltme + özet; veri kalıcı |
| R4-2 | Namaz günlüğü + "Okudum" aksiyonu | Mihrab | Günlük durum + streak + basit ısı haritası; bildirimden/ widget'tan log | Bildirimden tek dokunuşla log; grafik doğru |
| R4-3 | Namaz Mektebi + dualar | Kur'an Ktp. | Adım adım içerik (görsel + ses), sure/dua okunuşu + anlam; lisanslı içerik | Çevrimdışı çalışır; TR/EN |
| R4-4 | Hafif hatırlatıcılar | Mihrab | Cuma Al-Kahf, sabah/akşam zikri, Ramazan imsakiye (opt-in) | Bildirim zamanlaması testli |
| R4-5 | Oruç / mazeret günleri (opsiyonel) | Mihrab | Ramazan + nafile oruç günlüğü, kaza orucu; "excused days" | Veri gizli, dışa aktarılabilir |

### Faz R5 — Altyapı, Kalite ve Polish (P1-P2)
| ID | İş | Kaynak | Yaklaşım | Kabul Kriteri |
|----|----|--------|----------|----------------|
| R5-1 | Baseline Profile + startup benchmark | Prayer Times / Mihrab | Macrobenchmark modülü, cold start ölçümü | Ölçülebilir iyileşme raporu |
| R5-2 | Screenshot + erişilebilirlik testleri | Mihrab | Compose golden test, fontScale 1.3/2.0, TalkBack taraması | CI'da kırılınca build kırmızı |
| R5-3 | APK boyut optimizasyonu | Prayer Times | ABI split/AAB, MapLibre analizi, per-ABI release | Release APK'da ölçülebilir düşüş |
| R5-4 | Sky teması + Minimal mod | Mihrab | Opt-in "Gökyüzü" teması, sadeleştirilmiş ana ekran | Tema değişimi tüm ekranlarda tutarlı |
| R5-5 | Onboarding + What's new + veri paneli | Mihrab | İlk açılışta canlı örnek vakitler; sürüm notları sheet'i; kaynak paneli | Yeni kullanıcı 60 sn'de kurulumu bitirir |
| R5-6 | Dil/RTL genişletme | Mihrab | AR (RTL) ve kalan hardcoded string temizliği (docs/10 UI-3) | RTL'de layout bozulmaz; mirror CI yeşil |

---

## 5. Hızlı Kazanımlar (Düşük Efor / Yüksek Algı)

1. **Sıradaki vakit devamlı bildirimi** (Chronometer geri sayım) — widget'taki native Chronometer mantığının bildirime taşınması; yeni özellik hissi çok yüksek.
2. **"Okudum" bildirim aksiyonu** → basit günlük log + kaza sayacı entegrasyonu.
3. **QS Tile + uygulama kısayolları** (Kıble, Zikirmatik, Sessize al).
4. **Erteleme + vakit bitimine saygı** (mevcut bildirim + alarm altyapısına küçük ekleme).
5. **Kaynak şeffaflık satırı** ("Veri kaynağı: Diyanet • son güncelleme 12:40") — güveni artırır, maliyeti düşük.
6. **Aylık takvim paylaşımı** (mevcut ekranın bitmap/PDF çıktısı).
7. **Rabat + güvenlik sağlık kartı**: eksik izinleri gösteren, sistem ayarına götüren Ayarlar kartı.
8. **Veri yedeği (JSON export/import)** — reinstall/cihaz değişiminde veri kaybını bitirir.
9. **Kıble yönlendirme metni** ("Sağa 32° dön") + güneşle çapraz kontrol ipucu.
10. **Tabular rakamlar** ve font scale sınırlaması (UI-4 listenizdeki kalanlar).

---

## 6. Lisans, Gizlilik ve Risk Notları

- **Mihrab (AGPL-3.0):** Kod satırı kopyalanmamalı. Özellik fikri, UX deseni, algoritma yaklaşımı yeniden yazılabilir. `mihrab-methods` ayrı repo ve **MPL-2.0**; Kotlin portu entegre edilebilir, MPL dosyalarındaki iyileştirmeler MPL ile paylaşılmalı, `NOTICE`/lisans metni eklenmeli. `hijri.json`/correction listeleri de MPL kapsamında.
- **Prayer Times & Kur'an Kütüphanesi (kapalı kaynak):** Sadece özellik/UX incelemesi; varlık (audio, ikon, içerik, kod) kopyalanamaz. Namaz Mektebi sesleri/duaları için kendi lisanslı/kamu malı kaynak bulunmalı.
- **Gizlilik avantajımız:** Rakip ikisinde de AD_ID/Firebase Analytics/Crashlytics var. Bizde kalmasın; yeni özellikler (tam ekran alarm, DND, tile, widget) Google servisi gerektirmez.
- **Play politikası:** `USE_FULL_SCREEN_INTENT` alarm/hatırlatıcı kullanımı için gerekçe ister; `REQUEST_INSTALL_PACKAGES` zaten P2 borç listesinde — gereksiz izinler gözden geçirilmeli.
- **Dini hassasiyet:** Kaza borcu hesaplama, oruç/mazeret ve Maliki ikinci vakitler gibi konularda "hesap aracı, fetva değil" dili; kullanıcıya açıklama ve kaynak.
- **Kapsam:** Kur'an/hadis kütüphanesine dönüşmek bizi ana hedeften uzaklaştırır. Namaz çevresine odaklanmak (vakit, kıble, alarm, günlük, öğrenme, takvim) hem farklılaşma hem bakım maliyeti açısından daha doğru.

---

## 7. Önerilen İlk Adım (Sprint 0 — 1 hafta)

1. `mihrab-methods` Kotlin portu için `:core` spike: lisans/NOTICE, API uyumu, İstanbul/Silivri/Ankara + 3 yurtdışı şehir test vektörü (`T-300`).
2. Tam ekran alarm Activity prototipi + `USE_FULL_SCREEN_INTENT` akışı (`T-301`).
3. Arka plan sağlık kartı + izin yönlendirmeleri (`T-302`).
4. Sıradaki vakit Chronometer bildirimi (`T-303`).
5. Aylık takvim paylaşımı (görsel + QR) (`T-304`).

Bu 5 iş bittiğinde uygulamanın "doğruluk, güvenilirlik ve günlük kullanım" algısı rakiplerin seviyesine çıkar; R3/R4 ile ayrışma başlar.

---

## 8. Açık Kararlar

1. **Kapsam:** Sadece namaz companion (önerilen) mu, yoksa Kur'an/dua içerikli geniş kütüphane mi?
2. **Mihrab-methods:** Diyanet için Imsakiyem API yerine tamamen cihaz içi hesaba geçilsin mi, yoksa API birincil + yerel yedek olarak kalsın mı? (Öneri: cihaz içi birincil, API karşılaştırma/doğrulama için opsiyonel.)
3. **Namaz Mektebi içeriği:** Kendi içeriğimizi üretmek/ldirmek için kaynak/kaynak bütçesi var mı?
4. **Önce hangi faz?** Öneri: R1 → R2 → R3; hızlı kazanımlar R1/R2 ile paralel.
5. **Yayın hedefi:** Sadece Android + Wear mı, ileride iOS/masaüstü (Compose Multiplatform) düşünülüyor mu?