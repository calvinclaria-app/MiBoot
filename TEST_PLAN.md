# MiGoat Service Suite (v1.3.0 / V4.8) Test Planı ve Kabul Kriterleri

## A. Otomatik Birim Testleri (JVM — Simüle Edilmiş Transport / Saat)
> *Uyarı:* Birim testleri gerçek Xiaomi donanımı veya ağ yerine sahte `FastbootTransport`, `AdbTransport`, `NtpClient` ve saat kaynakları kullanır. Bu testlerin geçmesi fiziksel cihaz uyumluluğunu kanıtlamaz.

- [x] `FastbootResponseParser` — `OKAY`, `FAIL`, `DATA`, `INFO`, `TEXT`, `max-download-size`, `getvar` satır ayrıştırma.
- [x] `FastbootProtocol` — `getvar`, cihaz bilgisi sorgusu, `FASTBOOTD` vs `FASTBOOT_BOOTLOADER` vs `UNKNOWN_USB`, akışlı `download`, kısmi yazma (`writeFully`), sıfır bayt yanıt, boyut uyuşmazlığı ve USB kopma yönetimi.
- [x] `FastbootCommandPolicy` — salt-okunur izin listesi ve yıkıcı komut engelleme (bootloader kilitleme komutları dahil).
- [x] `SafeBatchParser` — Xiaomi `flash_all*.bat` ayrıştırma, `oem lock` / `flashing lock` tespiti ve bilinmeyen komutta durdurma.
- [x] `FlashSafetyEngine` — 23 zorunlu kapı, `UNKNOWN`/`WARNING`/`FAIL` değerlerinin asla `PASS` olmaması, `FlashOption` içinde yeniden kilitleme seçeneğinin bulunmaması, doğrulanmamış `obsidian` ve `targetBatteryPercent == null` engelleri, kritik bölüm koruması.
- [x] `FlashExecutionEngineTest` — kapı hatasında komut göndermeden durma, yinelenen bölüm engeli, kritik bölüm (`userdata`/`persist`/`vbmeta`) engeli, `DATA` uyuşmazlığı, RAM transferi ile `flash:<partition>` `OKAY` ayrımı, bootloader `FAIL`, USB kopması (`UNKNOWN_INTERRUPTED`), `TransferRateEstimator` ve güvenli komut sınırında iptal.
- [x] `AiDiagnosticAssistantTest` — 13 belirti, 16 MiFlash hata kodu, `isRemoteLlm == false`, `canOverrideSafetyGates() == false`, kalibrasyon uyarıları ve `RemoteAiDiagnosticAssistant` yapılandırılmamış geri dönüşü.
- [x] `RomFinderTest` — `obsidian` bölge bağlantıları, yalnızca `FASTBOOT_ROM` türünün Fastboot flash adayı olması ve `UNKNOWN` donanım için doğrulanmamış fallback davranışı.
- [x] `RomArchiveInspector` — ZIP slip/path traversal engeli, sıkıştırma oranı / arşiv bombası sınırı, `WOFMIXM` bölge algılama, SHA-256 manifest ayrıştırma ve bilinen SHA-256 vektörü.
- [x] `RootImageInspector` — `ANDROID!` boot magic başlığı ve SHA-256 hesaplama.
- [x] `ModDiagnosticEngine` — `3.0.305.0.WOFMIXM.C10` / `obsidian` tahminsiz tanı, ARB ve `remote:/FAIL` bulguları.
- [x] `AppConstants` & `DeviceProfiles` — Açık kaynak depo URL'si (`https://github.com/calvinclaria-app/MiBoot`) ve `obsidian` referans profilinin `verified=false` / boş `allowedPartitions` garantisi.
- [x] `SecurityAndVaultTest` — `SensitiveDataRedactor` ve `AesGcmCodec`.
- [x] `AdbProtocolAndPolicyTest` — `AdbMessage`, `AdbCommandPolicy`, `AdbPackagePolicy` ve `AdbClient` simüle el sıkışması (`simulated = true`).
- [x] `ServiceDiagnosticsTest` — 13 `ServiceCategoryId` doğrulaması, `ServiceStatusMapper` ve dinamik marka sabitleri.
- [x] `TimeSyncAndReminderTest` — `Asia/Shanghai` UTC+8 (DST yok), UTC dönüşümü, 1 sunucu hatası, 3 başarılı sunucu, MAD aykırı değer elemesi, zaman aşımı, 0 yanıt, yüksek jitter uyarısı, monotonik `elapsedRealtime` koruması, `ReminderScheduleCalculator` (gelecek/geçmiş/saat dilimi/erken uyarı) ve `BootloaderRecordCodec` şifresiz/gizli veri maskeleme.
- [x] `BootloaderPrivacyAndOnboardingTest` — 10 manuel `BootloaderApplicationStatus` durumu, dürüst kullanıcı atfı, resmî `BootloaderPolicyLinks`, 7 `BootloaderDeviceState` eşlemesi, `interpretPastedCommunityMessage` maskeleme & yetki üretmeme ve `OnboardingQuotes` içinde meta mizah uyarılarının bulunmaması.

## B. Fiziksel Cihaz Kabul Kriterleri (`DONANIMDA DOĞRULANMADI`)
- [ ] Debug APK gerçek OTG destekli Android host telefona kuruluyor.
- [ ] 11 ana menü kategorisi ve **Servisler** altındaki 13 alt kategori küçük ekranlarda okunabilir ve kaydırılabilir.
- [ ] Karşılama ekranında meta mizah uyarısı yok; doğal kısa satır ve **23 güvenlik kapısı** uyarısı ayrı görünüyor; düğmeler `Devam`, `Atla`, `Başla`.
- [ ] Ana Panel Host pili (sıcaklık/voltaj varsa) ile Hedef pili (`Fastboot modunda ölçülemedi`) kesinlikle ayrı gösteriyor.
- [ ] USB tarama zamanı, son USB hata kodu, arayüz sayısı, Bulk IN/OUT ve bağlantı süresi doğru güncelleniyor.
- [ ] Ayarlar ekranında sürüm `v1.3.0` (`versionCode = 4`) dinamik görünüyor, depo bağlantısı açılıyor/kopyalanıyor ve `Apache License 2.0` bilgisi gösteriliyor.
- [ ] **Bootloader** ekranı 6 bölümde açılıyor; NTP doğrulaması Çin saati/UTC/yerel saati ve güven seviyesini dürüstçe gösteriyor.
- [ ] Yerel hatırlatma `POST_NOTIFICATIONS` (API 33+) onayıyla planlanıyor, silinebiliyor ve yeniden başlatma sonrası geri yükleniyor (bildirimde kişisel veri/not görünmüyor).
- [ ] Mi Flash Tool ekranında yalnızca `Veriyi Koru` ve `Clean All` görünüyor; bootloader yeniden kilitleme seçeneği bulunmuyor.
- [ ] `ROM Bulucu` kartı manuel web bağlantısını açabiliyor ve panoya kopyalayabiliyor.
- [ ] Canlı Flash ekranı boşta `0 KB/s` gösteriyor ve RAM aktarımı ile `OKAY` yazma yanıtını ayrı sunuyor.
- [ ] Gerçek Xiaomi cihazı (`Redmi Note 14 Pro 4G / obsidian`) Fastboot ve ADB modlarında USB OTG üzerinden algılanıp ayrıştırılıyor.
- [ ] 23 güvenlik kapısından herhangi biri `PASS` değilken **Flash Başlat** düğmesi devre dışı kalıyor.
