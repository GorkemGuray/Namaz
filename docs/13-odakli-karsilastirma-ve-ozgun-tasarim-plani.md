# 13 — Odaklı Karşılaştırma ve Özgün Ürün/Tasarım Planı

> **Arşiv notu (30 Aralık 2026):** Bu doküman tarihsel planlama/analiz kaydıdır; güncel durum ve teknik ayrıntılar için `README.md`, `docs/00`–`docs/08` ve `docs/14`–`docs/18` dosyalarına bakın.


> Tarih: Aralık 2026 · Kararlar: sadece namaz ekseni (namaz vakitleri + namaz/kaza takibi + namaz tesbihatı), Wear OS ile bütünleşik deneyim, Imsakiyem çıkışı, Aladhan (resmi API) + cihaz içi Diyanet offline motoru, kopya değil ilham + özgün tasarım.
>
> Önceki genel rakip analizi: `docs/12-rakip-analizi-ve-yol-haritasi.md` (kapsam dışı kalan Kur'an/hadis/Namaz Mektebi önerileri buradaki kararlarla iptal edilmiştir).

## 0. Ürün Tezi

**"Namaz etrafında üç sakin, derin ve cihazlar arası tek deneyim: Vakitler — Kaza — Tesbihat."**

- **Kapsam:** Namaz vakitleri (konum, takvim, kerahat, bildirim/alarm, widget, kıble), namaz/kaza takibi, namaz tesbihatı + zikirmatik.
- **Kapsam dışı:** Kur'an okuyucu, meal/tefsir, hadis, kütüphane, Namaz Mektebi, sosyal/hesap ekosistemi.
- **Farkımız:** Telefon ve Wear OS'un aynı tasarım diliyle, veri olarak iki yönlü çalışan bütünleşik deneyimi; reklamsız/izlemesiz; Diyanet için çevrimdışı doğruluk.
- **İlham:** Mihrab'ın vakit doğruluğu ve sakin tasarım disiplini; Hisab'ın alarm/widget olgunluğu; Kur'an Kütüphanesi'nin görsel atmosferi ve dokunsal zikirmatik/kaza fikirleri. **Hiçbiri birebir kopyalanmaz; kod, varlık, font, renk, ikon ve içerik kullanılmaz.**

---

## 1. Karara Bağlanan İlkeler

| Konu | Karar |
|---|---|
| Eksen | Namaz vakitleri + namaz (kaza) takibi + namaz tesbihatı |
| Online vakit | **Aladhan resmi API** (`method=13` Diyanet varsayılan; kullanıcı gerekirse yöntem değiştirebilir) |
| Offline vakit | **zencefilefendi/Diyanet-Offline-Namaz-Vakitleri-Hesaplama** motoru (MIT) — `:core`'a Kotlin portu |
| Imsakiyem | **Kaldırılacak**: servis, DI, stringler, veri kaynağı seçeneği, Wear protokolü |
| Konum | Otomatik GPS + manuel şehir/koordinat; Aladhan için ağ, offline için Diyanet motoru |
| Wear OS | Birinci sınıf: bağımsız çalışma + telefonla iki yönlü senkron + kendi tile/komplikasyonları |
| Tasarım | Kur'an Kütüphanesi'nin "sıcak kâğıt + koyu zümrüt + serif/altın" atmosferinden ilhamla **özgün** "Zümrüt & Kâğıt" tasarım dili |
| Kapsam dışı | Kur'an, hadis, Namaz Mektebi, kütüphane, sosyal özellikler |

---

## 2. Offline Diyanet Motoru — Teknik İnceleme

Kaynak: `github.com/zencefilefendi/Diyanet-Offline-Namaz-Vakitleri-Hesaplama` (MIT).

**İçerik (incelenen `Diyanet_Offline_Motor.html`, ~2.1 MB):**
- 82 il / 973 ilçe kaydı (81 Türkiye ili + örnek olarak ABD/Eugene); 972 ilçede 2190 karakterlik **`har`** dizisi (365 gün × 6 vakit ASCII delta, `charCode - 77`); güncel veride ayrıca `off` vektörlü 1 kayıt (ABD) var.
- Algoritma: Jean Meeus güneş konumu + **Harmonic Delta Signature** ile Diyanet VSOP87 farkının gün bazında düzeltilmesi; imsak 18°, yatsı 17°, ikindi 1 gölge, ufuk düzeltmesi `50/60° + 0.0347·√rakım`, `-0.035` epsilon.
- Cevaplar `HH:MM` olarak döner; Türkiye için varsayılan `tz=3`; yurt dışı kayıtlarında `tz` alanı `Intl.DateTimeFormat` ile çözülür.
- Arayüz: HTML sayfası içinde seçim/hesaplama/aylık-yıllık tablo; motor fonksiyonları (`jd`, `sunPos`, `ha`, `getDayOfYear`, `getTimes`) ayrıştırılmış ve okunabilir durumda; `IL_ILCE_DB` JSON'u sayfanın içine gömülü.

**Entegrasyon önerisi:**
1. **Kotlin portu (`:core`) — birincil hedef.** `IL_ILCE_DB`'yi sıkıştırılmış asset (JSON veya ikili) olarak uygulamaya koy; ilçe verisini yalnızca seçili bölge için lazy yükle. Astronomi fonksiyonlarını Kotlin'e birebir port et (saf JVM, test edilebilir). APK maliyeti ~1.8–2 MB.
2. **WebView/JS köprüsü — sadece prototip alternatifi.** Hızlı doğrulama için asset'teki HTML'i gizli WebView'de çalıştırıp `evaluateJavascript` ile sonuç almak mümkün; ancak soğuk başlangıç, bellek ve Wear'da kullanılamama nedeniyle üretim için önerilmez.
3. **Test planı:** İstanbul (Avrupa/Anadolu ilçeleri), Ankara, Silivri, küçük ilçe, ABD/Eugene, sınır ilçesi; 2026–2030 ve **artık yıl 29 Şubat + 31 Aralık**; kayıtlı `har` olmayan ilçe/GPS fallback; saat dilimi farklı noktalar. Sonuçlar Diyanet resmi takvimiyle karşılaştırılıp `0 dk` sapma testi yazılmalı.

**Dikkat edilecek noktalar (rehberde düzeltilmeli):**
- **Artık yıl:** `Math.min(364, doy)` 365. günü (artık yılda 31 Aralık) 364. güne kırpıyor; 31 Aralık artık yılda 30 Aralık imzasını kullanabilir. Portta artık yıl için doğru gün indeksi veya ayrı düzeltme uygulanmalı.
- **Saat dilimi:** Varsayılan `tz=3` yalnızca Türkiye için doğru. Portta kullanıcının bölge saat dilimi (`ZoneId`) ve DST kuralları her zaman açıkça kullanılmalı; motorun kendi `Intl` çözümüne güvenilmemeli.
- **Yurt dışı fallback:** GPS/`off` için kullanılan sabit `[1,-5,5,5,5,1]` vektörü genel bir astronomik yaklaşım içindir; Diyanet之外的 ülkelerde yerel otorite ile eşleşmeyebilir. Ürün dili: "Yurt dışında çevrimdışı hesaplama yaklaşıktır; online Aladhan önceliklidir."
- **Lisans:** MIT gereği telif/lisans metni "Hakkında → Açık kaynak lisansları"nda yer almalı.
- **Doğrulama iddiası:** "0 sapma" bağımsız testlerimizle doğrulanmadan ürün metinlerinde iddia edilmemeli.

**Veri kaynağı mimarisi (yeni):**
```
Aladhan (resmi API, method=13 varsayılan)  ──► başarılıysa Room'a aylık cache
        │ hata / internet yok / kayıt yok
        ▼
Offline Diyanet motoru (:core, asset)      ──► Diyanet TR ilçeleri (kesin), diğer noktalar (astronomik)
```
- Kaynak etiketi: `Aladhan` / `Diyanet (çevrimdışı)` / `Diyanet (hesaplandı)`.
- Imsakiyem'e ait `dataSource=1`, API servisleri, `NormalResult`DTO'ları, stringler ve Wear alanları temizlenir; tercihlerde eski `dataSource=1` kullanıcılar `Aladhan`'a taşınır (migration).
- Aladhan aylık çekim: aynı konum + ay + yöntem için tek istek; çevrimdışı motor günlük/aylık anında üretir; cache 30 günden eski veriyi temizler.

---

## 3. Kur'an Kütüphanesi UI/UX İncelemesi: Neyi Alıyoruz, Neyi Almıyoruz?

**Gözlemlenen görsel dil (Play vitrin görselleri + APK varlıkları/stringler):**
- Koyu zümrüt/orman yeşili zemin; **sıcak krem/kâğıt** kartlar; ince altın/kehribar vurgular; yumuşak gölgeler, yuvarlatılmış kartlar.
- Serif/klasik görünümlü başlıklar (Trajan/Monotype Corsiva/Souvenir hissi), gövdede temiz sans (Google Sans); Arapça metin için ayrı kalligrafik font (Uthman Taha/Scheherazade).
- Az süslü çizgisel motif (dalga/şerit), geniş boşluk, sakin ve "editoryal kütüphane" hissi; içerik önde, krom geride.
- 7 tema + koyu temalar + yazı boyutu ayarı; okuma modları, not/vurgulama, kart paylaşımı; alt navigasyon.
- Namaz tarafı: tek dokunuşla kaza düşme, aylık imsakiye + kerahat/gece vakitleri, vakit başına ezan + ön hatırlatıcı, otomatik sessize alma, ana ekran widget'ı, kıble pusulası + güneş gölgesi.
- Kullanıcı yorumları (Play): daha fazla widget çeşidi, geri sayım çubuğu, kerahat, nafile vakitleri, oruç günleri isteniyor → bizim mevcut kerahat/tema avantajımızı widget ve görsel ilerleme çubuğuyla birleştirmek doğru yön.

**Alınacak ilkeler (fikir düzeyinde):**
1. **Atmosfer:** Koyu zümrüt + sıcak kâğıt + az altın; içerik kartları kâğıt gibi hissettirsin; arka plan sakin kalsın.
2. **Tipografi hiyerarşisi:** Başlıklarda serif/klasik karakter, vakit ve sayaçlarda tabular rakam; Arapça yalnızca ibadet metninde ve büyük, saygın boyutta.
3. **Dokunsal odak:** Sayaç (tesbihat/zikirmatik) ekranın ortasında bir **madalyon**; tüm yüzeye dokunma; tur tamamlanınca haptik + görsel ritüel.
4. **Sakin yoğunluk:** Bir ekranda tek ana odak; krom (menü/sekme) geri planda; ayarlar gruplu sayfalar.
5. **Tema + yazı boyutu:** Kullanıcının görünümü ve okuma rahatlığı kontrolü.

**Alınmayacaklar (özgünlük ve lisans sınırı):**
- Marka adı, logo, maun/krem görsel kimliği birebir; mevcut ikon/varlıklar; **TrajanPro, MinionPro, MonotypeCorsiva, GoogleSans vb. lisanssız fontlar** kullanılamaz → yalnızca OFL lisanslı fontlar (ör. Lora/Cormorant Garamond, Inter/Manrope, Amiri/Scheherazade New) ve kendi çizimlerimiz.
- Kütüphane/okuma ekseni, Kur'an okuyucu IA'sı; bizim alt navigasyonumuz namaz eksenine göre kurulur.

**Özgün tasarım dili: "Zümrüt & Kâğıt"**
- **Renk:** Zümrüt `#0E3B32`, `#145B48`; Kâğıt `#F4EBDD`, `#FBF6EE`; Pirinç `#C9A15A`; Mürekkep `#1B211D`; adaçayı `#7E9B8F`. Aydınlık "Kâğıt" ve karanlık "Gece Zümrüt" ana çifti; mevcut 11 tema korunur, Emerald Oasis bu yöne rafine edilir.
- **Süsleme:** 8 köşeli geometrik yıldız / tesbih halkası motifini Canvas ile **kendi kodumuzda** üret; %6–10 opaklık, yalnızca hero ve madalyonda; duvar kâğıdı değil.
- **Bileşenler:**
  - *Vakit Kartı:* sıcak kâğıt yüzey, ince pirinç çizgi, geri sayım büyük tabular rakam, kerahat için yumuşak pirinç uyarı şeridi.
  - *Vakit Satırı:* vakit ikonu, ad, saat; aktif vakit pirinç nokta + hafif dolgu; geçen vakit sönük.
  - *Tesbihat Madalyonu:* merkezde sayaç, çevrede tur yayları (33'lük turlar), kenarda ince geometrik halka; basınca ölçek + haptik + halka ilerler.
  - *Kaza Satırı:* vakit adı, borç sayısı, -/+ butonları, satır içi küçük ilerleme; toplam borç üstte bilezik halkasıyla.
  - *Kaynak Çipi:* "Aladhan" / "Diyanet • çevrimdışı" küçük, sakin bir chip.
- **Hareket:** 200–350 ms yay; geri sayım dışında sürekli animasyon yok; reduced-motion desteği.
- **Erişilebilirlik:** 4.5:1 kontrast, 48dp hedef, `fontScale` sınırı, TalkBack etiketleri, renk dışı durum kodları.

---

## 4. Bilgi Mimarisi ve Ekran Tasarımı

### 4.1 Telefon — Önerilen Alt Navigasyon (4 sekme)

| Sekme | İçerik | Not |
|---|---|---|
| **Vakitler** | Hero vakit kartı, kerahat şeridi, 6 vakit listesi, kaynak/konum çipi; üstte takvim ve kıble kısayolları; Ramazan/kandil banner'ı | Takvim ayrı sekme olmaktan çıkar, üstte ikona döner; Kıble üstte/hero altında kısayol + Wear'da hızlı erişim |
| **Tesbihat** | "Namaz Tesbihatı" ve "Serbest Zikir" segmentleri; madalyon sayaç; adım kartı (Arapça/okunuş/anlam); zikir seçici; tur/hedef | Mevcut Zikirmatik güçlü; görsel ve etkileşim yeniden tasarlanır |
| **Kaza** | Toplam borç hero'su, 6 vakit satırı, tek dokunuş düşme, geri al, geçmiş defteri, borç hesaplama sihirbazı | Şu an Ayarlar içinde gömülü; ana sekmeye taşınır |
| **Ayarlar** | Konum, veri kaynağı (Aladhan/Offline), bildirim/alarm, görünüm/tema, dil, arka plan sağlığı, yedekleme, hakkında/lisanslar | Sade gruplu sayfalar |

> Alternatif: 5 sekme (Vakitler, Kıble, Tesbihat, Kaza, Ayarlar) ve takvim yine Vakitler içinde. Kıble mevcut alışkanlığı korumak için sekme kalabilir; karar kullanıcıya sunulur (bkz. §8).

### 4.2 Vakitler sekmesi hedefi
- Konum adı + kaynak çipi (Aladhan / Diyanet çevrimdışı) + yenile.
- Geri sayım + sıradaki vakit + periyot; kerahat şeridi (mevcut).
- 6 vakit (imsak, güneş, öğle, ikindi, akşam, yatsı); güneş satırı bilgi amaçlı; kerahat renk tonları.
- Üst aksiyonlar: **Takvim** (aylık imsakiye; paylaşım ileride) ve **Kıble** (harita + pusula; güneş/gölge modu ileride).
- Alt bilgi: "Veri: Aladhan • son güncelleme 12:40" veya "Çevrimdışı Diyanet hesaplaması".

### 4.3 Kaza sekmesi hedefi
- **Toplam borç** kahramanı (sayı + halka; "kalan" odaklı, suçlayıcı/gamifiye değil).
- 6 vakit satırı: `-` (kıldım) ve `+` (borç ekle); **tek dokunuşla düşme**, yanlışsa "Geri al" snackbar'ı; uzun basınca toplu ekleme.
- **Geçmiş defteri:** tarih, vakit, ±1, kaynak (telefon/saat/bildirim); filtrelenebilir.
- **Borç hesaplama sihirbazı** (Kur'an Kütüphanesi'ndeki "Namaz Borcu Hesapla"dan ilhamla, özgün akış): başlangıç yaşı/tarihi, varsa hariç tutulacak günler (kullanıcı onayıyla), vakit başına öneri; sonuç ekranında "uygula" ve açık "hesap aracıdır, fetva değildir" notu.
- Bildirimden hızlı işlem: yalnızca istenirse "kıldım" aksiyonu kaza düşebilir (ayarlardan kapatılabilir).
- Yedekleme/geri yükleme bu veriyi kapsar.

### 4.4 Tesbihat sekmesi hedefi
- Üstte iki segment: **Namaz Tesbihatı** / **Serbest Zikir**.
- Ortada **madalyon**: büyük sayaç, tur yayları/halka, hedef; tüm alan tıklanabilir.
- Namaz Tesbihatı: vakit seçimi (sabah/öğle/ikindi/akşam/yatsı), kısa/uzun, adım kartı (Arapça büyük + okunuş + anlam), adımlar sheet'i; otomatik ilerleme opsiyonu; **ekranı açık tut** opsiyonu.
- Serbest Zikir: hazır zikirler (Sübhanallah, Elhamdülillah, Allahuekber, Lâ ilâhe illallah, salavat) + özel zikir ekle/sil; hedef (33/99/100/1000/∞) ve **tur sayacı** (33×3 gibi); titreşim profili; son hâl kalıcı.
- Ödül/rozet/gamification yok; sade ritüel ve net geri bildirim.

### 4.5 Ayarlar hedefi
- Konum (otomatik / kayıtlı şehir / manuel koordinat; offline şehir araması ileride).
- **Veri kaynağı:** "Otomatik (Aladhan → çevrimdışı Diyanet)" + "Yalnız çevrimdışı"; Aladhan yöntem ayarı (varsayılan Diyanet 13).
- Bildirim/Alarm: vakit başına mod (ezan/bildirim/alarm/sessiz), ön hatırlatma, tam ekran alarm, erteleme, DND/sessize alma, ikamet sayacı, sürekli geri sayım bildirimi.
- Görünüm: Zümrüt & Kâğıt dahil temalar, yazı boyutu, dil.
- Arka plan sağlığı: izin/pil/kesin alarm kontrol kartı, test alarmı.
- Yedekleme/geri yükleme, Hakkında, Açık kaynak lisansları (Aladhan, offline motor MIT).

---

## 5. Karşılaştırma Matrisi: Mevcut Uygulama vs Hedef (Eksen Bazlı)

### 5.1 Namaz Vakitleri

| Yetenek | Mevcut | Hedef (en iyi + özgün) | İlham |
|---|---|---|---|
| Online kaynak | Aladhan + Imsakiyem + lokal | **Yalnız Aladhan** (resmi, method=13 varsayılan) | — |
| Offline kaynak | Basit tek yöntemli lokal hesap | **Diyanet offline motoru** (972 ilçe, 2026–2050, `:core` Kotlin portu) | zencefilefendi |
| Kaynak şeffaflığı | Zayıf | Kaynak çipi + "çevrimdışı hesaplandı" etiketi + son güncelleme | Mihrab |
| Konum | GPS + şehir arama + son 5 | + kayıtlı konumlar, manuel koordinat, offline arama (R3) | Mihrab / Hisab |
| Kerahat | ✅ Var (güçlü yanımız) | Korunur, widget ve bildirimlerde de tutarlı | — |
| Vakit doğruluğu | Diyanet için API'ye bağımlı | Çevrimdışı Diyanet + testli doğrulama | Mihrab / zencefil |
| Bildirim | 6 vakit bildirimi + tek ezan sesi | Vakit başına mod/ton, ön hatırlatma, **tam ekran alarm**, erteleme (pencere bitimine saygılı), **ikamet**, DND/auto-silent, sürekli Chronometer bildirimi | Mihrab / Hisab / Kur'an Ktp. |
| Widget | Tek tip + tema | Widget ailesi (mini/yatay/dikey/ajanda) + per-widget ayar + ezan sonrası sayım yukarı | Hisab / Mihrab |
| Hızlı erişim | Yok | QS tile + kısayollar (Kıble, Zikirmatik, Sessize al) | Hisab |
| Takvim | Aylık tablo + gün detayı | + hicri/ramazan/kandil işaretleri, paylaşılabilir görsel (R3) | Mihrab / Hisab |
| Kıble | ✅ Canvas pusula + MapLibre | + güneş/gölge fallback, "sağa X° dön", kalibrasyon animasyonu | Kur'an Ktp. / Hisab / Mihrab |
| Arka plan güveni | 3 yollu konum + alarm | + sağlık kartı, test alarmı, OEM rehberi | Hisab |
| Yedekleme | Yok (backup kapalı) | JSON export/import (ayarlar, kaza, zikir, tesbihat) | Mihrab |

### 5.2 Namaz (Kaza) Takibi

| Yetenek | Mevcut | Hedef | İlham |
|---|---|---|---|
| Konum (IA) | Ayarlar içinde gömülü | **Ana sekme "Kaza"** | — |
| Sayaç | 6 vakit +/- , toplam, toplu sıfır, azaltma onayı | + tek dokunuş düşme, **geri al**, uzun bas toplu ekle, hızlı ± | Kur'an Ktp. |
| Defter/geçmiş | Yok | İşlem geçmişi (tarih/vakit/±/kaynak) | Kur'an Ktp. (`kaza-v1`) |
| Borç hesaplama | Yok | Başlangıç yaşı/tarihi + hariç gün + vakit başına öneri; "hesap aracı" dili | Kur'an Ktp. |
| Bildirim entegrasyonu | Yok | (Opsiyonel) bildirimden "kıldım" → kaza düş | Mihrab |
| Widget/Wear | Yok | Kaza widget'ı (toplam) + Wear'da görüntüleme ve **saatten kıldım işaretleme** + iki yönlü sync | Özgün (rakiplerde yok) |
| Veri güvenliği | Room kalıcı, backup kapalı | + dışa/içe aktarma, şifreli opsiyon | Mihrab |

### 5.3 Namaz Tesbihatı

| Yetenek | Mevcut | Hedef | İlham |
|---|---|---|---|
| Rehberli tesbihat | ✅ Kısa/uzun, 5 vakit, adım adım, Arapça/okunuş/anlam | Korunur + akıcı geçiş, otomatik ilerleme opsiyonu, ekran açık kalma | — |
| Serbest zikir | ✅ Sayaç, hedefler, özel zikir ekle/sil, kalıcılık | + **tur sayacı** (33×3), hazır preset çipleri, titreşim profili | Kur'an Ktp. |
| Görsel etkileşim | Halka + buton | **Madalyon** merkezli, tüm alana dokunma, tur tamamlanınca haptik/parlama | Kur'an Ktp. (fikir) / özgün |
| Arapça tipografi | Mevcut serif/Arapça font | OFL kalligrafik font (Amiri/Scheherazade New) + tabular sayaç | Kur'an Ktp. hissi |
| Persistence | ✅ DataStore (mod/adım/sayaç/seçili zikir) | + cihazlar arası son durum | — |
| Dil | TR/EN (içerik TR ağırlıklı) | EN içerik tamamlanır (UI-4 kalanı) | — |
| Wear | ✅ Bağımsız Zikirmatik + tesbihat | + **aynı madalyon dili**, döner çerçeve/taç ile sayma, telefonla senkron, complication/tile | Özgün |

### 5.4 Wear OS Bütünleşik Deneyim

| Alan | Mevcut | Hedef | Rakiplerle fark |
|---|---|---|---|
| Vakitler | ✅ Bağımsız fetch (Aladhan/Imsakiyem/local), 2x3 grid, kerahat, kaynak etiketi | Aladhan + **Diyanet offline motoru** (asset ~2 MB) ile tam bağımsız; kaynak etiketi aynı dil | Mihrab: Wear yok; Kur'an Ktp.: yok; Hisab: sadece köprü |
| Kıble | ✅ Pusula + derece | + güneş/gölge modu ipucu, aynı semantik/tasarım | Özgün |
| Kaza | ❌ | Vakit başına borç + **tek dokunuşla "kıldım"** (haptik + geri al); telefonla iki yönlü sync; kilitliyken kuyruk | Rakiplerde yok |
| Tesbihat | ✅ Zikirmatik + tesbihat | Madalyon UI, tur/33 hedefi, döner taç/bezelye ile sayma, haptik, telefonla senkron | Rakiplerde yok |
| Tile/Komplikasyon | ✅ Sıradaki vakit + kerahat tile, 2 komplikasyon | + kaza toplamı ve tesbihat durumu için opsiyonel komplikasyon; tile canlı geri sayım | Özgün |
| Senkron | ✅ Telefon→saat veri, tema, dil, kerahat | **İki yönlü**: kaza ve tesbihat değişiklikleri (timestamp + birleştirme), tema/dil iki yönlü | Özgün |
| Tasarım | Ayrı Wear paleti | Telefonla **aynı "Zümrüt & Kâğıt" token'ları**, yuvarlak ekran güvenli alan | Özgün |

**Wear senkron modeli önerisi:**
- Vakit/konum: telefon → saat (mevcut) + saat bağımsız offline motor.
- Kaza: her vakit için toplam + son değişiklik zaman damgası; iki cihazda artımlı işlemler (delta) kuyruğa yazılır → Data Layer ile birleştirilir (çakışmada toplamlar toplanır, sıfırlama ayrı "reset" olayı olarak taşınır).
- Tesbihat: aktif zikir + sayaç + tur; "son yazan kazanır" yerine işlem günlüğü (delta) ile birleştirme; hedef/oturum kimliği.
- Bildirimler: telefon alarmı saatte de görünür (Wear bildirim köprüsü); tam ekran alarm telefonu açar, saatte titreşimli uyarı.

---

## 6. Rakiplerden Öğrendiğimiz "Yapma"lar

- Ürünü Kur'an kütüphanesine, hadis arşivine, sosyal ağa çevirmemek.
- Reklam/analitik/Firebase/AD_ID eklememek (gizlilik konumumuzu korumak).
- Dini konularda (kaza borcu, oruç, ikinci vakitler) fetva dili kullanmamak; "hesap aracı" ve şeffaf kaynak.
- Gamification/streak baskısı yapmamak (Mihrab'ın "calm before clever" ilkesi).
- Gereksiz izin ve arka plan servisleri eklememek; pil dostu native Chronometer/Widget yaklaşımını korumak.
- Rakip görsellerini/fontlarını/renklerini birebir kopyalamamak; ilhamı kendi tasarım sistemimize çevirmek.

---

## 7. Revize Yol Haritası (Kararlara Göre)

### Faz F0 — Temizlik ve Kaynak Geçişi (P0, küçük-orta)
- Imsakiyem'i kaldır: `ImsakiyemApiService`, DTO'lar, DI, stringler, `dataSource=1`, Home/CitySelection/Settings/Wear referansları; Room cache migration; tercih migration (`1 → Aladhan`).
- Kaynak modelini 2'ye indir: `Aladhan` + `OfflineDiyanet`; "Otomatik" varsayılanı = Aladhan başarısızsa çevrimdışı Diyanet.
- Aladhan çağrılarını sadeleştir: aylık calendar, `method=13` varsayılan, gerekirse yöntem seçimi.
- Kaynak etiketi/çip + son güncelleme + çevrimdışı bilgilendirmesi.

### Faz F1 — Diyanet Offline Motoru (P0, orta)
- Repo lisansı (MIT) + `NOTICE`; `IL_ILCE_DB` asset'ini sıkıştırılmış olarak `:core`/app'e ekle; Kotlin portu (`jd`, `sunPos`, `ha`, `getDayTimes`, artık yıl ve `ZoneId` düzeltmeleriyle).
- İlçe eşleştirme: mevcut şehir/ilçe seçimi ile 81 il/972 ilçe listesini eşle; eşleşmezse kullanıcının enlem/boylamı ile astronomik fallback.
- Testler: 10+ şehir/ilçe × 2026–2030 + artık yıl + yurt dışı; Diyanet resmi vakitleriyle karşılaştırma testi; `core` saf JVM testleri.
- Wear tarafına aynı motoru bağla (bağımsız vakitler).
- Performans: ilk yükleme < 50 ms hedefi; ilçe verisini lazy parse et.

### Faz F2 — Tasarım Sistemi Temelleri "Zümrüt & Kâğıt" (P0/P1, orta)
- Renk/tipografi/şekil/motion token'ları; OFL fontlar (serif başlık, sans gövde, Arapça); Zümrüt & Kâğıt aydınlık + Gece Zümrüt karanlık; mevcut 11 tema korunur.
- Ortak bileşenler: Vakit Kartı, Vakit Satırı, Kaynak Çipi, Madalyon, Kaza Satırı, Bölüm başlıkları, boş/hata durumları; Canvas geometrik motif.
- Alt navigasyon kararı ve ekran iskeletleri (Vakitler / Tesbihat / Kaza / Ayarlar).

### Faz F3 — Alarm ve Bildirim Sistemi (P0/P1, orta-büyük)
- Vakit başına uyarı kuralı (mod: ezan/bildirim/alarm/sessiz; ton; ön hatırlatma); Cuma kuralı.
- Tam ekran alarm Activity (kilit ekranı, Durdur/Ertele/Okudum, 10 dk timeout); bildirim aksiyonları.
- Erteleme penceresi (vakit bitimine göre kısıt + "son şans").
- İkamet sayacı + bildirimi; DND/auto-silent penceresi; sürekli Chronometer bildirimi.
- Arka plan sağlık merkezi (izin/pil/kesin alarm testi).
- Wear: bildirim köprüsü, saatte titreşimli uyarı, tile/komplikasyon güncelleme.

### Faz F4 — Kaza Merkezi (P1, orta)
- Kaza sekmesi (hero toplam + 6 satır + tek dokunuş düşme + geri al + toplu ekle).
- İşlem defteri (geçmiş) + borç hesaplama sihirbazı (açık uyarı diliyle).
- Opsiyonel bildirim aksiyonu; kaza widget'ı.
- Wear: kaza ekranı + tek dokunuş kıldım + iki yönlü sync + tile/komplikasyon.
- Yedekleme/geri yükleme entegrasyonu.

### Faz F5 — Tesbihat Yeniden Tasarımı (P1, orta)
- Madalyon sayaç, tur sistemi (33×3), hedef halkası, tüm alana dokunma, haptik profilleri.
- Hazır zikir çipleri + özel zikir yönetimi; adım kartı tipografisi (OFL Arapça font), otomatik adım ilerleme, ekran açık kalma.
- EN içerik tamamlama.
- Wear: aynı madalyon dili + döner taç/bezelye ile sayma + telefonla senkron + opsiyonel komplikasyon.

### Faz F6 — Deneyim ve Altyapı Cilası (P1/P2)
- Widget ailesi + per-widget ayar + ezan sonrası sayım yukarı.
- Kıble: güneş/gölge modu, "sağa X° dön", kalibrasyon animasyonu.
- Aylık takvim paylaşımı (görsel + QR), kayıtlı konumlar + offline şehir araması (opsiyonel), CSV tarife (opsiyonel).
- Baseline Profile + startup benchmark, Compose screenshot testleri, font scale/TalkBack, APK boyut optimizasyonu (ABI split).
- "What's new", veri kaynağı paneli/onboarding.

---

## 8. Karar Bekleyen Sorular

1. **Navigasyon:** 4 sekme (Vakitler, Tesbihat, Kaza, Ayarlar; Kıble+Takvim Vakitler içinde kısayol) mi, 5 sekme (Kıble ayrı sekme) mi?
2. **Offline motor Wear'da:** Aynı 2 MB asset'i Wear APK'ya da gömüp tamamen bağımsız mı olsun (önerilen), yoksa saat yalnızca telefondan mı beslensin (APK küçük kalır)?
3. **Kaza borcu hesaplama:** Hangi varsayımlar kullanıcıya sorulacak (başlangıç yaşı/tarihi, kadınlar için hayız günleri, çocukluk dönemi)? Kapsamı ürün ekibi belirlemeli; dil "hesap aracı" olmalı.
4. **Zikir/tur sayacı:** 33'lük turlar yalnızca tesbihatta mı, serbest zikirde de mi? (Öneri: iki modda da hedef + tur.)
5. **İlk hamle:** F0 + F1 (Imsakiyem temizliği + Diyanet offline motoru) ile başlanması önerilir; F2 tasarım token'ları paralel yürüyebilir.

---

## 9. Özet: Neyi Neden Alıyoruz?

| Kaynak | Aldığımız fikir | Özgün karşılığımız |
|---|---|---|
| zencefilefendi offline motor | Diyanet uyumlu 972 ilçe, 2026–2050 çevrimdışı hesap | Kotlin portu, artık yıl/saat dilimi düzeltmeleri, testli `:core` motoru |
| Mihrab | Vakit doğruluğu, kaynak şeffaflığı, tam ekran alarm, erteleme penceresi, ikamet, sakin tasarım | "Zümrüt & Kâğıt" tasarım dili, sade 3 eksen, çevrimdışı Diyanet |
| Hisab (Prayer Times) | Widget ailesi + editör, DND/auto-silent, QS tile/kısayol, veri güvenliği | Widget'lar tema + kerahat entegre; Wear tile/komplikasyon eşleşmesi |
| Kur'an Kütüphanesi | Koyu zümrüt + kâğıt + serif/altın atmosfer, dokunsal zikirmatik, tek dokunuş kaza, borç hesabı, güneş gölgesiyle kıble | Madalyon + tur sistemi, Kaza sekmesi + defter, güneş modu, iki yönlü Wear senkron |
| Projede zaten var | Kerahat, 11 tema, Widget Chronometer, bağımsız Wear, kıble MapLibre, tesbihat kısa/uzun, güncelleme kontrolü | Korunur ve yeni tasarım diline taşınır |