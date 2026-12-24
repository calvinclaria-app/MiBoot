# MiGoat Service Suite — V3.2 MASTER UPDATE PROMPT
## Google AI Studio / mevcut GitHub projesi üzerinde kontrollü güncelleme

**Proje:** MiGoat Service Suite  
**Depo:** https://github.com/calvinclaria-app/MiBoot  
**Ana dal:** `main`  
**Güncelleme paketi:** V3.2  
**Arayüz dili:** Türkçe  
**Hedef:** Gerçek USB OTG, ADB ve Fastboot üzerinden çalışan; ROM'u analiz eden; teknisyen teşhisine yardımcı olan; güvenli ve doğrulanabilir bir Android servis aracı.

---

# 0. EN ÖNEMLİ TALİMAT — MEVCUT PROJEYİ KORU

Bu görev yeni/boş bir Android projesi oluşturma görevi değildir. Aşağıdaki GitHub deposunda zaten Kotlin + Jetpack Compose tabanlı bir Android uygulaması ve çalışan kaynak kodları bulunuyor:

`https://github.com/calvinclaria-app/MiBoot`

**Önce depoyu ve mevcut kodu incele. Sonra güncelle.**

Kesin kurallar:

1. Mevcut projeyi silme, boş projeyle değiştirme veya yeniden başlatma.
2. Çalışan Kotlin sınıflarını, AndroidManifest ayarlarını, Gradle yapılandırmasını, kaynak görsellerini ve mevcut testleri incelemeden değiştirme.
3. Mevcut mimariyi mümkün olduğunca koru; yeni sınıfları mevcut paket düzenine uygun ekle.
4. `applicationId`, namespace, imza yapılandırmaları, GitHub bağlantısı ve kullanıcı verilerini etkileyen ayarları gerekçe olmadan değiştirme.
5. Önce Git durumunu ve son commit'i kontrol et. Mümkünse `feature/migoat-v3-2` adında yeni bir dal aç. Ana dala doğrudan force-push yapma.
6. Mevcut çalışan özellikleri koru. Her değişikliği küçük, test edilebilir ve geri alınabilir adımlara böl.
7. Gerçekten uygulanmayan bir özelliği “tamamlandı” olarak gösterme. Simülasyon, sahte cihaz, sahte Fastboot sonucu, sahte yüzde, sahte transfer hızı veya sahte yeşil PASS kullanma.
8. Fiziksel cihazda doğrulanmayan donanım/flash işlemlerini açıkça `DONANIMDA DOĞRULANMADI` olarak göster.
9. Bir özellik Android API'si, cihaz üreticisi veya bootloader tarafından desteklenmiyorsa bunu açıkça belirt. Root, gizli servis kodları, sysfs yazma veya üretici güvenlik kısıtlarını aşma yöntemleri kullanma.
10. Kaynak kodu ve GitHub deposu açık kaynak yapısını korusun. Lisans metnini değiştirme veya üçüncü taraf kodunu lisans koşullarını incelemeden kopyalama.

## 0.1. Mevcut depodan doğrulanmış başlangıç bilgileri

İncelenen depoda mevcut proje yapısı şu şekildedir:

- Uygulama adı: `MiGoat Service Suite`
- Son görülen uygulama sürümü: `1.1.0`
- Son görülen `versionCode`: `2`
- `applicationId`: `com.aistudio.migoat.xktqvb`
- Namespace: `com.example`
- Minimum SDK: 24
- Compile SDK yapılandırması: Android API 37, minor API 0
- Target SDK: 37
- Dil/yapı: Kotlin, Jetpack Compose, Android USB Host API, Coroutines
- Mevcut testler: JUnit, Robolectric ve Android instrumented testleri
- Lisans: Apache License 2.0
- Kaynak depo bağlantısı: `https://github.com/calvinclaria-app/MiBoot`

Mevcut önemli kaynak dosyaları:

- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/example/usb/UsbHostManager.kt`
- `app/src/main/java/com/example/usb/UsbPermissionHandler.kt`
- `app/src/main/java/com/example/usb/UsbBulkTransport.kt`
- `app/src/main/java/com/example/fastboot/FastbootTransport.kt`
- `app/src/main/java/com/example/fastboot/FastbootProtocol.kt`
- `app/src/main/java/com/example/flash/FlashSafetyEngine.kt`
- `app/src/main/java/com/example/flash/FlashPlanner.kt`
- `app/src/main/java/com/example/data/rom/RomArchiveInspector.kt`
- `app/src/main/java/com/example/ui/MiGoatViewModel.kt`
- `app/src/main/java/com/example/ui/miflash/MiFlashScreen.kt`
- `app/src/main/java/com/example/ui/services/ServicesHubScreen.kt`
- `app/src/main/java/com/example/services/HardwareDiagnosticsHelper.kt`
- `app/src/main/java/com/example/diagnostics/ModDiagnosticEngine.kt`
- `app/src/test/java/com/example/`

**Önemli gerçek mevcut eksik:** Mevcut MiFlash ekranındaki `Flash Başlat` düğmesinin `onClick` işlemi boş (`{ }`). `FastbootProtocol` içinde akış hâlinde `downloadStream` işlemi var; fakat mevcut kodda gerçek bölüm yazma iş akışını yöneten tamamlanmış bir flash yürütücüsü bulunmuyor. Yalnızca `FlashPlan` üretmek gerçek flash yapmak değildir. Bu eksikliği saklama, düğmeyi göstermelik olarak çalışır yapma ve işlem başlatılmış gibi davranma.

Mevcut `Clean All & Lock` seçeneği de enum/UI/güvenlik kodunda bulunuyor ve güvenlik nedeniyle kilitli. V3.2'de bu seçeneği yalnızca gizleme: aşağıdaki talimata göre koddan tamamen kaldır.

---

# 1. V3.2 ANA HEDEFLERİ

V3.2 güncellemesi aşağıdaki alanları kapsamalı:

1. USB OTG / Android `UsbManager` paketleme ve gerçek cihaz bağlantısı.
2. Gerçek hedef telefon bilgilerini ADB/Fastboot üzerinden okuma.
3. Host telefon ile hedef telefonu ayrı cihaz profilleri olarak yönetme.
4. Teknisyen Servisleri bölümüne kalibrasyon/arıza teşhis yardımcısı ekleme.
5. MiFlash hataları için kanıta dayalı AI destekli sorun açıklaması.
6. ROM arşivi, ROM klasörü, dosya bütünlüğü, SHA-256 ve uyumluluk incelemesi.
7. Otomatik ROM bulma ve manuel ROM kaynak sayfasına yönlendirme.
8. `Clean All & Lock` seçeneğini tamamen kaldırma.
9. Güvenlik testleri bitmeden Flash düğmesini etkinleştirmeme.
10. Gerçek flash yürütme motoru, işlem ekranı ve iki canlı terminal paneli.
11. USB bağlantısı, OTG durumu ve pil bilgilerinin gerçek zamanlı gösterimi.
12. GitHub Actions üzerinden güncel APK üreten `.github/workflows/monella.yml` iş akışı.

Arayüz mevcut koyu grafit/siyah tema, kırmızı vurgu rengi, gümüş metinler ve servis atölyesi görünümünü korusun. Telefon ekranında taşma, kesilen metin, dar buton veya kaydırma engeli olmasın.

---

# 2. USB HOST / OTG — GERÇEK USB YÖNETİMİ

## 2.1. `UsbManager` hakkında zorunlu teknik kural

Android `UsbManager`, `android.hardware.usb.UsbManager` sınıfı olarak Android Framework içinde gelir. Bu sınıf için ayrıca indirilmesi gereken bağımsız bir “USB Manager APK'sı” veya zorunlu Maven `UsbManager` paketi yoktur.

Bu nedenle sahte bir USB Manager paketi ekleme. Mevcut Android USB Host API entegrasyonunu doğru derle, paketle ve fiziksel test akışına hazırla.

Mevcut kodu temel al:

- `UsbHostManager.kt`
- `UsbPermissionHandler.kt`
- `UsbBulkTransport.kt`
- `AndroidManifest.xml`
- `res/xml/device_filter.xml`

Manifest içinde USB Host özelliği ve USB cihaz bağlanma intent filtresini kontrol et. Host telefonun USB Host desteklememesi durumunda uygulama yine açılabilsin; ancak OTG gerektiren işlemler açıkça kullanılamaz olarak gösterilsin.

## 2.2. Durumları birbirinden ayır

Ekranda aşağıdaki durumlar ayrı ayrı tutulmalı:

- Android cihaz USB Host özelliğini destekliyor.
- USB Host servisine (`UsbManager`) erişilebiliyor.
- USB cihazı fiziksel olarak algılandı.
- Android kullanıcı USB erişim izni verdi.
- Uygulama USB arayüzünü açtı.
- Uygulama Bulk IN / Bulk OUT uç noktalarını buldu.
- Fastboot protokolünden gerçek yanıt alındı.
- Hedef cihaz Product/Codename bilgisi doğrulandı.

`UsbManager aktif` ifadesi `hedef cihaz bağlı` anlamına gelmemeli. `USB Host hazır` ifadesi de `Fastboot hazır` anlamına gelmemeli.

Örneğin:

- Host USB OTG: Hazır
- USB cihazı: Bağlı / Bağlı değil
- USB izin durumu: Verildi / Bekleniyor / Reddedildi
- USB arayüzü: Açık / Kapalı / Hata
- Fastboot: Yanıt verdi / Yanıt yok
- Hedef cihaz: Doğrulandı / Doğrulanmadı

Gerçek tarama sonucu sıfırsa ekranda `0` göster. Sahte cihaz satırı üretme.

## 2.3. USB izin ve bağlantı akışı

- Cihaz takılınca `ACTION_USB_DEVICE_ATTACHED` ile tarama yenilensin.
- Cihaz çıkarılınca `ACTION_USB_DEVICE_DETACHED` ile bağlantı durumu hemen güncellensin.
- Aynı anda birden fazla USB cihazı bağlanırsa her birini ayrı listele.
- Uygun cihaz seçildiğinde Android'in gerçek USB izin penceresini aç.
- Kullanıcı reddederse bağlantıyı açma.
- İzin sonucu `BroadcastReceiver` üzerinden alınsın ve `hasPermission` yeniden kontrol edilsin.
- Receiver yaşam döngüsü doğru yönetilsin; kayıt/iptal kaynaklı leak oluşmasın.
- Android sürümlerine göre `PendingIntent` ve receiver güvenlik bayraklarını kontrol et.
- Bağlantı koparsa açık `UsbDeviceConnection` ve arayüz temiz şekilde kapatılsın.

## 2.4. Fastboot USB arayüzü

- Xiaomi Fastboot arayüzünü yalnızca doğru interface class/subclass/protocol ve Bulk IN/OUT uç noktalarıyla sınıflandır.
- Yalnızca VID/PID veya marka adına bakarak Fastboot bağlantısı varmış gibi gösterme.
- Kısa/partial USB aktarımı olabileceğini hesaba kat. Yazma ve okuma işlemlerinde kalan byte'ları doğru tamamla.
- Timeout, kısa transfer, permission denied, claimInterface başarısızlığı ve disconnect durumlarını ayrı hata kodlarıyla göster.
- USB trafiğini ana UI thread üzerinde çalıştırma.
- Büyük dosyaları belleğe tamamen alma; `InputStream` ve sınırlı chunk kullan.
- Transport kapatılırken `releaseInterface` ve `close` işlemlerini güvenli yap.

**Yapılmayacaklar:**

- Windows `.sys` sürücüsünü Android'e yüklemeye çalışma.
- APK'nın telefona kernel USB sürücüsü yükleyebileceğini iddia etme.
- USB Host API yerine rastgele harici “USB driver” APK'sı indirme.
- Root, Magisk veya APatch gerektirdiğini yanlış şekilde söyleme.

## 2.5. USB doğrulama ekranı

Ana ekrandaki bağlantı kartında şu bilgiler olsun:

- Host OTG özelliği
- Gerçek USB cihaz adedi
- Üretici adı
- VID/PID
- Interface sayısı
- Bulk IN / Bulk OUT bulundu mu?
- USB izin durumu
- Bağlantı süresi
- Son tarama zamanı
- Son hata kodu

`Tara` düğmesi gerçek `UsbManager.deviceList` sonucunu yenilesin. `Fastboot Sorgula` yalnızca Fastboot olduğu belirlenen ve izni verilmiş hedef cihaz için çalışsın.

---

# 3. GERÇEK CİHAZ PROFİLİ — HOST VE TARGET AYRIMI

Bu uygulama iki telefonlu bir sistem olabilir:

- **Host telefon:** MiGoat uygulamasının kurulu olduğu OTG destekli Android telefon.
- **Target telefon:** USB kablosuyla bağlanan ve servis yapılacak Xiaomi/Redmi/POCO telefon.

Bu iki cihazın bilgilerini asla karıştırma.

## 3.1. Host telefon bilgileri

Android'in yerel API'lerinden okunabilen host verilerini göster:

- Üretici / model
- Android sürümü ve API seviyesi
- USB Host özelliği
- Gerçek pil yüzdesi ve şarj durumu
- Boş depolama
- Uygulama izinleri
- OTG/USB bağlantı durumu

Bunlar hedef telefonun bilgileri gibi gösterilmemeli.

## 3.2. Target telefon bilgileri — ADB modu

Hedef cihaz normal Android sistemindeyken ve USB hata ayıklama açıkken:

1. USB ADB bağlantısını kur.
2. Hedef ekrandaki RSA onayını bekle.
3. Kullanıcı onayı olmadan ADB komutu gönderme.
4. İzin verildikten sonra yalnızca salt-okunur cihaz bilgilerini al.

Desteklenen ve erişilebilen bilgiler:

- `ro.product.model`
- `ro.product.device`
- `ro.product.vendor.device`
- `ro.build.fingerprint`
- `ro.build.version.release`
- `ro.build.version.sdk`
- `ro.build.version.incremental`
- `ro.boot.slot_suffix` (erişim varsa)
- Pil durumu (`dumpsys battery` çıktısı erişilebilir ise)

Bir property okunamıyorsa `UNKNOWN / Erişim kısıtlı` göster. Başka bir telefonun veya host telefonun Build verisini hedef cihazın verisi olarak kullanma.

## 3.3. Target telefon bilgileri — Fastboot modu

Fastboot modunda Android işletim sistemi çalışmıyor olabilir. Bu nedenle `Build.MODEL` veya Android uygulama izinleriyle hedef cihaz bilgisi okunabildiğini varsayma.

Gerçek Fastboot sorgularıyla erişilebilen alanları al:

- `getvar:product`
- `getvar:unlocked`
- `getvar:current-slot`
- `getvar:max-download-size`
- `getvar:version-bootloader`
- `getvar:version-baseband`
- `getvar:is-userspace`
- `getvar:anti`

Bazı cihazlarda bazı değişkenler desteklenmeyebilir. `UNKNOWN` değerini otomatik `PASS` yapma.

Fastboot sorgusu gerçek yanıt verirse cihaz kimliği doğrulama seviyesini güncelle. Kullanıcı profili tek başına `verified=true` olamaz.

## 3.4. Başlangıç hedef profili

Mevcut profil korunmalı ancak açıkça `Kullanıcı bildirimi / doğrulanmadı` şeklinde etiketlenmeli:

- Model: Redmi Note 14 Pro 4G
- Bildirilen codename: `obsidian`
- Bildirilen bölge ailesi: Global
- Bildirilen ROM kodu: `WOFMIXM`
- Kullanıcı tarafından bildirilen yazılım: `3.0.305.0.WOFMIXM.C10`
- Bildirilen Android: 16
- Root: yok
- Magisk/APatch: kurulu değil

Bu bilgiler yalnızca başlangıç referansı. Gerçek Fastboot `getvar:product` yanıtı `obsidian` ile eşleşmeden cihaz doğrulandı sayılmamalı.

`C10` ibaresi tek başına bozuk ROM, zararlı yazılım veya hatalı mod kanıtı değildir. Sadece kanıta dayalı inceleme yap.

---

# 4. AI DESTEKLİ SERVİS / KALİBRASYON TEŞHİSİ

Servisler kategorisine `AI Destekli Teşhis` bölümü ekle. Bu bölüm teknisyenin belirtiyi anlamasına ve güvenli bir sonraki adımı seçmesine yardımcı olmalı.

## 4.1. Teşhis girdileri

Kullanıcının seçebileceği belirtiler:

- Dokunmatik ekranın bazı bölgeleri algılamaması
- Ghost touch / kendiliğinden dokunma
- Ekran renk bozulması, parlaklık veya uniformity sorunu
- Yakınlık sensörü çalışmıyor
- İvmeölçer / jiroskop / pusula sapması
- Parmak izi tanınmıyor
- Kamera açılmıyor
- Mikrofon veya hoparlör sorunu
- Pil hızlı boşalıyor veya şarj algılanmıyor
- SIM / şebeke / bağlantı sorunu
- Sistem açılış döngüsü
- OTA / ROM / Fastboot hatası
- USB OTG / bağlantı sorunu

Teşhis için mümkünse gerçek Test & Run sonuçları, sensör ölçümleri, kullanıcı belirtisi ve kullanıcı tarafından seçilen log dosyası kullanılmalı.

## 4.2. AI sonucu formatı

Her analiz aşağıdaki alanlarla sunulsun:

- Tespit edilen belirti
- Kanıt / kullanılan ölçüm
- Olası nedenler
- Güven düzeyi: Düşük / Orta / Yüksek
- Kullanıcı tarafından yapılabilecek güvenli kontroller
- Teknisyenin uygulayabileceği güvenli kontrol
- Servis gerekli mi?
- Neden servis gerekebileceği
- Yapılmaması gereken riskli işlem

AI, olası nedeni kesin arıza gibi sunmamalı. Ölçüm bulunmuyorsa bunu yazmalı.

## 4.3. Kalibrasyon sınırları

**AI tek başına ekran, sensör veya üreticiye özel donanım kalibrasyonunu otomatik düzeltemez.**

- Uygulamanın desteklediği Android API'leri üzerinden gerçek ölçüm yap.
- Dokunmatik grid/multi-touch testi, renk testi ve sensör değerlerinin canlı görüntülenmesini destekle.
- Donanım üreticisi tarafından belgelenmiş ve herkese açık bir kalibrasyon API'si yoksa kalibrasyon yazma girişimi yapma.
- Gizli mühendislik kodları, bilinmeyen servis menüleri, root, sysfs veya korunan bölümlere yazma kullanma.
- Kalibrasyon düzeltmesi desteklenmiyorsa kullanıcıya açıkça `MiGoat bu kalibrasyonu yazılımsal olarak uygulayamıyor; fiziksel donanım/üretici servisi kontrolü gerekiyor` de.
- Ekran paneli, flex kablosu, sensör veya anakart arızası şüphesi varsa `Yetkili/uzman servis önerilir` sonucu ver.
- Ölçümde hata görülmesi doğrudan donanım arızası kanıtı olmayabilir; kullanıcı etkileşimi ve test koşullarını da değerlendir.

## 4.4. Gerçek AI entegrasyonu ve dürüstlük

Mevcut depoda gerçek bir Gemini/OpenAI AI servis bağlantısı doğrulanmış değil. Mevcut `ModDiagnosticEngine` yerel kural/anahtar kelime analizidir. Bunu gerçek LLM entegrasyonu gibi etiketleme.

Şu mimariyi kullan:

- `DiagnosticAssistant` arayüzü
- `LocalDiagnosticAssistant` (çevrimdışı kurallar ve mevcut tanılama motoru)
- `RemoteAiDiagnosticAssistant` (yalnızca güvenli backend/provider yapılandırması varsa)
- `AiDiagnosticResult` model sınıfı
- Bağlantı yoksa yerel teşhis çalışmaya devam etsin.

Uygulama içine Google/OpenAI API key gömme. Gizli anahtarları APK veya GitHub'a commit etme. Uzaktaki AI'ya veri gönderilecekse kullanıcıya açık onay göster; IMEI, seri numarası, telefon numarası, hesap bilgisi, RSA anahtarı, token ve kişisel verileri redakte et. Varsayılan davranış mümkün olduğunca yerel/çevrimdışı olmalı.

UI'da gerçek sağlayıcı yapılandırılmadıysa `AI servisi bağlı değil — yerel teşhis motoru çalışıyor` benzeri dürüst durum yazısı göster. LLM çalışmıyorken yapay zekâ çalışıyor izlenimi verme.

**AI hiçbir zaman flash güvenlik kapılarını değiştiremez, atlayamaz veya PASS yapamaz.**

---

# 5. MIFLASH — HATA ÇÖZÜMÜ VE ROM UYGUNLUK MOTORU

MiFlash bölümünde `AI Sorun Analizi` paneli bulunsun.

Analiz edilebilecek hata türleri:

- `FASTBOOT_NOT_VISIBLE`
- `USB_PERMISSION_DENIED`
- `USB_MANAGER_MISSING`
- `FASTBOOT_QUERY_FAILED`
- `PRODUCT_MISMATCH`
- `ROM_REGION_MISMATCH`
- `ROM_ARCHIVE_INVALID`
- `ROM_HASH_MISMATCH`
- `PARTITION_NOT_FOUND`
- `FASTBOOTD_REQUIRED`
- `BOOTLOADER_LOCKED`
- `ANTI_ROLLBACK_UNKNOWN`
- `INSUFFICIENT_STORAGE`
- `LOW_HOST_BATTERY`
- `USB_DISCONNECTED`
- `FASTBOOT_FAIL`

Her hata için:

1. Gerçek hata kodunu ve ham cihaz yanıtını kaydet.
2. Kullanıcıya ne olduğunu Türkçe açıkla.
3. Muhtemel nedenleri kanıt düzeyine göre sırala.
4. Önce veri silmeyen güvenli kontrol adımlarını sun.
5. Riskli işlem önerme.
6. AI önerisi ile gerçek cihaz ölçümünü farklı etiketle.

AI, ROM uyumluluğu için yalnızca özet/rehberlik sunar. Asıl uyumluluk kararı deterministik yerel kontrol motorundan gelir.

---

# 6. ROM ARŞİVİ VE KLASÖR SAĞLIĞI

Mevcut `RomArchiveInspector`, `SafeBatchParser` ve ROM sağlık ekranını geliştir. Var olan arşiv güvenliğini zayıflatma.

Desteklenen arşiv türlerini ve dosyaları gerçek şekilde doğrula:

- `.tgz`
- `.tar.gz`
- `.tar`
- Mevcut analizcinin desteklediği ZIP türleri
- Kullanıcı tarafından seçilen Fastboot ROM klasörü

Kontroller:

- Arşiv açılabiliyor mu?
- Dosya/klasör listesi okunabiliyor mu?
- `images/` klasörü mevcut mu?
- Beklenen bölüm imajları mevcut mu?
- `android-info.txt` bulunuyor mu?
- Flash betikleri güvenli biçimde ayrıştırılabiliyor mu?
- İmaj isimleri ve boyutları makul mü?
- SHA-256 hesaplandı mı?
- Sağlayıcı SHA-256 bilgisi varsa eşleşiyor mu?
- Codename ve region bilgisi çıkarılabiliyor mu?
- ROM Recovery mi, Fastboot mu, OTA mı?
- Cihazın A/B veya dynamic partition düzeniyle uyumlu mu?
- Kullanılan Fastboot / FastbootD modu uygun mu?

Arşiv güvenliği:

- Path traversal (`../`) engelle.
- Symbolic link ve beklenmeyen dosya yolu riskini ele al.
- Archive bomb / aşırı açılma boyutu koruması kullan.
- Dosyaları RAM'e komple yükleme.
- ZIP/TAR girdisini doğrulamadan yazılabilir dizine çıkarma.
- Kullanıcının seçtiği SAF URI izinlerini doğru yönet.
- `.bat` veya `.sh` betiğini asla Android üzerinde shell script olarak çalıştırma. Yalnızca güvenli parser ile komut/partition planı çıkar.
- Bilinmeyen veya allowlist dışında kalan partition komutlarını flash planından çıkar ve bloke et.

`SHA-256 hesaplandı` ifadesi, dosyanın kaynağının resmi olduğunu kanıtlamaz. Bilinen güvenilir sağlayıcı hash değeriyle karşılaştırma yoksa `Yerel SHA-256 hesaplandı; kaynak imzası doğrulanmadı` yaz.

---

# 7. OTOMATİK ROM BULMA

MiFlash ve cihaz profilinde `ROM Bulucu` kartı oluştur.

Kullanılacak örnek cihaz sayfası:

`https://miuirom.org/phones/redmi-note-14-pro-4g#Global`

Bu URL bir cihaz ROM web sayfasıdır; belgelenmiş JSON API olarak varsayılmamalı. API endpoint'i uydurma.

## 7.1. Otomatik arama akışı

1. Önce hedef cihazdan gerçek model ve codename bilgisini ADB veya Fastboot üzerinden al.
2. Region bilgisi ADB build fingerprint veya kullanıcı onayı ile belirlenebiliyorsa al.
3. Host telefonun modelini hedef cihaz sanma.
4. Model + codename + region eşleşmesine göre ROM arama ekranı hazırla.
5. Kullanıcıya `Global`, `EEA/Europe`, `Turkey`, `Russia`, `India` gibi bölge filtreleri sun; yalnızca kaynakta gerçekten bulunan seçenekleri göster.
6. Sayfada tarih, ROM sürümü, Android sürümü, ROM türü ve dosya büyüklüğü verisi bulunuyorsa göster; bulunmuyorsa uydurma.
7. ROM türlerini kesin ayır:
   - Fastboot ROM
   - Recovery ROM
   - OTA package
8. Hedef Fastboot ROM isteniyorsa Recovery ROM veya OTA paketini yanlışlıkla Fastboot flash seçeneği olarak sunma.

## 7.2. Kaynak ve manuel yönlendirme

- `miuirom.org` bağlantısı kullanıcı tarafından verilen model sayfasına yönlendirme için kullanılabilir.
- Sayfa içeriği değişebilir; otomatik okuma başarısızsa manuel `Web sayfasını aç` düğmesi sun.
- Yalnızca belgelenmiş, erişilebilir ve kullanım şartlarına uygun bir veri kaynağı varsa otomatik katalog entegrasyonu yap.
- Sayfa içeriğini güvenilir metadata olarak doğrulamadan ROM'u otomatik indirme.
- Kullanıcı indirmeyi açıkça başlatmadan dosya indirme.
- ROM kaynağını, sayfa URL'sini ve son kontrol tarihini kaydet.
- İndirme linkinin doğrudan Xiaomi sunucusuna yönlenip yönlenmediğini doğrulanabilen bilgi olarak göster; doğrulanmıyorsa `Kaynak yönlendirmesi doğrulanmadı` yaz.
- Manuel indirme isteyen kullanıcıyı cihaz sayfasına yönlendir.

---

# 8. FLASH SEÇENEKLERİ — CLEAN ALL & LOCK TAMAMEN KALDIRILACAK

`Clean All & Lock` seçeneğini projeden tamamen sil.

Bu işlem sadece UI'dan gizlemek değildir. Şunların tümünde referansını kaldır:

- `FlashOption` enum
- `FlashPlanner`
- `FlashSafetyEngine`
- `MiFlashScreen`
- ViewModel
- Test dosyaları
- Metin kaynakları
- README / belgeler
- Herhangi bir komut allowlist'i veya flash script parser

Uygulamada hiçbir yerde şu davranış bulunmasın:

- `fastboot flashing lock`
- Bootloader relock komutu
- Clean All & Lock planı
- Otomatik bootloader kilitleme
- Yanlış bölge/özel ROM/yamalanmış bölüm üzerine kilit atma

Yalnızca şu seçenekler kalsın:

1. `Veriyi Koru (except_storage)` — yalnızca paket betiği gerçekten destekliyor ve plan güvenli ise.
2. `Clean All (Tüm Verileri Sil)` — tüm kullanıcı verilerinin silineceği açıkça yazılsın; kullanıcının ayrıca yedek ve veri silme onayı alınsın.

`Veriyi Koru` seçeneği de bütün cihazlarda verileri kesin korur diye garanti edilmemeli. Kaynak Fastboot betiği ve partition planı incelenmeli.

---

# 9. FLASH ÖNCESİ ZORUNLU GÜVENLİK KAPILARI

Flash düğmesi yalnızca gerçek, güncel ve başarılı kontrollerin tamamı geçince etkinleşsin.

**Bilinmeyen (`UNKNOWN`), ölçülemeyen, uyarı (`WARNING`) veya başarısız (`FAIL`) bir zorunlu kontrol PASS kabul edilmesin. AI çıktısı bu kapıları değiştiremesin.**

En az aşağıdaki kontroller gerekli:

1. Host cihaz Android USB Host destekliyor.
2. Hedef USB cihaz fiziksel olarak bağlı.
3. Android USB izni verilmiş.
4. USB bağlantısı ve Bulk IN/OUT arayüzü gerçekten açıldı.
5. Fastboot protokolü gerçek yanıt verdi.
6. Hedef cihaz `getvar:product` ile belirlendi.
7. Hedef codename doğrulanmış profil ile eşleşti.
8. ROM codename hedef cihazla birebir eşleşti.
9. ROM region hedef cihazın bölgesiyle uyumlu.
10. ROM türü Fastboot ROM.
11. ROM arşiv bütünlüğü ve gerekli dosyalar kontrol edildi.
12. İmaj dosyalarının SHA-256 değerleri hesaplandı; bilinen güvenilir checksum varsa eşleşti.
13. Flash planındaki tüm partition adları ve yazma komutları allowlist ve doğrulanmış cihaz planına uyuyor.
14. Fastboot Bootloader / FastbootD modu gereken işleme uygun.
15. Bootloader `unlocked` gerçek yanıtta `yes/true`.
16. Anti-rollback bilgisi okunabildi ve ROM sürümüyle risk oluşturmadığı doğrulandı. Bilgi yoksa riskli downgrade/flash engellensin.
17. Host telefonun pil seviyesi yeterli.
18. Host telefonun depolama alanı yeterli.
19. Hedef cihazın pil seviyesi Fastboot üzerinden okunamıyorsa bunu açıkça `Fastboot modunda ölçülemedi` göster ve kullanıcının cihazı yeterli şarja takmasını iste. Host pilini hedef pil değeri olarak gösterme.
20. Veri silinecekse kullanıcı açıkça onayladı.
21. Kullanıcı flash planını ve tüm riskleri gördü.
22. Flash yürütme motoru gerçekten mevcut ve gerekli testleri geçmiş.
23. İlgili cihaz profili için fiziksel donanım testi başarıyla tamamlanmış.

**Önemli:** Mevcut depo gerçek flash yürütme motorunu içermiyor ve mevcut Flash düğmesinin `onClick` işlemi boş. Bu nedenle gerçek Flash düğmesi, motor implement edilip test edilene ve ilgili cihaz profili fiziksel olarak doğrulanana kadar kapalı kalmalı. Sadece görünüşü çalışır yapmak yasak.

Ayrıca tüm gate sonuçlarını flash başlamadan hemen önce tekrar değerlendir. Kullanıcı onayladıktan sonra bağlantı kopmuş veya ROM değişmişse eski onayı geçersiz say.

---

# 10. GERÇEK FLASH YÜRÜTME MOTORU

Gerekli mimariyi inceleyerek ekle. Mevcut sınıfları kullan veya gerektiğinde küçük, net sınıflara ayır:

- `FlashExecutionEngine`
- `FlashSessionState`
- `FlashOperation`
- `FlashProgress`
- `TransferRateEstimator`
- `FlashFileResult`
- `FlashExecutionRepository` (gerekiyorsa)
- ViewModel StateFlow

Bu adlar öneridir; mevcut mimariye daha iyi uyan isimleri kullanabilirsin.

## 10.1. Gerçek işlem davranışı

- Önce flash planını doğrula.
- Hedef cihazın hala aynı USB cihazı olduğunu doğrula.
- Son bir Fastboot `getvar` kontrolü yap.
- Her dosya/partition için güvenli planı uygula.
- `download` komutundan gerçek `DATA` kabul yanıtı almadan veri transferine başlama.
- Transfer bittikten sonra Fastboot yanıtını doğrula.
- Bölüme yazma komutunun gerçek `OKAY` yanıtını almadan dosyayı başarılı işaretleme.
- Cihaz `FAIL` dönerse gerçek hata mesajını göster.
- Her partition işleminin başlangıç/bitiş bilgisini kaydet.
- Bağlantı koparsa sıradaki komuta geçme.
- Kesilen aktarımı otomatik tekrar başlatma; önce cihazın durumunu yeniden sorgula ve kullanıcıya ne olduğunu açıkla.
- Aynı partition'a yanlışlıkla çift yazmayı önle.
- Desteklenmeyen OEM komutlarını çalıştırma.
- Fastboot Bootloader ve FastbootD gereksinimlerini ayır.
- A/B slot yapısını ve dynamic partition kurallarını kontrol et.
- Bir bölümün yazılması için cihazın gerekli modda olduğundan emin ol.
- Bilinmeyen partition'a yazma veya `erase` işlemi yapma.
- `userdata`, `persist`, modem/radio, bootloader, vbmeta veya benzeri kritik bölümleri özel doğrulama olmadan yazma.
- Bilinmeyen planı otomatik düzeltme veya tahmin etme.

## 10.2. İptal ve bağlantı kesilmesi

- Kullanıcı işlemi başlatmadan önce iptal edebilsin.
- Bir komutun veri aktarımı sürerken ani iptal göndermenin cihazı bozabileceğini açıklığa kavuştur.
- İptal yalnızca güvenli komut sınırlarında uygulanmalı.
- USB disconnect tespit edildiğinde yeni flash komutu gönderme.
- İşlem yarıda kalırsa hangi partition'ların gerçekten tamamlandığı, hangilerinin başlamadığı ve hangilerinin durumu bilinmediği açıkça raporlanmalı.
- Uygulama kapanıp yeniden açıldığında geçmiş oturumu gösterebilir; ancak otomatik olarak flash'a devam etmemeli.

---

# 11. FLASH İŞLEMİNE ÖZEL CANLI SAYFA

Kullanıcı `Flash Başlat` düğmesine bastığında ayrı bir sayfaya geçsin.

Bu sayfa gerçek Fastboot/USB olaylarına dayalı canlı sonuç göstersin.

## 11.1. Üst durum alanı

- Hedef model / codename
- ROM sürümü ve bölgesi
- Fastboot modu
- USB izin durumu
- OTG bağlantı durumu
- Host pil yüzdesi ve şarj durumu
- Hedef pil yüzdesi (yalnızca gerçekten okunabiliyorsa)
- Aktif işlem
- Genel işlem durumu

## 11.2. Birinci terminal — dosya/partition aktarım kayıtları

Başlık: `Aktarılan Dosyalar`

Her öğe için:

- Dosya adı
- Hedef partition
- Dosya boyutu
- Aktarılan byte
- Transfer sonucu
- Bootloader yazma yanıtı
- Başlama ve bitiş zamanı

Durum örnekleri:

- Bekliyor
- İmaj okunuyor
- Cihaza RAM aktarımı sürüyor
- Cihaza aktarıldı
- Partition yazılıyor
- Bootloader `OKAY` döndürdü
- Hata
- Durumu bilinmiyor

Bir dosyanın USB üzerinden cihaza gönderilmiş olması, partition'a başarıyla yazıldığı anlamına gelmez. Bu iki aşamayı ayrı göster.

## 11.3. İkinci terminal — canlı hız ve aktarım

İlk terminalin altında ayrı bir panel:

- Gerçek aktarım hızı
- `KB/s` veya `MB/s`
- Anlık aktarılan veri
- Toplam dosya boyutu
- Yüzde
- Gerekirse tahmini kalan süre

Hız, gerçek transfer callback'lerinden alınan byte farkı ve zaman farkıyla hesaplanmalı. Sonuçları kısa bir kayan zaman penceresinde yumuşat. Sabit veya rastgele hız üretme. Veri aktarılmıyorsa `0 KB/s` veya `Bekliyor` göster.

## 11.4. Terminal günlükleri

- Timestamp
- İşlem adı
- Komut (gerektiğinde hassas veriler maskelenmiş)
- Bootloader yanıtı
- Hata kodu
- Başarılı partition'lar
- Başarısız partition'lar

Kayıtları `SessionLogger` üzerinden sakla. Gizli anahtar, IMEI ve gereksiz seri numaralarını maskele.

---

# 12. CANLI OTG VE PİL DURUMU

Ana panelde ve flash sayfasında gerçek zamanlı durum:

## Host telefon

- OTG Host destekli mi?
- USB cihaz bağlı mı?
- USB izni var mı?
- USB bağlantısı açık mı?
- Pil seviyesi
- Şarj oluyor mu?
- Pil sıcaklığı/voltajı yalnızca API gerçekten sağlıyorsa

Host pil bilgisini Android `BatteryManager` veya uygun pil intent'lerinden oku; sahte değer gösterme.

## Hedef telefon

- ADB modunda ve izinli ise gerçek ADB `dumpsys battery` gibi salt-okunur kaynaklardan bilgi al.
- Fastboot modunda hedef pil bilgisi standart biçimde okunamıyorsa `Okunamıyor / Fastboot API sağlamıyor` göster.
- Hedef cihazın şarj durumunu USB VBUS var diye kesin olarak %100 doğrulanmış gibi sunma.
- Host pilini hedef cihaz piline kopyalama.

USB bağlantısı kesildiğinde UI durumu gecikmeden güncellensin.

---

# 13. SERVİSLER — TEKNİSYEN TEST & RUN

Mevcut 12 servis kategorisini koru ve geliştir:

1. Cihaz Kimliği / IMEI Durumu
2. SIM / Şebeke
3. Ekran / Dokunmatik
4. Parlaklık / LED / Fener
5. Sensörler
6. Parmak İzi / Biyometri
7. Ses / Mikrofon / Hoparlör
8. Kamera / Titreşim / Tuşlar
9. Play Store / Play Services
10. ADB Uygulama Yöneticisi
11. Wi-Fi ADB
12. Şifreli Çevrimdışı Servis Raporu
13. Yeni: AI Destekli Teşhis / Kalibrasyon Rehberi

Test sonuçlarında mevcut dürüst durum modeli korunmalı:

- Yeşil: Gerçek ölçüm başarılı
- Kırmızı: Gerçek ölçüm başarısız
- Amber: Kullanıcı kontrolü / uyarı / kısmi doğrulama
- Gri: Ölçülemedi / API izni yok / donanım bulunmuyor

Test edilemeyen bir donanım PASS olmamalı. `UNKNOWN` veya izin kısıtlaması yanlışlıkla başarı sayılmamalı.

Test & Run paketi mümkün olduğunca salt-okunur ve yıkıcı olmayan işlemler içermeli.

---

# 14. ADB VE WI-FI ADB

- Mevcut ADB USB protokol kodunu koru ve eksik testlerini tamamla.
- RSA authorization ekranı kullanıcı onayı olmadan geçilmemeli.
- Wi-Fi ADB için Android'in modern wireless debugging pairing/TLS mekanizmasını kullan.
- Sabit `5555` portunu varsayma.
- ADB komutları için açık allowlist ve risk sınıflandırması tut.
- Kritik sistem paketlerini kaldırma/disable etme işlemlerini engelle.
- Paket kaldırma yalnızca Android ADB yetkileri gerçekten izin verdiğinde yapılmalı.
- Silme/disable işlemlerinden önce geri alınabilirlik ve risk metni göster.
- Hassas bilgiler loglarda redakte edilmeli.

---

# 15. GÖRSEL DÜZEN VE KULLANICI AKIŞI

Mevcut tasarımı koru:

- Koyu grafit/siyah zemin
- Kırmızı ana işlem butonları
- Gümüş/beyaz metin
- Amber güvenlik uyarıları
- Yeşil gerçek başarı
- Kırmızı kritik hata
- JetBrains Mono/monospace terminal ve teknik değerler

Ekranlar:

- Ana Panel
- Gerçek Hedef Cihaz Bilgileri
- USB OTG / Fastboot Merkezi
- MiFlash Tool
- ROM Sağlığı
- ROM Bulucu
- Servisler
- AI Teşhis
- İşlem Geçmişi
- Ayarlar / Hakkında

Butonlar gerçek bir callback'e bağlı olsun. Boş `onClick = { }` bırakma. Uygulanmamış işlem için butonu kapalı ve açıklamalı göster.

---

# 16. GITHUB — `monella.yml` İLE APK DERLEME

Kullanıcı bu güncellemenin sonunda GitHub Actions üzerinden güncel APK alabilmek istiyor.

Yeni workflow dosyası:

`.github/workflows/monella.yml`

Mevcut `.github/workflows/build.yml` dosyasını önce incele. İki workflow aynı push/PR olayında aynı APK'yı gereksiz yere iki kez derlememeli. `monella.yml` tek ana APK workflow'u olacaksa var olan `build.yml` içindeki gerekli adımları taşı ve yinelenen tetikleyicileri güvenli biçimde kaldır/etkisizleştir. Dosyayı silmeden önce içinde başka iş olup olmadığını kontrol et.

## 16.1. Mevcut CI hatası

Son incelenen GitHub Actions run:

`https://github.com/calvinclaria-app/MiBoot/actions/runs/51657226784`

Hata Gradle/Kotlin koduna ulaşmadan Android SDK kurulumunda oluştu:

`Warning: Failed to find package 'platforms;android-37'`

Mevcut Gradle ayarı API 37 minor API 0 kullanıyor:

`compileSdk { version = release(37) { minorApiLevel = 0 } }`

Buna uygun SDK paket kimliği:

`platforms;android-37.0`

Workflow içinde `platforms;android-37` yazma. Android SDK paket adını tahmin etme. Kurulumdan önce/sonra gerçek SDK paket listesini kontrol et. Android 17 SDK'sı gerektiğinde SDK Manager'ın gerekli preview kanalını da kullan. Projenin API 37.0 derlemesini desteklemediği kanıtlanmadıkça compileSdk/targetSdk değerlerini rastgele düşürme.

## 16.2. Workflow zorunlu adımları

- `actions/checkout`
- JDK 17 (Temurin)
- Android SDK command-line tools
- Android platform-tools
- `platforms;android-37.0`
- Uyumlu Build Tools 37.x
- Gradle Wrapper validation
- Gradle cache
- Debug keystore üretimi (yalnızca CI için)
- `chmod +x ./gradlew`
- `./gradlew --no-daemon :app:testDebugUnitTest`
- `./gradlew --no-daemon :app:assembleDebug`
- APK dosyasını artifact olarak yükle
- Test raporlarını ayrı artifact olarak yükle
- APK SHA-256 checksum dosyası üret ve artifact'e ekle

Workflow aşağıdaki tetikleyicileri desteklesin:

- `push` — `main`
- `pull_request` — `main`
- `workflow_dispatch` — manuel başlatma

GitHub Actions workflow için minimum izin kullan: `contents: read`. Gereksiz `write` izni ekleme.

## 16.3. APK imzalama

- Debug APK, CI tarafından üretilen debug keystore ile derlenebilir.
- Debug APK'nın Play Store için release imzalı APK olduğu iddia edilmemeli.
- Release imzalama yalnızca gerçek keystore ve GitHub Secrets mevcutsa etkinleşsin.
- Keystore, parola, token veya API anahtarı repoya commit edilmesin.
- Projedeki imza yapılandırmasını bozma.
- Gerekli mevcut ortam değişkenlerini koru: `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`.
- Release secrets yoksa debug artifact üret ve bunu açıkça `Debug APK` olarak etiketle.

Artifact adı örneği:

`MiGoat-Service-Suite-debug-apk`

APK çıktı yolu:

`app/build/outputs/apk/debug/*.apk`

Build bilgisi ve SHA-256 da artifact olarak eklenmeli.

## 16.4. Workflow sonucu

Derleme başarılıysa GitHub Actions artifact bölümünde APK indirilebilir olmalı. Workflow başarılı değilse kullanıcıya APK oluştu deme. Test ve derleme başarısızlıklarını raporla.

---

# 17. TEST PLANI

Güncelleme sırasında test ekle veya mevcut testleri güncelle.

## USB / ADB testleri

- USB Host desteklenmiyor
- USB Manager yok
- Sıfır cihaz
- Tek cihaz
- Çoklu cihaz
- USB izin verildi
- USB izin reddedildi
- Cihaz çıkarıldı
- Interface bulunamadı
- Bulk IN/OUT eksik
- Kısa transfer
- Timeout
- Bağlantı koptu
- ADB RSA authorization bekleniyor
- ADB bağlantısı reddedildi

## Fastboot testleri

Fake `FastbootTransport` ile gerçek kablo gerektirmeyen testler:

- `INFO`
- `OKAY`
- `FAIL`
- `DATA`
- Hatalı/boş yanıt
- Kısa yanıt
- Timeout
- Download aktarımı
- Boyut sınırı
- İptal
- Disconnect
- Fastboot Bootloader / FastbootD ayrımı

## ROM testleri

- Geçerli Fastboot ROM
- Hatalı arşiv
- Eksik `images/`
- Eksik `android-info.txt`
- Path traversal
- Archive bomb
- Hash uyuşmazlığı
- Bilinmeyen checksum
- Yanlış codename
- Yanlış bölge
- Recovery ROM seçilmiş
- OTA paketi seçilmiş
- Eksik partition imajı
- Bilinmeyen script satırı

## Flash güvenlik testleri

- Her gate başarısız olduğunda düğme kapalı kalmalı.
- `UNKNOWN` zorunlu güvenlik kontrolü PASS olmamalı.
- `WARNING` zorunlu kapıyı geçmemeli.
- `Clean All & Lock` enum/plan/UI içinde artık olmamalı.
- Lock/relock komutu gönderilememeli.
- Kullanıcı veri silme onayı yoksa Clean All engellenmeli.
- Ürün kodu uyuşmazsa engellenmeli.
- Bölge uyuşmazsa engellenmeli.
- Bootloader locked/unknown ise engellenmeli.
- Anti-rollback belirsizliği riskli işlemi engellemeli.
- USB kopması durumunda yeni komut gönderilmemeli.
- Başarılı dosya sonucu yalnızca gerçek bootloader yanıtıyla kaydedilmeli.
- Sahte hız/ilerleme oluşmamalı.

## Servis / AI testleri

- Gerçek ölçüm PASS
- Ölçüm yok UNKNOWN
- İzin yok UNKNOWN/WARNING
- AI servis bağlantısı yok
- Yerel motor fallback
- AI cevabı belirsiz
- Servis gerektiren donanım sorunu
- AI cevabı güvenlik kapısını geçirmeye çalışsa bile reddedilmesi

## CI testleri

- YAML sözdizimi kontrolü
- Workflow manuel çalıştırma
- SDK paket adı doğrulama
- Unit test
- Debug APK derlemesi
- APK artifact oluşturulması
- SHA-256 çıktısı

Fiziksel USB ve gerçek Xiaomi Fastboot testleri ayrı test maddeleri olarak raporlanmalı; fake transport testleri fiziksel test yerine geçmez.

---

# 18. GÜNCELLEME SONRASI DOKÜMANTASYON

Aşağıdaki dokümanları güncelle:

- `README.md`
- `TEST_PLAN.md`
- `FLASH_SAFETY_POLICY.md`
- `THIRD_PARTY_NOTICES.md` (yalnızca yeni bağımlılık eklendiyse)
- `CHANGELOG.md` (yoksa oluştur)
- `.github/workflows/monella.yml`

README içinde:

- MiGoat'ın hangi işlemleri gerçekten yapabildiğini
- Hangi işlemlerin test edildiğini
- Hangi işlemlerin donanımda doğrulanmadığını
- USB Host / OTG kurulum adımlarını
- ADB izin adımlarını
- Fastboot bağlantısını
- ROM analizini
- Flash güvenlik politikalarını
- Debug APK'nın nereden indirileceğini
- Release imzası için gerekli koşulları

açıkça anlat.

---

# 19. SÜRÜM NUMARASI VE GERİYE UYUMLULUK

V3.2 bu güncelleme/prompt paketinin adıdır; Android uygulama sürümüyle otomatik olarak aynı şey değildir.

Mevcut app sürümü `1.1.0`, `versionCode = 2` olduğundan:

- Bir sonraki uygulama release'i için önerilen sürüm `1.2.0`
- Önerilen `versionCode = 3`

Ancak depoda farklı bir release politikası tespit edersen önce mevcut politikayı koru ve raporla. Kullanıcı açıkça uygulamanın adını/sürümünü `3.2.0` yapmak isterse bunu ayrıca uygula. `applicationId` değiştirme; Android güncellemesinde uygulamanın farklı uygulama gibi algılanmasına yol açabilir.

---

# 20. TAMAMLANMA KRİTERLERİ

İş ancak aşağıdakiler gerçekleştiğinde tamamlandı olarak raporlanabilir:

1. Mevcut proje bozulmadan güncellendi.
2. Kotlin/Gradle derlemesi başarılı.
3. Mevcut ve yeni unit testler başarılı.
4. USB Host ve USB izin akışı gerçek Android API'lerine bağlı.
5. Host ve target cihaz profilleri ayrı.
6. Gerçek ADB/Fastboot bilgileri doğru kaynaktan geliyor.
7. AI teşhis sistemi gerçek provider yoksa bunu dürüstçe belirtiyor.
8. Kalibrasyon yazma desteklenmiyorsa otomatik düzeltme iddiası yok.
9. ROM arşiv analizinde güvenlik kontrolleri var.
10. ROM Finder, API varmış gibi davranmıyor; manuel web fallback mevcut.
11. `Clean All & Lock` tamamen kaldırılmış.
12. Gerçek Flash yürütme motoru yoksa Flash düğmesi kapalı.
13. Flash motoru varsa güvenlik kapıları geçilmeden çalışamıyor.
14. İşlem sayfasındaki dosya listesi, terminal ve hız ölçümü gerçek olaylardan besleniyor.
15. Host ve target pil bilgileri karıştırılmıyor.
16. `.github/workflows/monella.yml` doğru SDK paket adıyla debug APK derliyor.
17. GitHub Actions artifact olarak APK ve SHA-256 üretiyor.
18. Fiziksel donanım testi yapılmadıysa raporda `DONANIMDA DOĞRULANMADI` yazıyor.

## 20.1. Son rapor formatı

İş bitince aşağıdaki başlıklarla kısa ama kanıta dayalı rapor hazırla:

- Değiştirilen dosyalar
- Eklenen dosyalar
- Kaldırılan/güvenlik nedeniyle engellenen özellikler
- USB ve Fastboot gerçek durum
- AI / kalibrasyon kapsamı
- ROM Finder kapsamı
- Flash motoru durumu
- Unit test sonucu
- Gradle build sonucu
- GitHub Actions run bağlantısı
- APK artifact bağlantısı
- SHA-256
- Fiziksel cihazda doğrulanmayan konular
- Bilinen kalan sorunlar

**Son kural:** Kaynak kodda yalnızca planı veya UI'ı oluşturduysan `Flash motoru tamamlandı` deme. APK derlemesi oluşmadıysa `APK hazır` deme. Fiziksel Xiaomi donanımında test etmediysen `OTG/Fastboot doğrulandı` deme. Gerçek sonucu olduğu gibi raporla.
