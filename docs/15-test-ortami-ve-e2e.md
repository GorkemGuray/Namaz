# 15 — Test Ortamı ve Uçtan Uca (E2E) Test Kılavuzu

> Bu doküman, telefon + Wear OS emülatörlerinde uçtan uca test ortamının nasıl kurulacağını, otomatik E2E scriptini ve manuel testleri anlatır.

## 1. Gereksinimler

- macOS + Android SDK + `adb` + `android` CLI (`~/.local/bin/android`) PATH'te
- AVD'ler: `Medium_Phone_API_36.1` (1080×2400, Türkçe) ve `Wear_OS_XL_Round` (450×450, İngilizce)
- Derlenmiş APK'lar: `app/build/outputs/apk/debug/app-debug.apk`, `wear/build/outputs/apk/debug/wear-debug.apk`

Emülatör durumu:

```bash
android emulator list
adb devices
```

Tek seferlik başlatma (iki terminal veya arka planda):

```bash
android emulator start Medium_Phone_API_36.1
android emulator start Wear_OS_XL_Round
```

> Not: `android emulator start` komutu cihaz tamamen açılana kadar bekler. `Medium_Phone_API_36.1` ilk kurulumda/sıfırlamada açılışta sistem dilini Türkçe kabul eder; Wear emülatörü İngilizce olduğu için E2E kontrol metinleri iki dile göre yazılmıştır.
> Disk dolarsa (`INSTALL_FAILED_INSUFFICIENT_STORAGE`) emülatörü kapatıp `emulator -avd Medium_Phone_API_36.1 -wipe-data` ile sıfırlamak gerekir (debug APK ~253 MB açılmış boyut ister).

## 2. Otomatik E2E Testi

Tek komut (gerekiyorsa APK derler, emülatör yoksa başlatır, bitince kendi başlattıklarını kapatır):

```bash
scripts/e2e.sh
```

Seçenekler:

```bash
SKIP_BUILD=1 scripts/e2e.sh                 # yeniden derlemeden çalıştır
scripts/e2e.sh --skip-wear                  # sadece telefon
SKIP_BUILD=1 scripts/e2e.sh --skip-install  # APK kurulumunu ve veri sıfırlamayı atla
python3 scripts/e2e_test.py --keep-state    # uygulama verisini silmeden çalıştır
```

> Script varsayılan olarak her çalıştırmada uygulama verisini sıfırlar (`pm clear`) ve izinleri yeniden verir; bu sayede E2E deterministik olur. İlk klavye açılışında çıkabilen "Try out your stylus" sistem penceresi script tarafından kapatılır ve `stylus_handwriting_enabled=0` ayarlanır.

Script doğrudan da çalıştırılabilir (emülatörler açıkken):

```bash
python3 scripts/e2e_test.py --phone emulator-5554 --wear emulator-5556
```

Ekran görüntüleri `build/e2e/` altına kaydedilir (`phone_*.png`, `wear_*.png`).

### Neyi test ediyor? (16 adım, uçtan uca)

**Telefon (TR):**
1. Vakitler ekranı + vakit listesi açılır (izin diyalogları kapatılır).
2. Hero kart, geri sayım, kaynak çipi ("Aladhan • çevrimdışı yedekli" / "Diyanet • çevrimdışı").
3. Tesbihat sekmesi → rehberli akış → Serbest Sayaç + medallion.
4. Kaza: 5 vakit satırı, `+` → "Geri Al" snackbar'ı → geri al; Borç Hesapla → "1 yıl" → "Her vakit için öneri: 365" → iptal.
5. Kıble sekmesi + Takvim (geri okuyla Vakitler'e dönüş).
6. Ayarlar: Sistem Sağlığı kartı, bildirimleri açma, **sürekli geri sayım bildirimi** (`dumpsys notification` ile `namaz_ongoing_countdown` doğrulaması), **Alarmı Test Et** → tam ekran "Vakit Geldi" → Durdur, **Veri Yedeği** butonlarının varlığı.
7. Veri kaynağı: Diyanet Çevrimdışı ↔ Aladhan geçişi ve kaynak çipi.
8. Uçak modu: Aladhan seçiliyken ağ kapalı yeniden açılışta offline Diyanet yedeğiyle vakitlerin gelmesi.
9. Şehir arama + seçim: konum seçici → "silivri" → "İstanbul / Silivri, Türkiye" sonucu; seçince Vakitler'de Silivri görünür (çevrimdışı TR ilçe araması).
10. Kıble sekmesi: manuel Silivri konumuyla pusula ve **"Güneş yönü: ... • Kıble: ..."** çapraz kontrol satırı görünür.
11. Logcat'te FATAL kontrolü.

**Wear OS (EN, temiz veri):**
12. Ana ekran + bağımsız offline Diyanet vakitleri (Fajr, Dhuhr...).
13. `open_route=qada` deep link ile Kaza ekranı.
14. Kaza `+` / `−` ve toplam borç güncellemesi.
15. Uygulamayı kapatıp açınca kaza sayacının kalıcılığı.
16. Logcat'te FATAL kontrolü.

### Bilinen test sınırlamaları (manuel test gerekir)

- **Telefon ↔ Wear gerçek Data Layer senkronu:** İki emülatör paired değilse mesaj/DataItem köprüsü fiziksel cihazda veya Wear eşleştirmesi yapılmış emülatörde test edilmeli. Birim testleri `WearDataLayerParseTest`, `WearPrayerRepositoryTest`, `WearSyncMappingTest`, `QadaPendingQueueTest` ve `WearQadaPayloadParseTest` kapsar. Kuyruk: saatte `+`/`−` yap → telefon yokken DataStore `pending_qada_actions` dolu kalır → paired telefon bağlanınca batch mesaj gönderilir ve telefon tek seferde uygular.
- **Widget:** `adb shell cmd appwidget` ile widget ekleme desteklenmiyor; ana ekranda manuel eklenip tema/kerahat/Chronometer kontrol edilmeli.
- **Gerçek zamanlı vakit bildirimi:** Vakit saati gelmeden WorkManager/Alarm tetiklenmesi manuel beklenir; **Alarmı Test Et** butonu tam ekran alarmı, "Sesi Dene" bildirim + ezan sesini doğrular.
- **Dil/tema/karanlık mod:** E2E varsayılan TR/EN ve Emerald temasıyla çalışır; Karanlık/Galaksi temaları ve İngilizce telefon arayüzü manuel veya ayrı senaryoyla kontrol edilmelidir.
- **Kıble pusulası:** Emülatörde manuel şehir seçilerek pusula + güneş çapraz satırı doğrulanır; manyetometresiz cihazdaki "Güneşle Kıble" kartı ve gerçek pusula hizalanması fiziksel cihazda test edilmelidir.
- **Veri yedeği dosya seçici:** SAF sistem dosya seçici UI'ı E2E'de otomatik sürülmez; dışa/içe aktarma kodu `BackupUseCaseTest` ile, dosya seçici akışı manuel test edilir.

## 3. Manuel Test Kontrol Listesi

- [ ] Temiz kurulum: uygulama ilk açılışta onboarding akışı, konum/bildirim izinleri; arka plan konum izni istenmez; varsayılan konum (İstanbul) veya manuel seçim akışı görünür.
- [ ] Diyanet Çevrimdışı seçiliyken uçak modunda tüm vakitler cihazda hesaplanır (Aladhan'a istek yok).
- [ ] Aladhan seçiliyken internet kesilince offline Diyanet yedeği devreye girer.
- [ ] Tam ekran alarm: kilit ekranı üzerinde açılır, Durdur/Ertele çalışır; vakit bitimine 15 dk kala Ertele gizlenir.
- [ ] Bildirimden Durdur/Ertele aksiyonları çalışır; ezan sesi kademeli yükselir.
- [ ] Sürekli Chronometer bildirimi sıradaki vakte geri sayar; kapatılınca kaybolur.
- [ ] Kaza: 5 vakit borç ekle/azalt/geri al/geçmiş/borç hesaplama/tümünü sıfırla; uygulama yeniden başlatılınca kalıcı.
- [ ] Widget ailesi: ana ekrana üç widget türünü de ekle — **Mini (1×1)** sıradaki vakit/saati, **Günlük Liste** günün 6 vaktini sıradaki satır vurgulu gösterir; dakikalık güncelleme ve vakit geçişinde üçünün de yenilendiğini doğrula. *(Emülatörde ekleme + çizim + dakikalık Chronometer doğrulandı: `build/e2e/widget_*.png`; kaldırma sonrası alarm iptali ve vakit geçişi fiziksel cihazda kontrol edilecek.)*
- [ ] Hicri takvim düzeltmesi: Ayarlar → Hicri takvim'de -3..+3 seç; Vakitler hero'sundaki hicri tarihin seçilen gün kadar kaydığını, ay/yıl sınırında doğru geçtiğini doğrula.
- [ ] Uyarı modu: Ayarlar'da vakit başına Varsayılan/Bildirim/Ezan/Sessiz seç; "Sessiz" seçilen vakit bildirim üretmez, "Ezan" seçilen vakit global ses kapalıyken bile ses çalar.
- [ ] Sessize alma: Switch aç, öncesi/süre seç; cihazda Rahatsız Etmeyin erişimi ver ve pencere başında/bitişinde telefonun sessize alınıp eski haline döndüğünü doğrula (fiziksel cihaz).
- [ ] İkamet bildirimi: İkamet açıkken vakit ikamet saatinde "İkamet Vakti" bildirimi gelir.
- [ ] İkamet sayacı: Ayarlar'dan aç, 5/10/15/20 dk seç; Vakitler hero'sunda aktif/kuşlukta sıradaki vakit için ikamet saati görünür.
- [ ] Veri Yedeği: JSON dışa aktar → dosyayı sakla → verileri değiştir → geri yükle → ayarlar/kaza/zikirler geri gelir; bozuk dosya hata verir.
- [ ] Kıble: manuel konumla Güneşle Kıble kartı (gündüz yön tarifi, gece uyarısı); pusula modunda güneş çapraz satırı.
- [ ] Tesbihat: rehberli kısa/uzun akış, medallion serbest sayaç, tur tamamlanınca haptik, ekran döndürme.
- [ ] Ayarlar: Sistem Sağlığı kartı izin durumlarını doğru gösterir, "Aç" butonları ilgili sistem ekranına gider.
- [ ] Tema: 11 tema ve karanlık mod; özellikle Kaza/Tesbihat/Ayarlar kontrastı.
- [ ] Dil: TR ↔ EN geçişi, bildirimlerde ve Wear'da dil senkronu.
- [ ] Wear: bağımsız vakitler, kaza ekranı, zikirmatik medallion, tile + 3 komplikasyon (Vakit, Geri Sayım, Hicri Tarih), `open_route=qada` deep link.

## 4. Birim / Derleme / Lint Kapıları

```bash
./gradlew test
./gradlew :app:assembleDebug :wear:assembleDebug
./gradlew :app:lintDebug :wear:lintDebug
python3 scripts/check_string_mirror.py
scripts/e2e.sh
```

## 4.1 Ertelenen Fiziksel Cihaz Testleri (sonraya bırakıldı)

- Telefon ↔ Wear gerçek Data Layer senkronu (kaza kuyruğu, tema/dil) — paired emülatör veya fiziksel cihaz gerekir.
- Gerçek manyetometre ile kıble pusulası hizalanması.
- Kilit ekranı üzerinde tam ekran alarm + Ertele/Durdur.
- Ana ekran widget ekleme, tema/kerahat/Chronometer görünümü.
- Karanlık tema (KARANLIK/GALAKSI vb.) ve İngilizce arayüz görsel turu.

### 4.2 Fiziksel Cihaz Test Turu Sırası (öneri)

1. **Kurulum:** Telefona `Namaz-*-app-debug.apk`, saate `Namaz-*-wear-debug.apk` kur; bildirim + kesin alarm + konum izinlerini ver, batarya optimizasyonunu kapat.
2. **Temel akış:** Vakitler (Aladhan + Diyanet çevrimdışı), uçak modu, kaza ekle/geri al, borç hesaplama, tesbihat, kıble.
3. **Alarm/bildirim:** Tam ekran alarm kilit ekranında açılır, Durdur/Ertele (vakit bitimine 15 dk kala Ertele yok), ezan sesi kademeli, sürekli Chronometer bildirimi.
4. **F10 uyarı deneyimi:** Vakit başına mod (Sessiz → bildirim yok, Ezan → global ses kapalıyken ses çalar); Rahatsız Etmeyin erişimi verip sessize alma penceresinin başında/bitişinde telefonun sessize alınıp eski haline döndüğünü doğrula; ikamet bildirimi.
5. **F9/F11:** İkamet sayacı hero + ayarlar; hicri ±3 düzeltme ve ay/yıl sınırı.
6. **F7:** Veri yedeği JSON dışa/içe aktarma (dosya seçici), geri yükleme; kıble manyetometre pusulası hizalanması + güneş çakışması.
7. **Widget ailesi:** Üç widget'ı ekle, boyutlandır, ana widget ayarlarını değiştir, dakikalık güncelleme + vakit geçişi, kaldırınca dakikalık alarm duruyor mu.
8. **Wear (paired):** Telefon → saat vakit/tema/dil sync; saatten kaza +/- → telefonda görünür; telefon kapalıyken saatte kaza ekle → telefona bağlanınca kuyruk gönderilir; Wear kaza deep link, tile/komplikasyonlar, zikirmatik, kıble.
9. **Görsel tur:** 11 tema + karanlık temalar, TR/EN arayüz ve bildirimler, tablet/foldable yön değişimi.

Bu maddeler release öncesi fiziksel cihaz turunda işaretlenmeli.

## 5. Bu Turda Eklenen Test Altyapısı Dışı İyileştirmeler

- `SystemHealthCard`: Ayarlar → Sistem Sağlığı (bildirim izni, kesin alarm izni, pil optimizasyonu + sistem ayarına yönlendirme).
- Ayarlar'da bildirim satırları (ezan sesi, tam ekran alarm, sürekli geri sayım) tüm satıra tıklanabilir hale getirildi (`toggleable`, erişilebilirlik).
- **Alarmı Test Et** butonu: tam ekran alarm ekranını anında açar.
- `scripts/e2e.sh` + `scripts/e2e_test.py`: otomatik emülatör başlatma, APK kurulumu, 15 adımlık E2E, ekran görüntüsü ve logcat FATAL kontrolü.
- Bu tur: Veri Yedeği/Geri Yükleme (`BackupUseCase`, SAF UI), Güneşle Kıble (`QiblaSolar` + kart), Kıble manuel konum/GPS timeout düzeltmesi.
- Önceki tur: artık yıl imza düzeltmesi, Wear kaza deep link'i (`open_route=qada`; o dönemdeki kaza komplikasyonu v2.1.0'da Hicri Tarih komplikasyonuyla değiştirildi), Sistem Sağlığı kartı, Alarmı Test Et.


## 6. Fiziksel Cihaz Testi — 27 Ara 2026 (Pixel 9 Pro + Galaxy Watch7)

Cihazlar: Pixel 9 Pro (Android 17, kablosuz ADB), SM-L310 Galaxy Watch7 (Wear OS, kablosuz ADB, paired).

### Doğrulananlar
- [x] Telefon + Wear debug APK kurulumu; izinler (bildirim, konum) ve Sistem Sağlığı "Hazır".
- [x] Vakitler, canlı hero geri sayımı, Tesbihat, Kaza, Takvim (Aralık 2026), Ayarlar.
- [x] Kıble gerçek manyetometre: 150° GD, sapma 155°, "Sensör doğruluğu: Orta", "Güneş yönü: 203° • Kıble: 150°" canlı.
- [x] İkamet sayacı: 15 dk seçimi → hero "Öğle • İkamet: 13:28".
- [x] Uyarı modu: İmsak → Sessiz seçimi kaydedildi.
- [x] Sessize alma: switch açıldı; Rahatsız Etmeyin erişimi sistem ekranından verildi, "Erişim ver" uyarısı kayboldu; Öncesi/Süre seçenekleri göründü.
- [x] Hicri düzeltme: +1 → hero "18 Recep 1448" → "19 Recep 1448".
- [x] Tam ekran test alarmı: "Vakit Geldi / Öğle / 13:05 / İstanbul / 10 dk Ertele / Durdur" açıldı, Durdur çalıştı; ekran kapatılıp açıldığında alarm ekranı önde göründü.
- [x] Veri yedeği: SAF ile `/sdcard/Download/namaz-yedek-2026-12-27.json` oluştu; JSON schema 1 doğru; F9–F11 ayarları (iqamah, alertModes, silence, hijriOffsetDays) ikinci dışa aktarımda yedeğe girdi.
- [x] Yedek geri yükleme: dosya seçici → özet diyaloğu → Onayla → tüm ayarlar geri geldi (ikamet, İmsak Sessiz, sessize alma, hicri +1).
- [x] Eski v1 yedek (F9–F11 alanları yok) geri yüklendi; geriye dönük uyumlu, ayarlar temizlendi.
- [x] Widget (fiziksel): ana widget eklendi, ayar ekranından "Geniş (Sabit)" seçilip kaydedildi (`widget_layout_2`), launcher'da doğru çizildi; Mini 1×1 eklendi ve dakikalık geri sayım 33→30 dk güncellendi.
- [x] Telefon → Wear: vakit/konum/geri sayım senkronu ("Telefondan senkronize", İstanbul - Silivri, ikindi 20:xx).
- [x] Telefon kaza +1 → Wear "Kaza · 1" ve Wear Qada ekranında İmsak 1.
- [x] Wear Qada deep link (`--es open_route qada`) doğrudan Qada ekranını açtı.
- [x] Wear'da İmsak + → toplam 3, telefon Kaza ekranında anında 3 ("Güncellendi: İmsak").

### Sorunlar / Doğrulanamayanlar
- [!] **F8 çevrimdışı kuyruk fiziksel testi (ilk deneme):** Saatte uçak modu açılıp hızlı bir + dokunuşu zamanlandı; bağlantı dönüşünde telefonda beklenenden fazla kaza eklendi (İmsak 3→7, Öğle 0→1, İkindi 0→1). Otomatik dokunuş/gecikmeli event kaynaklı olabilir; F8b ile kuyruk işlem kimliği + telefon dedupe + CapabilityClient bağlantı tetiklemesi eklendi. **Temiz paired cihaz testi ile yeniden doğrulanacak.**
- [ ] Planlı vakit bildirimi + ezan sesi + ikamet bildirimi gerçek zamanı gelince test edilmedi (test alarmı doğrulandı).
- [ ] Sessize alma penceresinin gerçek başlangıç/bitiş anı beklenmedi (erişim izni ve ayar UI doğrulandı).
- [ ] Günlük Liste widget'ı fiziksel launcher'da boş alan bulunamadığı için eklenemedi (emülatörde doğrulandı).
- [ ] Wear tile, komplikasyonlar, zikirmatik, kıble ekranları; tema/karanlık/İngilizce görsel tur; uçak modu offline vakitler telefon fizikselinde ayrıca çalıştırılmadı.

### Fiziksel testte bulunan ve düzeltilen kod sorunu
- Veri yedeği yeni F9–F11 ayarlarını kapsamıyordu → `BackupSettings`/`BackupUseCase` genişletildi, eski v1 yedekler için `prayerAlertModes` null güvenli yapıldı (F7b).
