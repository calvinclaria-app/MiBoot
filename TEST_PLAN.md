# MiGoat Service Suite (v1.1.0) Test Planı ve Kabul Kriterleri

## A. Otomatik Birim Testleri (JVM — Simüle Edilmiş Transport)
> *Uyarı:* Birim testleri gerçek Xiaomi donanımı yerine sahte `FastbootTransport` / `AdbTransport` kullanır. Bu testlerin geçmesi fiziksel cihaz uyumluluğunu kanıtlamaz.

- [x] `FastbootResponseParser` — `OKAY`, `FAIL`, `DATA`, `INFO`, `TEXT`, `max-download-size`, `getvar` satır ayrıştırma.
- [x] `FastbootProtocol` — `getvar`, cihaz bilgisi sorgusu, `FASTBOOTD` vs `FASTBOOT_BOOTLOADER` vs `UNKNOWN_USB`, akışlı `download`, kısmi yazma (`writeFully`), sıfır bayt yanıt, boyut uyuşmazlığı ve USB kopma yönetimi.
- [x] `FastbootCommandPolicy` — salt-okunur izin listesi ve yıkıcı komut engelleme.
- [x] `SafeBatchParser` — Xiaomi `flash_all*.bat` ayrıştırma, `oem lock` tespiti ve bilinmeyen komutta durdurma.
- [x] `FlashSafetyEngine` — 10 kapı, codename/bölge uyuşmazlığı, `obsidian` doğrulanmamış referans profili ve `C10`/`Clean All & Lock` kilit engelleri.
- [x] `RomArchiveInspector` — ZIP slip/path traversal engeli, sıkıştırma oranı / arşiv bombası sınırı, `WOFMIXM` bölge algılama, SHA-256 manifest ayrıştırma ve bilinen SHA-256 vektörü.
- [x] `RootImageInspector` — `ANDROID!` boot magic başlığı ve SHA-256 hesaplama.
- [x] `ModDiagnosticEngine` — `3.0.305.0.WOFMIXM.C10` / `obsidian` tahminsiz tanı, ARB ve `remote:/FAIL` bulguları.
- [x] `AppConstants` & `DeviceProfiles` — Açık kaynak depo URL'si (`https://github.com/calvinclaria-app/MiBoot`) ve `obsidian` referans profilinin `verified=false` / boş `allowedPartitions` garantisi.
- [x] `SecurityAndVaultTest` — `SensitiveDataRedactor` (IMEI/IMSI/ICCID/seri/telefon/parola/özel anahtar) ve `AesGcmCodec` (şifreleme/çözme, benzersiz IV, `AEADBadTagException` bozulma tespiti).
- [x] `AdbProtocolAndPolicyTest` — `AdbMessage` 24-bayt header kodlama/çözme/magic/checksum, `AdbCommandPolicy` izin/zincirleme engeli, `AdbPackagePolicy` kritik sistem koruma ve `AdbClient` simüle `CNXN`/`AUTH`/`OPEN`/`WRTE`/`CLSE` el sıkışması (`simulated = true`).
- [x] `ServiceDiagnosticsTest` — 12 `ServiceCategoryId` doğrulaması, `ServiceStatusMapper` (UNKNOWN değerinin asla PASS olmaması) ve dinamik marka/sürüm sabitleri.

## B. Fiziksel Cihaz Kabul Kriterleri (`DONANIMDA DOĞRULANMADI`)
- [ ] Debug APK gerçek OTG destekli Android host telefona kuruluyor.
- [ ] İlk kurulum 3 ekranlı ve atlanabilir; tekrar açılışta hatırlanıyor.
- [ ] 11 ana menü kategorisi ve **Servisler** altındaki 12 alt kategori küçük ekranlarda okunabilir ve kaydırılabilir.
- [ ] Ayarlar ekranında sürüm `BuildConfig.VERSION_NAME` ile dinamik görünüyor, depo bağlantısı açılıyor/kopyalanıyor ve `Apache License 2.0` bilgisi gösteriliyor.
- [ ] Redakte edilmiş günlük paylaşımı IMEI/seri/parola/anahtar sızdırmıyor.
- [ ] Şifreli kasa temizleme geri alınamaz onay penceresi gösteriyor ve eski kayıtları kalıcı olarak siliyor.
- [ ] Gerçek Xiaomi cihazı (`Redmi Note 14 Pro 4G / obsidian`) Fastboot ve ADB modlarında USB OTG üzerinden algılanıp ayrıştırılıyor.
- [ ] ADB RSA onay penceresi hedef cihazda çıkıyor; onay sonrası `getprop` ve `pm list packages` gerçek sonuç dönüyor.
- [ ] Wi-Fi ADB mDNS keşfi yerel ağdaki `_adb-tls-pairing._tcp.` / `_adb-tls-connect._tcp.` servislerini listeliyor; eşleştirme olmadan sahte `Connected` göstermiyor.
- [ ] Donanım testleri (ekran RGB/multi-touch, fener, sensör, parmak izi, ses/mikrofon, kamera2/titreşim) fiziksel cihazda manuel doğrulanıyor.
- [ ] Play Store / Play Services çevrimdışı modda sahte Play Integrity sonucu üretmiyor.
- [ ] `Clean All & Lock` ve doğrulanmamış tam ROM flash kilitli kalıyor.
