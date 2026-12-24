# Üçüncü Taraf Açık Kaynak Bildirimleri (THIRD_PARTY_NOTICES)

MiGoat Service Suite (v1.1.0) çalışma zamanında internetten çalıştırılabilir ikili dosya, sürücü veya eklenti indirmez. Tüm bağımlılıklar `gradle/libs.versions.toml` üzerinden merkezi olarak yönetilir ve Gradle derlemesi sırasında çözülür.

**Yeni Harici Maven Bağımlılığı:** `0` — v1.1.0 Servisler paketi, ADB protokolü, Wi-Fi mDNS keşfi, donanım teşhisleri ve AES-256-GCM şifreli yerel kasa yalnızca yerleşik Android SDK / JDK API'lerini kullanır.

## Uygulama Lisansı Durumu
Bu proje (`https://github.com/calvinclaria-app/MiBoot`) depo kökündeki `LICENSE` dosyası ile **Apache License 2.0** altında lisanslanmıştır.

## Çalışma Zamanı ve Test Bağımlılıkları
| Bileşen | Sürüm | Lisans | Kullanım Amacı |
| --- | --- | --- | --- |
| AndroidX Core KTX | 1.18.0 | Apache License 2.0 | Android temel yardımcı API'leri |
| AndroidX Activity Compose | 1.10.1 | Apache License 2.0 | Edge-to-edge Activity ve Compose köprüsü |
| AndroidX Jetpack Compose BOM | 2026.06.01 | Apache License 2.0 | Arayüz bileşenleri |
| AndroidX Material 3 & Icons | BOM | Apache License 2.0 | Tema ve vektör ikonlar |
| AndroidX Navigation Compose | 2.8.9 | Apache License 2.0 | 11 ana kategori ve Servisler alt ekranları |
| AndroidX Lifecycle Compose | 2.8.7 | Apache License 2.0 | ViewModel ve yaşam döngüsü |
| AndroidX DataStore Preferences | 1.1.7 | Apache License 2.0 | Onboarding, favori ve komut geçmişi |
| AndroidX DocumentFile | 1.0.1 | Apache License 2.0 | SAF klasör tarama |
| Apache Commons Compress | 1.27.1 | Apache License 2.0 | `.tgz / .tar.gz / .tar` arşiv akışı okuma |
| Coil Compose | 2.7.0 | Apache License 2.0 | Yerel görsel kaynaklarını asenkron yükleme |
| Kotlinx Coroutines | 1.10.2 | Apache License 2.0 | Asenkron USB/ADB/SAF işlemleri |
| JUnit | 4.13.2 | Eclipse Public License 1.0 | JVM birim test altyapısı |
| Robolectric | 4.16.1 | MIT License | JVM tabanlı Android testleri |
| Space Grotesk / Plus Jakarta Sans / JetBrains Mono | Yerel TTF | SIL Open Font License 1.1 | Yerel paketlenmiş tipografi |

## Yerleşik Android SDK / Platform API Kullanımı (Harici Paket Gerektirmez)
- `android.hardware.usb.*`: USB Host Fastboot ve ADB Bulk IN/OUT iletişimi.
- `android.security.keystore.*` & `javax.crypto.*`: ADB RSA-2048 anahtar çifti ve AES-256-GCM şifreli yerel teknisyen kasası.
- `android.hardware.camera2.*`, `android.hardware.SensorManager`, `android.hardware.biometrics.*`: El feneri, kamera önizleme, sensörler ve biyometri testi.
- `android.telephony.TelephonyManager`, `android.media.*`, `android.os.VibratorManager`, `android.net.nsd.NsdManager`: SIM durumu, ses/mikrofon seviyesi, titreşim ve Wi-Fi ADB mDNS keşfi.

## Sürücü / Platform Tools Notu
- Windows Xiaomi USB sürücüleri (`.sys`/`.inf`) ve masaüstü `adb.exe`/`fastboot.exe` dosyaları APK içine **dahil edilmemiştir** ve Android'de kullanılamaz.
