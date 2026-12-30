# 06 — Website, SEO, CI/CD

## 1. Website Yapısı (`website/`)

Birincil adres: `https://namaz.gorkem.co` — Cloudflare Pages projesi `namaz` (`namaz-8ks.pages.dev`). GitHub Pages (`gorkemguray.github.io/Namaz`, `gh-pages` dalı) yedek dağıtımdır. Hibrit prerendering: her şehir için statik HTML (title/meta/canonical/JSON-LD/OG gömülü) üretilir, vakit değerleri istemci tarafında canlı doldurulur.

| Dosya/Dizin | Açıklama |
|-------------|----------|
| `index.html` / `en/index.html` | TR/EN ana sayfa (tanıtım + canlı vakit widget'ı) |
| `app.js` (~766 satır) | SPA motoru: tema, `version.json` okuma, `/sehir/{city}/` canonical yönlendirme, canlı vakitler |
| `style.css` (~1334 satır) | Responsive "Zümrüt & Kâğıt" teması |
| `privacy.html` / `en/privacy.html` | Gizlilik politikası sayfaları |
| `cities.json` | TR 976 + EN 983 şehir kaydı (`param` + `priority`) |
| `generate_static.py` (~544 satır) | Statik şehir sayfası + sitemap üretici |
| `sehir/{city}/index.html` | 976 TR prerender şehir sayfası |
| `en/city/{city}/index.html` | 983 EN prerender şehir sayfası |
| `sehirler/index.html`, `en/cities/index.html` | Alfabetik site haritası |
| `sitemap.xml` | Birleşik sitemap (`xhtml:link` alternates) |
| `robots.txt` | `Sitemap: .../sitemap.xml` |
| `version.json` | Sürüm kontrolü fallback dosyası (gh-pages'te release workflow günceller) |
| `app_icon.png`, `app_icon.webp`, `app_screenshot_*.png/webp`, `wear_screenshot_home.png` | README/mağaza/site görselleri |

### Kritik adım — `generate_static.py`
Sitemap, şehir listesi veya sayfa şablonu değiştiğinde mutlaka çalıştırılır:

```bash
python3 website/generate_static.py
```

`deploy-website.yml` ve `release.yml` bu adımı dağıtımdan önce otomatik çalıştırır. Yeni/büyük değişikliklerden sonra üretilen dosyalar commit'e dahil edilmelidir.

- URL yapısı: `/sehir/{city}/` ve `/en/city/{city}/`; eski `?sehir=` URL'leri `app.js` içinde yönlendirilir.
- SEO: benzersiz title/description/h1/canonical, OG/Twitter Card, JSON-LD (`WebApplication` + `Place`, sahte `aggregateRating` yok), hreflang, GA4, lazy görseller, birleşik sitemap.

## 2. GitHub Actions (`.github/workflows/`)

| Workflow | Tetikleyici | Yaptığı iş | Yetki/Secret |
|----------|-------------|-----------|--------------|
| `deploy-website.yml` | `main` push + `website/**` değişimi | Python 3.12 kurulumu → `generate_static.py` → `gh-pages` klonlanır → mevcut `version.json` korunur → `website/*` kopyalanır → commit + push; Cloudflare Pages deploy (secret'lar tanımlıysa) | `GITHUB_TOKEN` (built-in), `CLOUDFLARE_API_TOKEN` + `CLOUDFLARE_ACCOUNT_ID` |
| `string-mirror-check.yml` | push/PR + `app/src/main/res/values*/**`, `scripts/**` | `python3 scripts/check_string_mirror.py` | Read-only `GITHUB_TOKEN` |
| `release.yml` | `v*` tag push | Test + mirror kapısı → imzalı ARM APK'lar (`assembleRelease`) + all-ABI AAB'ler (`bundleRelease -PallAbis=true`) → 4 asset GitHub Release'e yüklenir → statik sayfalar + `version.json` `gh-pages`'e push → Cloudflare sayfa deploy'u (secret'lar tanımlıysa) → opsiyonel Phone/Wear AAB'lerini Google Play `internal` / `wear:internal` kanalına yükler | `GITHUB_TOKEN` (contents: write), `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`, `CLOUDFLARE_API_TOKEN` + `CLOUDFLARE_ACCOUNT_ID`, opsiyonel `PLAY_SERVICE_ACCOUNT_JSON` |
| `play-deploy.yml` | Manuel (`workflow_dispatch`) | `track` (internal/alpha/beta/production), `deploy_phone`, `deploy_wear`, opsiyonel `version_name`, `base_version_code`; test + mirror kapısı → imzalı AAB'ler → seçilen kanala yükleme | `KEYSTORE_*`, `PLAY_SERVICE_ACCOUNT_JSON` |

### Sürüm ve versionCode Şeması
- `versionName`: release'te tag'den (`v2.1.0` → `2.1.0`). `app`/`wear` `build.gradle.kts` varsayılanı `2.1.0`, taban `ciVersionCode` varsayılanı `19`.
- `versionCode`: `base = TAG_COUNT + 1` (v2.0.0'ın manuel 18 tabanıyla süreklilik için); Phone `base * 10`, Wear `base * 10 + 1`. `v2.1.0` (18. tag) → `base=19` → **190 / 191**.
- Manuel `play-deploy.yml` boş `base_version_code` verilirse `TAG_COUNT + 2` kullanır.
- Google Play, Phone ve Wear OS'u aynı kayıt (`co.gorkem.namaz`) altında iki form factor olarak alır.

### Sürüm Çıkışı
```bash
# 1) fastlane/metadata/android/{tr-TR,en-US}/changelogs/<phoneVersionCode>.txt ekle
# 2) Tag'i oluştur ve pushla
git tag -a v2.1.0 -m "Namaz Vakitleri 2.1.0"
git push origin v2.1.0
```
Pipeline başarısı GitHub Actions ve Release sayfasından kontrol edilir. Play tarafı ayrıntıları [`18-play-console-yayin.md`](18-play-console-yayin.md).

### Cloudflare Pages secret'ları (zorunlu)
`namaz.gorkem.co` (Cloudflare Pages projesi `namaz`) workflow'larla güncellenirken iki GitHub Secret zorunludur:

- `CLOUDFLARE_ACCOUNT_ID` — Cloudflare hesap kimliği (tanımlı)
- `CLOUDFLARE_API_TOKEN` — Cloudflare → My Profile → API Tokens → Custom token: `Account → Cloudflare Pages → Edit`

Eksikse workflow'lar `::warning` verir ve **yalnızca `gh-pages`** güncellenir; `namaz.gorkem.co` eski sürümü göstermeye devam eder (30 Aralık 2026'da yaşandı; manuel `wrangler pages deploy website --project-name namaz --branch main` ile 2.1.0'a alındı). İki secret tanımlı olduğunda `release.yml` ve `deploy-website.yml` Cloudflare Pages dağıtımını otomatik yapar.

### secret Hijyeni
- Tüm gizli değerler GitHub Secrets üzerinden `env` ile geçirilir; repoya asla yazılmaz (`.gitignore`: `*.jks`, `*.keystore`, `local.properties`, `.wrangler/`).
- `GITHUB_TOKEN` yalnız gerekli workflow'larda ve `contents: write` yetkisiyle kullanılır; üçüncü taraf aksiyonlar sabit major sürümle pinlidir.
- Şüpheli erişim veya sızıntı bildirimi için [`SECURITY.md`](../SECURITY.md).
