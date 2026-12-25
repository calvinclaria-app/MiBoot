# MiGoat Service Suite — V4.8 TAM GÜNCELLEME PROMPTU
## Google AI Studio için — Güncel MiBoot deposu üzerinde kontrollü geliştirme

**Proje:** MiGoat Service Suite  
**GitHub:** https://github.com/calvinclaria-app/MiBoot  
**Ana dal:** `main`  
**Güncelleme paketi:** V4.8  
**Mevcut görülen uygulama sürümü:** `1.2.0` — `versionCode = 3`  
**Dil:** Türkçe  
**Hedef:** Mevcut MiGoat Service Suite'i bozmadan Bootloader Rehberi ve resmi başvuru takibi, güvenli zaman senkronizasyonu, daha iyi onboarding ve CI düzeltmeleriyle geliştirmek.

---

# 0. ÖNCE GÜNCEL DEPOYU İNCELE — PROJEYİ SIFIRDAN YAZMA

Bu bir yeni proje oluşturma talimatı değildir. Mevcut GitHub deposu dolu, Kotlin + Jetpack Compose tabanlıdır ve V3.2 özellikleri zaten eklenmiştir.

Depodaki son incelenen commit:

- Commit: `e886f3fbfd4cc22f5ea496c239f1588d881f3307`
- Mesaj: `feat: bump version to 1.2.0 and enhance USB & flash safety features`
- Tarih: 24 Aralık 2026
- Uygulama: `1.2.0`
- `versionCode`: `3`

Güncelleme öncesi bu değerleri ve daha yeni commit olup olmadığını yeniden doğrula. AI Studio çalışma alanındaki kaynak kod, GitHub `main` dalından eski olabilir. İki tarafı karşılaştırmadan hiçbir dosyanın üzerine yazma.

## 0.1. Kesin koruma kuralları

1. Mevcut projeyi silme, boş proje oluşturma veya mimariyi sebepsiz yere değiştirme.
2. Önce Git durumunu, son commit'i, dosya ağacını, Gradle yapılandırmasını ve testleri incele.
3. Mümkünse `feature/migoat-v4-8` dalında çalış. Kullanıcının değişikliklerini ezme; `reset --hard`, force-push veya toplu dosya silme yapma.
4. Mevcut USB OTG, Fastboot, ADB, ROM analiz, FlashExecutionEngine, Servisler ve şifreli kasa özelliklerini koru.
5. `applicationId`, namespace, imza yapılandırması, package adı, açık kaynak lisansı veya mevcut Android kurulum kimliğini gerekçesiz değiştirme.
6. Yeni bağımlılık eklemek zorunlu değilse ekleme. Android'in yerleşik API'leriyle yapılabiliyorsa önce onları kullan.
7. Gerçek olmayan cihaz verisi, sahte USB cihazı, yapay ilerleme yüzdesi, rastgele transfer hızı, sahte Fastboot cevabı veya sahte PASS üretme.
8. Fiziksel cihazda denenmeyen USB/ADB/Fastboot/flash özelliklerini `DONANIMDA DOĞRULANMADI` olarak göstermeye devam et.
9. Her değişiklik için test ekle ve eski testleri koru. Çalıştırılmamış testi başarılı diye raporlama.
10. İş sonunda değişen dosyaları, testleri, CI sonucunu, APK artifact durumunu ve fiziksel cihazda test edilmeyen konuları listele.

## 0.2. V3.2'den devralınacak gerçek mevcut özellikler

Aşağıdaki özellikler son incelenen depoda zaten bulunmaktadır. V4.8 sırasında yeniden yazılmamalı; regresyon testleriyle korunmalıdır:

- `UsbHostManager`, `UsbPermissionHandler`, `UsbBulkTransport`
- Fastboot protokolü, Fastboot/FastbootD ayrımı ve `getvar` sorguları
- `AdbClient`, USB ADB, Wi-Fi ADB ve güvenli komut politikaları
- `RomArchiveInspector`, `SafeBatchParser`, ROM sağlık analizi
- `FlashSafetyEngine` — 23 zorunlu güvenlik kapısı
- `FlashExecutionEngine`, `FlashExecutionModels`, `TransferRateEstimator`
- `FlashExecutionScreen` — dosya/partition terminali ve gerçek transfer hız paneli
- `RomFinderHelper` ve `RomFinderCard` — otomatik API iddiası olmadan manuel ROM sayfası yönlendirmesi
- `LocalDiagnosticAssistant` — çevrimdışı kural tabanlı teşhis
- `RemoteAiDiagnosticAssistant` — gerçek sağlayıcı yapılandırılmamışsa bunu açıkça bildiren geri dönüş
- 13 servis kategorisi, Test & Run, şifreli teknisyen kasası
- `BootloaderScreen` — resmi Xiaomi bağlantıları ve başvuru rehberi
- `OnboardingScreen` — üç adımlı ilk kurulum

Önemli: `README.md` ve `CHANGELOG.md` son incelenen kayıtta V3.2 özelliklerinin uygulandığını belirtiyor; ancak bu, fiziksel Xiaomi donanımında test edildikleri anlamına gelmiyor.

---

# 1. V4.8 ANA KAPSAMI

V4.8 şu odaklı güncellemeleri içermeli:

1. Bootloader ekranını resmi Xiaomi başvuru süreci için daha anlaşılır ve güncel hale getirmek.
2. Kullanıcının Xiaomi Community üzerinde gördüğü uygunluk/başvuru/bekleme tarihini MiGoat içine manuel olarak kaydedebilmesini sağlamak.
3. Çin saat dilimi (`Asia/Shanghai`, UTC+8) için NTP ile saat doğrulama ve zaman farkı göstergesi eklemek.
4. Kullanıcının belirlediği tarih/saatte yerel hatırlatma oluşturmak.
5. `lock.py` dosyasındaki güvenli zaman senkronizasyonu fikrinden ilham almak; özel Xiaomi API'si, oturum taklidi, parola toplama veya başvuru limitlerini atlatan otomasyon eklememek.
6. Kurulum/onboarding metinlerini sadeleştirmek; “mizah içeriğidir” gibi meta açıklamaları kaldırmak, kısa ve doğal mizahi sözler kullanmak.
7. GitHub Actions `monella.yml` test ortamını düzeltmek: Java 21 gereksinimini karşılamak.
8. Bootloader/başvuru verisinin gizliliği, güvenliği ve yerel saklanmasını iyileştirmek.
9. README, CHANGELOG, TEST_PLAN ve Bootloader politika dokümanlarını V4.8'e göre güncellemek.

Bu sürümün odağı resmi süreci kullanıcı için kolaylaştıran rehber, saat ve hatırlatma yardımcısıdır. MiGoat Xiaomi'nin resmi unlock sunucusunun yerine geçmez ve yetki üretmez.

---

# 2. `lock.py` DOSYASININ İNCELENMESİ VE GÜVENLİ KULLANIM SINIRI

Kullanıcı tarafından sağlanan `lock.py` dosyasını oku ve kodun hangi işlemleri yaptığını teknik olarak belgele.

Dosyada görülen ana yaklaşımlar:

- Xiaomi hesabı giriş akışı ve hesap parolasından türetilen değer
- Xiaomi oturum çerezi / servis belirteci alma
- Resmi olmayan veya belgelenmemiş web API uç noktalarını çağırma
- NTP sunucularından zaman okuma
- `Asia/Shanghai` saat dilimine çevirme
- Belirli bir tarih/saat öncesinde milisaniye gecikmesi hesaplama
- Başvuru durumunu sorgulama
- Belirlenen zamanda başvuru POST isteği gönderme
- Yanıt beklerken aynı başvuru isteğini tekrarlama

**MiGoat'a kopyalanmaması gereken davranışlar:**

1. Xiaomi hesap parolasını uygulama içinde isteme veya saklama.
2. MD5/SHA gibi bir işlemle kullanıcının parolasını taklit ederek özel giriş akışına gönderme.
3. `serviceToken`, cookie, refresh token veya oturum verisini toplama, loglama veya yerel dosyaya yazma.
4. `sgp-api.buy.mi.com` gibi belgelenmemiş/özel API endpoint'lerini taklit etme veya tersine mühendislik yoluyla başvuru gönderme.
5. Private endpoint'lere gizli header, taklit `deviceId`, sahte uygulama sürümü veya sahte istemci kimliği gönderme.
6. Başvuru kabul edilene kadar hızlı/sonsuz döngüyle POST isteği gönderme.
7. Xiaomi'nin bekleme süresi, başvuru kotası, hesap/cihaz uygunluğu, CAPTCHA, doğrulama veya güvenlik kontrollerini aşma.
8. Kullanıcıdan aldığı Xiaomi şifresini AI Studio promptuna, GitHub'a, crash loguna veya telemetriye yazma.
9. Telefonun veya hesabın yetkisini olduğundan farklı gösteren kimlik üretme.

Bunlar hem hesap güvenliği hem de resmi hizmet kurallarına uyum açısından kullanılmamalıdır.

**Güvenli olarak alınabilecek fikirler:**

- Çoklu NTP kaynağından saat ölçümü
- `Asia/Shanghai` saat dilimini doğru hesaplama
- Kullanıcının belirlediği başvuru zamanı için geri sayım
- Yerel bildirim/hatırlatma
- Kullanıcının Xiaomi Community ekranındaki başvuru durumunu manuel kaydetmesi
- Xiaomi'nin resmi sayfasını açan düğme
- Hata durumlarını anlaşılır açıklama
- Zaman kaynağı ve ölçüm belirsizliğini gösterme

NTP ile saat senkronizasyonu, Xiaomi sunucusuna erişim veya başvurunun kabul edileceği garantisi değildir. Bir başvurunun başarılı olması yalnızca Xiaomi'nin resmi uygunluk ve onay sistemine bağlıdır.

---

# 3. BOOTLOADER REHBERİ — RESMİ SÜREÇ VE BAŞVURU TAKİBİ

Mevcut `BootloaderScreen.kt` ekranını genişlet. Yeni bir başvuru merkezi oluştur ancak mevcut cihaz durumu sorgusunu koru.

## 3.1. Başvuru merkezi bölümleri

Üst panel:

- Hedef cihaz modeli
- Gerçek Fastboot `product`
- Bootloader `unlocked` değeri
- Anti-Rollback değeri
- Cihaz profili doğrulama durumu
- Kaynak kontrol tarihi

Başvuru adımları:

1. Xiaomi Community uygulamasını aç.
2. Kullanıcı resmi hesabı ile Xiaomi Community içinde kendisi oturum açar.
3. Community ekranındaki resmi Bootloader Unlock başvuru alanını kendisi kullanır.
4. Başvuru sonucu/uygunluk mesajını kendisi görür.
5. Kullanıcı MiGoat'a geri dönerek gördüğü sonucu manuel kaydeder.
6. Xiaomi cihazında Ayarlar → Geliştirici seçenekleri → Mi Unlock status / Cihaz kilit açma durumu ekranından hesap-cihaz eşleştirme talimatlarını izler.
7. Xiaomi'nin gösterdiği bekleme süresi varsa kullanıcı bu tarihi MiGoat'a kaydeder.
8. Süre sona erdiğinde MiGoat yalnızca hatırlatma verir; resmi unlock adımını kullanıcı, Xiaomi'nin resmi aracında/arayüzünde tamamlar.

## 3.2. Resmi kaynaklar

Mevcut resmi bağlantıları koru ve doğrula:

- Xiaomi Türkiye Bootloader güvenlik ve uygunluk SSS:
  `https://www.mi.com/tr/support/faq/details/KA-773778/`
- Xiaomi Global Bootloader SSS:
  `https://www.mi.com/global/support/faq/details/KA-07238/`

Xiaomi Community resmi uygulama/sayfa yolunu kullan. Linkleri sabit kod içinde tek yerde tut; kaynak değişirse merkezi `BootloaderPolicyLinks` benzeri bir yapıda güncellenebilsin.

Başvuru politikası için üçüncü taraf unlock servislerini, ücretli bypass araçlarını veya resmi olmayan web API'lerini önerme.

## 3.3. Bölge ve uygunluk farkları

- Xiaomi kuralları bölgeye, ürün yazılımına, hesap durumuna ve zamana göre değişebilir.
- Global ve Çin Anakarası süreci aynı varsayılmamalı.
- Türkiye'deki kullanıcıya Çin başvuru kuralı uygulanıyormuş gibi davranma.
- Xiaomi hesabının uygunluğu MiGoat tarafından tahmin edilmemeli.
- Kullanıcının ekranında gösterilmeyen bir bekleme süresini uygulama kendi kendine uydurmamalı.
- Resmi kaynak belirsiz veya çelişkili ise `Xiaomi Community ekranındaki güncel açıklamayı esas alın` de.
- Sabit `15 gün`, `7 gün`, `30 gün`, cihaz sayısı veya aylık kota gibi tarihsel limitleri kodda kesin ve değişmez gerçek olarak sabitleme. Güncel şartlar resmi kaynakta doğrulanmadıkça kullanıcıya sayı vaat etme.
- Yetki reddedildiyse MiGoat bunu değiştirmeye, yeniden denemelerle aşmaya veya hesap değiştirme tavsiyesiyle kötüye kullanmaya çalışmamalı.

## 3.4. Manuel başvuru durumu modeli

Kullanıcı aşağıdaki durumlardan birini seçebilsin:

- Henüz başvuru yapılmadı
- Başvuru sayfası açıldı
- Kullanıcı başvuruyu gönderdi
- İnceleme bekleniyor
- İzin verildi
- Bekleme süresi gösterildi
- Başvuru reddedildi
- Başvuru limiti / uygunluk sorunu
- Süre doldu
- Kullanıcı durumu bilinmiyor olarak işaretledi

Her durum kullanıcı tarafından seçildiğini belirtmeli. MiGoat, resmi Xiaomi API'sine erişmeden başvuru sonucunu kendiliğinden doğrulanmış olarak gösteremez.

Kullanıcının yapıştırdığı başvuru metnini cihaz/hesap tanımlayıcılarından arındırarak yerel yorumlama yap. AI açıklaması yalnızca rehberlik sağlamalı.

---

# 4. ÇİN SAATİ / NTP SENKRONİZASYONU — GÜVENLİ ZAMAN YARDIMCISI

`lock.py` içindeki NTP zaman yaklaşımı güvenli sınırlar içinde yeniden tasarlansın.

Yeni servis önerisi:

- `TimeSyncService`
- `NtpSample`
- `TimeSyncState`
- `UnlockReminder`
- `UnlockReminderScheduler`

Mevcut proje isimlendirmesine daha iyi uyuyorsa isimleri değiştirilebilir.

## 4.1. Gösterilecek saatler

- Telefonun yerel saati
- UTC
- Çin Standard Time: `Asia/Shanghai` (UTC+08:00)
- Son NTP kontrol zamanı
- Kullanılan NTP kaynakları
- Tahmini saat farkı (offset)
- Kaynaklar arası sapma/jitter
- Saat güven durumu: Doğrulandı / Kısmen doğrulandı / Bağlantı yok

`Asia/Shanghai` saat dilimini `ZoneId.of("Asia/Shanghai")` ile kullan. UTC+8 dönüşümünü elle string ekleyerek yapma.

## 4.2. NTP güvenilirliği

- Tek NTP sunucusu yanıtını mutlak doğru kabul etme.
- Mümkünse birbirinden bağımsız en az üç zaman örneği al.
- Ağ hatalarını, timeout ve hatalı NTP yanıtını ele al.
- Aykırı örnekleri tespit et ve medyan/benzeri dayanıklı ölçümle offset hesapla.
- Kaynak sayısı yetersizse `Kesin zaman doğrulanamadı` yaz.
- NTP bağlantısı yoksa telefonun sistem saatini göster ama bunu NTP doğrulaması olarak işaretleme.
- Son NTP örneğinden sonra geçen süreyi `SystemClock.elapsedRealtime()` gibi monotonic zamanla hesapla. Kullanıcının cihaz saatini sonradan değiştirmesinin geri sayımı bozmasını önle.
- `elapsedRealtime()` yeniden başlatmadan sonra sıfırlanır; uygulama yeniden açıldığında zamanı yeniden doğrula.
- NTP yanıtlarını veya saat bilgisini Xiaomi hesabı yetkisi gibi kullanma.
- NTP saati yalnızca görüntüleme ve yerel hatırlatma amaçlıdır.

## 4.3. Milisaniye hassasiyeti hakkında dürüstlük

UI, ağdan ölçülen gerçek offset'i milisaniye cinsinden gösterebilir; ancak ağ gecikmesi, NTP kaynak sapması, Android zamanlayıcı gecikmesi ve internet koşulları nedeniyle `tam nokta atışı` veya `sunucuya kesin zamanında ulaşıldı` garantisi verilmemeli.

Örnek durum metinleri:

- `Çin saati: 23:59:58.420`
- `NTP offset tahmini: +42 ms`
- `Zaman güveni: Orta`
- `Hatırlatma hedefi: 00:00:00 (Asia/Shanghai)`
- `Başvuru gönderimi otomatik yapılmaz; Xiaomi Community'de kullanıcı tarafından tamamlanır.`

## 4.4. Başvuru hatırlatması

Kullanıcı, Xiaomi Community ekranında belirtilen tarih/saat bilgisini manuel girsin:

- Tarih
- Saat
- Saat dilimi: varsayılan Asia/Shanghai veya kullanıcının seçtiği bölge
- Hatırlatma öncesi uyarı (örn. 15 dk, 5 dk, 1 dk)
- İsteğe bağlı not (kişisel bilgi içermemesi önerilir)

Hatırlatma sistemi:

- WorkManager veya doğru Android alarm API'leri ile sistem sürümüne uygun bir zamanlama kullan.
- Kesin alarm gerekiyorsa Android izin ve kullanıcı onay gereksinimlerini açıkça göster; izin yoksa en iyi çaba hatırlatma zamanlamasına düş.
- Yeniden başlatma sonrası hatırlatmaları geri yüklemek gerekiyorsa güvenli boot receiver/planlama akışı kur.
- Kullanıcı hatırlatmayı iptal edebilsin, tarih/saat değiştirebilsin.
- Bildirim başlığı/mesajı gizlilik dostu olsun; Xiaomi hesap adı, telefon numarası veya hassas bilgiler bildirimde görünmesin.
- Kullanıcı hatırlatmaya bastığında resmi Xiaomi Community sayfası/uygulaması açılsın.
- Uygulama açılınca saat farkını güncelleyip kullanıcıya yeniden doğrulama gösterebilir.

**Kesin yasak:** Hatırlatma geldiğinde Xiaomi'ye otomatik başvuru POST isteği gönderme. Private API çağrısı, otomatik form submission, tekrar döngüsü, hesap token'ı veya otomatik yetki kontrolü ekleme.

---

# 5. HESAP VE KİŞİSEL VERİ GÜVENLİĞİ

Bootloader başvuru ekranı Xiaomi hesabı parolasını, OTP kodunu, serviceToken'ı veya cookie istememeli.

Şu veriler MiGoat tarafından toplanmamalı:

- Xiaomi hesabı parolası
- SMS/OTP/2FA kodları
- `serviceToken` veya session cookie
- Recovery code
- Xiaomi hesabına ait özel token
- Gereksiz IMEI veya seri numarası
- Başka uygulamaların oturum bilgileri

Yerel kayıt gerekli ise:

- Yalnızca kullanıcının seçtiği tarih/saat, başvuru durumu ve kişisel not gibi asgari veriyi sakla.
- Android Keystore destekli mevcut şifreli kasa mimarisini kullan.
- Hassas veriler loglara yazılmasın.
- Uygulamadan hatırlatma kaydı silinebilsin.
- Analitik/telemetri için Xiaomi hesabı verisi gönderilmesin.
- AI'ya veri aktarımı varsayılan kapalı olsun; kullanıcı onayı olmadan gönderim yapma.
- Kullanıcıdan hiçbir zaman hesap parolasını Google AI Studio sohbetine yapıştırmasını isteme.

Gizlilik ekranında şu kısa açıklama yer alabilir:

`MiGoat Xiaomi hesabı parolanızı istemez. Başvuru Xiaomi'nin resmi Community uygulamasında sizin tarafınızdan yapılır. MiGoat yalnızca sizin kaydettiğiniz zaman ve hatırlatma bilgilerini yerel olarak yönetir.`

---

# 6. ONBOARDING / KURULUM EKRANI METİN DÜZENİ

Mevcut üç adımlı kurulum ekranını koru; görselleri ve sayfa düzenini gerekçesiz değiştirme.

Kullanıcının istediği metin yaklaşımı:

- “Mizah içeriğidir”
- “Bu sadece şakadır”
- “Mizahi açıklama”
- benzeri meta ifadeler **kullanılmasın**.

Bunun yerine kısa, doğal ve tek satırlık sözler kullan.

Önerilen metinler (tasarımda en fazla birini her sayfada göster):

1. `Kabloyu tanı, cihazı yorma.`
2. `Önce yedek, sonra cesaret.`
3. `Keçi sabırlıdır; Fastboot acele sevmez.`
4. `Bir sorun varsa önce loglara bakalım.`
5. `Şarj dolu, kablo sağlam, usta hazır.`
6. `Her cihazın bir hikâyesi, her hatanın bir kaydı var.`

İsteğe bağlı olarak küçük söz kartı/quote alanında günlük değişen bir söz gösterilebilir; sözler çevrimdışı sabit yerel listeden seçilebilir. Her açılışta rastgele ve çok sık değişerek kullanıcıyı rahatsız etmesin.

**Önemli:** Güvenlik uyarıları ve veri silme uyarıları mizahi hale getirilmemeli. Bootloader açmanın veri silmesi, garanti/ güvenlik riskleri, ROM uyumluluğu ve flash tehlikeleri sade ve resmi dille yazılmalı.

Onboarding 3 adım:

1. MiGoat'a hoş geldin / kısa söz
2. Servis masası ve cihaz testlerine giriş
3. OTG, izin ve yedekleme özeti

Buton isimleri kısa ve anlaşılır olsun: `Devam`, `Atla`, `Başla`.

---

# 7. BOOTLOADER DURUMU VE FASTBOOT BİLGİLERİ

Mevcut gerçek Fastboot sorgusunu koru:

- `getvar:product`
- `getvar:unlocked`
- `getvar:current-slot`
- `getvar:max-download-size`
- `getvar:version-bootloader`
- `getvar:version-baseband`
- `getvar:is-userspace`
- `getvar:anti`

`UNKNOWN` değerlerini uydurma verilerle doldurma.

Bootloader ekranında:

- Cihaz bağlı değil
- USB izni bekleniyor
- Fastboot yanıtı yok
- Bootloader kilitli
- Bootloader açık
- Sorgu kısmen tamamlandı
- Bilgi okunamadı

durumlarını ayrı göster.

ADB modunda alınan bilgiler ile Fastboot modunda alınan bilgiler ayrı kaynak etiketleriyle gösterilmeli. Host telefon verisi hedef cihaza aitmiş gibi gösterilmemeli.

MiGoat Bootloader ekranı cihazı kendisi unlock etmemeli. Resmi Xiaomi unlock aracı/uygulaması üzerinde kullanıcının yapması gereken adımları anlatmalı.

---

# 8. V3.2 FLASH GÜVENLİĞİ VE GERİYE UYUMLULUK

Mevcut V3.2 güvenlik davranışlarını aynen koru:

- `Clean All & Lock` tamamen kaldırılmış olmalı.
- Serbest Fastboot konsolundan `lock`, `unlock`, `erase`, `format` ve izinsiz `flash` komutları engellenmeli.
- `FlashSafetyEngine` içindeki 23 güvenlik kapısı korunmalı.
- `UNKNOWN`, `WARNING` veya `FAIL` PASS olamaz.
- AI teşhis sistemi güvenlik kapılarına müdahale edemez.
- Gerçek `FlashExecutionEngine` güvenlik kapılarını her işlem öncesi yeniden kontrol etmeli.
- RAM aktarımı ile partition `OKAY` cevabı ayrı gösterilmeli.
- Kritik partition koruması, yinelenen yazma engeli ve USB kopmasında durdurma davranışı korunmalı.
- Fiziksel cihaz doğrulaması yoksa Flash etkinleşmemeli.

V4.8 Bootloader başvuru hatırlatıcısı ile Fastboot flash sistemi birbirinden ayrı modüller olmalı. Başvuru izin durumu flash güvenlik kapısı yerine kullanılamaz.

---

# 9. GITHUB ACTIONS — `monella.yml` TEST DÜZELTMESİ

Depoda `.github/workflows/monella.yml` zaten mevcut. Yeni bir ikinci CI workflow'u oluşturma. Mevcut dosyayı düzelt.

## 9.1. Son gerçek CI hatası

İncelenen son workflow çalışması:

`https://github.com/calvinclaria-app/MiBoot/actions/runs/51667274571`

Çalışma bilgisi:

- Android SDK `platforms;android-37.0` kurulumu: başarılı
- Gradle Wrapper validation: başarılı
- Gradle setup: başarılı
- Kotlin derleme: başarılı
- Unit test: başarısız
- 55 test tamamlandı, 2 test düştü
- `ExampleRobolectricTest > classMethod`
- `ModDiagnosticEngineTest > classMethod`

Test raporundaki kesin hata:

`java.lang.UnsupportedOperationException: Failed to create a Robolectric sandbox: Android SDK 36 requires Java 21 (have Java 17)`

Bu bir Kotlin kaynak kodu derleme hatası değildir. Robolectric test ortamı Java 17 ile çalıştırıldığı için Android SDK 36 sandbox'ı oluşturulamamıştır.

## 9.2. Önerilen düzeltme

`.github/workflows/monella.yml` içinde JDK kurulum adımını Java 21 ile güncelle:

- `actions/setup-java@v4`
- `distribution: temurin`
- `java-version: '21'`

Gradle 9.3.1, AGP ve Kotlin ayarlarının JDK 21 ile uyumluluğunu doğrula.

Bu değişiklik yalnızca CI çalışma JDK'sını yükseltmeli. Projenin `sourceCompatibility`, `targetCompatibility` veya Kotlin bytecode target değerlerini gerekçe olmadan değiştirme. Bunlar runtime JDK seçimiyle aynı şey değildir.

Alternatif olarak mevcut Robolectric sürümünün desteklediği test SDK'sını ayrı test konfigürasyonuyla sabitlemek ancak uyumluluk gerçekten doğrulanırsa düşünülebilir. Ana tercih CI JDK 21'dir.

## 9.3. CI workflow gereksinimleri

Mevcut `monella.yml` yapısını koru:

- `push` — `main`
- `pull_request` — `main`
- `workflow_dispatch`
- `permissions: contents: read`
- Android SDK 37.0
- uygun Build Tools
- Gradle Wrapper validation
- Gradle cache
- CI debug keystore
- `:app:testDebugUnitTest`
- `:app:assembleDebug`
- APK artifact
- SHA-256 checksum
- `BUILD_INFO.txt`
- Test raporu artifact

`monella.yml`'de başka sorun görürsen gerçek logla doğrula. SDK paket adını rastgele değiştirme. `platforms;android-37.0` kurulumu mevcut son çalışmada başarılı olduğu için bu adımı sırf yeniden yazmak için değiştirme.

## 9.4. Başarı koşulu

Başarılı CI için:

1. Java 21 kurulumu
2. SDK 37.0 kurulumu
3. Unit testlerin tamamı
4. Debug APK assemble
5. APK artifact
6. SHA-256 artifact
7. Build info

başarılı olmalı.

Sadece test aşaması geçti diye APK hazır denmemeli; `assembleDebug` ve artifact upload da başarılı olmalı.

Debug APK, Play Store için release imzalı APK olarak tanımlanmamalı.

---

# 10. SÜRÜM NUMARASI

Son incelenen uygulama:

- `versionName = "1.2.0"`
- `versionCode = 3`

V4.8, güncelleme paketinin/özellik setinin adıdır; otomatik olarak uygulamanın `versionName` değerine dönüştürülmemeli.

Yeni uygulama sürümü için mevcut release ve tag kayıtlarını incele. Daha yeni release yoksa öneri:

- `versionName = "1.3.0"`
- `versionCode = 4`

Ancak repoda daha yeni sürüm bulunursa versionCode her zaman daha önce yayımlanan en yüksek koddan büyük olmalı. `applicationId` değiştirilmemeli.

---

# 11. TESTLER

## 11.1. Zaman/NTP testleri

- Asia/Shanghai UTC+8 dönüşümü
- UTC dönüşümü
- Yaz/kış saati olmayan Shanghai timezone kontrolü
- Bir NTP sunucusu başarısız
- Birden çok NTP sunucusu başarılı
- Aykırı zaman örneği
- Ağ timeout
- NTP yanıtı yok
- Yerel saat ile NTP offset karşılaştırması
- Monotonic süre hesabı
- Sistem saati değiştirildiğinde geri sayım davranışı
- Cihaz yeniden başlatılınca yeniden senkronizasyon
- Belirsizlik yüksekken uyarı

Testler gerçek NTP sunucusuna bağımlı olmamalı; fake clock ve fake time provider kullanılmalı.

## 11.2. Hatırlatma testleri

- Tarih/saat kaydetme
- Kullanıcı saat dilimini değiştirme
- Asia/Shanghai hatırlatması
- Yerel saat hatırlatması
- Bildirim izni reddedilmesi
- Exact alarm izni bulunmaması
- Cihaz yeniden başlatılması
- Hatırlatma düzenleme/silme
- Süre geçmiş
- Uygulama saatini manuel değiştirme
- Hatırlatma geldiğinde otomatik HTTP POST yapılmadığının testi

## 11.3. Güvenlik testleri

- Xiaomi parolası için input alanı bulunmadığı
- OTP input alanı bulunmadığı
- Token/cookie saklanmadığı
- Private Xiaomi endpoint çağrısı bulunmadığı
- Otomatik tekrar eden başvuru döngüsü bulunmadığı
- Başvuru durumu kullanıcı tarafından girilmeden onaylı görünmediği
- AI çıktısının resmi yetki veremediği
- NTP'nin yalnızca yerel zaman/hatırlatma amaçlı kaldığı

## 11.4. Onboarding testleri

- Üç sayfa açılıyor
- Metinler Türkçe
- “Mizah içeriğidir” gibi meta açıklama yok
- Kısa sözler okunabilir
- Güvenlik uyarıları mizah metinlerinden ayrı
- Skip/Continue/Finish doğru çalışıyor
- Küçük ekran taşması yok

## 11.5. V3.2 regresyon testleri

Mevcut aşağıdaki testleri koru ve yeniden çalıştır:

- USB / Fastboot protokol
- ADB protokol ve komut politikası
- FlashSafetyEngine
- FlashExecutionEngine
- ROM arşiv güvenliği
- ROM Finder
- AI Diagnostic Assistant
- Servis teşhisleri
- Şifreli kasa/redaksiyon
- App constants / Device profiles

Robolectric testleri için JDK 21 CI ortamında doğrulanmalı.

## 11.6. Fiziksel cihaz testleri

Aşağıdakiler gerçek cihazda test edilmeden doğrulanmış denmemeli:

- USB OTG bağlantısı
- Fastboot
- USB ADB
- Gerçek ROM yazma
- Bootloader resmi unlock akışı
- Gerçek zaman hatırlatma bildirimi
- Xiaomi Community resmi başvuru akışı

Fiziksel test yoksa `DONANIMDA DOĞRULANMADI` yaz.

---

# 12. DOKÜMANTASYON

Güncelle:

- `README.md`
- `CHANGELOG.md`
- `TEST_PLAN.md`
- `FLASH_SAFETY_POLICY.md`
- Bootloader rehberi veya yeni `BOOTLOADER_GUIDE.md`
- `.github/workflows/monella.yml`

README içine:

- V4.8 kapsamını
- Mevcut uygulama sürümünü
- Xiaomi resmi başvuru yöntemini
- MiGoat'ın resmi başvuru yerine geçmediğini
- NTP saat doğrulamasının yalnızca zaman göstergesi olduğunu
- Yerel hatırlatma davranışını
- Parola/token toplanmadığını
- JDK 21 CI test runtime gereksinimini
- APK'nın nasıl alınacağını
- Fiziksel cihazda doğrulanmayan özellikleri

açıkça yaz.

---

# 13. KULLANICI ARAYÜZÜ

Mevcut temayı koru:

- Koyu grafit/siyah
- Kırmızı vurgu
- Gümüş/beyaz metin
- Amber uyarı
- Yeşil gerçek başarı
- Monospace teknik değerler

Bootloader ekranında çok fazla bilgi kartı ile ekranı doldurma. Üstte gerçek cihaz durumu, altında resmi başvuru rehberi, sonra tarih/saat hatırlatması ve kaynak bağlantıları bulunsun.

Örnek düzen:

1. `Cihaz Durumu`
2. `Resmi Başvuru`
3. `Çin Saati / Zaman Kontrolü`
4. `Başvuru Hatırlatması`
5. `Başvuru Durumum`
6. `Xiaomi Resmi Kaynakları`

Metinler kısa, açık ve Türkçe olsun.

---

# 14. TAMAMLANMA KRİTERLERİ

V4.8 tamamlandı olarak raporlanabilmesi için:

1. Mevcut V3.2 özellikleri korunmuş olmalı.
2. Bootloader ekranı resmi Xiaomi sürecini doğru anlatmalı.
3. Uygulama Xiaomi parolası veya token istememeli.
4. Private API veya otomatik başvuru döngüsü bulunmamalı.
5. NTP saati Asia/Shanghai ile doğru gösterilmeli.
6. Zaman güven düzeyi ve belirsizlik gösterilmeli.
7. Kullanıcının girdiği tarihe yerel hatırlatma eklenebilmeli.
8. Hatırlatma otomatik unlock başvurusu göndermemeli.
9. Onboarding'de “mizah içeriğidir” gibi açıklamalar bulunmamalı.
10. Kısa mizahi sözler ve ciddi güvenlik uyarıları ayrı olmalı.
11. `monella.yml` JDK 21 ile test aşamasını tamamlamalı.
12. Debug APK başarıyla oluşturulmalı.
13. Artifact ve SHA-256 çıktıları yüklenmeli.
14. Fiziksel cihazda test edilmemiş özellikler `DONANIMDA DOĞRULANMADI` kalmalı.

---

# 15. İŞ BİTİMİ RAPORU

Google AI Studio işi tamamladığında şu raporu ver:

- Son commit / branch
- Değiştirilen dosyalar
- Yeni eklenen dosyalar
- Bootloader başvuru rehberi değişiklikleri
- NTP / Asia-Shanghai saat sistemi
- Hatırlatma sistemi
- Hesap ve gizlilik korumaları
- Onboarding metin değişiklikleri
- `monella.yml` CI değişiklikleri
- Java sürümü
- Unit test sayısı ve sonuçları
- Debug APK derleme sonucu
- APK artifact bağlantısı
- SHA-256 checksum
- GitHub Actions run bağlantısı
- Fiziksel cihaz test durumu
- Kalan sorunlar

**Son ve kesin talimat:** MiGoat, Xiaomi hesabına ait parola, OTP veya token istemez. Xiaomi'nin resmi başvuru ve unlock yetkisini taklit etmez. NTP yalnızca saat doğrulaması ve hatırlatma içindir. Resmi başvuru ve unlock adımları kullanıcının Xiaomi Community ve Xiaomi'nin resmi araçları üzerinden kendisi tarafından tamamlanır. Gerçek olmayan başarı veya test sonucu asla gösterilmez.
