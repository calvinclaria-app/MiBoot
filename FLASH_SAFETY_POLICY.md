# MiGoat Flash Güvenlik Politikası (FLASH_SAFETY_POLICY)

Bu belge, `FlashSafetyEngine` ve `FlashExecutionEngine` tarafından zorunlu tutulan **23 güvenlik kapısını**, arşiv korumalarını ve kesin yasakları tanımlar.

## Temel Kurallar
- `FlashSafetyEngine.canExecute(gates)` yalnızca **23 kapının tamamı** `CheckStatus.PASS` ise `true` döner. `UNKNOWN`, `WARNING` veya `FAIL` olan tek bir kapı dahi flash yürütmesini durdurur.
- Bootloader yeniden kilitleme seçeneği MiGoat V3.2 itibarıyla tamamen kaldırılmıştır.
- AI teşhis çıktıları hiçbir güvenlik kapısını değiştiremez, yumuşatamaz veya atlatamaz.
- Host cihaz pili veya `Build.MODEL` bilgisi hiçbir zaman hedef cihaz verisi yerine kullanılmaz.
- **V4.8 Bootloader Takibi Bağımsızlığı:** Yerel NTP senkronizasyonu, başvuru hatırlatıcısı ve manuel `BootloaderApplicationStatus` seçimi (`İzin verildi` dahil) 23 güvenlik kapısından tamamen bağımsızdır ve flash izni veremez.

## 23 Zorunlu Flash Kapısı
1. Host Android USB Host desteği (`FEATURE_USB_HOST`).
2. Hedef USB cihaz fiziksel bağlantısı (`UsbManager.deviceList`).
3. Android USB erişim izni.
4. USB arayüzü ve Bulk IN/OUT uç noktaları.
5. Fastboot protokol yanıtı.
6. Hedef `getvar:product` okunması (`UNKNOWN` olamaz).
7. Doğrulanmış cihaz profili eşleşmesi (`obsidian` şu an doğrulanmamış referans profilidir).
8. ROM codename eşleşmesi.
9. ROM bölge uyumluluğu.
10. ROM paket türü (`FASTBOOT_ROM` zorunludur; Recovery/OTA engellenir).
11. Arşiv bütünlüğü ve betik güvenliği (yasaklı kilit veya bilinmeyen betik satırı yok).
12. SHA-256 ve kaynak manifest kontrolü.
13. Partition allowlist ve güvenli plan (kritik bölümler ve `erase` engellenir).
14. Fastboot / FastbootD mod uyumu.
15. Bootloader kilidi açık mı (`getvar unlocked`).
16. Anti-rollback (ARB) doğrulaması (`UNKNOWN` ise `WARNING` ile engellenir).
17. Host telefon pil seviyesi (min %40).
18. Host boş depolama alanı (min 5 GB).
19. Hedef cihaz pil bilgisi dürüstlüğü (Fastboot modunda ölçülemediği için `WARNING` ile engellenir).
20. Veri silme bilgilendirme ve onayı (`Clean All` için açık onay).
21. Son kullanıcı plan onayı.
22. Flash yürütme motoru hazırlığı (`FlashExecutionEngine` birim testli).
23. Fiziksel cihaz donanım doğrulaması (`DONANIMDA DOĞRULANMADI` durumunda `FAIL`).

## Korumalı Kritik Bölümler
Aşağıdaki bölümler otomatik flash planında kesinlikle engellenir:
`userdata`, `persist`, `modem`, `radio`, `bootloader`, `xbl`, `abl`, `tz`, `vbmeta`, `vbmeta_system`, `vbmeta_vendor`.

## Arşiv ve İletişim Güvenliği
- **ZIP Slip / Path Traversal:** `..`, mutlak yol (`/`, `\`), sürücü harfi (`C:`) ve null bayt içeren kayıtlar engellenir.
- **Symlink / Hardlink:** TAR içindeki sembolik ve sert bağlantılar reddedilir.
- **Arşiv Bombası:** Maksimum giriş sayısı, toplam açılma boyutu (24 GB tavan) ve sıkıştırma oranı (>100x) sınırları uygulanır.
- **İki Aşamalı Yazma Takibi:** RAM'e transfer (`DOWNLOADED_TO_RAM`) ile bootloader'ın gerçek `flash:<partition>` `OKAY` yanıtı ayrı raporlanır.
- **Yinelenen Bölüm Engeli:** Aynı oturumda aynı bölüme birden fazla yazma komutu reddedilir.
- **Kısmi Yazma & Kopma:** `FastbootProtocol.writeFully` kısmi yazmaları tamamlar; USB kesintisi durumunda oturum `DISCONNECTED` / `UNKNOWN_INTERRUPTED` olarak durur ve otomatik yeniden deneme yapılmaz.
- **Serbest Terminal Atlatması:** `flash`, `erase`, `format`, `lock`, `unlock` komutları `FastbootCommandPolicy` tarafından serbest konsoldan engellenir.
