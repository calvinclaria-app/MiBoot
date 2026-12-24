# MiGoat V1.0 Test Planı ve Kabul Kriterleri (TEST_PLAN)

## A. Otomatik Birim Testleri (JVM — Simüle Edilmiş Transport)
> *Uyarı:* Birim testleri gerçek Xiaomi donanımı yerine sahte `FastbootTransport` kullanır. Bu testlerin geçmesi fiziksel cihaz uyumluluğunu kanıtlamaz.

- [x] `FastbootResponseParser` — `OKAY`, `FAIL`, `DATA`, `INFO`, `TEXT`, `max-download-size`, `getvar` satır ayrıştırma.
- [x] `FastbootProtocol` — `getvar`, cihaz bilgisi sorgusu, `FASTBOOTD` vs `FASTBOOT_BOOTLOADER` vs `UNKNOWN_USB`, akışlı `download`, kısmi yazma (`writeFully`), sıfır bayt yanıt, boyut uyuşmazlığı ve USB kopma yönetimi.
- [x] `FastbootCommandPolicy` — salt-okunur izin listesi ve yıkıcı komut engelleme.
- [x] `SafeBatchParser` — Xiaomi `flash_all*.bat` ayrıştırma, `oem lock` tespiti ve bilinmeyen komutta durdurma.
- [x] `FlashSafetyEngine` — 10 kapı, codename/bölge uyuşmazlığı, `obsidian` doğrulanmamış referans profili ve `C10`/`Clean All & Lock` kilit engelleri.
- [x] `RomArchiveInspector` — ZIP slip/path traversal engeli, sıkıştırma oranı / arşiv bombası sınırı, `WOFMIXM` bölge algılama, SHA-256 manifest ayrıştırma ve bilinen SHA-256 vektörü.
- [x] `RootImageInspector` — `ANDROID!` boot magic başlığı ve SHA-256 hesaplama.
- [x] `ModDiagnosticEngine` — `3.0.305.0.WOFMIXM.C10` / `obsidian` tahminsiz tanı, ARB ve `remote:/FAIL` bulguları.
- [x] `AppConstants` & `DeviceProfiles` — Açık kaynak depo URL'si (`https://github.com/calvinclaria-app/MiBoot`) ve `obsidian` referans profilinin `verified=false` / boş `allowedPartitions` garantisi.

## B. Fiziksel Cihaz Kabul Kriterleri (Henüz Çalıştırılmadı — Donanımda doğrulanmadı)
- [ ] Debug APK gerçek OTG destekli Android host telefona kuruluyor.
- [ ] İlk kurulum 3 ekranlı ve atlanabilir; tekrar açılışta hatırlanıyor.
- [ ] 10 ana menü kategorisi küçük ekranlarda okunabilir ve kaydırılabilir.
- [ ] Ayarlar / Hakkında ekranında `https://github.com/calvinclaria-app/MiBoot` bağlantısı tarayıcıda açılıyor, kopyalanıyor ve internet yokken uygulama çökmüyor.
- [ ] Host OTG desteği ve USB izni doğru yönetiliyor.
- [ ] Gerçek Xiaomi cihazı (`Redmi Note 14 Pro 4G / obsidian`) Fastboot modunda USB üzerinden algılanıyor.
- [ ] Gerçek `product`, `unlocked`, `current-slot`, `max-download-size`, `version-bootloader`, `is-userspace` ve `anti` değerleri ayrı ayrı okunuyor.
- [ ] ADB (`henüz desteklenmiyor`) ve Fastboot modları doğru ayrılıyor.
- [ ] Gerçek bir HyperOS Fastboot `.tgz` arşivi SAF üzerinden akışlı okunup doğrulanıyor.
- [ ] Yanlış codename/bölge veya C10/doğrulanmamış profilde Flash ve `Clean All & Lock` kapalı kalıyor.
- [ ] USB kablosu aktarım sırasında çekildiğinde işlem başarısız/yarım kaldı olarak loglanıyor.
- [ ] Tekil IMG ve tam ROM flash en az bir fiziksel doğrulanmış cihaz profiliyle test edilmeden tamamlandı olarak işaretlenmiyor.
