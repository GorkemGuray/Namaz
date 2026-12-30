# 05 — Test ve Kalite

## 1. TDD ve Kalite Kuralları

1. İş mantığı (UseCase/ViewModel/Repository/yardımcı) yazmadan **önce** unit test yazılır/güncellenir.
2. Her değişiklikten sonra `./gradlew test`; geçmeden sonraki adıma geçilmez.
3. **Her görev commit ile biter** — `git status` temiz bırakılır.
4. Zaman bağımlı mantıkta saat/tarih opsiyonel parametre olarak dışarıdan alınır (`now: LocalTime = ...`); testte deterministik girdi verilir.
5. UI metinleri hardcoded yazılmaz; TR (`values/strings.xml`) + EN (`values-en/strings.xml`) birlikte eklenir ve `python3 scripts/check_string_mirror.py` ile denetlenir.
6. Yorum satırı kullanılmaz; yalnızca gerekli KDoc/teknik notlar istisnadır.

## 2. Test Envanteri (30 Aralık 2026 — 50 dosya / 335 `@Test`)

### `app/src/test` — 33 dosya / 222 test
| Dosya | Test | Kapsam |
|-------|-----:|--------|
| `ExampleUnitTest.kt` | 1 | Şablon |
| `data/local/room/NamazDatabaseMigrationTest.kt` | 16 | Migration yolu, registry tutarlılığı, canMigrate, downgrade |
| `data/local/room/QadaPrayerDaoTest.kt` | 4 | Kaza DAO sorguları |
| `domain/model/PrayerNameTest.kt` | 3 | TR-locale `I/İ/ı/i` + `fromName` |
| `domain/model/SpecialDaysTest.kt` | 5 | Kandil tablosu bütünlüğü + 2026-2028 guard testi |
| `domain/usecase/BackupUseCaseTest.kt` | 5 | Codec roundtrip/geçersiz şema, export, import/restore, eski v1 yedek, hicri akşam ayarı |
| `domain/usecase/GetNextPrayerUseCaseTest.kt` | 4 | Sıradaki vakit + kalan dakika + gün sarması |
| `domain/usecase/GetPrayerDashboardUseCaseTest.kt` | 8 | Periyot + 3 kerahat penceresi |
| `domain/usecase/GetRamadanCountersUseCaseTest.kt` | 6 | Hicri ay 9 aktifliği, sahur/iftar kalan süre, ay dışı `null` |
| `domain/usecase/GetSpecialDayUseCaseTest.kt` | 6 | Cuma + kandil eşleşmesi + negatif gün |
| `domain/usecase/IqamahCalculatorTest.kt` | 3 | İkamet saati, sınırlar, gece sarması |
| `domain/usecase/PrayerAlertResolverTest.kt` | 2 | Varsayılan/Bildirim/Ezan/Sessiz çözümlemesi |
| `domain/usecase/QadaDebtCalculatorTest.kt` | 4 | Yıl × 365 × 5 vakit borç önerisi |
| `domain/usecase/QadaUseCasesTest.kt` | 5 | Kaza artır/azalt/toggle, 5 vakit sayımı |
| `service/AlarmStrategyResolutionTest.kt` | 20 | Exact/inexact strateji seçimi, `nextMinuteBoundary` |
| `service/PrayerExtrasResolversTest.kt` | 4 | İkamet ve sessize alma pencere planlama |
| `service/PrayerNotificationChannelTest.kt` | 4 | Voice/normal kanal seçimi ve ses URI |
| `service/PrayerNotificationSchedulingTest.kt` | 12 | 6 vakit zamanlama, pencere sonu, yeniden planlama |
| `service/SpecialDayNotificationSchedulingTest.kt` | 3 | 09:00 hedef + `special_day_` adlandırma |
| `service/WearQadaPayloadParseTest.kt` | 5 | Batch + eski `prayer\|delta` payload parse |
| `service/WearSyncMappingTest.kt` | 6 | Telefon → Wear veri eşlemesi |
| `service/WidgetFamilyTest.kt` | 2 | Widget liste satırları |
| `service/WidgetLayoutResolutionTest.kt` | 13 | Widget layout seçimi/st referansı + hicri tarih satırı |
| `ui/components/CompassGuidanceTest.kt` | 17 | Pusula yönlendirme/kalibrasyon metinleri |
| `ui/navigation/NavigationStateTest.kt` | 8 | Sekme/stack durumu |
| `ui/screens/cityselection/CitySelectionViewModelTest.kt` | 6 | Debounce, yerel ilçe araması, hata, seçim kaydetme |
| `ui/screens/zikirmatik/GestureTriggerResolverTest.kt` | 11 | Jest tetikleyici çözümleme |
| `ui/screens/zikirmatik/SacredWordAnnotationTest.kt` | 9 | Kutsal kelime anotasyonu |
| `ui/screens/zikirmatik/TesbihatStepInitializationTest.kt` | 5 | Tesbihat adım başlangıcı |
| `ui/screens/zikirmatik/ZikirmatikLogicTest.kt` | 11 | Sayaç/tur/hedef mantığı |
| `ui/theme/ThemeContrastTest.kt` | 1 | Tema kontrast kuralı |
| `ui/theme/ThemeIdStabilityTest.kt` | 7 | 11 tema ID kararlılığı |
| `util/LocationMathTest.kt` | 6 | Mesafe + 10 km eşiği |

### `wear/src/test` — 13 dosya / 78 test
| Dosya | Test | Kapsam |
|-------|-----:|--------|
| `WearDataFreshnessTest.kt` | 19 | Veri tazeliği ve yenileme kriterleri |
| `KerahatFreshnessTest.kt` | 3 | Kerahat bilgisinin tazeliği |
| `PrayerNameMappingTest.kt` | 10 | Vakit adı → string kaynağı / görüntü eşlemesi |
| `PrayerNextPrayerCalculationTest.kt` | 3 | `now/today` parametreli sıradaki vakit |
| `complication/HijriDateComplicationTest.kt` | 2 | Hicri komplikasyon metni |
| `complication/PrayerComplicationPreviewTest.kt` | 3 | Komplikasyon önizleme modeli |
| `complication/PrayerWindowProgressTest.kt` | 4 | Vakit penceresi ilerlemesi |
| `data/QadaPendingQueueTest.kt` | 6 | UUID kuyruğu, delta birleştirme, encode/decode |
| `data/WearDataLayerParseTest.kt` | 4 | `parsePrayerData()` / `WearPrayerData.fromJson` |
| `data/WearPrayerRepositoryTest.kt` | 5 | Aladhan + çevrimdışı Diyanet fallback |
| `tile/PrayerTileLayoutTest.kt` | 4 | Tile layout + kerahat satırı |
| `ui/StandaloneLocationResolutionTest.kt` | 14 | GPS → DataStore → DEFAULT zinciri |
| `ui/theme/WearThemeContrastTest.kt` | 1 | Wear tema kontrastı |

### `core/src/test` — 4 dosya / 35 test
| Dosya | Test | Kapsam |
|-------|-----:|--------|
| `DiyanetOfflineEngineTest.kt` | 9 | Vakit vektörleri, artık gün/non-leap imza eşlemesi, arama, normalize, fallback, yurt dışı |
| `HijriDateAdjusterTest.kt` | 13 | ± gün ekleme, ay/yıl sınırları, akşamla gün değişimi |
| `QiblaSolarTest.kt` | 7 | Güneş azimut/yükseklik/gölge yönü/bağıl açı |
| `QiblaUseCaseTest.kt` | 6 | İstanbul ~151.6°, NYC ~58.5°, Sydney ~277.5°, Kabe 0°, kardinal yönler |

## 3. Komutlar

```bash
./gradlew test                                   # tümü (app + wear + core)
./gradlew :app:test                              # mobil
./gradlew :wear:test                             # wear
./gradlew :core:test                             # paylaşım
./gradlew :app:testDebugUnitTest --rerun-tasks   # UP-TO-DATE'e güvenmeden gerçek koşum
./gradlew :app:assembleDebug :wear:assembleDebug
./gradlew :app:lintDebug :wear:lintDebug         # 0 error beklenir
python3 scripts/check_string_mirror.py           # 470 anahtar eşleşmesi
```

Kontrol notu: `UP-TO-DATE` çıktısı testin koştuğunu göstermez; doğrulamada `--rerun-tasks` kullanılır.

## 4. Emülatör Konumu (Manuel Test)

API 36 emülatörde `adb emu geo fix` çalışmaz (OK döner, konum güncellenmez). Mock provider:

```bash
adb shell appops set com.android.shell android:mock_location allow
adb shell cmd location providers add-test-provider gps --requiresSatellite
adb shell cmd location providers set-test-provider-enabled gps true
adb shell cmd location providers set-test-provider-location gps --location 41.0082,28.9784

# Widget tick manuel tetikleme
adb shell am broadcast -a co.gorkem.namaz.WIDGET_MINUTE_TICK \
  -n co.gorkem.namaz/.service.WidgetMinuteReceiver -f 0x10

# Logcat
adb logcat -d | grep -E "WidgetMinuteReceiver|NamazWidgetUpdater|LocationSyncWorker"
```

## 5. E2E ve CI Kapıları

- `scripts/e2e.sh` / `scripts/e2e_test.py`: 16 adımlık telefon + Wear emülatör senaryosu, ekran görüntüleri `build/e2e/`, logcat FATAL kontrolü. Ayrıntı: [`15-test-ortami-ve-e2e.md`](15-test-ortami-ve-e2e.md).
- `.github/workflows/string-mirror-check.yml`: push/PR'da string mirror denetimi.
- `.github/workflows/release.yml` ve `play-deploy.yml`: release/Play öncesi `check_string_mirror.py` + `./gradlew test --no-daemon`.
- Android CLI faydalı komutlar: `android layout --pretty`, `android screen capture`, `android run --debug`, `android emulator list/start/stop`.
