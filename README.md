# MiGoat V1.0 — Android OTG Xiaomi Servis & Fastboot Yardımcı Aracı

MiGoat, bilgisayar bulunmadığında USB Host / OTG destekleyen bir Android telefon üzerinden Xiaomi / Redmi / POCO cihazlarını teşhis etmek, Fastboot ROM arşivlerini güvenli biçimde analiz etmek ve yalnızca doğrulanmış işlemleri yürütmek amacıyla geliştirilmiş Kotlin + Jetpack Compose uygulamasıdır.

> **Önemli Durum Notu:** V1.0 henüz fiziksel Xiaomi donanımında test edilmemiştir. Tam ROM flash ve otomatik bootloader kilitleme (`Clean All & Lock`) güvenlik nedeniyle kilitlidir.

## Özellikler (V1.0)
- **3 adımlık atlanabilir tanıtım** (DataStore kalıcı).
- **Gerçek Android USB Host / OTG algılama** (`UsbManager`, Bulk IN/OUT interface sınıflandırması, `ACTION_USB_DEVICE_ATTACHED/DETACHED` alıcısı ve çalışma zamanı USB izin akışı).
- **Fastboot protokol motoru** (`OKAY` / `FAIL` / `DATA` / `INFO` ayrıştırıcı, `getvar` sorgusu, akışlı `download` desteği — *simüle edilmiş transport ile birim testli, fiziksel cihazda test edilmedi*).
- **ADB / Fastboot ayrımı** (ADB RSA istemcisi V1.0'da henüz desteklenmiyor olarak açıkça işaretli).
- **ROM Sağlığı ve güvenli betik ayrıştırıcı** (Apache Commons Compress ile `.tgz/.tar.gz` akışlı okuma, SAF klasör tarama, `.bat/.sh` dosyalarını **asla çalıştırmadan** ayrıştırma, SHA-256 hesaplama).
- **10 kapılı Flash Güvenlik Motoru** (`Clean All & Lock` devre dışı).
- **Root İmaj İnceleyici** (SAF üzerinden `boot.img`/`init_boot.img` boyut, SHA-256 ve `ANDROID!` başlık sürümü analizi; resmî Magisk/APatch bağlantıları).
- **Sorunlar / Tanılama** (`Wofmixim.c10` için tahminsiz tanı akışı ve SAF salt-okunur log dosyası tarayıcı).
- **Bootloader Rehberi** (parola/kod toplamadan yalnızca resmî Xiaomi Community bağlantıları).
- **Fastboot Komut Merkezi** (izin listesi korumalı terminal, favoriler, geçmiş).

## Derleme
```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

## Fiziksel OTG Test Adımları
1. APK'yı USB Host / OTG destekli bir host telefona kurun.
2. Hedef Xiaomi/Redmi/POCO cihazı Fastboot moduna alın (Güç + Ses Kısma).
3. Veri aktarımını destekleyen bir USB-C OTG kablosu/adaptörü ile iki telefonu bağlayın.
4. Ana ekrandaki **Tara** ve ardından **USB İzni İste** düğmesini kullanın.
5. **Fastboot Sorgula** ile `product`, `unlocked`, `current-slot`, `max-download-size` ve `anti` yanıtlarını doğrulayın.
6. Herhangi bir bölüm yazma denemesinden önce `FLASH_SAFETY_POLICY.md` ve `TEST_PLAN.md` belgelerini okuyun.
