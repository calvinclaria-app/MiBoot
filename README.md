# MiGoat V1.0 — Android OTG Xiaomi Servis & Fastboot Yardımcı Aracı

MiGoat, bilgisayar bulunmadığında USB Host / OTG destekleyen bir Android telefon üzerinden Xiaomi / Redmi / POCO cihazlarını teşhis etmek, Fastboot ROM arşivlerini güvenli biçimde analiz etmek ve yalnızca doğrulanmış cihaz/ROM/bölüm kombinasyonlarında kontrollü flash planı sunmak amacıyla geliştirilmiş Kotlin + Jetpack Compose uygulamasıdır.

**Açık Kaynak Depo:** `https://github.com/calvinclaria-app/MiBoot`

> **Önemli Durum Notu:** V1.0 henüz fiziksel Xiaomi donanımında test edilmemiştir (`Donanımda doğrulanmadı`). Tam ROM flash ve otomatik bootloader kilitleme (`Clean All & Lock`) güvenlik nedeniyle kilitlidir.
> **Lisans Notu:** Depo kökünde henüz bir `LICENSE` dosyası bulunmamaktadır; uygulama kendiliğinden lisans atamaz. Lisans seçimi proje sahibi tarafından yapılmalıdır.

## Başlangıç Hedef Cihaz Profili (Doğrulanmamış Referans)
- **Model:** Redmi Note 14 Pro 4G
- **Bildirilen codename:** `obsidian`
- **Bölge / sürüm ailesi:** Global / `WOFMIXM`
- **Yazılım örneği:** `3.0.305.0.WOFMIXM.C10` (Android 16 — kullanıcı bildirimi)
- **Bootloader:** açık (kullanıcı bildirimi — Fastboot `getvar:unlocked` doğrulaması gerekli)
- **Root:** yok; Magisk/APatch kurulu değil (normal durum)

Bu profil `verified=false` durumundadır; Fastboot üzerinden gerçek `getvar:product` yanıtı eşleşmeden ve resmî ROM/bölüm profili ayrıca doğrulanmadan flash açılmaz.

## Özellik Durum Matrisi
| Modül / Özellik | Durum |
| --- | --- |
| 1. Ana Panel / Cihaz Durumu | Uygulandı (`Donanımda doğrulanmadı`) |
| 2. Root Araçları (salt-okunur imaj analizi) | Uygulandı & Birim testli (otomatik patch: `Henüz desteklenmiyor`) |
| 3. Mi Flash Tool (10 kapılı güvenlik ve planlama) | Uygulandı & Birim testli (fiziksel tam ROM flash: `Donanımda doğrulanmadı`) |
| 4. Uygulama Sağlığı (OTG, pil, depolama, izin) | Uygulandı (`Donanımda doğrulanmadı`) |
| 5. ROM Sağlığı (`.tgz/.tar.gz/.tar`, ZIP sınıflandırma, SHA-256, traversal/bomb koruması) | Uygulandı & Birim testli |
| 6. Sorunlar / C10 Tanılama (`3.0.305.0.WOFMIXM.C10`, salt-okunur log) | Uygulandı & Birim testli |
| 7. Bootloader Rehberi (resmî Xiaomi bağlantıları) | Uygulandı |
| 8. Fastboot Komut Merkezi (izin listesi + kısmi yazma / kopma koruması) | Uygulandı & Birim testli (`Donanımda doğrulanmadı`) |
| 9. İşlem Geçmişi (filtrelenebilir oturum günlükleri) | Uygulandı |
| 10. Ayarlar / Hakkında (Açık Kaynak Kod bağlantısı + panoya kopyalama) | Uygulandı & Birim testli |
| ADB RSA istemcisi | `Henüz desteklenmiyor` |
| `Clean All & Lock` | Güvenlik nedeniyle devre dışı |

## Sürücü & Bağımlılık Mimarisi
- Android OTG için Windows `.sys` Fastboot sürücüsü veya `.exe` ikilisi **kullanılmaz** ve APK içine gömülmez.
- İletişim, yerleşik Android USB Host API (`android.hardware.usb.*`) ve Kotlin tabanlı `UsbHostManager`, `UsbPermissionHandler`, `UsbBulkTransport`, `FastbootProtocol` katmanlarıyla **tamamen çevrimdışı** çalışır.
- Çalışma zamanında internetten sürücü veya eklenti indirilmez.
- Üçüncü taraf Gradle bağımlılıklarının sürümleri ve lisansları `THIRD_PARTY_NOTICES.md` içinde listelenmiştir.

## Derleme ve Test
```bash
./gradlew --no-daemon testDebugUnitTest
./gradlew --no-daemon assembleDebug
```
CI yapılandırması `.github/workflows/android-ci.yml` dosyasındadır (JDK 17, Gradle Wrapper `9.3.1`, Debug APK ve test raporları artifact olarak yüklenir). Release imzası için keystore/parola repoya yazılmaz; yalnızca GitHub Actions Secrets ile yapılandırılmalıdır.

## Fiziksel OTG Test Adımları
1. Debug APK'yı USB Host / OTG destekli bir host telefona kurun.
2. Hedef Xiaomi/Redmi/POCO cihazı Fastboot moduna alın (Güç + Ses Kısma).
3. Veri aktarımını destekleyen bir USB-C OTG kablosu/adaptörü ile iki telefonu bağlayın.
4. Ana ekrandaki **Tara** ve ardından **USB İzni İste** düğmesini kullanın.
5. **Fastboot Sorgula** ile `product`, `unlocked`, `current-slot`, `max-download-size`, `version-bootloader`, `is-userspace` ve `anti` yanıtlarını doğrulayın.
6. Herhangi bir bölüm yazma denemesinden önce `FLASH_SAFETY_POLICY.md` ve `TEST_PLAN.md` belgelerini okuyun.
