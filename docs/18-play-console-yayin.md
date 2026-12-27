# Google Play Console Yayın Rehberi — Namaz Vakitleri 2.0.0

> Telefon + Wear OS aynı uygulama kaydı (aynı `co.gorkem.namaz` paketi ve aynı imza anahtarı).
> Hazırlık tarihi: 27 Aralık 2026

Bu belge, hesap doğrulaması tamamlandıktan sonra Play Console'da sırayla doldurulacak alanları ve hazır cevapları içerir.

## 1. Hesap ve Ön Koşullar
- Play Console geliştirici hesabı doğrulanmış olmalı (kimlik + ödeme profili).
- **Kişisel hesap** ise üretim öncesi **12 testçi / 14 gün kapalı test** şartı vardır; **kurumsal hesap** (D-U-N-S) bu şarttan muaftır.
- Satıcı statüsü: uygulama ücretsiz, IAP/abonelik/ürün satışı yok → **"Bu bir satıcı hesabı değil"**.
- Release keystore oluşturulmalı ve GitHub Secrets'a eklenmeli: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Keystore yedeklenmeli; Play App Signing'de bu anahtar **upload key** olur.
- `git tag -a v2.0.0 -m "Namaz Vakitleri 2.0.0" && git push origin v2.0.0` → GitHub Release'e imzalı `Namaz-2.0.0-app-release.apk/.aab` ve `Namaz-2.0.0-wear-release.apk/.aab` yüklenir (`versionCode=18`).

## 2. Uygulama Oluşturma
1. Play Console → **Create app**.
2. App name: `Namaz Vakitleri`
3. Default language: `Türkçe (tr-TR)`
4. App type: **Application** · Game değil · Free
5. Declarations: Play policies onayı, US export laws onayı.

## 3. Mağaza Girişi (Store Listing)
Kaynak metinler `fastlane/metadata/android/tr-TR` ve `en-US` altında hazır:

- **App name:** `Namaz Vakitleri` / `Prayer Times` (≤30 karakter)
- **Short description (≤80):** `Konum bazlı namaz vakitleri, kaza takibi, tesbihat, kıble ve Wear OS desteği`
- **Full description:** `fastlane/metadata/android/tr-TR/full_description.txt` (EN: `en-US`)
- **App icon:** `fastlane/.../images/icon.png` (512×512)
- **Feature graphic:** `fastlane/.../images/featureGraphic.png` (1024×500, TR ve EN)
- **Phone screenshots:** `fastlane/.../images/phoneScreenshots/1..4.png` (1080×2400)
- **Wear OS screenshots:** `fastlane/.../images/wearScreenshots/1.png` (480×480)
- **Category:** Lifestyle (alternatif: Tools) · **Tags:** prayer times, qibla, ramadan
- **Contact email:** GitHub/kişisel e-posta adresin
- **Privacy policy URL:** `https://gorkemguray.github.io/Namaz/privacy.html` (EN: `/Namaz/en/privacy.html`) — `website/privacy.html` gh-pages'e dağıtıldığında yayında olur.

## 4. App Content (Uygulama İçeriği) Beyanları

| Bölüm | Seçim / Cevap |
|-------|----------------|
| Privacy policy | URL yukarıdaki gibi |
| App access | **All functionality available without restrictions** (hesap/giriş yok) |
| Ads | **No, my app does not contain ads** |
| Content rating (IARC) | Kategori: Other/Utility; şiddet, cinsellik, küfür, kumar, uyuşturucu, kullanıcı içeriği: **Yok**; reklam: yok. Beklenen: Everyone / PEGI 3 |
| Target audience | **13+** (çocuklara özel değil; 0-12 seçilmez) |
| News / Government / Health / Financial | Hayır |
| Data safety | Aşağıdaki tabloya bak |
| Background location | Aşağıdaki açıklama + video gerekli |
| Full-screen intent / Exact alarm | Alarm uygulaması gerekçesi (aşağıda) |

### 4.1 Data Safety (taslak cevaplar)
Uygulama hiçbir veriyi kendi sunucusunda saklamaz; ancak **konum, namaz vakitleri için Aladhan API'sine ve yedek şehir araması için Nominatim'e gönderilir** (cihaz dışına çıkar).

- **Does your app collect or share any of the required user data types?** → **Yes**
- **Data types:**
  - **Location → Approximate location:** Collected, Shared (Aladhan / Nominatim), Purpose: **App functionality**, optional (manuel şehir seçilebilir), encrypted in transit
  - **Location → Precise location:** Collected, Shared (Aladhan / Nominatim), Purpose: **App functionality**, optional (manuel şehir seçilebilir), encrypted in transit
  - Diğer veri türleri (kişi bilgileri, mesajlar, fotoğraf, ses, dosyalar, takvim, kişiler, cihaz kimlikleri, kullanım verileri): **Toplanmıyor / paylaşılmıyor**
- **Data is encrypted in transit?** → Yes
- **Data is used for tracking?** → No
- **Data is used for advertising?** → No
- **Independent security review?** → No
- **Data deletion request:** Uygulama hesap/veri olmadan yerel çalışır; uygulama kaldırılınca veriler silinir; Ayarlar → Veri Yedeği ile kullanıcı kendi yedeğini alabilir.

> Not: Play Console'daki güncel soru akışına göre "Shared" yerine "service provider / ephemeral" seçenekleri çıkarsa, Aladhan/Nominatim yanıtının saklanmadığını belirterek yalnızca "Collected — App functionality" işaretlemek de mümkün olabilir; ancak konumun üçüncü tarafa iletildiği açıkça belirtilmelidir.

### 4.2 Arka Plan Konum Beyanı
**Kullanım gerekçesi metni:**
> Namaz Vakitleri, kullanıcının konumuna göre namaz vakitlerini güncel tutmak için arka plan konum erişimini yalnızca 10 km'den büyük yer değişimlerinde pasif konum dinleyicisi ve dakikalık widget yedek kontrolüyle kullanır. Sürekli GPS veya kesintisiz konum takibi yapılmaz. Kullanıcı manuel şehir seçerse arka plan konumu hiç kullanılmaz.

**Video senaryosu (30-60 sn):** Uygulamada Ayarlar → Konum'da manuel şehir seçili değilken ana ekranda widget'ın vakitleri göstermesi → konumun test cihazında değiştirilmesi/değişen şehir seçilmesi → Vakitler ve widget'ın yeni ilçeye güncellenmesi. Video YouTube'un "Unlisted" bağlantısı olarak eklenir.

### 4.3 Tam Ekran Alarm / Kesin Alarm Beyanı
**Gerekçe metni:**
> Uygulamanın temel işlevi namaz vakitlerinde kullanıcıya alarm vermektir. Kullanıcı ayarlardan "Tam ekran alarm"ı açtığında vakit geldiğinde kilit ekranı üzerinde Durdur/Ertele seçenekli tam ekran namaz alarmı gösterilir. Kesin alarm izinleri yalnızca vakit bildirimlerini doğru saatte zamanlamak için kullanılır. Kullanıcı test alarmını Ayarlar'dan "Alarmı Test Et" ile çalıştırabilir.

## 5. Sürümler ve Form Factor
1. **Internal testing** ile kendi telefon/saatinizde imzalı AAB'ı test edin.
2. **Closed testing:** 12+ gerçek testçi, 14 gün kesintisiz opt-in; testçilere opt-in linki + geri bildirim formu.
3. **Wear OS form factor:** Play Console → Advanced settings → Form factors → Wear OS eklenir; Wear AAB'si (`Namaz-2.0.0-wear-release.aab`) aynı uygulama kaydına Wear OS form factor sürümü olarak yüklenir. Telefon ve Wear aynı `applicationId` ve aynı upload key ile imzalanmalıdır.
4. 14 gün dolunca **Production** başvurusu + release review (~1-7 gün).

### Testçi davet metni (kopyala-yapıştır)
```
Namaz Vakitleri uygulamasını Google Play'de kapalı test (closed testing) için denemek istiyorum.
Katılmak için:
1. Play Store'da Play Console'dan göndereceğim opt-in bağlantıyı aç
2. "Test başvurusunu kabul et" → uygulamayı indir
3. 14 gün boyunca uygulamayı cihazında kaldırma; sorunları ekran görüntüsü + kısa notla bildir
Katılım linki: [LINK]
Rapor için: [geri bildirim formu veya GitHub issues linki]
```

## 6. Yayın Öncesi Kontrol Listesi
- [ ] Keystore oluşturuldu ve GitHub Secrets eklendi
- [ ] `v2.0.0` tag'i atıldı; Release'te imzalı APK + AAB'lar var
- [ ] Release APK gerçek cihazda açıldı ve FATAL logcat yok (R8 minify testi)
- [ ] `website/privacy.html` + `en/privacy.html` gh-pages'e dağıtıldı, URL erişilebilir
- [ ] Mağaza metinleri + ikon + feature graphic + ekran görüntüleri yüklendi
- [ ] Data Safety, content rating, target audience, background location, full-screen intent beyanları tamam
- [ ] Internal test → closed test (12 testçi/14 gün) → production
