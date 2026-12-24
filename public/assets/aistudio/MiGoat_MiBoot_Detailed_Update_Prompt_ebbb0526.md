# MiGoat / MiBoot — Mevcut Depo Üzerinden Kapsamlı Güncelleme Talimatı

## ROLÜN
Kıdemli Android/Kotlin mühendisi, USB Host ve Fastboot protokol geliştiricisi, Android güvenlik mühendisi ve CI/CD sorumlusu gibi çalış. Bu görev yeni bir uygulama iskeleti üretmek değil; mevcut GitHub deposunu inceleyip çalışan kodu koruyarak gerçek, derlenebilir ve test edilebilir biçimde geliştirmektir.

## 0. EN ÖNEMLİ KURAL — BOŞ PROJE ÜRETME

Kaynak depo: https://github.com/calvinclaria-app/MiBoot

- Bu depo mevcut projenin tek doğruluk kaynağıdır. Önce çalışma alanındaki tüm dosyaları, modülleri, Gradle yapılandırmasını, kaynak kodlarını, testleri, README'yi ve güvenlik belgelerini incele.
- Depo çalışma alanına aktarılmamışsa yeni/boş proje oluşturma. Önce mevcut GitHub deposunu çalışma alanına içe aktar veya kullanıcıdan depoyu mevcut proje olarak açmasını iste. Erişemediğin dosyaları varmış gibi kabul etme.
- `MainActivity.kt`, `MiGoatViewModel.kt`, `MiGoatNavigation.kt`, ekranlar, USB/Fastboot sınıfları, ROM analiz araçları, testler ve mevcut tema korunmalıdır. Çalışan özellikleri silip yerlerine maket, demo, sahte ekran veya placeholder koyma.
- Mevcut paket adını (`applicationId`), namespace'i, sürüm/keystore yapılandırmasını ve AI Studio tarafından oluşturulmuş imzalama ayarlarını gerekçe olmadan değiştirme.
- Mevcut Kotlin/Gradle/AGP/Compose sürümlerini ilk adımda yükseltme. Önce mevcut sürümlerle derlemeyi dene; yükseltme gerekiyorsa sebebini, uyumlu sürüm matrisini ve etkilediği dosyaları açıkla.
- Dosyaları topluca yeniden yazma. Önce incele, sonra küçük ve kontrollü değişikliklerle ilerle.
- Her aşamada gerçek dosyaları düzenle; yalnızca yapılacaklar listesi veya görsel prototip teslim etme.
- Hiçbir özelliği çalışıyormuş gibi gösterme. Gerçek donanımda test edilmemiş işlevleri açıkça `Donanımda doğrulanmadı` olarak etiketle.

## 1. PROJENİN AMACI

MiGoat, herhangi bir USB Host/OTG destekli Android telefonun ana cihaz (host) olarak kullanılabildiği, Xiaomi/Redmi/POCO hedef cihazlarını USB üzerinden teşhis eden, Fastboot ROM arşivlerini inceleyen ve yalnızca doğrulanmış cihaz/ROM/partition kombinasyonlarında kontrollü flash planı sunan yerel Android servis uygulamasıdır.

İlk gerçek hedef cihaz profili:
- Pazarlama adı: Redmi Note 14 Pro 4G
- Kullanıcı tarafından bildirilen codename: `obsidian`
- Bölge/sürüm ailesi: Global / `WOFMIXM`
- Mevcut yazılım örneği: `3.0.305.0.WOFMIXM.C10`
- Android: 16
- Bootloader: açık
- Root: yok; Magisk/APatch kurulu değil

Bu profil yalnızca başlangıç profili/veri noktasıdır. Fastboot üzerinden gerçek `getvar:product` sonucu `obsidian` ile eşleşmeden ve uygun resmî ROM/partition profili ayrıca doğrulanmadan `verified=true` yapma ve flash işlemini açma.

## 2. TASARIM VE KULLANICI DENEYİMİ

Mevcut MiGoat görsel kimliğini koru ve iyileştir:
- Koyu grafit/siyah arka plan, bordo/kırmızı vurgu, gümüş metin.
- Modern iOS/Bootstrap benzeri yuvarlatılmış kartlar, net durum rozetleri ve sade kategoriler.
- Gereksiz Material görünümüne zorlamadan mevcut Jetpack Compose tasarım sistemini kullan.
- Türkçe arayüz; erişilebilir metinler, küçük ekranlara uyum, yatay kaydırma ve okunabilir hata mesajları.
- Üç adımlı ilk kurulum/tanıtım ekranı ve kalıcı tamamlandı tercihi korunmalı.

Ana menü kategorileri:
1. Ana Panel / Cihaz Durumu
2. Root Araçları
3. Mi Flash Tool
4. Uygulama Sağlığı
5. ROM Sağlığı
6. Sorunlar / C10 Tanılama
7. Bootloader Rehberi
8. Fastboot Komut Merkezi
9. İşlem Geçmişi
10. Ayarlar / Hakkında

## 3. AYARLAR — AÇIK KAYNAK BAĞLANTISI

Ayarlar ekranına `Açık Kaynak Kod` adlı görünür bir satır/kart ekle.
- Gösterilecek adres: `https://github.com/calvinclaria-app/MiBoot`
- Tıklandığında Android `Intent.ACTION_VIEW` ile varsayılan tarayıcıda aç.
- URL sabit ve açıkça görünür olsun; panoya kopyalama seçeneği de eklenebilir.
- İnternet yoksa uygulama çökmesin; anlaşılır hata göster.
- Hakkında bölümünde uygulama adı `MiGoat`, sürüm adı/sürüm kodu ve açık kaynak depo adresi yer alsın.
- Depoda mevcut LICENSE dosyası yoksa lisans türü uydurma veya uygulamayı kendiliğinden belirli bir lisansla etiketleme. Kullanıcıya lisans seçimi gerektiğini bildir.

## 4. PAKETLER, BAĞIMLILIKLAR VE “SÜRÜCÜLER” — ZORUNLU UYGULAMA KURALI

Kullanıcı boş proje istemiyor; gereken çalışma zamanı bağımlılıklarının uygulamayla birlikte paketlenmesini istiyor.

Önce teknik ayrımı doğru uygula:
- Android OTG için Windows'taki gibi `.sys` Fastboot sürücüsü yüklenmez. Android USB Host API ve cihazın Android/Linux USB çekirdeği kullanılır.
- MiGoat'ın USB/Fastboot iletişim kodu uygulama içinde bulunmalı; her açılışta internetten sürücü indirme zorunluluğu olmamalı.
- Mevcut `UsbHostManager`, `UsbPermissionHandler` ve `UsbBulkTransport` sınıflarını koru ve gerçek Android USB Host API kullanmaya devam et.
- Fastboot için gerekli protokol/USB taşıma katmanı uygulamanın içine derlenmeli. Kullanılan `.aar`, `.jar` ve JNI `.so` bağımlılıkları Gradle üzerinden build sırasında çözülmeli ve ilgili runtime kütüphaneleri APK/AAB içine otomatik paketlenmeli.
- Kullanılmayan bağımlılık ekleme. Sadece gerçekten gereken kütüphaneleri ekle; sürümleri `gradle/libs.versions.toml` içinde merkezi yönet ve mümkünse dependency locking/checksum doğrulaması kullan.
- Uygulama ilk açıldığında sürücü/kütüphane indirmek için ağ bağlantısı istemesin. Temel USB/Fastboot teşhis işlevleri çevrimdışı çalışabilsin.
- Android'in sistem USB sürücüsünü veya kernel modülünü APK içine gömüp kurabileceğini iddia etme. Üreticiye özel kernel sürücüsü gerekiyorsa bunun APK ile kurulamayacağını ve cihaz/ROM desteği gerektiğini açıkla.
- Windows Xiaomi USB driver paketlerini APK'ya ekleme; bunlar Android'de kullanılamaz.
- ADB/Fastboot Platform Tools ikili dosyalarını yalnızca gerçekten kullanılıyorsa, Android ABI uyumlu, güvenilir kaynaklı ve lisans/NOTICE koşulları doğrulanmışsa paketle. Windows/Linux `fastboot.exe` veya `adb.exe` dosyalarını Android APK'sına koyma.
- Mevcut Fastboot protokolü zaten Kotlin/USB Host ile uygulanıyorsa ikinci bir gereksiz fastboot motoru veya çakışan USB sürücüsü ekleme.
- Tüm üçüncü taraf bağımlılıkların lisanslarını `THIRD_PARTY_NOTICES.md` içinde güncelle. Lisansı belirsiz paketleri ekleme.
- Runtime'da indirilen eklenti/driver APK, bilinmeyen `.so` veya uzaktan çalıştırılabilir script kullanma.
- APK içinde gerçek paketlenmiş bağımlılıkları doğrulamak için Gradle dependency report ve APK Analyzer çıktısı üret.

## 5. USB OTG VE FASTBOOT MOTORU

Mevcut USB Host implementasyonunu gözden geçir ve tamamla:
- USB host özelliğini algıla; cihaz desteklemiyorsa açıkça bildir.
- Bağlantı takma/çıkarma olaylarını ve USB izin akışını yönet.
- USB arayüzü ve Bulk IN/OUT uç noktalarını doğru sınıflandır.
- Arayüzü claim/release et; bağlantı ve iptal durumlarında kaynakları kapat.
- Kısmi transfer, timeout, sıfır bayt transferi ve USB kopmasını doğru yönet.
- Fastboot bootloader ile FastbootD'yi ayrı durumlar olarak göster; sadece gerçekten sorgulanabilen bilgiyi yaz.
- `getvar:product`, `getvar:unlocked`, `getvar:current-slot`, `getvar:max-download-size`, `getvar:version-bootloader`, `getvar:is-userspace` ve `getvar:anti` sorgularını ayrı sonuçlar olarak kaydet.
- `UNKNOWN` olan verileri tahmin etme.
- ADB RSA/ADB protokolü mevcut değilse `ADB destekleniyor` deme. ADB bölümünü dürüstçe `henüz desteklenmiyor` olarak göster.
- Komut terminalinde serbest yıkıcı komut çalıştırmayı engelle; mevcut `FastbootCommandPolicy` kuralını koru.
- Protokol için fake transport birim testleri kalabilir ama bunları fiziksel cihaz testi gibi sunma.

## 6. Mİ FLASH TOOL / ROM YÖNETİMİ

Kullanıcı akışı:
1. Ana telefon/host sağlık kontrolleri.
2. USB OTG hedef cihaz tarama ve izin.
3. Fastboot modunun ve cihaz görünürlüğünün doğrulanması.
4. Kullanıcıdan Fastboot ROM klasörünün SAF ile seçilmesi.
5. Dosya listesi ve ROM analizi.
6. Codename, varyant, bölge, Android/HyperOS sürümü, partition yapısı, SHA-256 ve anti-rollback kontrolü.
7. Yeşil onay yalnızca ilgili kontrol gerçekten başarılıysa gösterilsin.
8. Flash planı: yazılacak partition, dosya adı, boyut, hash, mod ve veri kaybı riski.
9. Son kullanıcı onayı.
10. Canlı ilerleme, gerçek cihaz yanıtları, log kaydı ve net tamamlandı/başarısız sonucu.

ROM arşivi desteği:
- `.tgz`, `.tar.gz`, `.tar` akışlı biçimde incelensin.
- Büyük imaj dosyaları RAM'e bütünüyle yüklenmesin; streaming kullan.
- `.bat` ve `.sh` dosyaları asla çalıştırılmasın. Yalnızca güvenli parser ile komutlar tanınan allowlist kuralları üzerinden analiz edilsin.
- Bilinmeyen komut veya beklenmeyen partition görüldüğünde otomatik işlem planını bloke et.
- ZIP slip/path traversal, symlink, aşırı açılma oranı, arşiv bombası ve yetersiz depolama kontrolleri yap.
- Manifest yoksa dosyayı doğrulanmış resmî ROM ilan etme. Hash hesaplamak dosyanın orijinal olduğunu tek başına kanıtlamaz.

Flash seçenekleri:
- `Clean All`: yalnızca cihaz profili ve ROM doğrulaması geçerse; veri silineceği açıkça gösterilerek.
- `Clean All & Lock`: varsayılan olarak devre dışı kalsın. C10/yamalı sistem, custom/patch'li imaj, bölge/ROM uyuşmazlığı, doğrulanmamış profil veya bilinmeyen bootloader durumu varsa kesinlikle açılmasın. Xiaomi yetkilendirme/bekleme/EDL mekanizmalarını atlatma.
- Dinamik partition işlemleri FastbootD gerektiriyorsa doğru moda geçişi planla; cihaz desteği doğrulanmıyorsa dur.
- A/B slot, recovery, super, vbmeta, boot, init_boot, vendor_boot, dtbo ve benzeri bölümlerde cihaz profili olmadan tahminde bulunma.
- USB kesilirse başarı yazma, komut dizisini sürdürme veya bağlantı kopmuşken yeniden deneme döngüsüne girme. İşlemi başarısız/yarım kaldı olarak logla ve kurtarma rehberi göster.

## 7. ROOT ARAÇLARI

- Magisk/APatch için kullanıcı seçimiyle boot/init_boot imajı incelemesi sun.
- Dosya boyutu, SHA-256, Android boot image magic/header ve dosya bütünlüğü kontrolü yap.
- Cihazın aktif slotu ve doğru kaynak ROM bilgisi bilinmiyorsa patch/flash işlemini açma.
- Uygulama kendi kendine root elde etmeye çalışmasın; bootloader açma veya Xiaomi yetkilendirmesini atlatmasın.
- Resmî Magisk/APatch kaynaklarına bağlantı ver; paketleri yalnızca resmî ve lisansı uygun kaynaklardan al.
- Kullanıcıda root olmadığı mevcut profil bilgisi olarak gösterilsin; bu durum hata değildir.

## 8. UYGULAMA SAĞLIĞI VE ROM SAĞLIĞI

Uygulama/host sağlığı:
- USB Host desteği
- USB bağlı mı / izin var mı
- Host pil seviyesi ve şarj durumu
- Depolama boş alanı
- İşlem sırasında ekran/uygulama yaşam döngüsü ve iptal durumu
- Pil optimizasyonu/arka plan kısıtlamaları hakkında rehber
- Geliştirici seçenekleri/USB hata ayıklama durumunu uygulamanın erişebildiği ölçüde göster
- OTG anahtarı tüm telefonlarda programatik kontrol edilemez; gerçek durum okunamıyorsa kullanıcıya cihaz ayarından açması gerektiğini söyle.
- Uygulama, pil tasarrufunu kendiliğinden kapatamaz; gerekiyorsa kullanıcıyı sistem ayarına yönlendir.

ROM sağlığı:
- Seçilen klasörün beklenen Fastboot ROM yapısını kontrol et.
- Dosyaların okunabilirliği, sıfır bayt/eksik dosya, hash, codename, bölge ve imaj manifesti kontrolleri.
- Gerçek doğrulama kaynağı bulunmayan alanlarda `Bilinmiyor` kullan.
- Canlı sonuçları Yeşil/Uyarı/Kırmızı olarak göster; kırmızı kontrol varken flash düğmesini devre dışı bırak.

## 9. WOFMIXM.C10 SORUN TANILAMA

`WOFMIXM.C10` ifadesini otomatik olarak bozuk ROM veya zararlı mod kanıtı sayma.
- Mevcut sürüm metnini ve Fastboot/OTA loglarını kullanıcı izniyle salt okunur analiz et.
- Bootloader açık, root yok ve kullanıcı tarafından bildirilen C10 sürümü durumunu dikkate al.
- C10 için bilinen/kanıtlanmış bilgi yoksa kesin kök neden uydurma.
- OTA öncesi resmî imaj, sürüm, bölge, slot ve bölüm bütünlüğü kontrol listesi sun.
- Güncelleme başarısızlığı için veri silmeyen teşhis adımlarını öncele.
- HyperOS 4 desteğini yalnızca tam model, bölge ve resmî dağıtım/ROM kaynağı ile doğrula; evrensel tek tuş vaadi verme.

## 10. BOOTLOADER REHBERİ

- Resmî Xiaomi Community/üretici süreçlerine yönlendir.
- Xiaomi hesabı şifresi, doğrulama kodu, token veya özel hesap verisi toplama.
- Sahte hesap eşleştirme, bekleme süresi atlatma, EDL yetkilendirme atlatma veya kilit açma açığı kullanma.
- Kilitli cihazın bootloader'ını uygulama içinden izinsiz açmaya çalışma.
- Kullanıcıya üretici resmi uygulaması ve yönergeleri gerektiğini açıkça belirt.

## 11. GITHUB ACTIONS / APK DERLEME

Mevcut projeye `.github/workflows/android-ci.yml` ekle veya varsa mevcut workflow'u onar.

Workflow şunları yapmalı:
1. `actions/checkout` ile mevcut depoyu al.
2. Projenin Gradle Wrapper'ının istediği JDK sürümünü kullan; mevcut yapılandırmayı doğrulamadan JDK/Gradle sürümünü rastgele değiştirme.
3. Android SDK'yı hazırla ve gerekli SDK platform/build-tools paketlerini kur.
4. Gradle Wrapper doğrulaması yap.
5. `./gradlew --no-daemon testDebugUnitTest` çalıştır.
6. `./gradlew --no-daemon assembleDebug` çalıştır.
7. APK'yı `app/build/outputs/apk/debug/*.apk` konumundan Actions artifact olarak yükle.
8. Test raporlarını hata olsa da artifact olarak yükle.
9. Cache kullan ama hatalı/eskimiş cache yüzünden derlemeyi sessizce geçme.
10. Workflow başarısızsa başarı rozeti veya sahte APK üretme.

Release APK imzası için keystore ve şifreleri repoya yazma. Yalnızca GitHub Actions Secrets üzerinden, mevcut AI Studio signing ayarlarını bozmadan yapılandır. Secrets yoksa debug APK'yı üret ve release imzasının neden hazır olmadığını açıkla.

## 12. TESTLER VE KALİTE KAPILARI

Mevcut birim testlerini koru ve eksikleri ekle:
- Fastboot paket/yanıt ayrıştırma: `OKAY`, `FAIL`, `DATA`, `INFO`, `TEXT`
- Kısmi USB okuma/yazma ve timeout
- USB bağlantısı kopması
- ROM arşiv parser ve path traversal
- SHA-256 doğrulaması
- FlashSafetyEngine tüm kapıları
- Codename/bölge/partition uyuşmazlığı
- Clean All & Lock engelleri
- Root image header analizi
- Ayarlar açık kaynak bağlantısı

Gerçek cihaz testleri için ayrıca manuel kabul listesi oluştur. Fake transport testleri geçse bile fiziksel USB/Fastboot testlerinin tamamlandığını iddia etme.

## 13. TESLİM EDİLECEKLER

- Mevcut depoda güncellenmiş gerçek Kotlin/Compose kodu.
- Gerekli Gradle dependency/version catalog güncellemeleri.
- AndroidManifest/USB izin ve feature yapılandırması.
- `.github/workflows/android-ci.yml`.
- Güncellenmiş README ve `THIRD_PARTY_NOTICES.md`.
- ROM/flash güvenlik politikası ve cihaz profili belgeleri.
- Başarılı derleme varsa Debug APK artifact'i.
- Test raporları ve bilinen eksikler listesi.
- Değişen dosyaların özeti ve her özelliğin durumu: `Uygulandı`, `Birim testli`, `Fiziksel cihazda doğrulandı`, `Henüz desteklenmiyor`.

## 14. SON TALİMAT

Önce depoyu tara ve mevcut özellik envanterini çıkar. Sonra gerçek derleme/test çalıştır. Derleme hatalarını çöz. Ardından modülleri küçük partiler halinde tamamla. Hiçbir aşamada boş proje, sadece tasarım, sahte cihaz, sahte Fastboot yanıtı, çalışmayan buton veya gerçekte bulunmayan sürücü üretme.

Öncelik sırası:
1. Mevcut projeyi ve çalışan kodu koru.
2. Derlenebilir APK üret.
3. Gerçek USB OTG ve Fastboot tespiti.
4. Gerçek ROM analizi ve cihaz uyumluluk kontrolleri.
5. Güvenli flash planlama.
6. Yalnızca doğrulanmış destek kapsamındaki flash işlemleri.

Herhangi bir teknik gereksinim uygulanamıyorsa bunu saklama; hangi dosyada, hangi bağımlılıkta veya hangi donanım kısıtında engellendiğini açıkça raporla.
