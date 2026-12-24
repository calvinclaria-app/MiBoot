# MiGoat V1.0 — Google AI Studio Master Prompt

> **Proje:** MiGoat — Android OTG Xiaomi Service & Fastboot Utility  
> **Hedef:** Herhangi bir OTG destekli Android telefonu kullanarak Xiaomi / Redmi / POCO cihazlarını teşhis etmek, uyumlu ROM paketlerini analiz etmek ve yalnızca doğrulanmış işlemleri Fastboot üzerinden yürütmek.  
> **Önemli:** Bu dosya bir geliştirme talimatıdır. APK'nın gerçekten çalıştığı, fiziksel cihaz testleri tamamlanmadan iddia edilmeyecektir.

---

## GOOGLE AI STUDIO'YA VERİLECEK ANA TALİMAT

**AI Studio başlangıç ayarı:** Google AI Studio > Build bölümünde platform olarak **Android app / Android** seç. Web app veya React projesi oluşturma. Google AI Studio'nun Android Build akışını kullanarak Kotlin + Jetpack Compose projesi üret; proje dosyalarını, derleme durumunu ve fiziksel cihaz kurulumunu AI Studio'nun sunduğu akışla doğrula. İleri geliştirme gerekirse ZIP olarak dışa aktar veya Android Studio'ya taşı.

Sen kıdemli bir Android sistem mühendisi, Kotlin geliştiricisi, USB Host/OTG protokol mühendisi ve Android firmware uzmanısın. **MiGoat V1.0** adlı gerçek, derlenebilir ve fiziksel cihazda test edilebilir bir Android uygulaması geliştir.

Sadece ekran maketi, sahte buton, simüle edilmiş cihaz algılama veya gerçekte çalışmayan flash fonksiyonu üretme. Her özellik için gerçek uygulama kodu, hata yönetimi ve test yaz. Bir özellik henüz uygulanmadıysa arayüzde açıkça **“Henüz desteklenmiyor”** olarak göster; başarılıymış gibi davranma.

Uygulamayı tek seferde devasa ve test edilmemiş bir kod yığını olarak üretme. Önce proje iskeletini ve derlenebilir temel sürümü oluştur; sonra modülleri aşamalı geliştir. Her aşama sonunda derleme ve test sonuçlarını raporla.

# 1. ÜRÜN VİZYONU VE KAPSAM

MiGoat, bilgisayar bulunmadığında desteklenen Xiaomi / Redmi / POCO cihazlarına OTG üzerinden bağlanabilen, servis odaklı bir Android yardımcı uygulamasıdır.

- **Host cihaz:** USB Host / OTG destekleyen herhangi bir Android telefon.
- **Hedef cihaz:** Xiaomi, Redmi veya POCO.
- **Bağlantı:** USB-C OTG veya cihazla uyumlu USB OTG adaptörü/kablo.
- **Ana protokol:** Fastboot. ADB, yalnızca hedef Android işletim sistemi açıkken ve USB hata ayıklama yetkilendirmesi yapılmışsa kullanılabilir.
- **Flash biçimleri:** Tekil IMG dosyaları ve desteklenen Fastboot ROM arşivleri.
- **Güvenlik ilkesi:** Önce teşhis ve uyumluluk, sonra kullanıcı onayı, en son flash.

MiGoat, Xiaomi'nin özel servis yetkilendirmesini taklit etmez; kilitli bootloader güvenliğini atlatmaz; hesap doğrulamasını, bekleme sürelerini veya üretici yetkilendirmesini aşmaya çalışmaz.

## 1.1 HyperOS 4 hedefi

Kullanıcının hedefi, cihazını **yalnızca kendi modeline, bölgesine ve donanım varyantına uygun resmî HyperOS 4 paketiyle** çalışır hâle getirebilmektir.

- HyperOS 4 tüm Xiaomi cihazları için evrensel değildir. Destek, tam model ve bölge üzerinden belirlenmelidir.
- Resmî OTA, Recovery ROM ve Fastboot ROM birbirinden ayrı paket türleri olarak tanımlanmalıdır.
- Sadece dosya adından uyumluluk kararı verme. Cihazın product/codename bilgisi, bölge/variant, ROM metadata'sı, Android sürümü, partition düzeni ve varsa anti-rollback bilgisi birlikte kontrol edilmelidir.
- HyperOS 4 cihaz listesi ve dağıtım durumu değişebileceğinden sabit ve eksiksiz olduğu iddia edilen bir liste gömme. Resmî Xiaomi kaynaklarına bağlantı ver; kaynağın kontrol edildiği tarihi göster.
- Cihaz HyperOS 4 desteklemiyorsa veya doğru Fastboot paketi doğrulanamıyorsa flash seçeneğini kapat ve resmî OTA / desteklenen en güncel sürüm yolunu öner.
- “HyperOS 4 kesin açılır”, “brick olmaz” veya “her modele uyumlu” gibi garanti ifadeleri kullanma.

# 2. TEKNOLOJİ VE PROJE YAPISI

Tercih edilen teknoloji:

- Kotlin
- Android Studio / Gradle
- Jetpack Compose ile özel tasarlanmış arayüz bileşenleri
- Android USB Host API (`UsbManager`, `UsbDevice`, `UsbInterface`, `UsbEndpoint`, `UsbDeviceConnection`)
- Kotlin Coroutines ve Flow
- Android Storage Access Framework (SAF)
- SHA-256 dosya doğrulaması
- Tar/Gzip arşiv okuma
- JUnit ve Android test altyapısı

Minimum SDK için API 26 başlangıç hedefi kullan; USB host, üretici Android sürümü ve güncel Play/Android gereksinimleriyle uyumluluğu doğrula. Target SDK'yı geliştirme anında Android'in güncel kararlı sürümüne göre seç.

Önerilen modüler klasörleme:

```text
app/
  src/main/java/<package>/
    core/
      model/
      result/
      logging/
      permissions/
    data/
      device/
      rom/
      profiles/
    usb/
      UsbHostManager.kt
      UsbPermissionHandler.kt
      UsbBulkTransport.kt
    fastboot/
      FastbootTransport.kt
      FastbootProtocol.kt
      FastbootResponseParser.kt
      FastbootCommandPolicy.kt
    adb/
      AdbAvailabilityChecker.kt
      AdbConnectionManager.kt
    health/
      DeviceHealthChecker.kt
      AppHealthChecker.kt
      RomHealthChecker.kt
    flash/
      FlashPlanner.kt
      FlashExecutor.kt
      FlashSafetyEngine.kt
      FlashSession.kt
    root/
      RootImageInspector.kt
    diagnostics/
      ModDiagnosticEngine.kt
    ui/
      onboarding/
      navigation/
      dashboard/
      root/
      miflash/
      apphealth/
      romhealth/
      problems/
      bootloader/
      fastbootconsole/
      settings/
    service/
      FlashForegroundService.kt
```

Gerçek paket adı için örnek: `com.goatstudio.migoat`. Paket adını proje başında tanımla ve tüm dosyalarda aynı kullan.

## 2.1 Gerekli paketler / bağımlılıklar

Bağımlılık sürümlerini uydurma veya eski sürümlere sabitleme. Google Maven ve Maven Central üzerinden geliştirme anında erişilebilen **kararlı ve birbiriyle uyumlu** sürümleri seç; sürümleri `gradle/libs.versions.toml` içinde merkezi yönet. Sürüm, lisans ve Android API uyumluluğunu raporla.

Başlangıç bağımlılık listesi:

- Android Gradle Plugin ve Kotlin Android plugin
- Jetpack Compose BOM, Compose UI, Foundation ve Activity Compose
- Lifecycle ViewModel Compose
- Navigation Compose
- Kotlin Coroutines Android
- AndroidX DocumentFile (SAF ile klasör/dosya işlemleri gerekiyorsa)
- Apache Commons Compress (TAR/TGZ okumak için, yalnızca ihtiyaç duyulan modüller)
- JUnit ve AndroidX test bağımlılıkları

Notlar:
- USB Host API Android SDK'nın parçasıdır; sırf USB için rastgele bir üçüncü taraf sürücü paketi indirme.
- İlk sürümde harici `fastboot` executable'ına veya bilinmeyen APK/ZIP dosyalarına bel bağlama. Android USB Host üzerinden kontrollü Fastboot transport geliştir.
- Uygulama açılırken internetten çalıştırılabilir ikili dosya indirme. Paketler derleme sırasında Gradle ile çözülmeli; uygulamanın runtime sırasında bilinmeyen kod yüklemesi yapılmamalı.
- Kullanılan her açık kaynak bileşenin lisansını `THIRD_PARTY_NOTICES.md` içinde belirt.

# 3. TASARIM DİLİ VE NAVİGASYON

**Görsel yön:** iOS tarzı modern Bootstrap kartları ve profesyonel servis paneli. Her yeri standart Material bileşenlerine çevirmek zorunda değilsin. Compose ile özel kartlar, yumuşak köşeler, ince kenarlıklar, dengeli boşluklar ve net tipografi kullan.

- Koyu grafit / antrasit arka plan
- Siyah veya koyu gri kartlar
- Kırmızı vurgu rengi; başarı için yeşil, uyarı için amber, hata için kırmızı
- Gümüş/beyaz metin
- Küçük, anlamlı ikonlar; aşırı animasyon yok
- Telefon ekranında tek elle kullanılabilir düzen
- Erişilebilir kontrast ve okunabilir metin
- Her kategori kendi sayfasına açılmalı; ana sayfada kategori kartları bulunmalı

### Ana menü kategorileri

1. **Root**
2. **Mi Flash Tool**
3. **Uygulama Sağlığı**
4. **ROM Sağlığı**
5. **Sorunlar / Tanılama**
6. **Bootloader**
7. **Fastboot Komut Merkezi**
8. **Yardım ve Ayarlar**

Ana ekranda ayrıca hedef cihaz bağlantı kartı, son kontrol özeti, son işlem ve işlem geçmişi kısayolu göster.

# 4. İLK KURULUM — 3 ADIMLIK TANITIM

İlk açılışta üç ekranlı onboarding göster. Kullanıcı atlayabilsin; izin istenmesi gereken an gelmeden gereksiz izin isteme.

### Adım 1 — MiGoat'a hoş geldin

Başlık: **“Keçi Adam teknolojiyle küllerinden doğuyor.”**

Alt metin / mizah:

“Yaralı gönlümü tamir etmek için mekaniği kavramaya gerek yok sanırdım. Bazen iki kadeh şarap bile beni doğru yola çıkarmaz; önce doğru kabloyu takmak gerekiyormuş.”

Mizah hafif ve kısa olsun. Uygulama güvenlik uyarılarını küçümsemesin.

### Adım 2 — Teknik servis görseli

Bir elektronik cihazı tamir eden, lehim istasyonu ve teknik çalışma masası bulunan profesyonel bir teknisyen/servis görseli kullan. Görselde gerçek marka logosu veya yanıltıcı sertifika bulunmasın. Keçi Adam maskotu varsa sigara/tütün ürünü göstermesin.

### Adım 3 — Bağlantı ve güvenlik

OTG kablosu, host telefon ve hedef Xiaomi cihazı anlatan basit bir çizim göster. Fastboot ve ADB'nin farkını kısa anlat. Kullanıcıya verilerin yedeklenmesi gerektiğini hatırlat.

Kurulum tamamlanınca ana menüyü aç.

# 5. MODÜLLER VE İŞLEVLER

## 5.1 Root sayfası — Magisk / APatch

Amaç: Kullanıcının kendi cihazına ve kendi ROM'una ait boot imajını inceleyip, uygun root yöntemi hakkında kontrollü rehberlik sağlamak.

İşlevler:
- Kullanıcıdan `boot.img`, `init_boot.img` veya ilgili imajı SAF ile seçmesini iste.
- Cihaz modelini, product/codename bilgisini, slot düzenini ve mevcut ROM sürümünü göster.
- İmajın boyutunu ve SHA-256 değerini hesapla.
- Magisk ve APatch yöntemlerini ayrı kartlarda göster.
- Hangi bölümün yamalanması gerektiğini cihaz profili ve ROM yapısı doğrulanmadan tahmin etme.
- Kullanıcıya resmî proje kaynağından Magisk/APatch kurulum belgelerine giden bağlantılar sun.
- Root işlemi için başka cihaza ait hazır patched boot imajı indirme veya önerme.
- Root işlemi V1.0'da henüz güvenli biçimde uygulanamıyorsa yalnızca analiz ve kullanıcıyı resmî rehbere yönlendirme yap; sahte “Patch successful” mesajı verme.
- Root işleminin OTA, Play Integrity, bankacılık uygulamaları, garanti ve güvenlik etkilerini açıkla.

## 5.2 Mi Flash Tool — ana servis paneli

Bu sayfa kullanıcının ana çalışma alanıdır. İçeriği aşamalı kartlar şeklinde göster.

### A. Sağlık kontrolleri

- Host telefon USB Host / OTG destek kontrolü
- OTG bağlantısı ve USB güç/bağlantı durumu
- USB izin durumu
- Hedef cihazın Fastboot görünürlüğü
- Hedef cihaz ADB modundaysa ADB görünürlüğü ve RSA yetkilendirmesi
- Pil seviyesi ve pil tasarrufu durumu
- Yeterli boş depolama alanı
- ROM dosyalarının okunabilirliği

**ADB / Fastboot ayrımı:** Fastboot modundaki cihazda USB debugging açık olmasını şart koşma; USB debugging Android açıkken ADB bağlantısı içindir. Fastboot iletişimi ayrı protokoldür. Host telefondan hedef cihazın USB debugging ayarını her durumda uzaktan açabileceğini iddia etme.

**Pil tasarrufu:** Pil tasarrufu kapatılmasını öner; mümkünse Android'in ilgili ayar sayfasına yönlendir. Normal uygulama olarak sistem pil tasarrufu anahtarını gizlice değiştirmeye çalışma.

### B. Hedef cihaz görünürlüğü

Gerçek cihazdan alınabilen değerleri göster:
- Üretici / product / codename
- Fastboot sürümü
- Bootloader unlocked bilgisi (cihaz yanıt veriyorsa)
- Aktif slot (A/B cihazlarda ve yanıt veriyorsa)
- Maksimum download size
- Fastboot veya FastbootD modu
- USB bağlantı bilgisi

Bilinmeyen alanlarda `UNKNOWN` göster. Modeli tahmin etme.

### C. ROM klasörü seçimi

Kullanıcıya iki seçenek sun:
1. Fastboot ROM `.tgz` / `.tar.gz` arşivi seç.
2. Önceden çıkarılmış Fastboot ROM ana klasörünü SAF ile seç.

“Fastboot.exe klasörü” isteme. MiGoat kendi protokol motorunu içerir; kullanıcı ROM'un bulunduğu arşivi veya klasörü seçer.

ROM manifestini tarayarak aşağıdakileri listele:
- `images/` içeriği
- `flash_all.bat`
- `flash_all_except_storage.bat`
- `flash_all_lock.bat`
- `android-info.txt` veya ilgili metadata
- boot / vendor_boot / init_boot / vbmeta / dtbo / super ve diğer imajlar

Arşiv içindeki `.bat` veya shell script dosyalarını **asla çalıştırma**. Yalnızca güvenli bir parser ile tanınan komutları oku, izin listesine göre yapılandırılmış bir işlem planına dönüştür ve kullanıcıya göster. Tanınmayan komut varsa işlemi durdur.

Her dosya için boyut, okunabilirlik, SHA-256 ve manifest sonucu göster.

- Doğrulanan öğe: yeşil tik
- Uyarı: amber simge
- Hata/eksik dosya: kırmızı simge

Tüm zorunlu kontroller tamamlanmadan Flash düğmesini etkinleştirme.

### D. Flash seçenekleri

**Clean All:** Kullanıcı verilerini sileceğini net biçimde bildir. Yalnızca exact device profile, doğru ROM, uygun bölüm haritası ve başarılı tüm ön kontroller sonrası aç.

**Clean All & Lock:** V1.0'da varsayılan olarak devre dışı bırak. Arayüzde açıklama kartı bulunabilir ancak işlem butonu kilitli olsun. Bootloader'ı yeniden kilitleme yalnızca tam olarak eşleşen resmî ROM, doğru bölge/variant ve tamamen stok bölüm durumu için üretici belgeleriyle doğrulanmış cihaz profili bulunduğunda gelecekte ayrı bir sürümde değerlendirilebilir. Custom ROM, root, yamalı boot/vbmeta veya bölge uyuşmazlığı varsa kesinlikle kilitleme önerme.

**Flash öncesi onay:**
- Hedef model/codename
- ROM sürümü/bölgesi
- Dosya manifesti
- Değiştirilecek bölümler
- Veri silme durumu
- Bilinen riskler
- İşlemi iptal et butonu

### E. Canlı flash takip paneli

- Gerçek aşama adı
- Gönderilen/alınan byte miktarı
- Gerçek ilerleme yüzdesi; protokol ilerleme bilgisi yoksa “aşama sürüyor” yaz, sahte yüzde üretme
- İşlem günlüğü
- Son Fastboot yanıtı
- Hata kodu ve çözüm önerisi
- USB bağlantısı koptuğunda durumu güvenli biçimde sonlandırma

Flash işlemi sırasında ekran kapanması/işletim sistemi kısıtları için foreground service ve kalıcı bildirim yaklaşımını incele. USB bağlantısı kaybolursa işlemi başarı olarak işaretleme ve otomatik olarak başka bölüm yazmaya devam etme.

## 5.3 Uygulama Sağlığı

Kartlar:
- Geliştirici seçenekleri rehberi
- USB hata ayıklama durumu (yalnızca okunabilir/tespit edilebilir kapsamda)
- OTG/USB Host algılama
- USB izin durumu
- Pil tasarrufu ve pil optimizasyonu rehberi
- Pil seviyesi
- Boş depolama alanı
- MiGoat sürümü ve bileşen sağlık testi

Uygulama, Android'in güvenlik modeli nedeniyle erişemediği bir ayarı açıkmış gibi göstermesin. Kullanıcıyı ilgili Android ayar ekranına yönlendir.

## 5.4 ROM Sağlığı

Seçilen ROM için canlı tarama:
- Arşiv açılabiliyor mu?
- Gerekli metadata mevcut mu?
- Beklenen `images` klasörü mevcut mu?
- Temel imajlar eksik mi?
- Dosya boyutları mantıklı aralıkta mı?
- Dosyalar okunabiliyor mu?
- SHA-256 manifesti var mı veya kullanıcı tarafından sağlandı mı?
- Codename / bölge / cihaz varyantı eşleşiyor mu?
- Paket Recovery ROM mu, Fastboot ROM mu, OTA mı?
- Android/HyperOS sürüm bilgisi çıkarılabiliyor mu?
- Mevcut bölüm yapısıyla bariz uyumsuzluk var mı?

SHA-256 bütünlüğü tek başına ROM'un resmî veya doğru olduğunu kanıtlamaz. Hash ancak güvenilir resmî/sağlayıcı kaynak değeriyle karşılaştırılabiliyorsa doğrulanmış sayılır.

Sonuçları **Uygun**, **Koşullu**, **Uygun Değil** olarak göster. “Uygun” sonucu, yalnızca eldeki doğrulanabilen kontrolleri ifade etsin; risksiz olma garantisi değildir.

## 5.5 Sorunlar / Tanılama

Kullanıcının verdiği metinler, loglar ve cihazdan izinli biçimde okunabilen bilgilerle tanılama yap.

Özel tanılama örneği: Kullanıcı sisteminde `Wofmixim.c10` ibaresinin bulunduğunu söylüyor.
- Bu ifadeyi bilinen bir Xiaomi sistem bileşeniymiş gibi varsayma.
- Tek başına isimden zararlı/bozuk/yama olduğu sonucunu çıkarma.
- Kullanıcıdan ilgili ekran görüntüsü, tam log satırı, dosya yolu veya paket adı isteyebilen bir tanı akışı oluştur.
- `getprop`, OTA logları, paket listeleri veya kullanıcı tarafından seçilmiş log dosyaları gibi erişilebilir kaynakları yalnızca izinli ve salt-okunur biçimde incele.
- Bulguyu “doğrulandı / olası / bilinmiyor” olarak etiketle.
- Güncelleme öncesi yedek, resmî ROM'a dönüş ihtimali, doğru bölge paketi ve bootloader durumu için adım adım rehber göster.
- Bilinmeyen dosyaları otomatik silme, sistem bölümüne dokunma veya OTA'yı zorla başlatma.

Tanılama modülü, sorunun nedenini kesin olarak bilmiyorsa bunu açıkça söylemeli ve güvenilir sonraki adımı önermelidir.

## 5.6 Bootloader sayfası — yalnızca resmî yol

- Mevcut bootloader durumunu yalnızca cihazdan gelen doğrulanmış yanıtla göster.
- Kilitli cihaz için Xiaomi'nin güncel resmî başvuru sürecini anlat.
- HyperOS kullanan uygun cihazlarda Xiaomi Community üzerinden başvuru/izin süreci gerektiğini belirt.
- Hesap eşleştirme, bekleme süresi ve uygunluk kuralları Xiaomi tarafından değiştirilebilir; uygulama bu bilgileri sabit kodlamak yerine resmî Xiaomi sayfasına yönlendirmeli ve erişim tarihini göstermelidir.
- Kullanıcının Xiaomi hesabı parolasını veya doğrulama kodunu MiGoat içinde isteme/toplama.
- MiGoat hesabı eşleştirme, izin verme, sunucu kontrolünü taklit etme veya kilit açma kısıtlarını aşma işlevi sağlamaz.
- Kullanıcı resmî izni ve gerekli şartları tamamladıktan sonra Xiaomi'nin resmî aracına/akışına yönlendir. MiGoat üzerinden yalnızca üreticinin desteklediği belgelenmiş komut/akış varsa kullanılabilir.
- Kilit açmanın veri silme riski olduğu uyarısını göster.

## 5.7 Fastboot Komut Merkezi — Bugjaeger tarzı

- Komut geçmişi ve favoriler
- Salt-okunur cihaz değişkenleri için hazır komut kısayolları
- Ham yanıtı gösteren terminal görünümü
- Komut öncesi açıklama ve etki sınıfı
- Sadece güvenli/izinli komutları sunan allowlist
- Destructive komutları varsayılan olarak gizle veya engelle
- Kullanıcı komutunu çalıştırmadan önce hedef cihazın bağlı olduğunu ve protokol modunu doğrula
- Fastboot ve ADB komutlarını ayrı sekmelerde tut

V1.0'da okuma komutları önceliklidir. Flash/erase/lock gibi komutlar yalnızca Flash Safety Engine tarafından hazırlanmış, doğrulanmış işlem planından çağrılabilir; serbest terminalden koruma kontrollerini atlayamaz.

# 6. FASTBOOT / USB TEKNİK GEREKSİNİMLERİ

Android USB Host üzerinden gerçek USB cihaz bağlantısı kur.

- USB device enumerate et.
- Interface ve bulk IN/OUT endpoint'lerini belirle.
- Android USB izin akışını uygula.
- Transfer timeout, partial read/write, tekrar deneme, iptal ve bağlantı kesilmesini yönet.
- Fastboot yanıt tiplerini (OKAY, FAIL, DATA, INFO ve cihazın kullandığı ilgili metin yanıtları) doğru ayrıştır.
- `getvar` yanıtlarında `OKAY` ve cihazın gerçek değerlerini doğru parse et.
- Download aşamalarında cihazın `DATA` yanıtına göre kabul edilen boyutu kontrol et.
- Büyük dosyaları belleğe tamamen yükleme; SAF InputStream üzerinden kontrollü bloklar hâlinde oku.
- USB transfer boyutlarını cihazın bildirdiği sınıra ve protokol beklentilerine göre ayarla.
- Fastboot bootloader ve FastbootD modlarını ayırt et.
- Cihaz desteklemediği komutta FAIL döndürürse bunu açıkça göster.
- Fastboot protokolü komut seti cihaz ve bootloader tarafından sınırlandırılabilir; her komutun her cihazda çalışacağını iddia etme.

Önemli: Standart Android uygulaması Windows sürücüsü gibi sistem çapında USB sürücüsü kurmaz. MiGoat, Android USB Host API ile kendi uygulama kapsamındaki bağlantıyı yönetir.

# 7. GÜVENLİK MOTORU — FLASH KAPILARI

Aşağıdaki kontrollerden biri başarısızsa flash işlemi başlamamalıdır:

1. USB bağlantısı kararlı ve hedef cihaz doğru modda.
2. Hedef product/codename net olarak okunmuş.
3. Kullanıcının seçtiği ROM'un cihaz/variant/bölge eşleşmesi doğrulanmış.
4. Arşiv okunabilir ve gerekli dosyalar mevcut.
5. Dosya hash hesapları tamamlanmış; bilinen hash değeri varsa karşılaştırılmış.
6. Partition planı o cihaz için doğrulanmış profile dayanıyor.
7. Anti-rollback bilgisi varsa kontrol edilmiş; bilinmiyorsa risk açıkça belirtilmiş ve ilgili işlem engellenmiş/koşullu bırakılmış.
8. Veri silinmesi ve işlem kapsamı kullanıcıya açıklanmış.
9. Son kullanıcı onayı alınmış.
10. Cihazın güç ve depolama koşulları yeterli.

Ek korumalar:
- `clean all` işleminden önce veri silme onayı iste.
- `clean all and lock` V1.0'da devre dışı olsun.
- Yanlış bölge/variant ROM'u reddet.
- Bilinmeyen partition'a yazma.
- Bootloader kilitlemeyi hiçbir zaman otomatik yapma.
- EDL veya yetkili servis gerektiren işlemleri taklit etme.
- Güvenlik/anti-rollback kontrollerini atlatma.
- USB bağlantısı koparsa kalan işlemleri körlemesine sürdürme.
- Başarısız komut sonrasında işlemin cihaz üzerindeki olası durumunu raporla; “her şey geri alındı” deme.

# 8. HATA YÖNETİMİ VE KULLANICI DİLİ

Desteklenecek hata durumları:
- OTG desteklenmiyor
- USB cihaz bulunamadı
- USB izni reddedildi
- Yanlış USB interface/endpoint
- Fastboot cihazı görünmüyor
- ADB yetkilendirmesi bekleniyor
- Cihaz FastbootD yerine bootloader Fastboot'ta (veya tersi)
- ROM arşivi bozuk/eksik
- Yanlış codename/bölge
- Dosya hash uyuşmazlığı
- Yetersiz depolama/pil
- Desteklenmeyen partition
- Anti-rollback bilgisi doğrulanamıyor
- Flash sırasında USB bağlantısı kesildi
- Fastboot FAIL yanıtı

Hata mesajı üç parçalı olsun: **Ne oldu? / Neden olabilir? / Güvenli sonraki adım ne?**

# 9. TEST PLANI VE V1.0 KABUL KRİTERLERİ

Önce simüle edilmiş USB transport ile birim testleri yaz; simülasyonu gerçek cihaz bağlantısı gibi gösterme. Ardından gerçek OTG host telefon ve hedef Xiaomi cihazla fiziksel test yap.

### V1.0 kabul kriterleri

- [ ] Proje Gradle ile temiz derleniyor.
- [ ] APK gerçek Android cihaza kuruluyor.
- [ ] İlk kurulum üç ekranlı ve atlanabilir.
- [ ] Menü/kategori ekranları çalışıyor.
- [ ] Host OTG desteği ve USB izni doğru kontrol ediliyor.
- [ ] Gerçek Fastboot cihazı USB üzerinden algılanıyor.
- [ ] Gerçek product/codename ve erişilebilir getvar alanları gösteriliyor.
- [ ] ADB ve Fastboot durumları birbirinden ayrılıyor.
- [ ] ROM arşivi seçilip güvenli biçimde analiz ediliyor.
- [ ] Dosya hash hesapları doğru.
- [ ] Yanlış ROM/cihaz eşleşmesinde flash devre dışı.
- [ ] Flash planı kullanıcıya tüm detaylarıyla gösteriliyor.
- [ ] Desteklenen test cihazında tekil IMG flash gerçek donanımda test edilmiş.
- [ ] Tam ROM flash özelliği desteklenen en az bir cihaz profiliyle doğrulanmadan “tamamlandı” olarak işaretlenmiyor.
- [ ] İşlem günlüğü ve hata raporu gerçek durumu yansıtıyor.

Test edilmemiş özellikler için “Fiziksel cihazda test edilmedi” etiketi göster.

# 10. ÇIKTI OLARAK ÜRETİLECEK DOSYALAR

Aşağıdaki dosyaları oluştur:

1. Tam Android Studio / Gradle proje yapısı
2. Kotlin kaynak kodları
3. `AndroidManifest.xml`
4. `gradle/libs.versions.toml`
5. `README.md` (kurulum, derleme, OTG test adımları)
6. `THIRD_PARTY_NOTICES.md` (bağımlılık ve lisanslar)
7. `DEVICE_PROFILE_TEMPLATE.json` (cihaz profili şablonu; varsayılan değerleri doğrulanmış gibi doldurma)
8. `FLASH_SAFETY_POLICY.md`
9. `TEST_PLAN.md`
10. Debug APK üretmek için Gradle yapılandırması

Mümkünse projeyi ZIP olarak dışa aktar. APK oluşturulabiliyorsa derle; oluşturulamıyorsa gerçek hata mesajını ve eksik araçları yaz. Derlenmemiş APK'yı hazırmış gibi sunma.

# 11. KAYNAK VE BELGE KURALI

Resmî ve birincil kaynakları kullan:

- Android USB Host: https://developer.android.com/develop/connectivity/usb/host
- Android USB bağlantı rehberi: https://developer.android.com/develop/connectivity/usb
- Xiaomi HyperOS 4: https://www.mi.com/global/hyperos/
- Xiaomi Türkiye Bootloader güvenlik/uygunluk bilgisi: https://www.mi.com/tr/support/faq/details/KA-773778/
- Xiaomi Bootloader FAQ: https://www.mi.com/global/support/faq/details/KA-07238/
- Magisk resmî kaynak: https://github.com/topjohnwu/Magisk
- APatch resmî kaynak: https://github.com/bmax121/APatch
- Bugjaeger referans uygulaması (yalnızca özellik/UX referansı; kodunu kopyalama): https://play.google.com/store/apps/details?id=eu.sisik.hackendebug

Kaynakların güncel sürümlerini doğrula. Web'den bulunan rastgele ROM, boot imajı, unlock aracı veya APK'yı uygulama içine gömme. ROM indirme özelliği gelecekte eklenirse yalnızca resmî/doğrulanmış kaynakları kullan ve indirme öncesi model/bölge uyumluluğu kontrol et.

# 12. İLK GELİŞTİRME GÖREVİ

Şimdi doğrudan bütün flash motorunu yazmaya çalışma. İlk yanıtında:

1. Proje mimarisini ve paket listesini doğrula.
2. Oluşturacağın dosya ağacını göster.
3. İlk aşamada gerçekten derlenebilir Android projesini, onboarding'i, ana menüyü, USB OTG algılama ekranını ve USB izin akışını oluştur.
4. Fastboot protokol motorunu henüz gerçek cihazda test edilmeden çalışıyor diye işaretleme.
5. Gradle derlemesini çalıştır ve hata varsa düzelt.
6. Sonuçta oluşturulan dosyaları, derleme komutunu, test sonuçlarını ve henüz tamamlanmamış özellikleri açıkça raporla.

**Ürün ilkesi:** MiGoat'ın amacı tek tıkla düşünmeden flash atmak değil; kullanıcının bilgisayar olmadan da cihazının durumunu anlayabilmesi, doğru ROM'u seçebilmesi ve yalnızca doğrulanmış işlemleri güvenli biçimde gerçekleştirebilmesidir.
