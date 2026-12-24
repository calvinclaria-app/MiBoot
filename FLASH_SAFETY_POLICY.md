# MiGoat Flash Güvenlik Politikası (FLASH_SAFETY_POLICY)

Bu belge, `FlashSafetyEngine` ve `RomArchiveInspector` tarafından zorunlu tutulan güvenlik kapılarını, arşiv korumalarını ve yasaklı işlemleri tanımlar.

## 10 Zorunlu Flash Kapısı
1. USB bağlantısı kararlı olmalı, izin onaylı olmalı ve cihaz doğru Fastboot modunda (`FASTBOOT_BOOTLOADER` veya `FASTBOOTD`) olmalıdır.
2. Hedef `product` / codename değeri cihazdan doğrudan `getvar:product` ile okunmuş olmalıdır (`UNKNOWN` olamaz; kullanıcı bildirimi referans profil yeterli değildir).
3. Seçilen ROM'un codename, varyant ve bölge (TR/EEA/Global/`WOFMIXM`/CN vb.) bilgisi eşleşmelidir.
4. Arşiv okunabilir olmalı, güvenlik kontrollerinden (path traversal, symlink, arşiv bombası) geçmeli, `images/` dizini mevcut olmalı ve betiklerde tanınmayan komut bulunmamalıdır.
5. İmaj dosyalarının SHA-256 özeti hesaplanmalı; güvenilir resmî manifest varsa karşılaştırılmalıdır (hash tek başına resmîlik kanıtı değildir).
6. Bölüm planı yalnızca o cihaz için fiziksel donanımda doğrulanmış bir profile dayanmalıdır (`obsidian` profili şu an `verified=false` referans profilidir).
7. Anti-rollback (`getvar anti`) bilgisi kontrol edilmelidir; `UNKNOWN` ise sürüm düşürme engellenir.
8. `Clean All` veri silme riski kullanıcıya açıkça bildirilip onaylanmalıdır.
9. Son işlem planı (bölümler, mod, riskler) kullanıcı tarafından onaylanmalıdır.
10. Host telefon pili en az %40 ve boş depolama en az 5 GB olmalıdır.

## Arşiv ve İletişim Güvenliği
- **ZIP Slip / Path Traversal:** `..`, mutlak yol (`/`, `\`), sürücü harfi (`C:`) ve null bayt içeren kayıtlar engellenir.
- **Symlink / Hardlink:** TAR içindeki sembolik ve sert bağlantılar reddedilir.
- **Arşiv Bombası:** Maksimum giriş sayısı, toplam açılma boyutu (24 GB tavan) ve sıkıştırma oranı (>100x) sınırları uygulanır.
- **Depolama Kontrolü:** Arşiv taraması öncesi `StatFs` ile boş alan kontrol edilir; düşük depolamada uyarı verilir.
- **Kısmi Yazma & Kopma:** `FastbootProtocol.writeFully` kısmi yazmaları tamamlar; sıfır bayt dönüşü veya USB kopması hâlinde işlem başarısız olarak kaydedilir ve sonraki bölümlere devam edilmez.

## V1.0 Kesin Yasaklar
- **Clean All & Lock:** Varsayılan olarak devre dışıdır. `C10`/yamalı sistem, custom/patch'li imaj, bölge uyuşmazlığı, doğrulanmamış profil veya `UNKNOWN` bootloader durumunda kesinlikle açılmaz.
- **Betik Çalıştırma:** ROM içindeki `.bat` / `.sh` dosyaları asla çalıştırılmaz; yalnızca `SafeBatchParser` izin listesiyle okunur.
- **Yetki / EDL Taklidi:** Xiaomi hesap doğrulaması, bekleme süreleri veya EDL yetkilendirmesi taklit edilmez.
- **Serbest Terminal Atlatması:** `flash`, `erase`, `format`, `lock`, `unlock` komutları `FastbootCommandPolicy` tarafından serbest konsoldan engellenir.
- **Bağlantı Kopması:** USB kesintisi oluşursa işlem asla "başarılı" olarak işaretlenmez ve yeniden deneme döngüsüne girilmez.
