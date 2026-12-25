# MiGoat Service Suite (v1.3.0) — Android OTG Xiaomi Servis, ADB & Fastboot Aracı

MiGoat Service Suite, bilgisayar bulunmadığında USB Host / OTG destekleyen bir Android telefon üzerinden Xiaomi / Redmi / POCO cihazlarını teşhis etmek, Fastboot ROM arşivlerini güvenli biçimde analiz etmek, ADB üzerinden güvenli paket listeleme/yönetim yapmak ve donanım teşhis testlerini çevrimdışı olarak çalıştırmak amacıyla geliştirilmiş Kotlin + Jetpack Compose uygulamasıdır.

**Açık Kaynak Depo:** `https://github.com/calvinclaria-app/MiBoot`
**Sürüm:** `v1.3.0` (`versionCode = 4`, Güncelleme Paketi: `V4.8`) — uygulama içinde `BuildConfig.VERSION_NAME` / `BuildConfig.VERSION_CODE` ile dinamik gösterilir.

> **Önemli Durum Notu:** Uygulama henüz fiziksel Xiaomi donanımında test edilmemiştir (`DONANIMDA DOĞRULANMADI`). Gerçek flash yürütmesi yalnızca **23 zorunlu güvenlik kapısının tamamı** `PASS` döndüğünde açılır; `UNKNOWN` veya `WARNING` hiçbir zaman `PASS` sayılmaz. Bootloader yeniden kilitleme seçeneği MiGoat V3.2 itibarıyla tamamen kaldırılmıştır.
> **Lisans:** Bu proje **Apache License 2.0** ile lisanslanmıştır; tam metin depo kökündeki `LICENSE` dosyasındadır.

## Başlangıç Hedef Cihaz Profili (Doğrulanmamış Referans)
- **Model:** Redmi Note 14 Pro 4G
- **Bildirilen codename:** `obsidian`
- **Bölge / sürüm ailesi:** Global / `WOFMIXM`
- **Yazılım örneği:** `3.0.305.0.WOFMIXM.C10` (Android 16 — kullanıcı bildirimi)
- **Bootloader:** açık (kullanıcı bildirimi — Fastboot `getvar:unlocked` doğrulaması gerekli)
- **Root:** yok; Magisk/APatch kurulu değil (normal durum)

Bu profil `verified=false` durumundadır; Fastboot üzerinden gerçek `getvar:product` yanıtı eşleşmeden ve donanım profili fiziksel cihazda doğrulanmadan flash açılmaz.

## Ana Menü Kategorileri (11 Modül)
| Modül | Durum |
| --- | --- |
| 1. Ana Panel / Cihaz Durumu | Uygulandı — Host/Hedef pil ve USB telemetrisi ayrı (`DONANIMDA DOĞRULANMADI`) |
| 2. Root Araçları (salt-okunur imaj analizi) | Uygulandı & Birim testli (otomatik patch: `Henüz desteklenmiyor`) |
| 3. Mi Flash Tool (23 kapılı güvenlik, ROM Bulucu, AI hata analizi, çift terminalli canlı ekran) | Uygulandı & Birim testli (fiziksel tam ROM flash: `DONANIMDA DOĞRULANMADI`) |
| 4. Uygulama Sağlığı (OTG, pil sıcaklığı/voltajı, depolama, izin) | Uygulandı (`DONANIMDA DOĞRULANMADI`) |
| 5. ROM Sağlığı (`.tgz/.tar.gz/.tar`, ZIP sınıflandırma, SHA-256, traversal/bomb koruması) | Uygulandı & Birim testli |
| 6. Sorunlar / C10 Tanı (`3.0.305.0.WOFMIXM.C10`, salt-okunur log) | Uygulandı & Birim testli |
| 7. Bootloader Rehberi (6 bölüm: Cihaz Durumu, Resmî Başvuru, NTP Çin Saati, Yerel Hatırlatma, Manuel Takip, Resmî Kaynaklar) | Uygulandı & Birim testli (`DONANIMDA DOĞRULANMADI`) |
| 8. Fastboot Komut Merkezi (izin listesi + kısmi yazma / kopma koruması) | Uygulandı & Birim testli (`DONANIMDA DOĞRULANMADI`) |
| 9. **Servisler (13 Alt Kategori & Test & Run + AI Destekli Teşhis)** | Uygulandı & Birim testli (`DONANIMDA DOĞRULANMADI`) |
| 10. İşlem Geçmişi (filtrelenebilir oturum günlükleri) | Uygulandı |
| 11. Ayarlar / Hakkında (Açık Kaynak Kod, çevrimdışı mod, redakte günlük dışa aktarım, şifreli kasa temizleme) | Uygulandı |

### Bootloader Rehberi, NTP Saat Kontrolü & Gizlilik (V4.8)
Ayrıntılar için depo kökündeki `BOOTLOADER_GUIDE.md` dosyasına bakın.
- **3 sunuculu RFC 4330 SNTP senkronizasyonu (`TimeSyncService`):** `pool.ntp.org`, `time.google.com`, `time.cloudflare.com`, aykırı değer elemesi, sapma (jitter) ve monotonik `elapsedRealtime` geri sayımı.
- **Çin Standart Saati (`Asia/Shanghai`, UTC+8):** API 24+ yerel saat, UTC ve Çin saati gösterimi; sunucu ulaşım garantisi iddia edilmez.
- **Gizlilik dostu yerel hatırlatma (`UnlockReminderScheduler`):** `AlarmManager` + `canScheduleExactAlarms()` geri dönüşü, `POST_NOTIFICATIONS` (API 33+ çalışma zamanı izni), `RECEIVE_BOOT_COMPLETED` ile yeniden planlama.
- **Sıfır hesap verisi & sıfır otomatik başvuru:** Şifre, OTP, çerez, oturum anahtarı istenmez/saklanmaz; özel Xiaomi API uç noktalarına istek veya otomatik POST döngüsü yapılmaz.
- **Şifreli yerel takip:** Manuel başvuru durumu ve hatırlatma yalnızca `EncryptedTechnicianVault` (Android Keystore AES-256-GCM) içinde saklanır ve flash güvenlik kapılarını etkilemez.
- **Resmî bağlantılar (son kontrol `2026-12-25`):**
  - Xiaomi TR SSS: `https://www.mi.com/tr/support/faq/details/KA-773778/`
  - Xiaomi Global SSS: `https://www.mi.com/global/support/faq/details/KA-07238/`
  - Xiaomi Community Global: `https://new.c.mi.com/global/`

### Servisler Alt Kategorileri (13 Modül)
1. Cihaz Kimliği & IMEI Durumu (Android 10+ kısıt dürüstlüğü; ham IMEI saklanmaz/yazılmaz)
2. SIM / Şebeke Teşhisi (`TelephonyManager`, ICCID/IMSI okunmaz)
3. Ekran / Dokunmatik Panel (RGB/siyah/beyaz/gri gradient tam ekran + multi-touch koordinatları)
4. Parlaklık / Bildirim LED'i / El Feneri (`CameraManager`, pencere içi parlaklık)
5. Canlı Sensörler (`SensorManager` temel sensör envanteri ve anlık değer akışı)
6. Parmak İzi / Biyometri (`BiometricManager` / `BiometricPrompt`, biyometrik veri çıkarılmaz)
7. Ses / Mikrofon / Hoparlör (güvenli düşük seviye 440 Hz ton, izne bağlı canlı RMS ölçümü, kayıt saklanmaz)
8. Kamera2 / Titreşim / Manuel Tuş Kontrol Listesi (erişilebilirlik izni gerektirmez)
9. Play Store / Play Services (`<queries>` paket & sertifika SHA-256 özeti; sahte Play Integrity üretilmez)
10. ADB Uygulama Yöneticisi (USB ADB `CNXN/AUTH/OPEN/OKAY/WRTE/CLSE`, Keystore RSA-2048, kritik paket engeli, `dumpsys battery` ve isteğe bağlı ek `getprop` alanları)
11. Wi-Fi ADB (`NsdManager` mDNS keşfi; `_adb-tls-pairing._tcp.` ve `_adb-tls-connect._tcp.`, sabit 5555 varsayılmaz)
12. Şifreli Çevrimdışı Rapor & Kasa (`AndroidKeyStore` AES-256-GCM, benzersiz IV, `SensitiveDataRedactor`)
13. **AI Destekli Teşhis (Yerel Kural Tabanlı)** — 13 teknisyen belirtisi ve 16 MiFlash hata kodu için çevrimdışı analiz; uzak LLM API anahtarı gömülü değildir ve AI çıktısı güvenlik kapılarını değiştiremez.

## ROM Bulucu ve Canlı Flash Ekranı
- **ROM Bulucu:** `https://miuirom.org/phones/redmi-note-14-pro-4g#Global` yalnızca manuel tarayıcı yönlendirme kaynağıdır; belgelenmiş bir JSON API değildir. Fastboot ROM ile Recovery/OTA paketleri ayrı türler olarak ele alınır.
- **Canlı Çift Terminalli Ekran (`FlashExecutionScreen`):**
  - *1. Terminal — Aktarılan Dosyalar:* RAM'e aktarım (`DOWNLOADED_TO_RAM`) ile bootloader'ın gerçek `flash:<partition>` `OKAY` yanıtı ayrı tutulur.
  - *2. Terminal — Canlı Hız ve Aktarım:* Gerçek bayt/zaman farkından kayan pencere ile yumuşatılarak hesaplanır; boşta `0 KB/s` gösterilir.

## Sürücü, Güvenlik & Bağımlılık Mimarisi
- Yeni **hiçbir harici Maven bağımlılığı eklenmemiştir**; tüm özellikler yerleşik Android SDK API'leriyle geliştirilmiştir.
- `android:allowBackup="false"` etkindir; hassas veriler diske kaydedilmeden ve paylaşılmadan önce `SensitiveDataRedactor` tarafından maskelenir.
- Windows `.sys` Fastboot sürücüsü veya `.exe` ikilisi **kullanılmaz** ve APK içine gömülmez.
- Host ve hedef cihaz verileri kesinlikle birbirinden ayrılır (Host pili veya `Build.MODEL` hiçbir zaman hedef cihaz verisi yerine kullanılmaz).

## Derleme, Test ve CI (`monella.yml`)
```bash
./gradlew --no-daemon :app:testDebugUnitTest
./gradlew --no-daemon :app:assembleDebug
```
CI yapılandırması `.github/workflows/monella.yml` dosyasındadır (Temurin **JDK 21**, `permissions: contents: read`, `android-actions/setup-android@v3` `cmdline-tools-version: '12266719'`, `packages: ''`, `"platforms;android-37.0"` + `--channel=1` geri dönüşü, dinamik `build-tools;37.*` kurulumu, Gradle wrapper doğrulama, birim testleri, Debug APK, SHA-256 checksum ve `BUILD_INFO.txt` artifact yüklemesi).
- **CI JDK 21 düzeltmesi (V4.8):** Önceki çalıştırmada (`51667274571`) Robolectric Android SDK 36 ortamı Java 21 gerektirdiği için JDK 17 ile düşüyordu; `monella.yml` içinde `sourceCompatibility`/`targetCompatibility` değiştirilmeden **JDK 21** kullanılacak şekilde güncellendi.
- **CI `sdkmanager` düzeltmesi (V3.2):** `platforms;android-37` yerine `platforms;android-37.0` kurulup dizin varlığı doğrulanır.

## Fiziksel OTG / ADB / Hatırlatma Test Adımları
1. Debug APK'yı USB Host / OTG destekli bir host telefona kurun.
2. **Fastboot testi:** Hedef cihazı Fastboot moduna (Güç + Ses Kısma) alıp OTG ile bağlayın → **Tara** → **USB İzni İste** → **Fastboot Sorgula**.
3. **ADB testi:** Hedef cihazda USB Hata Ayıklamayı açıp OTG ile bağlayın → **Servisler → ADB Uygulama Yöneticisi → Bağlan**, hedef ekrandaki RSA onay penceresini kabul edin.
4. **Bootloader & NTP testi:** **Bootloader → 3. Çin Saati / Zaman Kontrolü → Şimdi Doğrula** ile NTP sapma değerini ve **4. Başvuru Hatırlatması** ile yerel bildirimi (`POST_NOTIFICATIONS` onayıyla) doğrulayın.
5. **Donanım & AI testleri:** **Servisler → Test & Run** ile salt-okunur paketi çalıştırın; **AI Destekli Teşhis** modülünde belirtileri inceleyin.
6. **Canlı Flash Ekranı:** **Mi Flash Tool → Canlı Flash Ekranını İncele** üzerinden boş/hazır çift terminalli ekranı doğrulayın.
