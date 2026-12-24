# MiGoat Flash Güvenlik Politikası (FLASH_SAFETY_POLICY)

Bu belge, `FlashSafetyEngine` tarafından zorunlu tutulan 10 ön koşul kapısını ve yasaklı işlemleri tanımlar.

## 10 Zorunlu Flash Kapısı
1. USB bağlantısı kararlı olmalı, izin onaylı olmalı ve cihaz doğru Fastboot modunda olmalıdır.
2. Hedef `product` / codename değeri cihazdan doğrudan okunmuş olmalıdır (`UNKNOWN` olamaz).
3. Seçilen ROM'un codename, varyant ve bölge (TR/EEA/Global/CN vb.) bilgisi eşleşmelidir.
4. Arşiv okunabilir olmalı, `images/` dizini mevcut olmalı ve betiklerde tanınmayan komut bulunmamalıdır.
5. İmaj dosyalarının SHA-256 özeti hesaplanmalı; güvenilir resmî manifest varsa karşılaştırılmalıdır.
6. Bölüm planı yalnızca o cihaz için doğrulanmış bir profile dayanmalıdır (V1.0'da gömülü doğrulanmış profil yoktur).
7. Anti-rollback (`getvar anti`) bilgisi kontrol edilmelidir; `UNKNOWN` ise sürüm düşürme engellenir.
8. `Clean All` veri silme riski kullanıcıya açıkça bildirilip onaylanmalıdır.
9. Son işlem planı (bölümler, mod, riskler) kullanıcı tarafından onaylanmalıdır.
10. Host telefon pili en az %40 ve boş depolama en az 5 GB olmalıdır.

## V1.0 Kesin Yasaklar
- **Clean All & Lock:** Varsayılan olarak kilitlidir. Custom ROM, root, yamalı boot/vbmeta veya bölge uyuşmazlığı durumunda bootloader kilitlemek cihazı kullanılamaz hâle getirebilir.
- **Betik Çalıştırma:** ROM içindeki `.bat` / `.sh` dosyaları asla çalıştırılmaz; yalnızca `SafeBatchParser` izin listesiyle okunur.
- **Yetki / EDL Taklidi:** Xiaomi hesap doğrulaması, bekleme süreleri veya EDL yetkilendirmesi taklit edilmez.
- **Serbest Terminal Atlatması:** `flash`, `erase`, `format`, `lock`, `unlock` komutları `FastbootCommandPolicy` tarafından serbest konsoldan engellenir.
- **Bağlantı Kopması:** USB kesintisi oluşursa işlem asla "başarılı" olarak işaretlenmez ve kalan bölümlere yazmaya devam edilmez.
