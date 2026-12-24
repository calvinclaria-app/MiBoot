# MiGoat Service Suite (v1.1.0) — Android OTG Xiaomi Servis, ADB & Fastboot Aracı

MiGoat Service Suite, bilgisayar bulunmadığında USB Host / OTG destekleyen bir Android telefon üzerinden Xiaomi / Redmi / POCO cihazlarını teşhis etmek, Fastboot ROM arşivlerini güvenli biçimde analiz etmek, ADB üzerinden güvenli paket listeleme/yönetim yapmak ve donanım teşhis testlerini çevrimdışı olarak çalıştırmak amacıyla geliştirilmiş Kotlin + Jetpack Compose uygulamasıdır.

**Açık Kaynak Depo:** `https://github.com/calvinclaria-app/MiBoot`
**Sürüm:** `v1.1.0` (`versionCode = 2`) — uygulama içinde `BuildConfig.VERSION_NAME` / `BuildConfig.VERSION_CODE` ile dinamik gösterilir.

> **Önemli Durum Notu:** Uygulama henüz fiziksel Xiaomi donanımında test edilmemiştir (`DONANIMDA DOĞRULANMADI`). Tam ROM flash ve otomatik bootloader kilitleme (`Clean All & Lock`) güvenlik nedeniyle kilitlidir.
> **Lisans:** Bu proje **Apache License 2.0** ile lisanslanmıştır; tam metin depo kökündeki `LICENSE` dosyasındadır.

## Başlangıç Hedef Cihaz Profili (Doğrulanmamış Referans)
- **Model:** Redmi Note 14 Pro 4G
- **Bildirilen codename:** `obsidian`
- **Bölge / sürüm ailesi:** Global / `WOFMIXM`
- **Yazılım örneği:** `3.0.305.0.WOFMIXM.C10` (Android 16 — kullanıcı bildirimi)
- **Bootloader:** açık (kullanıcı bildirimi — Fastboot `getvar:unlocked` doğrulaması gerekli)
- **Root:** yok; Magisk/APatch kurulu değil (normal durum)

Bu profil `verified=false` durumundadır; Fastboot üzerinden gerçek `getvar:product` yanıtı eşleşmeden ve resmî ROM/bölüm profili ayrıca doğrulanmadan flash açılmaz.

## Ana Menü Kategorileri (11 Modül)
| Modül | Durum |
| --- | --- |
| 1. Ana Panel / Cihaz Durumu | Uygulandı (`DONANIMDA DOĞRULANMADI`) |
| 2. Root Araçları (salt-okunur imaj analizi) | Uygulandı & Birim testli (otomatik patch: `Henüz desteklenmiyor`) |
| 3. Mi Flash Tool (10 kapılı güvenlik ve planlama) | Uygulandı & Birim testli (fiziksel tam ROM flash: `DONANIMDA DOĞRULANMADI`) |
| 4. Uygulama Sağlığı (OTG, pil, depolama, izin) | Uygulandı (`DONANIMDA DOĞRULANMADI`) |
| 5. ROM Sağlığı (`.tgz/.tar.gz/.tar`, ZIP sınıflandırma, SHA-256, traversal/bomb koruması) | Uygulandı & Birim testli |
| 6. Sorunlar / C10 Tanı (`3.0.305.0.WOFMIXM.C10`, salt-okunur log) | Uygulandı & Birim testli |
| 7. Bootloader Rehberi (resmî Xiaomi bağlantıları) | Uygulandı |
| 8. Fastboot Komut Merkezi (izin listesi + kısmi yazma / kopma koruması) | Uygulandı & Birim testli (`DONANIMDA DOĞRULANMADI`) |
| 9. **Servisler (Yeni — 12 Alt Kategori & Test & Run)** | Uygulandı & Birim testli (`DONANIMDA DOĞRULANMADI`) |
| 10. İşlem Geçmişi (filtrelenebilir oturum günlükleri) | Uygulandı |
| 11. Ayarlar / Hakkında (Açık Kaynak Kod, çevrimdışı mod, redakte günlük dışa aktarım, şifreli kasa temizleme) | Uygulandı |
| `Clean All & Lock` | Güvenlik nedeniyle devre dışı |

### Servisler Alt Kategorileri (12 Modül)
1. Cihaz Kimliği & IMEI Durumu (Android 10+ kısıt dürüstlüğü; ham IMEI saklanmaz/yazılmaz)
2. SIM / Şebeke Teşhisi (`TelephonyManager`, ICCID/IMSI okunmaz)
3. Ekran / Dokunmatik Panel (RGB/siyah/beyaz/gri gradient tam ekran + multi-touch koordinatları)
4. Parlaklık / Bildirim LED'i / El Feneri (`CameraManager`, pencere içi parlaklık)
5. Canlı Sensörler (`SensorManager` temel sensör envanteri ve anlık değer akışı)
6. Parmak İzi / Biyometri (`BiometricManager` / `BiometricPrompt`, biyometrik veri çıkarılmaz)
7. Ses / Mikrofon / Hoparlör (güvenli düşük seviye 440 Hz ton, izne bağlı canlı RMS ölçümü, kayıt saklanmaz)
8. Kamera2 / Titreşim / Manuel Tuş Kontrol Listesi (erişilebilirlik izni gerektirmez)
9. Play Store / Play Services (`<queries>` paket & sertifika SHA-256 özeti; sahte Play Integrity üretilmez)
10. ADB Uygulama Yöneticisi (USB ADB `CNXN/AUTH/OPEN/OKAY/WRTE/CLSE`, Keystore RSA-2048, kritik paket engeli)
11. Wi-Fi ADB (`NsdManager` mDNS keşfi; `_adb-tls-pairing._tcp.` ve `_adb-tls-connect._tcp.`, sabit 5555 varsayılmaz)
12. Şifreli Çevrimdışı Rapor & Kasa (`AndroidKeyStore` AES-256-GCM, benzersiz IV, `SensitiveDataRedactor`)

## Sürücü, Güvenlik & Bağımlılık Mimarisi
- Yeni **hiçbir harici Maven bağımlılığı eklenmemiştir**; tüm yeni özellikler yerleşik Android SDK API'leriyle (`android.security.keystore`, `javax.crypto`, `android.hardware.usb`, `android.hardware.camera2`, `android.hardware.biometrics`, `android.telephony`, `android.media`, `android.net.nsd`, `android.os.VibratorManager`) geliştirilmiştir.
- `android:allowBackup="false"` etkindir; hassas veriler (IMEI, IMSI, ICCID, seri numarası, telefon numarası, parola, özel anahtar) diske kaydedilmeden ve paylaşılmadan önce `SensitiveDataRedactor` tarafından maskelenir.
- Windows `.sys` Fastboot sürücüsü veya `.exe` ikilisi **kullanılmaz** ve APK içine gömülmez.

## Derleme, Test ve CI Düzeltmesi
```bash
./gradlew --no-daemon :app:testDebugUnitTest
./gradlew --no-daemon :app:assembleDebug
```
CI yapılandırması `.github/workflows/build.yml` dosyasındadır (Temurin **JDK 17**, Gradle Wrapper `9.3.1`, otomatik `debug.keystore` hazırlama, birim testleri, Debug APK ve test raporları artifact yüklemesi).
- **CI `sdkmanager` hatası düzeltmesi:** `android-actions/setup-android@v3` varsayılan olarak kullanımdan kaldırılmış `tools` paketini kurmaya çalıştığından `sdkmanager` çıkış kodu `1` ile düşüyordu. `cmdline-tools-version: '12266719'`, `packages: ''` ayarlandı ve `"platform-tools"` ile `"platforms;android-37"` açıkça kurulup doğrulandı.

## Fiziksel OTG / ADB Test Adımları
1. Debug APK'yı USB Host / OTG destekli bir host telefona kurun.
2. **Fastboot testi:** Hedef cihazı Fastboot moduna (Güç + Ses Kısma) alıp OTG ile bağlayın → **Tara** → **USB İzni İste** → **Fastboot Sorgula**.
3. **ADB testi:** Hedef cihazda USB Hata Ayıklamayı açıp OTG ile bağlayın → **Servisler → ADB Uygulama Yöneticisi → Bağlan**, hedef ekrandaki RSA onay penceresini kabul edin.
4. **Donanım testleri:** **Servisler → Test & Run** ile salt-okunur paketi çalıştırın ve etkileşimli ekranlardan dokunmatik/ekran/fener/mikrofon/kamera/biyometri kontrollerini manuel doğrulayın.
5. **Kasa & Redaksiyon:** Bir rapor kaydedin, **Ayarlar → Redakte Edilmiş Günlük Dışa Aktar** çıktısını kontrol edin ve gerekirse **Şifreli Kayıtları ve Anahtarı Sil** ile kalıcı temizleme yapın.
