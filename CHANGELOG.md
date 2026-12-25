# Changelog — MiGoat Service Suite

## v1.3.0 (`versionCode = 4` — V4.8 Güncelleme Paketi)
### CI & Derleme
- `.github/workflows/monella.yml` içindeki JDK sürümü **17 → 21** (Temurin) olarak güncellendi; Android SDK 36 Robolectric testlerinde görülen `Java 21` gereksinimi (`51667274571`) giderildi. `sourceCompatibility`/`targetCompatibility` değiştirilmedi.
- Sürüm `v1.3.0` (`versionCode = 4`) olarak güncellendi (`AppConstants.UPDATE_PACK_LABEL = "V4.8"`, `SOURCE_CHECK_DATE = "2026-12-25"`).

### Bootloader Rehberi, NTP Saat Kontrolü & Gizlilik Dostu Hatırlatmalar
- `BootloaderScreen` **6 temiz bölüme** genişletildi: Cihaz Durumu (7 dürüst durum + ayrı ADB/Fastboot bilgileri), Resmî Başvuru, Çin Saati / Zaman Kontrolü, Başvuru Hatırlatması, Başvuru Durumum (10 manuel durum) ve Xiaomi Resmî Kaynakları.
- Çoklu sunuculu RFC 4330 SNTP `TimeSyncService` (`pool.ntp.org`, `time.google.com`, `time.cloudflare.com`), MAD aykırı değer elemesi, sapma (jitter) ve `elapsedRealtime` tabanlı monotonik geri sayım eklendi (`Asia/Shanghai` UTC+8 desteği, API 24+ yerel `TimeZone`).
- `UnlockReminderScheduler`, `UnlockReminderReceiver` ve `UnlockReminderBootReceiver` eklendi: `AlarmManager` kesin alarm izni kontrolü ve `setAndAllowWhileIdle` geri dönüşü, `POST_NOTIFICATIONS` (API 33+ çalışma zamanı izni), `RECEIVE_BOOT_COMPLETED` yeniden planlaması ve sıfır kişisel veri içeren yerel bildirim.
- `BootloaderTrackerStore` (`BootloaderRecordCodec`) mevcut Android Keystore AES-256-GCM kasasına bağlandı (`EncryptedTechnicianVault.deleteReport` eklendi). Xiaomi şifresi, OTP, çerez, token veya özel API isteği kesinlikle yoktur.
- `BOOTLOADER_GUIDE.md` oluşturuldu (`lock.py` güvenlik analizi, reddedilen davranışlar ve NTP/hatırlatma dürüstlüğü).

### Karşılama Ekranı (Onboarding)
- Tüm meta mizah uyarıları (`"mizah içeriğidir"`, `"Mizah kısa tutulur"`, `"Mizah burada biter"`, `"Bu sadece şakadır"`) kaldırıldı.
- `OnboardingQuotes` ile doğal günlük atölye satırları resmî **23 güvenlik kapısı** uyarısından ayrı bir kartta gösterilir; düğme etiketleri `Devam`, `Atla`, `Başla` olarak sadeleştirildi.

### Notlar
- Yeni Maven bağımlılığı eklenmemiştir.
- Fiziksel USB / Fastboot / ADB / NTP / bildirim testleri `DONANIMDA DOĞRULANMADI` durumundadır.

## v1.2.0 (`versionCode = 3` — V3.2 Güncelleme Paketi)
### CI & Derleme
- `.github/workflows/build.yml` kaldırıldı ve `.github/workflows/monella.yml` ile değiştirildi.
- `platforms;android-37` hatası `platforms;android-37.0` (`--channel=1` geri dönüşüyle) ve dinamik `build-tools;37.*` keşfi ile düzeltildi.
- `permissions: contents: read`, Gradle wrapper doğrulaması, SHA-256 checksum ve `BUILD_INFO.txt` artifact yüklemesi eklendi.

### Güvenlik ve Flash Motoru
- Bootloader yeniden kilitleme seçeneği uygulama enum, planlayıcı, güvenlik motoru, arayüz, test ve belgelerden tamamen kaldırıldı. (Dış betiklerde ve serbest konsolda `oem lock` / `flashing lock` tespiti ve engellemesi korundu.)
- `FlashSafetyEngine` katı **23 güvenlik kapısına** yükseltildi; `UNKNOWN`, `WARNING` veya `FAIL` hiçbir zaman `PASS` olarak kabul edilmez.
- Gerçek `FlashExecutionEngine`, `TransferRateEstimator`, `FlashSessionState` ve çift terminalli `FlashExecutionScreen` eklendi (RAM aktarımı ile bootloader `OKAY` yazma yanıtı ayrı gösterilir; boşta hız `0 KB/s`).
- `MiFlashScreen` üzerindeki boş `onClick = { }` kaldırıldı ve canlı flash ekranı navigasyonu bağlandı.

### Telemetri, AI Teşhis ve ROM Bulucu
- Host ve Hedef cihaz pil/model bilgileri kesinlikle ayrıldı. Host pil sıcaklığı ve voltajı (`BatteryManager`), USB tarama zamanı, son USB hata kodu, arayüz sayısı, Bulk IN/OUT ve bağlantı süresi eklendi.
- `AdbClient.queryReadOnlyProperties` içine isteğe bağlı `ro.product.vendor.device`, `ro.build.version.incremental`, `ro.boot.slot_suffix` ve salt-okunur `dumpsys battery` ayrıştırması eklendi.
- Çevrimdışı kural tabanlı `LocalDiagnosticAssistant` (13 belirti + 16 MiFlash hata kodu) ve dürüst yapılandırılmamış `RemoteAiDiagnosticAssistant` eklendi; Servisler merkezi **13 kategoriye** genişletildi.
- Manuel web yönlendirme tabanlı `RomFinderHelper` ve `RomFinderCard` eklendi (`miuirom.org` sahte JSON API olarak sunulmaz).

### Notlar
- Yeni Maven bağımlılığı eklenmemiştir.
- Fiziksel USB / Fastboot / ADB / flash testleri `DONANIMDA DOĞRULANMADI` durumundadır.

## v1.1.0 (`versionCode = 2`)
- 11 ana kategori + 12 Servisler alt kategorisi, ADB USB protokol katmanı, Keystore RSA-2048, Wi-Fi ADB mDNS keşfi, AES-256-GCM şifreli teknisyen kasası ve Apache License 2.0 eklendi.
