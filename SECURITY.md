# Güvenlik Politikası / Security Policy

## Desteklenen Sürümler

En güncel GitHub Release sürümü güvenlik düzeltmeleri alır (`v*` etiketleri).

## Açık Bildirimi

Güvenlik açığını veya gizlilik riskini lütfen **herkese açık issue olarak paylaşmayın**.
GitHub deposunun **Security → Report a vulnerability** (özel güvenlik açığı bildirimi) akışını kullanın:
https://github.com/GorkemGuray/Namaz/security/advisories/new

Bildirime ekleyebilecekleriniz:

- Etkilenen sürüm / commit ve modül (`app`, `wear`, `core`, `website`, CI)
- Yeniden üretim adımları veya kavram kanıtı (PoC)
- Olası etki ve önerilen düzeltme

## Kapsam

- Android ve Wear OS uygulama kodu, `core` modülü
- GitHub Actions iş akışları ve dağıtım zinciri
- `website/` içindeki statik sayfalar ve istemci tarafı betikler

## Depoda Tutulmaması Gerekenler

- İmzalama anahtarları (`*.jks`, `*.keystore`), parolalar, servis hesabı JSON'ları
- `local.properties`, `.wrangler/` yerel önbelleği, yerel araç klasörleri
- Kişisel veriler veya kullanıcıya ait yedek dosyaları

Şüpheli bir sızıntı fark ederseniz lütfen aynı özel bildirim kanalını kullanın.

## Gizlilik

Uygulama reklam, analitik veya izleme içermez; hesap gerektirmez. Ayrıntılar: [`PRIVACY.md`](PRIVACY.md).
