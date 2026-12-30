# Gizlilik Politikası / Privacy Policy

Son güncelleme: 30 Aralık 2026 · Uygulama: Namaz Vakitleri (paket: `co.gorkem.namaz`, telefon + Wear OS)

## Özet
Namaz Vakitleri reklam, analitik veya izleme içermez; hesap gerektirmez. Kişisel verileriniz sunucularımıza gönderilmez (zaten kendi sunucumuz yoktur); ayarlarınız, kaza kayıtlarınız, zikirleriniz ve konum bilgileriniz cihazınızda yerel olarak saklanır.

## Cihazda saklanan veriler
- Ayarlar (tema, dil, bildirim tercihleri, veri kaynağı, manuel konum, ikamet/uyarı/hicri ayarları)
- Kaza sayaçları ve kaza geçmişi, zikir ilerlemeleri
- Önbelleğe alınan namaz vakitleri
- Son otomatik konum (şehir/ilçe/koordinat) — yalnızca vakit ve kıble hesaplamak için

Bu veriler uygulamayı kaldırdığınızda silinir. İsterseniz Ayarlar → Veri Yedeği ile JSON olarak dışa aktarabilirsiniz; dosya sizin seçtiğiniz konumda saklanır.

## Kullanılan izinler
- **Konum (yaklaşık/kesin):** Namaz vakitlerini ve kıble yönünü hesaplamak, şehir/ilçeyi belirlemek. Arka plan konum izni istenmez; konum yalnızca izin verdiğinizde ve uygulamanın izin verdiği zamanlarda güncellenir, 10 km'den küçük yer değişimleri yok sayılır.
- **Bildirimler:** Vakit, ikamet, özel gün hatırlatıcıları ve isteğe bağlı sürekli geri sayım.
- **Kesin alarm:** Vakit bildirimlerinin zamanında gelmesi.
- **Rahatsız Etmeyin erişimi (isteğe bağlı):** Yalnızca "Namaz vaktinde sessize al" özelliğini açarsanız kullanılır.
- **İnternet:** Aşağıdaki ağ istekleri için.

## Ağ istekleri
- **Aladhan API** (`api.aladhan.com`): Namaz vakitlerini almak için koordinat/şehir, ay/yıl ve hesaplama yöntemi gönderilir.
- **OpenStreetMap Nominatim** (`nominatim.openstreetmap.org`): Aladhan seçiliyken yedek şehir araması için arama metni gönderilir.
- **GitHub** (`namaz.gorkem.co/version.json`): Sürüm kontrolü (haftada en fazla bir otomatik) ve yeni sürüm sayfasını açma.

Çevrimdışı Diyanet motoru seçiliyken vakitler cihazda hesaplanır; internet kullanılmaz.

## Çocuklar
Uygulama çocuklara özel veri toplamaz; yaş sınırı yoktur.

## Değişiklikler
Bu politika önemli ölçüde değişirse README ve uygulama sürüm notlarında belirtilir.

## İletişim
GitHub: https://github.com/GorkemGuray/Namaz/issues
