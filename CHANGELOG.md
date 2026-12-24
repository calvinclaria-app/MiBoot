# Changelog — MiGoat Service Suite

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
