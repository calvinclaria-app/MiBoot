# MiGoat V1.0 Test Planı ve Kabul Kriterleri (TEST_PLAN)

## A. Otomatik Birim Testleri (JVM — Simüle Edilmiş Transport)
> *Uyarı:* Birim testleri gerçek Xiaomi donanımı yerine sahte `FastbootTransport` kullanır.

- [x] `FastbootResponseParser` — `OKAY`, `FAIL`, `DATA`, `INFO`, `max-download-size`, `getvar` satır ayrıştırma.
- [x] `FastbootProtocol` — `getvar`, cihaz bilgisi sorgusu, akışlı `download`, boyut uyuşmazlığı ve USB kopma yönetimi.
- [x] `FastbootCommandPolicy` — salt-okunur izin listesi ve yıkıcı komut engelleme.
- [x] `SafeBatchParser` — Xiaomi `flash_all*.bat` ayrıştırma, `oem lock` tespiti ve bilinmeyen komutta durdurma.
- [x] `FlashSafetyEngine` — 10 kapı, codename uyuşmazlığı, `Clean All & Lock` kilit zorunluluğu.
- [x] `RootImageInspector` — `ANDROID!` boot magic başlığı ve SHA-256 hesaplama.

## B. Fiziksel Cihaz Kabul Kriterleri (Henüz Çalıştırılmadı)
- [ ] APK gerçek OTG destekli Android host telefona kuruluyor.
- [ ] İlk kurulum 3 ekranlı ve atlanabilir.
- [ ] Host OTG desteği ve USB izni doğru yönetiliyor.
- [ ] Gerçek Xiaomi cihazı Fastboot modunda USB üzerinden algılanıyor.
- [ ] Gerçek `product`, `unlocked`, `current-slot`, `max-download-size`, `anti` değerleri okunuyor.
- [ ] ADB ve Fastboot modları doğru ayrılıyor.
- [ ] Gerçek bir HyperOS Fastboot `.tgz` arşivi SAF üzerinden okunup doğrulanıyor.
- [ ] Yanlış codename/bölge ROM'da Flash düğmesi kapalı kalıyor.
- [ ] Tekil IMG flash desteklenen test cihazında gerçek donanımda doğrulanıyor.
- [ ] Tam ROM flash en az bir fiziksel doğrulanmış cihaz profiliyle test edilmeden tamamlandı olarak işaretlenmiyor.
