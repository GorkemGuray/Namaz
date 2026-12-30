# 02 — Veri Kaynakları ve Veri Akışı

## 1. İki Veri Kaynağı

| # | Kaynak | Kapsam | İnternet | `data_source` |
|---|--------|--------|:---:|:---:|
| 1 | **Aladhan API** (varsayılan) | Dünya geneli, koordinat bazlı; hata/çevrimdışıda Diyanet çevrimdışı motoruna düşer | Gerekli (fallback çevrimdışı) | `0` |
| 2 | **Diyanet Çevrimdışı** | 82 il / 973 ilçe — cihaz içi Diyanet uyumlu motor | Gerekli değil | `2` |

- Eski `data_source=1` (Imsakiyem) v2.0'da tamamen kaldırıldı; tercih okunurken `1 → 0` map edilir, yazarken yalnız `0`/`2` kullanılır.
- `use_local_calculation = true` ise `activeDataSource = 2` kabul edilir (geriye uyumluluk).
- Aladhan seçiliyken internet yoksa veya istek boş/hatalı dönerse çevrimdışı motor devreye girer ve sonuç `dataSource=2` anahtarıyla önbelleğe yazılır (resmi cache'i ezmez).

## 2. API Referansı

### 2.1 Aladhan API
```
GET https://api.aladhan.com/v1/calendar/{year}/{month}
  ?latitude={lat}&longitude={lon}&method={method}&school={school}
```
- `method=13` Diyanet yöntemi (varsayılan); Ayarlar'da 13 (Diyanet), 3 (MWL), 4 (Umm al-Qura), 2 (ISNA) seçilebilir.
- `school`: 0 Şafii (varsayılan) / 1 Hanefi.
- Response: `AladhanResponse(code/status/data: List<AladhanDayData>)`; timings `fajr/sunrise/dhuhr/asr/maghrib/isha`, saat dilimi son eki `cleanTime()` ile temizlenir.
- Retrofit arayüzü ve DTO'lar `:core`'da tanımlıdır; app/wear typealias ile kullanır.

### 2.2 Nominatim (şehir arama, çevrimdışı bulunamazsa)
```
GET https://nominatim.openstreetmap.org/search
  ?q={query}&format=json&addressdetails=1&limit=20&accept-language=tr
```
- `@Named("nominatim")` ayrı OkHttp istemcisi (User-Agent zorunlu) + Retrofit.
- Arama sırası `PrayerTimeRepositoryImpl.searchLocations()`:
  1. Yerel Diyanet ilçe araması (`DiyanetOfflineEngine.searchDistricts`, TR-locale normalize).
  2. Sonuç yoksa ve ağ varsa Nominatim.
- Uzun adresler "Şehir, İlçe" / "Şehir, Ülke" biçimine sadeleştirilir.

### 2.3 Sürüm endpoint'i
```
GET https://namaz.gorkem.co/version.json
```
`UpdateChecker` bu dosyadan `version`, `releaseUrl`, `releaseNotes`, `releaseNotesEN`, `appSha256` okur; `isNewerThan` semantik karşılaştırır. Otomatik kontrol haftada en fazla bir kez yapılır (`last_update_check_ms`). İndirme yapılmaz; GitHub Releases sayfası açılır.

## 3. Çevrimdışı Diyanet Motoru

- Kod: `core/src/main/kotlin/co/gorkem/namaz/core/offline/DiyanetOfflineEngine.kt`
- Veri: `core/src/main/resources/diyanet_offline_db.json` (82 il / 973 ilçe, ~2.2 MB, MIT lisanslı port; atıf [`14-v2-plan-ve-ilerleme.md`](14-v2-plan-ve-ilerleme.md) içinde).
- Temel API: `times(date, lat, lon, timezone, cityName, districtName)`, `timesForDistrict(...)`, `findDistrict`, `nearestDistrict(maxKm=40)`, `searchDistricts(query, limit=40)`, `listProvinces/listDistricts`.
- İlçe verisi bulunursa resmi Diyanet vakitleri + deltalar uygulanır; bulunamazsa `computeAstronomical` ile astronomik hesap yapılır (Diyanet açı/offsetleri: Fajr −18°, Isha −17°, Asr 1× gölge, sunrise −7, dhuhr +5, asr +4, maghrib +7 dk).
- **Artık yıl:** `signatureDayIndex(date)` 29 Şubat ve sonrasını non-leap gün indeksine eşler (29 Şubat → 1 Mart indeksi), böylece imza deltaları kaymaz.
- DB hem `app` hem `wear` APK'sına paketlenir.

## 4. Repository Akışı (`PrayerTimeRepositoryImpl`)

```
getPrayerTimes(location, month, year, method, school)
  → Room: getPrayerTimesForMonth(city, districtId, month, year, method, school, activeDataSource)
  → ay tam mı? (recordCount >= gün sayısı) → evetse Success(cache)
  → değilse refreshPrayerTimes()
        ↓
  activeDataSource = preferences.activeDataSource (0 veya 2)
  → dataSource == 2 veya !isNetworkAvailable()
        → calculateOffline() → DiyanetOfflineEngine → cache'e dataSource=2 ile yaz
  → dataSource == 0
        → fetchFromAladhanApi() başarılı ve boş değilse → cache'e dataSource=0 ile yaz
        → boş/istisna → calculateOffline() fallback (dataSource=2)
  → cleanupOldData(30): 30 günden eski kayıtları sil
```

- **Cache anahtarı:** `cityName + cacheDistrictId + month + year + method + school + cacheDataSource`.
- `findDistrictId(cityName, districtName)` yerel motorun `findDistrict` + `searchDistricts` sonucuyla `ilçe|il` biçiminde anahtar döndürür.
- `LocationSyncWorker` / `HomeViewModel` başarılı yenilemeden sonra `NamazWidgetUpdater.update()` ve gerekiyorsa Wear sync tetikler; repository katmanı widget/service çağırmaz.

## 5. Türkçe Arama ve Locale

- İmsakiyem döneminden kalan TR-locale hassasiyeti korunur: karşılaştırma/normalizasyon `Locale.forLanguageTag("tr")` ile yapılır (`I/İ/ı/i` doğru eşleşir).
- `DiyanetOfflineEngine.normalize()` Türkçe karakterleri sadeleştirip büyük/küçük harf duyarsız arama yapar.
- `CitySelectionViewModel` API görmez; aramayı `PrayerTimeRepository.searchLocations()` üzerinden 400 ms debounce ile yapar.

## 6. Konum → Veri Zinciri

```
İzin var → FusedLocationProviderClient → GeocoderHelper (tr)
  → LocationInfo(lat, lon, city, district, districtId, timezone)
  → refreshPrayerTimes → Room → HomeUiState.Success
  → WearSyncManager.syncData → saat
İzin yok → CitySelectionScreen → manuel şehir (DEFAULT: İstanbul)
```

- `setLastAutoLocation()` widget güncellemez; widget yalnızca vakit yenileme başarısından sonra güncellenir.
- Manuel şehir seçiliyken otomatik konum güncellemeleri yok sayılır (`WidgetMinuteReceiver` ve `LocationSyncWorker` manuel şehirde konum yenilemeye çalışmaz).
- `LocationInfo` saat dilimi geri sayım, bildirim, widget ve Wear hesaplarına aktarılır.
