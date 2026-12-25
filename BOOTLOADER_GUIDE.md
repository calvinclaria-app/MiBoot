# MiGoat Bootloader Başvuru Rehberi & Güvenlik Sınırları (V4.8)

Bu belge, Xiaomi / Redmi / POCO cihazlarında **resmî Bootloader kilit açma sürecini**, MiGoat içindeki **zaman senkronizasyonu (NTP) / yerel hatırlatma** modülünü ve `lock.py` referans analizinin güvenlik sınırlarını açıklar.

> **Önemli Not:** MiGoat yalnızca resmî yönlendirme, saat doğrulama ve yerel manuel takip aracıdır. Xiaomi hesap doğrulamasını, bekleme süresini, kota sınırlarını veya kilitli bootloader güvenliğini **atlatmaz**.

---

## 1. Resmî Xiaomi Başvuru Adımları
1. **Resmî kaynakları inceleyin:**
   - Xiaomi Türkiye SSS: `https://www.mi.com/tr/support/faq/details/KA-773778/`
   - Xiaomi Global SSS: `https://www.mi.com/global/support/faq/details/KA-07238/`
   - Xiaomi Community Global: `https://new.c.mi.com/global/` (Paket: `com.mi.global.bbs`)
2. **Hesap ve cihaz hazırlığı:**
   - Xiaomi hesabınız ve cihazınızın bölge/sürüm uygunluğu Xiaomi tarafından belirlenir.
   - Geliştirici seçenekleri → **Mi Unlock status** ekranında resmî eşleştirme ve uygunluk koşullarını kendiniz doğrulayın.
3. **Başvuruyu yalnızca resmî kanalla tamamlayın:**
   - Başvuruyu doğrudan Xiaomi Community uygulaması veya resmî portal üzerinden kullanıcı olarak gönderin.
   - Xiaomi tarafından gösterilen bekleme süresini veya kota kurallarını manuel olarak takip edin.
4. **Durumu MiGoat'ta yerel olarak kaydedin:**
   - **Bootloader → 5. Başvuru Durumum** bölümünde gördüğünüz sonucu seçip saklayabilirsiniz.
   - Kayıt yalnızca cihazınızda (`EncryptedTechnicianVault`, Android Keystore AES-256-GCM) tutulur ve her zaman **"Kullanıcı tarafından seçildi (MiGoat sunucu doğrulaması yapmaz)"** ibaresiyle gösterilir.

> Bölge, cihaz modeli ve HyperOS/MIUI sürümüne göre başvuru kuralları, hesap yaşı şartı ve kota saatleri Xiaomi tarafından değiştirilebilir. Son kontrol tarihi uygulama içinde `AppConstants.SOURCE_CHECK_DATE` (`2026-12-25`) olarak gösterilir.

---

## 2. `lock.py` Teknik Analizi — Kabul Edilenler ve Reddedilenler

MiGoat V4.8 tasarımında `lock.py` yaklaşımı incelenmiş ve **kesin güvenlik sınırlarıyla** ayrıştırılmıştır:

### MiGoat'ta Uygulanan Güvenli Fikirler
- **Çoklu sunucu NTP senkronizasyonu (`TimeSyncService`):** 3 bağımsız RFC 4330 SNTP sunucusu (`pool.ntp.org`, `time.google.com`, `time.cloudflare.com`), MAD aykırı değer elemesi, sapma (jitter) raporlaması ve dürüst güven seviyesi.
- **Çin Standart Saati (`Asia/Shanghai`, UTC+8, DST yok):** `TimeZone.getTimeZone("Asia/Shanghai")` ile API 24+ yerel saat/UTC/Çin saati karşılaştırması.
- **Monotonik geri sayım:** Senkron sonrası `SystemClock.elapsedRealtime()` farkı kullanılarak aynı oturumdaki manuel saat değişikliklerinden etkilenmeyen sayaç.
- **Yerel ve gizlilik dostu hatırlatma (`UnlockReminderScheduler`):** `AlarmManager` üzerinden resmî Xiaomi Community sayfasını açan yerel bildirim.

### Kesinlikle Reddedilen Davranışlar
- Xiaomi hesap şifresi, e-posta, telefon numarası, OTP/2FA kodu, çerez (cookie) veya oturum anahtarı (`serviceToken`, `passToken` vb.) **istenmez, okunmaz, saklanmaz ve günlüğe yazılmaz**.
- Belgelenmemiş veya özel Xiaomi uç noktalarına (`buy.mi.com` alt alanları dahil) **istek gönderilmez**.
- Sahte tarayıcı/uygulama başlıkları (`User-Agent`, `Referer`, cihaz parmak izi vb.) **üretilmez**.
- Otomatik HTTP `POST`, çoklu deneme döngüsü (retry loop), kota yarışı veya ağ zamanlaması istismarı **uygulanmaz**.

---

## 3. NTP Zaman Doğrulaması ve Hatırlatma Dürüstlüğü
- **Sunucu ulaşım garantisi yoktur:** NTP doğrulaması yalnızca cihazınızın saat farkını yaklaşık olarak ölçer. İnternet gecikmesi, mobil operatör yönlendirmesi ve Xiaomi sunucu yükü nedeniyle başvurunun sunucuya tam milisaniyesinde ulaşacağı **garanti edilemez**.
- **Bağlantı yoksa tahmin yapılmaz:** 3 sunucudan da yanıt alınamazsa güven seviyesi `Bağlantı yok (Sistem saati)` olarak gösterilir.
- **Kesin alarm geri dönüşü:** Android 12+ (`API 31+`) cihazlarda `canScheduleExactAlarms()` izni yoksa `USE_EXACT_ALARM` istenmez; şeffaf biçimde en iyi çaba (`setAndAllowWhileIdle`) moduna geçilir ve kullanıcıya bilgi verilir.
- **Bildirim izni (API 33+):** `POST_NOTIFICATIONS` yalnızca kullanıcı hatırlatma kaydettiğinde çalışma zamanında istenir. İzin verilmezse kayıt yine şifreli kasada saklanır ve bildirim görünmeyebileceği açıkça belirtilir.
- **Yeniden başlatma sonrası koruma:** `UnlockReminderBootReceiver`, cihaz yeniden başlatıldığında yalnızca gelecekteki yerel hatırlatmayı yeniden planlar.

---

## 4. Gizlilik ve Güvenlik Kapılarıyla Bağımsızlık
- Bildirim metinleri hiçbir kişisel veri, hesap adı, IMEI veya kullanıcı notu içermez.
- Yapıştırılan Xiaomi Community mesajları `SensitiveDataRedactor` ile maskelendikten sonra yalnızca çevrimdışı, kural tabanlı yönlendirme için incelenir.
- Bootloader hatırlatma veya manuel başvuru durumu (`İzin verildi` seçilse bile) **Flash Güvenlik Politikası'ndaki 23 zorunlu kapıdan bağımsızdır** ve hiçbir flash izni açmaz. Gerçek bootloader kilidi yalnızca Fastboot `getvar:unlocked` yanıtıyla okunur.
