# MiGoat Service Suite — MiBoot Mevcut Projesi İçin Tam Güncelleme Promptu

> **KULLANIM:** Bu promptu Google AI Studio'da mevcut `calvinclaria-app/MiBoot` projesini açtıktan sonra ver. Yeni/boş proje oluşturma. İlk iş olarak mevcut depoyu ve tüm kaynak kodu incele; sonra aynı projeyi aşamalı biçimde güncelle.

---

## ROL VE ANA HEDEF

Kıdemli Android/Kotlin mühendisi, Android USB Host/ADB/Fastboot protokol mühendisi, mobil cihaz teşhis yazılımı geliştiricisi ve CI/CD mühendisi gibi çalış.

Mevcut GitHub deposu:

`https://github.com/calvinclaria-app/MiBoot`

Proje adı ve uygulama içi marka:

**MiGoat Service Suite**

Hedef: Mevcut Kotlin + Jetpack Compose uygulamasını koruyarak, Android OTG üzerinden Xiaomi/Redmi/POCO Fastboot ve ADB işlemlerini, ayrıca tamir teknisyenlerine yönelik yerel/çevrimdışı cihaz teşhislerini sunan gerçek bir Android servis aracına dönüştürmek.

Ana test profili (henüz donanımda doğrulanmış kabul etme):
- Model: Redmi Note 14 Pro 4G
- Codename: `obsidian` (Fastboot `getvar:product` ile doğrulanmalı)
- ROM dalı: Global / `WOFMIXM`
- Kullanıcı tarafından bildirilen sürüm: `3.0.305.0.WOFMIXM.C10`
- Android: 16
- Bootloader: açık (Fastboot ile yeniden doğrula)
- Root: yok; Magisk/APatch kurulu değil

Bu profil yalnızca test/teşhis referansıdır. Resmî ROM manifesti, codename, bölge ve partition haritası fiziksel/otoritatif kaynaklarla doğrulanmadan `verified=true` yapma ve flash izni açma.

## 0. KESİN PROJE KORUMA KURALLARI — BOŞ PROJE İSTEMİYORUM

1. Yeni Android Studio projesi, demo uygulaması, web uygulaması veya boş iskelet oluşturma.
2. Mevcut depodaki `app/`, Kotlin paketleri, `AndroidManifest.xml`, kaynaklar, Gradle Version Catalog, testler, README ve var olan ekranları incelemeden hiçbir dosyayı silme veya baştan yazma.
3. Mevcut package/application ID, namespace, imza yapılandırması, AI Studio'nun gerektirdiği signing config'leri, Gradle wrapper ve proje modüllerini gerekçe olmadan değiştirme.
4. Mevcut çalışan sınıfları yeniden kullan. Aynı işi yapan ikinci/çakışan USB, Fastboot, ROM veya teşhis motoru oluşturma.
5. Var olan işlevleri koru: onboarding, Dashboard, Root, MiFlash, App Health, ROM Health, Problems, Bootloader guide, Fastboot Console, History, Settings, USB Host Manager, Fastboot protocol, ROM archive inspection, flash safety, root image inspection ve testler.
6. Her değişiklikten önce dosya ağacını ve bağımlılıkları incele. Ardından küçük, derlenebilir değişiklikler yap. Büyük dosyaları sebepsiz yere tamamen yeniden üretme.
7. Var olmayan API, Gradle alias, Maven artifact, ADB kütüphanesi veya cihaz yeteneği uydurma. Bir bağımlılığı eklemeden önce gerçek koordinatını, güncel sürümünü, minSdk/ABI uyumunu, bakım durumunu ve lisansını doğrula.
8. Kod yazılmadan önce TODO/placeholder listesini çıkar. Sonuçta `TODO`, sahte sonuç, mock transport veya dekoratif butonları gerçek işlev gibi bırakma.
9. Fiziksel donanımda test edilmemiş işlevleri açıkça `DONANIMDA DOĞRULANMADI` olarak işaretle. Birim test geçmesi fiziksel USB/ADB/Fastboot doğrulaması değildir.
10. Her aşamada mevcut testleri çalıştır; bozulmuş testleri düzelt; yeni modüllere test ekle. Derleme/test başarısızsa APK hazır veya işlev tamamlandı deme.
11. Mevcut kaynak dosyaları okunamıyorsa veya AI Studio GitHub bağlantısına erişemiyorsa bunu açıkça söyle; boş proje üretip başarı gibi sunma.
12. Kod değişikliklerini mevcut depoya uygula. Kullanıcı adına GitHub'a commit/push yapma yetkin yoksa değişen dosyaları ve uygulanabilir patch/ZIP çıktısını ver; commit yaptığını iddia etme.

## 1. AD / MARKA / SÜRÜM

- Ürün adı: `MiGoat Service Suite`
- Üst başlık: `MiGoat Service Suite · v{VERSION_NAME}`
- Eski `MiBoot Vanilla` veya sabit `V2` yazısını arayüzden kaldır.
- Sürüm adını sabit metin olarak yazma; `BuildConfig.VERSION_NAME` / Android package metadata'dan dinamik göster.
- Semantik sürüm kullan. Bu güncelleme mevcut `versionCode` değerinin üzerine bir artırılarak ve uygun `versionName` (ör. `1.1.0`) verilerek hazırlanmalı; mevcut değerleri önce okuyup doğru artır.
- `applicationId` ve mevcut imza ayarlarını koru; uygulamanın güncelleme olarak kurulabilmesi için package kimliğini değiştirme.
- Görsel dil: koyu grafit, siyah, kırmızı vurgu, gümüş yazı; iOS/Bootstrap benzeri modern yuvarlatılmış kartlar, küçük status pill'leri, okunaklı servis panelleri. Material You'yu zorunlu kılma.
- Türkçe birincil dil. Kod, sınıf ve paket adları İngilizce olabilir.

## 2. GEÇERLİ GITHUB ACTIONS HATASINI DÜZELT — ÖNCELİKLİ

İncelenen Actions çalışması:
`https://github.com/calvinclaria-app/MiBoot/actions/runs/51638976111/job/159618767318`

Hata `Set up Android SDK` adımında oluştu. Gerçek logun özeti:

```text
Wrong version in preinstalled sdkmanager
Warning: Failed to find package 'tools'
.../cmdline-tools/16.0/bin/sdkmanager tools
Error: sdkmanager failed with exit code 1
```

Kök neden: `android-actions/setup-android@v3` action'ının varsayılan `packages` girdisi `tools platform-tools`. Eski `tools` SDK paketi mevcut SDK repository'de bulunamadığı için action exit code 1 ile duruyor. Bu sebeple Gradle, unit test ve APK adımlarına hiç ulaşılmamış.

Workflow'u şu mantıkla düzelt:
- `android-actions/setup-android@v3` kullanılıyorsa `cmdline-tools-version: '12266719'` belirt.
- `packages: ''` ile action'ın artık bulunmayan varsayılan `tools` paketini kurmaya çalışmasını engelle.
- Lisans kabulünü action üzerinden yap; aynı işi gereksiz yere ikinci kez yapma.
- Sonraki adımda yalnızca gerçekten gereken SDK paketlerini açıkça yükle: proje `compileSdk` değerini okuyarak `platforms;android-37` (veya repo compileSdk'si değiştiyse onun karşılığı) ve `platform-tools`. Android Gradle Plugin'in varsayılan build-tools çözümünü kullan; doğrulanmamış `build-tools;37.0.0` gibi sürüm uydurma.
- `sdkmanager --list`/kurulum çıktısında gerekli platformun mevcut olduğunu kontrol et. Paket bulunamazsa CI'da anlaşılır hata üret ve derlemeyi durdur.
- `setup-java` JDK 17 kalsın (mevcut AGP 9.x / Gradle 9.3.1 için).
- Gradle wrapper validation, Gradle cache, `./gradlew testDebugUnitTest`, `./gradlew assembleDebug` adımları çalışsın.
- Debug APK ve test raporlarını artifact olarak yükle.
- Sürüm imza anahtarlarını, parolaları veya keystore dosyasını depoya yazma. Release imzası yalnızca güvenli GitHub Actions Secrets üzerinden yapılandırılmalı.
- Workflow, push, pull_request ve workflow_dispatch olaylarıyla çalışmalı.
- Her adımın logu okunabilir, runner timeout'u makul olmalı.

Örnek SDK setup parçası (mevcut workflow'a uyarlayarak uygula):

```yaml
- name: Set up Android SDK
  uses: android-actions/setup-android@v3
  with:
    cmdline-tools-version: '12266719'
    accept-android-sdk-licenses: 'true'
    log-accepted-android-sdk-licenses: 'false'
    packages: ''

- name: Install required Android SDK packages
  run: |
    sdkmanager --install "platform-tools" "platforms;android-37"
```

Bu örneği körlemesine kopyalama: `compileSdk` değerini mevcut `app/build.gradle.kts` dosyasından doğrula ve gerekirse `platforms;android-{compileSdk}` değerini güncelle.

## 3. UYGULAMA MENÜSÜ VE NAVİGASYON

Mevcut navigation ve ViewModel akışını genişlet; yeniden yazma.

Ana menü kategorileri:
1. Ana Panel
2. Root Araçları
3. Mi Flash Tool
4. Uygulama Sağlığı
5. ROM Sağlığı
6. Sorunlar / C10 Tanı
7. Bootloader Rehberi
8. Fastboot Komut Merkezi
9. **Servisler** (yeni, tamir teknisyenlerine yönelik ana kategori)
10. İşlem Geçmişi
11. Ayarlar / Hakkında

`Servisler` alt menüsü:
- Cihaz Kimliği ve IMEI Durumu
- SIM / Şebeke Teşhisi
- Ekran / Dokunmatik Testleri
- Parlaklık / LED / El Feneri
- Sensör Testleri
- Parmak İzi Durumu
- Ses / Mikrofon / Hoparlör
- Kamera / Titreşim / Tuşlar
- Play Store / Play Services Tanısı
- ADB Uygulama Yöneticisi
- Wi-Fi ADB Bağlantısı
- Servis Raporu / Çevrimdışı Kayıt

Her kart gerçek bir ekrana veya açıkça `Yakında / Desteklenmiyor` durumuna gitmeli. Tıklanabilir görünüp çalışmayan buton bırakma.

## 4. SERVİS MERKEZİ — TAMİRCİ İŞ AKIŞI

Amaç: Tamir teknisyeni hedef Xiaomi cihazını USB OTG + ADB ile bağlar, bağlantı/izin kontrolünü tamamlar, `Test & Run` düğmesine basar ve desteklenen testler sırayla çalışır.

UI davranışı:
- Hedef cihaz modeli, Android sürümü, build fingerprint (uygunsa), ADB bağlantısı ve yetkilendirme durumu.
- `Test & Run` tüm desteklenen salt-okunur testleri sırayla çalıştırır.
- Her test için gerçek sonuç, süre, kanıt/veri kaynağı ve önerilen işlem gösterilir.
- Yeşil: doğrulandı/başarılı.
- Kırmızı: doğrulanmış hata.
- Sarı: uyarı veya teknisyen kontrolü gerekiyor.
- Gri: Android API/izin/donanım nedeniyle ölçülemedi.
- Bilinmeyen bir durumu başarı gibi gösterme. `UNKNOWN` değerini yeşil tik yapma.
- Tek bir başarısız test tüm diğer bağımsız testleri durdurmamalı; bağlantı kopması veya güvenlik sorunu hariç.
- Her testin ayrı `Run again` aksiyonu olsun.
- Tamir önerileri kanıta dayalı, adım adım ve geri alınabilir olsun.
- Test sırasında USB/ADB koparsa otomatik tekrar dene ama yıkıcı komut gönderme.

## 5. ADB USB MOTORU

Mevcut `AdbAvailabilityChecker` yalnızca ADB arayüzünü tespit ediyor ve RSA ADB istemcisinin V1.0'da desteklenmediğini belirtiyor. Bu kısıt gerçek ADB istemcisiyle aşamalı biçimde giderilmeli.

Gerekenler:
- Mevcut Android USB Host/USB permission katmanıyla çakışmadan ADB USB transport ekle.
- Gerçek ADB protocol framing, CNXN/AUTH/OPEN/OKAY/WRTE/CLSE akışları ve cihaz sürümü/feature negotiation uygula.
- Android hedef cihazda USB debugging açık olmalı ve kullanıcı RSA authorization penceresini hedef cihazda onaylamalı.
- ADB RSA anahtarını Android Keystore ile koru. Anahtarı loglama, kaynak koda koyma veya buluta gönderme.
- Yetkilendirme reddedilirse `UNAUTHORIZED` göster. Onayı atlatma, gizlice bağlantı kurma veya güvenlik mekanizmasını devre dışı bırakma.
- ADB shell komutlarını merkezi allowlist üzerinden çalıştır. Salt-okunur cihaz bilgileri ile yıkıcı komutları ayrı sınıflandır.
- ADB desteği tamamlanana kadar arayüz `ADB cihaz algılandı, yetkilendirme istemcisi hazır değil` demeli; çalışıyormuş gibi taklit etme.
- Kullanılan ADB kütüphanesinin Android uyumu, güncel sürümü, güvenlik geçmişi ve lisansı doğrulanmalı. Lisans uyumsuzsa kodu projeye kopyalama.

İlk gerçek ADB kabul testleri:
- `adb devices` eşdeğeri cihaz durumunu gösterir.
- `getprop ro.product.device`, `getprop ro.build.version.release`, `getprop ro.build.version.sdk` gibi salt-okunur özellikler okunur.
- `pm list packages` ile paket envanteri listelenir.
- Cihaz USB üzerinden çıkarılırsa oturum kapatılır ve durum yenilenir.

## 6. WI-FI ADB

Android 11+ Wireless debugging için resmi pairing akışını destekle:
- Kullanıcı hedef telefonda Developer Options → Wireless debugging ekranını açar.
- Kullanıcı eşleştirme kodu ve eşleştirme adresi/port bilgisini kendisi girer veya yerel mDNS keşfiyle seçer.
- ADB TLS pairing protocol ve sonrasında TLS bağlantısı kullanılır; pairing portu ve debug portunu birbirine karıştırma.
- Sabit 5555 portunu varsayma. Portları hedef cihazın gösterdiği değerlerden al.
- Kullanıcı onayı olmadan ağ taraması, parola denemesi veya port brute force yapma.
- Eski `adb tcpip 5555` modu yalnızca kullanıcı hedef cihazda kendisi etkinleştirmişse ve açıkça seçmişse sunulsun; varsayılan kapalı olsun.
- Host Android cihazı ile hedef cihaz aynı yerel ağda olmalı. VPN/AP isolation/firewall engellerini açıklayan teşhis göster.
- Bağlantı güvenli şekilde eşleştirilemiyorsa sahte `Connected` gösterme.

## 7. ADB UYGULAMA YÖNETİCİSİ

Servis teknisyenleri için:
- Kurulu paketleri listele (paket adı, kullanıcı uygulaması/sistem uygulaması sınıfı, mümkün olan sürüm bilgisi).
- Uygulama bilgisi ekranı: paket adı, versionName/versionCode (ADB izniyle erişilebilen değerler), UID erişilebilir ise, kurulum kaynağı erişilebilir ise.
- Kullanıcının açık onayıyla yalnızca seçilmiş kullanıcı uygulamasını kaldırma/disable etme.
- Önce etki analizi ve veri kaybı uyarısı göster.
- Sistem kritik paketlerini, launcher, telefon/telephony, System UI, Settings, package installer, Google Play Services, güvenlik/şifreleme bileşenleri ve boot-critical paketleri varsayılan olarak engelle.
- Paket kaldırma için ADB üzerinden gerçek yanıtı ve exit status'u doğrula.
- Mümkün olduğunda geri yükleme yönergesi sun; geri yüklemenin her cihazda mümkün olduğunu iddia etme.
- Çoklu seçimde her paket için ayrı onay ve işlem özeti olsun.
- Genel shell terminali üzerinden güvenlik politikasını atlayıp package removal gerçekleştirme.

## 8. SERVİS TEST KATEGORİLERİ

### A. Cihaz Kimliği / IMEI Durumu
- Model, üretici, product/codename, Android build, baseband sürümü ve SIM radio durumunu mümkün olan resmi API/ADB yanıtlarıyla incele.
- IMEI yalnızca platform/API tarafından yasal ve izinli biçimde erişilebiliyorsa gösterilsin; varsayılan görünüm maskeli olsun (son 4 hane dışında gösterme).
- Modern Android'de IMEI erişiminin privileged permission / sistem uygulaması kısıtına takılabileceğini açıkla. ADB shell veya normal uygulama izniyle garanti edildiğini iddia etme.
- IMEI yazma/değiştirme, klonlama, üretici güvenlik kontrollerini aşma veya kayıp/çalıntı cihaz kimliği manipülasyonu işlevi ekleme.
- Raw IMEI, IMSI, ICCID, telefon numarası ve seri numaralarını loglara veya rapora koyma. Hassas alanlar varsayılan olarak hiç saklanmamalı.

### B. SIM ve Şebeke
- SIM hazır/absent/locked/unknown durumunu yalnızca erişilebilir API'lerle oku.
- Servis durumu, mobil veri durumu, operatör adı, ağ tipi, roaming ve sinyal seviyesi yalnızca izin/API destekliyorsa göster.
- ICCID/IMSI gibi tanımlayıcıları açığa çıkarma; SIM PIN/PUK isteme veya kaydetme.
- Android API/izin kısıtında gri `Erişim kısıtlı` göster.
- Şebeke kilidi, operatör kilidi veya SIM kilidi atlatma işlevi ekleme.

### C. Ekran ve Dokunmatik
- Tam ekran RGB kırmızı/yeşil/mavi/beyaz/siyah, gri tonlama, gradient ve uniformity pattern testleri.
- Tek nokta ve multi-touch grid testi; dokunma koordinatlarını görsel göster.
- Dead pixel/ghost touch için teknisyenin manuel işaretleme alanı ve notu.
- Parlaklık slider testi, auto-brightness toggle bilgisi ve ekran yenileme hızı (API sunuyorsa).
- Gerçek panel kalibrasyon değerlerine erişilemiyorsa `Kalibrasyon ölçümü cihaz API'siyle desteklenmiyor` de. Gizli servis kodlarını veya doğrulanmamış sysfs yazmalarını kullanma.

### D. LED / Parlaklık / El Feneri
- Kamera flash/torch donanımı CameraManager ile algılanabiliyorsa güvenli aç/kapat testi.
- Bildirim LED'i her modelde olmayabilir; donanım yoksa `Bu modelde bildirim LED'i algılanmadı` göster.
- Parlaklık testi yalnızca uygulama penceresi içinde yapılmalı; kullanıcının sistem ayarını izinsiz kalıcı değiştirme.

### E. Sensörler
- SensorManager ile mevcut sensör listesini ve sensör event'lerini oku: accelerometer, gyroscope, proximity, light, magnetometer, rotation vector vb.
- Canlı değerleri grafik/ölçüm ekranında göster.
- Aralık/kararlılık değerlendirmesinde cihaz modeline göre gerçek referans değer yoksa kesin PASS üretme; `ölçüm alındı / referans gerekli` de.
- Konum iznini sadece gereken testte iste ve nedenini açıkla; konum verisini oturum tamamlanınca sil.

### F. Parmak İzi
- BiometricManager ile donanım var mı, biyometri kullanılabilir mi, donanım güvenliği/Enrollment durumu API izin verdiği kadar kontrol et.
- Kullanıcı isterse BiometricPrompt ile kendi cihazında test doğrulaması yapabilir.
- Parmak izi şablonuna, biyometrik veriye veya kayıtlı parmakların kimliğine erişmeye/çıkarma yapmaya çalışma.
- API'nin izin vermediği donanım arızasını yazılımla kesin teşhis ettiğini iddia etme.

### G. Ses / Kamera / Titreşim / Tuşlar
- Mikrofon loopback veya kayıt testi kullanıcıdan açık izinle ve görünür kayıt göstergesiyle yapılmalı; test sesini varsayılan olarak saklama.
- Hoparlör test tonları kullanıcı tarafından başlatılıp durdurulabilmeli; ses düzeyi güvenli sınırda başlasın.
- Camera2 ile kamera açılabiliyor mu ve temel preview çalışıyor mu kontrol et; fotoğraf/video çekip saklama.
- VibratorManager/Vibrator ile kısa titreşim denemesi, kullanıcı onayı.
- Ses tuşları/güç tuşu gibi sistem tuşlarını yakalama API ile mümkün değilse manuel test ekranı sun; tuşları kontrol etmek için erişilebilirlik iznini gereksiz yere isteme.

### H. Play Store / Google Play Services / Integrity
- Play Store ve Google Play Services paketlerinin mevcut olup olmadığını, version bilgisi ve mümkünse package signature özetini oku.
- Play Store açılma/servis bağlantısı ve güncelleme bekleme durumuna dair kullanıcı kontrollü kontroller sun.
- Play Integrity verdict'inin yerel ve çevrimdışı kesin doğrulanamayacağını belirt. Resmi Play Integrity API token doğrulaması için Play Console projesi ve güvenilir backend gerekebilir.
- Integrity/CTS/device certification/attestation bypass, spoofing, sahte verdict veya güvenlik mekanizmasını devre dışı bırakma kodu ekleme.
- Ağ gerektiren kontrol çevrimdışıysa `Çevrimdışı — sunucu doğrulaması yapılamadı` göster; yeşil başarı üretme.

## 9. ÇEVRİMDIŞI VE ŞİFRELENMİŞ TEKNİSYEN KİTİ

MiGoat'ın güçlü farklarından biri internet olmadan çalışabilmesidir.

- OTG, Fastboot, ROM archive scan, yerel ekran/sensör testleri ve geçmiş kayıtları internet olmadan çalışmalı.
- Servis oturumları cihazda yerel tutulmalı.
- Hassas rapor/teşhis verileri Android Keystore'da oluşturulan anahtar ile AES-256-GCM kullanılarak şifrelenmeli.
- IV/nonce benzersiz olmalı; key material asla SharedPreferences/plaintext içinde saklanmamalı.
- Şifreli kayıtlar için anahtar silinirse verinin kurtarılamayacağını kullanıcıya bildir.
- Dışa aktarma varsayılan olarak redakte edilmiş rapor üretmeli. Şifreli paket dışa aktarımında kullanıcı parolası/anahtarı güvenli şekilde kullanıcıya ait olmalı; uygulama parolayı loglamamalı.
- IMEI/IMSI/ICCID/seri no, telefon numarası, Wi-Fi parolası ve ADB private key hiçbir zaman rapora varsayılan dahil edilmemeli.
- Buluta yükleme, telemetri, crash log ile kişisel veri gönderimi varsayılan olarak kapalı olmalı. İnternet yalnızca kullanıcı resmi kaynak bağlantısını açtığında veya açıkça seçilmiş çevrimiçi kontrolde kullanılsın.
- Offline işlevlerin ne olduğu ve internet gerektiren işlevlerin hangileri açıkça işaretlensin.
- SQLCipher veya başka şifreli DB eklenecekse lisansını, Android uyumunu ve APK boyutunu doğrula; yalnızca gerekli ise ekle. Alternatif olarak Keystore + AES/GCM şifreli dosya kasası kullan.

## 10. FASTBOOT / MI FLASH TOOL — MEVCUDU KORU VE TAMAMLA

Mevcut `UsbHostManager`, `UsbBulkTransport`, `FastbootProtocol`, `FastbootResponseParser`, `FastbootCommandPolicy`, `FlashPlanner`, `FlashSafetyEngine`, `RomArchiveInspector`, `SafeBatchParser` ve `MiFlashScreen` sınıflarını önce incele.

- Android OTG için Windows `.sys` veya Xiaomi Windows driver kurulumu isteme. Android USB Host API sürücü/host katmanını kullanır.
- İletişim kütüphaneleri/Native `.so` varsa ABI ve lisansı doğrula; gerekmiyorsa sırf sürücü varmış gibi APK'ya dosya koyma.
- Fastboot gerçek USB Bulk IN/OUT; partial read/write, timeout, reconnect ve cancel yönetimi.
- ADB ile Fastboot modunu net ayır.
- Product/codename, unlocked, current-slot, max-download-size, is-userspace, anti bilgilerini gerçek hedef cihazdan sorgula.
- `.tgz`, `.tar.gz`, `.tar` ROM arşivlerini streaming incele; zip-slip/path traversal, archive bomb ve aşırı dosya boyutlarına karşı koru.
- ROM scriptlerini çalıştırma; yalnızca güvenli parser ile komut planına çevir.
- Tekil IMG flash ve full Fastboot ROM planlaması mevcut güvenlik kapılarına bağlı kalmalı.
- Tam ROM flash için doğrulanmış cihaz profili, doğru varyant/bölge/codename, manifest/hash, partition haritası ve anti-rollback şart.
- `Clean All & Lock` varsayılan kapalı ve desteklenmeyen/özel/yamalı ROM koşullarında sürekli engelli kalsın. Yanlış ROM ile bootloader kilitleme işlevini hiçbir zaman otomatik çalıştırma.
- Xiaomi hesap doğrulaması, EDL yetkisi, bekleme süresi, Mi Unlock veya üretici güvenlik adımlarını atlatma.
- Hedef cihazda fiziksel test yapılmadan `Flash başarılı` gibi kesin mesaj verme.

## 11. ROOT / MAGISK / APATCH

- Mevcut Root Image Inspector'ı koru.
- `boot.img`, `init_boot.img` header/magic, dosya boyutu ve SHA-256 analizi.
- Hedef cihaz/Android sürümü/slot/partition bilgisi bilinmeden patch veya flash önerme.
- Magisk ve APatch resmi proje dokümanlarına bağlantı ver.
- Root kurulu değilse açıkça `Root yok` göster.
- Boot imajını otomatik patch etme veya rastgele kaynaktan imaj indirme.
- Yedek/geri dönüş rehberi göster; uyumluluk bilinmiyorsa flash butonunu kilitle.

## 12. ROM HEALTH + WOFMIXM.C10 SORUN ANALİZİ

- Mevcut `3.0.305.0.WOFMIXM.C10` tanı profilini koru.
- C10 ibaresini tek başına bozuk/zararlı ROM kanıtı sayma.
- ROM kaynağı, codename, bölge, build fingerprint, vbmeta/boot durumu, slot, OTA log satırları ve dosya hash bilgilerine göre olasılıkları sınıflandır.
- OTA hatası olduğunda loglardan kanıt göster; kaynakta olmayan nedeni uydurma.
- Uygun resmi OTA/fastboot paketi ve sürüm sırası hakkında yalnızca doğrulanmış kaynağa dayalı öneri sun.
- Yanlış bölge veya codename tespitinde OTA/flash adımını engelle.
- Kullanıcıya veri yedeği, pil seviyesi ve geri dönüş planı olmadan işlem yaptırma.

## 13. BOOTLOADER REHBERİ

- Kilit açma/kapatma resmi Xiaomi prosedürlerini ve ilgili resmi sayfaları göster.
- Xiaomi hesabı parolası, SMS kodu, OTP veya oturum bilgisi uygulamada istenmesin/saklanmasın.
- Yetkilendirme/bekleme süresi/EDL bypass yok.
- Durum sorgulama gerçek Fastboot yanıtı ile yapılmalı. Kilit açma komutu ancak cihaz üreticisinin resmi yöntemi ve kullanıcı açık onayıyla rehber olarak sunulmalı; gizli arka plan işlemine dönüştürme.

## 14. AYARLAR / AÇIK KAYNAK / HAKKINDA

Ayarlar içinde:
- `Açık Kaynak Kod` satırı: `https://github.com/calvinclaria-app/MiBoot`
- Tıklanınca GitHub uygulaması/tarayıcısında açılsın.
- Sürüm: package manager / BuildConfig üzerinden dinamik.
- Lisanslar ve üçüncü taraf bildirimleri ekranı.
- Çevrimdışı mod durumu.
- Şifreli yerel kayıtları temizleme ve anahtarı silme akışı (geri alınamaz uyarısı).
- Tanılama verisi dışa aktarma / redakte etme.
- Geliştirici günlükleri dışa aktarılmadan önce hassas veri filtresinden geçsin.

Depoda LICENSE yoksa kendiliğinden MIT/GPL veya başka lisans atama. Kullanıcıya lisans eksikliğini bildir; `THIRD_PARTY_NOTICES.md` güncel tut.

## 15. BAĞIMLILIKLAR, PAKETLEME VE SÜRÜCÜLER

- Var olan `gradle/libs.versions.toml` Version Catalog kullanımını sürdür.
- Gerekli kütüphaneleri `implementation`/test dependency olarak sabit sürümle ekle.
- Runtime'da internetten driver, binary veya plugin indirme zorunluluğu oluşturma.
- Android Fastboot/ADB iletişimi Android USB Host API ve uygulama içi transport/protocol katmanlarıyla yapılmalı.
- Native `.so` gerçekten gerekliyse her desteklenen ABI için doğru binary'yi Gradle packaging üzerinden dahil et; eksik ABI'de uygulamayı sessizce başarılı gösterme.
- Her yeni bağımlılık için lisans, boyut, bakım, minSdk ve transitive dependency kontrolü yap.
- `THIRD_PARTY_NOTICES.md` içine ad, sürüm, lisans ve kaynak URL ekle.
- APK içine özel anahtar, keystore, Xiaomi hesabı, IMEI listesi veya debug credential gömme.

## 16. TESTLER VE GERÇEK DONANIM KABUL KRİTERLERİ

Birim testleri:
- SDK/config validation ve app version testleri
- ADB frame parser, CNXN/AUTH/PAIRING state machine ve allowlist
- Fastboot response/parser/partial transfer tests
- USB detach/reconnect/timeout tests
- ROM archive path traversal/bomb testleri
- SHA-256 manifest testleri
- Flash safety gates
- C10 diagnostic parser tests
- Sensitive-data redaction tests
- AES-GCM encryption/decryption/tamper detection tests
- Service test status mapping (PASS/FAIL/WARNING/UNKNOWN)
- Package removal blocklist/confirmation tests

Fiziksel testler (ayrı raporla):
- Android host telefon OTG desteği
- USB izin akışı
- Xiaomi Fastboot gerçek bağlantı ve gerçek `getvar` yanıtları
- USB ADB RSA onayı
- Android 11+ Wireless Debugging pairing
- Gerçek paket listesi ve kullanıcı uygulaması kaldırma test cihazında
- Ekran/touch/sensör/torch/fingerprint API testleri
- Redmi Note 14 Pro 4G OBSIDIAN profil kontrolü
- Gerçek ROM hash/codename/region analizi
- Gerçek flash işlemi yalnızca ayrı, yedeklenmiş test cihazı ve doğrulanmış ROM profilinde

Mock testleri `simulated=true` olarak işaretle; UI'da gerçek cihaz sonucu gibi gösterme.

## 17. KABUL / TAMAMLANMA KRİTERLERİ

Bir özellik `TAMAMLANDI` sayılmak için:
1. Gerçek kodu bulunmalı.
2. UI butonu gerçek ViewModel/use-case'e bağlı olmalı.
3. Hata ve iptal durumları yönetilmeli.
4. Unit test bulunmalı.
5. Gerekliyse fiziksel cihaz testinin durumu açıkça belirtilmeli.
6. Privacy/security kontrolü yapılmalı.
7. README ve test planı güncellenmeli.

İş bitiminde aşağıdaki raporu üret:
- Değiştirilen/yeni dosyalar
- Kaldırılan dosyalar (gerekçeleriyle; gereksiz silme olmamalı)
- Eklenen Gradle bağımlılıkları ve lisansları
- CI hatasının kök neden düzeltmesi
- `testDebugUnitTest` sonucu
- `assembleDebug` sonucu
- APK yolu ve boyutu (gerçek build varsa)
- Test edilmeyen donanım işlevleri
- Bilinen kısıtlar
- Kullanıcı için kurulum ve gerçek OTG/ADB test adımları

**Sahte başarı raporu verme.** Derleme/test çalıştırılamadıysa açıkça belirt. Fiziksel donanım olmadan OTG/ADB/Fastboot uyumluluğunu doğrulanmış diye yazma.

---

## UYGULAMA SIRASI

1. Mevcut depoyu ve workflow'u incele; yukarıdaki `sdkmanager tools` CI hatasını düzelt.
2. Mevcut kodu silmeden build + unit test çalışır hale getir.
3. Servisler kategori arayüzünü ve yerel şifreli oturum altyapısını ekle.
4. ADB USB protokolünü ve yetkilendirme akışını tamamla.
5. Wi-Fi ADB pairing ve uygulama yöneticisini ekle.
6. Servis testlerini donanım/API izinlerine göre modüler olarak ekle.
7. Fastboot/ROM/Root mevcut modüllerini regresyon testleriyle koru.
8. Ayarlar, açık kaynak bağlantısı, sürüm metni ve üçüncü taraf lisanslarını güncelle.
9. Tüm testleri ve Debug APK derlemesini çalıştır; gerçek donanım doğrulama matrisini raporla.

**SON TALİMAT:** Mevcut `MiBoot` projesini geliştir. Yeni boş proje oluşturma. Hiçbir testi, bağlantıyı, modülü veya özelliği sırf derleme kolay olsun diye silme. Önce CI'ı düzelt, sonra gerçek servis işlevlerini aşamalı ekle.

## RESMÎ TEKNİK KAYNAKLAR — UYGULAMADAN ÖNCE DOĞRULA

- Android USB Host: https://developer.android.com/develop/connectivity/usb/host
- Android cihaz kimliği / IMEI kısıtları: https://developer.android.com/about/versions/10/privacy/changes#non-resettable-device-ids
- ADB Wireless Debugging mimarisi ve TLS pairing: https://android.googlesource.com/platform/packages/modules/adb/+/HEAD/docs/dev/adb_wifi.md
- Android ADB kullanıcı rehberi: https://developer.android.com/tools/adb
- Play Integrity API ve sunucu tarafı doğrulama: https://developer.android.com/google/play/integrity
- android-actions/setup-android action inputs / paket varsayılanı: https://github.com/android-actions/setup-android/blob/v3/action.yml
- android-actions/setup-android kullanım notları: https://github.com/android-actions/setup-android/blob/v3/README.md

Bu kaynaklar tasarım ve uygulama sınırlarını doğrulamak içindir. API veya protokol davranışı değişmişse güncel resmi belgeyi esas al.
