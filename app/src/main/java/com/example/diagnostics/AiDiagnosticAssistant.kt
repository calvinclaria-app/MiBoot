package com.example.diagnostics

import com.example.core.security.SensitiveDataRedactor
import com.example.services.ServiceTestResult

enum class ConfidenceLevel(val labelTr: String) {
    LOW("Düşük"),
    MEDIUM("Orta"),
    HIGH("Yüksek")
}

enum class DiagnosticSymptom(val titleTr: String) {
    TOUCH_DEAD_ZONES("Dokunmatik ekranın bazı bölgeleri algılamaması"),
    GHOST_TOUCH("Ghost touch / kendiliğinden dokunma"),
    DISPLAY_COLOR_UNIFORMITY("Ekran renk bozulması, parlaklık veya uniformity sorunu"),
    PROXIMITY_SENSOR("Yakınlık sensörü çalışmıyor"),
    MOTION_SENSORS("İvmeölçer / jiroskop / pusula sapması"),
    FINGERPRINT("Parmak izi tanınmıyor"),
    CAMERA_FAILURE("Kamera açılmıyor"),
    AUDIO_MIC_SPEAKER("Mikrofon veya hoparlör sorunu"),
    BATTERY_CHARGING("Pil hızlı boşalıyor veya şarj algılanmıyor"),
    SIM_NETWORK("SIM / şebeke / bağlantı sorunu"),
    BOOTLOOP("Sistem açılış döngüsü"),
    OTA_ROM_FASTBOOT("OTA / ROM / Fastboot hatası"),
    USB_OTG("USB OTG / bağlantı sorunu")
}

enum class MiFlashErrorCode(val code: String, val titleTr: String) {
    FASTBOOT_NOT_VISIBLE("FASTBOOT_NOT_VISIBLE", "Fastboot cihazı görünmüyor"),
    USB_PERMISSION_DENIED("USB_PERMISSION_DENIED", "USB izni reddedildi"),
    USB_MANAGER_MISSING("USB_MANAGER_MISSING", "UsbManager erişilemiyor"),
    FASTBOOT_QUERY_FAILED("FASTBOOT_QUERY_FAILED", "Fastboot sorgusu başarısız"),
    PRODUCT_MISMATCH("PRODUCT_MISMATCH", "Codename / ürün uyuşmazlığı"),
    ROM_REGION_MISMATCH("ROM_REGION_MISMATCH", "ROM bölge uyuşmazlığı"),
    ROM_ARCHIVE_INVALID("ROM_ARCHIVE_INVALID", "ROM arşivi geçersiz / hatalı"),
    ROM_HASH_MISMATCH("ROM_HASH_MISMATCH", "SHA-256 uyuşmazlığı"),
    PARTITION_NOT_FOUND("PARTITION_NOT_FOUND", "Bölüm (partition) bulunamadı"),
    FASTBOOTD_REQUIRED("FASTBOOTD_REQUIRED", "FastbootD modu gerekli"),
    BOOTLOADER_LOCKED("BOOTLOADER_LOCKED", "Bootloader kilitli / UNKNOWN"),
    ANTI_ROLLBACK_UNKNOWN("ANTI_ROLLBACK_UNKNOWN", "Anti-rollback doğrulanamadı"),
    INSUFFICIENT_STORAGE("INSUFFICIENT_STORAGE", "Yetersiz host depolama"),
    LOW_HOST_BATTERY("LOW_HOST_BATTERY", "Düşük host pil seviyesi"),
    USB_DISCONNECTED("USB_DISCONNECTED", "USB bağlantısı koptu"),
    FASTBOOT_FAIL("FASTBOOT_FAIL", "Bootloader FAIL yanıtı")
}

data class AiDiagnosticResult(
    val symptomTitle: String,
    val evidenceSummary: String,
    val possibleCauses: List<String>,
    val confidence: ConfidenceLevel,
    val safeUserChecks: List<String>,
    val safeTechnicianChecks: List<String>,
    val serviceRecommended: Boolean,
    val serviceReason: String,
    val riskyActionsToAvoid: List<String>,
    val calibrationNotice: String? = null,
    val sourceLabel: String = "Yerel Kural Motoru (AI servisi bağlı değil)",
    val isRemoteLlm: Boolean = false
) {
    /**
     * AI diagnostic guidance must NEVER override or pass FlashSafetyEngine gates.
     */
    fun canOverrideSafetyGates(): Boolean = false
}

interface DiagnosticAssistant {
    val isRemoteProviderConfigured: Boolean
    val statusBannerTr: String

    fun analyzeSymptom(
        symptom: DiagnosticSymptom,
        recentResults: List<ServiceTestResult> = emptyList(),
        userLogExcerpt: String = ""
    ): AiDiagnosticResult

    fun analyzeMiFlashError(
        errorCode: String,
        rawResponse: String = ""
    ): AiDiagnosticResult
}

/**
 * Offline, rule-based diagnostic assistant.
 * Strictly labeled as local rule analysis — NEVER pretends to be a live LLM.
 * Cannot execute hardware calibration writes or bypass FlashSafetyEngine gates.
 */
class LocalDiagnosticAssistant : DiagnosticAssistant {

    override val isRemoteProviderConfigured: Boolean = false
    override val statusBannerTr: String = "AI servisi bağlı değil — yerel teşhis motoru çalışıyor"

    private val defaultCalibrationNotice =
        "MiGoat bu kalibrasyonu yazılımsal olarak uygulayamıyor; fiziksel donanım/üretici servisi kontrolü gerekiyor."

    override fun analyzeSymptom(
        symptom: DiagnosticSymptom,
        recentResults: List<ServiceTestResult>,
        userLogExcerpt: String
    ): AiDiagnosticResult {
        val redactedLog = SensitiveDataRedactor.redact(userLogExcerpt.trim()).take(240)
        val matchedEvidence = recentResults
            .filter { res -> isRelevantEvidence(symptom, res) }
            .joinToString(" | ") { "${it.title}: ${it.status.labelTr}" }

        val evidence = buildString {
            if (matchedEvidence.isNotEmpty()) append(matchedEvidence)
            else append("Gerçek sensör/test ölçümü bulunmuyor; yalnızca kullanıcı belirtisi değerlendirildi.")
            if (redactedLog.isNotEmpty()) append(" • Log özeti: $redactedLog")
        }

        val confidence = when {
            matchedEvidence.isNotEmpty() -> ConfidenceLevel.MEDIUM
            redactedLog.isNotEmpty() -> ConfidenceLevel.LOW
            else -> ConfidenceLevel.LOW
        }

        return when (symptom) {
            DiagnosticSymptom.TOUCH_DEAD_ZONES -> AiDiagnosticResult(
                symptomTitle = symptom.titleTr,
                evidenceSummary = evidence,
                possibleCauses = listOf(
                    "Ekran koruyucu veya kılıf kenar baskısı",
                    "Dokunmatik digitizer / flex kablo gevşemesi veya hasarı",
                    "Geçici yazılım/arayüz takılması"
                ),
                confidence = confidence,
                safeUserChecks = listOf("Ekran koruyucuyu kontrol edip temizleyin", "Cihazı yeniden başlatıp tekrar deneyin"),
                safeTechnicianChecks = listOf("Servisler → Ekran / Dokunmatik multi-touch alanında ölü bölgeleri işaretleyin", "Şarjdan çıkarıp tekrar test edin"),
                serviceRecommended = true,
                serviceReason = "Belirli bölgelerde sürekli algılama kaybı çoğu zaman digitizer/flex kablo arızasına işaret eder.",
                riskyActionsToAvoid = listOf("Gizli servis kodu veya sysfs yazması denemeyin", "Root veya yetkisiz kernel modülü yüklemeyin"),
                calibrationNotice = defaultCalibrationNotice
            )
            DiagnosticSymptom.GHOST_TOUCH -> AiDiagnosticResult(
                symptomTitle = symptom.titleTr,
                evidenceSummary = evidence,
                possibleCauses = listOf(
                    "Uyumsuz/hasarlı şarj adaptörü veya kablo topraklama gürültüsü",
                    "Ekran üzerinde nem, statik yük veya çatlak cam",
                    "Digitizer IC veya ekran flex sorunu"
                ),
                confidence = confidence,
                safeUserChecks = listOf("Şarj kablosunu çıkarıp gözlemleyin", "Ekranı kuru ve temiz bezle silin"),
                safeTechnicianChecks = listOf("Ekran / Dokunmatik test alanında parmak değmeden koordinat oluşup oluşmadığını izleyin"),
                serviceRecommended = true,
                serviceReason = "Şarjdan bağımsız devam eden hayalet dokunuşlar yetkili/uzman servis kontrolü gerektirir.",
                riskyActionsToAvoid = listOf("Ekranı açmadan kimyasal sıvı dökmeyin", "Yazılımla kalibrasyon garantisi veren bilinmeyen araçlar kurmayın"),
                calibrationNotice = defaultCalibrationNotice
            )
            DiagnosticSymptom.DISPLAY_COLOR_UNIFORMITY -> AiDiagnosticResult(
                symptomTitle = symptom.titleTr,
                evidenceSummary = evidence,
                possibleCauses = listOf(
                    "Yazılımsal renk modu, Okuma Modu veya Gece Işığı ayarları",
                    "OLED/LCD yaşlanması, burn-in veya panel üretim sapması",
                    "Ekran konnektörü / panel arızası"
                ),
                confidence = confidence,
                safeUserChecks = listOf("Okuma Modu / Gece Işığı kapalıyken kontrol edin", "Parlaklığı pencere testinde karşılaştırın"),
                safeTechnicianChecks = listOf("Tam ekran RGB, beyaz, siyah ve gri gradient testlerini manuel gözlemleyin"),
                serviceRecommended = true,
                serviceReason = "Düz renklerde belirgin leke, çizgi veya ton sapması panel donanım arızası olabilir.",
                riskyActionsToAvoid = listOf("Kalibrasyon bölümü/sysfs yazmaya çalışmayın"),
                calibrationNotice = defaultCalibrationNotice
            )
            DiagnosticSymptom.PROXIMITY_SENSOR -> AiDiagnosticResult(
                symptomTitle = symptom.titleTr,
                evidenceSummary = evidence,
                possibleCauses = listOf(
                    "Sensör önünü kapatan kalın ekran koruyucu veya toz",
                    "Görüşme sırasında sanal/ultrasonik yakınlık sensörü algılama gecikmesi",
                    "Yakınlık sensörü flex veya pencere hasarı"
                ),
                confidence = confidence,
                safeUserChecks = listOf("Üst çerçeveyi temizleyin, sensörü örten koruyucu filmi kontrol edin"),
                safeTechnicianChecks = listOf("Servisler → Sensör Testleri ekranında yakınlık değeri değişimini gözlemleyin"),
                serviceRecommended = false,
                serviceReason = "Temiz ve engelsiz testte de değer hiç değişmiyorsa yetkili/uzman servis önerilir.",
                riskyActionsToAvoid = listOf("persist bölümüne müdahale etmeyin", "Gizli mühendislik kodlarıyla kalibrasyon yazmayın"),
                calibrationNotice = defaultCalibrationNotice
            )
            DiagnosticSymptom.MOTION_SENSORS -> AiDiagnosticResult(
                symptomTitle = symptom.titleTr,
                evidenceSummary = evidence,
                possibleCauses = listOf(
                    "Çevredeki güçlü mıknatıslı kılıf/tutucu",
                    "Yazılım/uygulama referans sapması",
                    "MEMS sensör modülü donanım arızası"
                ),
                confidence = confidence,
                safeUserChecks = listOf("Mıknatıslı kılıf veya araç tutucusunu çıkarın"),
                safeTechnicianChecks = listOf("Sensör Testleri ekranında düz zeminde ivmeölçer ve jiroskop sapmasını gözlemleyin"),
                serviceRecommended = false,
                serviceReason = "Düz zeminde sabit aşırı sapma varsa yetkili/uzman servis önerilir.",
                riskyActionsToAvoid = listOf("Root/persist sensör verisi silme işlemi yapmayın"),
                calibrationNotice = defaultCalibrationNotice
            )
            DiagnosticSymptom.FINGERPRINT -> AiDiagnosticResult(
                symptomTitle = symptom.titleTr,
                evidenceSummary = evidence,
                possibleCauses = listOf(
                    "Kuru/nemli parmak, kirli sensör veya kalın cam koruyucu",
                    "Kayıtlı biyometrik veri olmaması",
                    "Ekran değişimi sonrası optik/kapasitif sensör eşleşme veya flex sorunu"
                ),
                confidence = confidence,
                safeUserChecks = listOf("Sensörü temizleyip yeni parmak izi kaydı deneyin"),
                safeTechnicianChecks = listOf("Servisler → Parmak İzi Durumu ekranında BiometricManager ve BiometricPrompt yanıtını test edin"),
                serviceRecommended = true,
                serviceReason = "Özellikle ekran değişimi sonrası sensör kalibrasyonu üretici servis aracı gerektirir.",
                riskyActionsToAvoid = listOf("Biyometrik bölümlere (persist/tee) dokunmayın"),
                calibrationNotice = defaultCalibrationNotice
            )
            DiagnosticSymptom.CAMERA_FAILURE -> AiDiagnosticResult(
                symptomTitle = symptom.titleTr,
                evidenceSummary = evidence,
                possibleCauses = listOf(
                    "Başka bir uygulamanın kamerayı kilitlemesi veya izin eksikliği",
                    "Kamera uygulaması önbellek sorunu",
                    "Kamera modülü veya anakart konnektör arızası"
                ),
                confidence = confidence,
                safeUserChecks = listOf("Cihazı yeniden başlatıp kamera iznini kontrol edin"),
                safeTechnicianChecks = listOf("Servisler → Kamera / Titreşim / Tuşlar ekranında Camera2 önizlemesini deneyin"),
                serviceRecommended = true,
                serviceReason = "Önizleme sürekli siyah kalıyor veya CameraDevice hata veriyorsa donanım kontrolü önerilir.",
                riskyActionsToAvoid = listOf("Doğrulanmamış vendor/camera imajı flashlamayın")
            )
            DiagnosticSymptom.AUDIO_MIC_SPEAKER -> AiDiagnosticResult(
                symptomTitle = symptom.titleTr,
                evidenceSummary = evidence,
                possibleCauses = listOf(
                    "Hoparlör/mikrofon ızgarasında toz veya tıkanıklık",
                    "Bluetooth ses çıkışının aktif olması",
                    "Ses entegresi, hoparlör veya mikrofon flex arızası"
                ),
                confidence = confidence,
                safeUserChecks = listOf("Bluetooth bağlantısını kapatıp ses seviyesini kontrol edin"),
                safeTechnicianChecks = listOf("440 Hz düşük seviye test tonu ve canlı mikrofon RMS ölçümünü çalıştırın"),
                serviceRecommended = false,
                serviceReason = "Hem ton duyulmuyor hem mikrofon RMS sıfır kalıyorsa yetkili/uzman servis önerilir.",
                riskyActionsToAvoid = listOf("Yüksek basınçlı hava veya metal cisimle ızgara temizlemeyin")
            )
            DiagnosticSymptom.BATTERY_CHARGING -> AiDiagnosticResult(
                symptomTitle = symptom.titleTr,
                evidenceSummary = evidence,
                possibleCauses = listOf(
                    "Arızalı adaptör, kablo veya kirli USB-C portu",
                    "Yüksek arka plan güç tüketimi veya aşırı sıcaklık",
                    "Batarya hücre yıpranması veya şarj soketi/IC arızası"
                ),
                confidence = confidence,
                safeUserChecks = listOf("Farklı kablo ve orijinal adaptör ile deneyin"),
                safeTechnicianChecks = listOf("Host cihazsa pil yüzdesi/sıcaklık/voltajı; hedef cihazsa yalnızca izinli ADB dumpsys battery değerini inceleyin"),
                serviceRecommended = true,
                serviceReason = "Fiziksel şişme, aşırı ısınma veya hiç şarj almama durumunda cihazı kullanmayın ve yetkili servise başvurun.",
                riskyActionsToAvoid = listOf("Şarj almıyor diye ROM flashlamayı denemeyin")
            )
            DiagnosticSymptom.SIM_NETWORK -> AiDiagnosticResult(
                symptomTitle = symptom.titleTr,
                evidenceSummary = evidence,
                possibleCauses = listOf(
                    "SIM kart temassızlığı veya PIN/PUK kilidi",
                    "Uçak modu, zayıf kapsama veya operatör şebeke kısıtı",
                    "Modem/anten veya SIM yuvası donanım sorunu"
                ),
                confidence = confidence,
                safeUserChecks = listOf("SIM kartı kontrol edip uçak modunu açıp kapatın"),
                safeTechnicianChecks = listOf("Servisler → SIM / Şebeke ekranında SIM durumunu ve operatör bilgisini gözlemleyin"),
                serviceRecommended = false,
                serviceReason = "Bilinen çalışan SIM ile de şebeke yoksa yetkili/uzman servis önerilir.",
                riskyActionsToAvoid = listOf("modem/persist bölümüne yazmayın; IMEI değişikliği veya kilit atlatma yapmayın")
            )
            DiagnosticSymptom.BOOTLOOP -> AiDiagnosticResult(
                symptomTitle = symptom.titleTr,
                evidenceSummary = evidence,
                possibleCauses = listOf(
                    "Yarım kalan OTA veya uyumsuz güncelleme",
                    "Depolama doluluğu veya bozulmuş önbellek",
                    "Uyumsuz/yamalı sistem imajı veya donanım (depolama/anakart) arızası"
                ),
                confidence = confidence,
                safeUserChecks = listOf("Cihazı zorla yeniden başlatıp Recovery / Fastboot ekranına erişilebilirliği kontrol edin"),
                safeTechnicianChecks = listOf("Veri silmeden önce Fastboot getvar:product, unlocked, current-slot ve anti bilgilerini okuyun"),
                serviceRecommended = true,
                serviceReason = "Donanımsal açılış döngüsü veya doğrulanmamış bölüm hasarı veri kaybı riski taşır.",
                riskyActionsToAvoid = listOf("Bootloader kilitleme komutu çalıştırmayın", "Rastgele ROM flashlamayın")
            )
            DiagnosticSymptom.OTA_ROM_FASTBOOT -> AiDiagnosticResult(
                symptomTitle = symptom.titleTr,
                evidenceSummary = evidence,
                possibleCauses = listOf(
                    "Yanlış bölge/codename veya Recovery ROM'un Fastboot aracıyla seçilmesi",
                    "C10/özel build ibaresi veya doğrulanmamış kaynak",
                    "Anti-rollback belirsizliği veya eksik arşiv dosyası"
                ),
                confidence = confidence,
                safeUserChecks = listOf("ROM türünü (Fastboot/Recovery/OTA) ve model/bölge kodunu doğrulayın"),
                safeTechnicianChecks = listOf("Sorunlar / C10 Tanı ekranında log dosyasını salt-okunur tarayın ve ROM Sağlığı ekranında SHA-256 kontrolü yapın"),
                serviceRecommended = false,
                serviceReason = "Doğru resmî Fastboot paketi doğrulanamıyorsa yetkili servis veya resmî OTA önerilir.",
                riskyActionsToAvoid = listOf("C10 veya UNKNOWN anti-rollback varken sürüm düşürmeyin", "Bootloader kilitlemeyin")
            )
            DiagnosticSymptom.USB_OTG -> AiDiagnosticResult(
                symptomTitle = symptom.titleTr,
                evidenceSummary = evidence,
                possibleCauses = listOf(
                    "Yalnızca şarj destekleyen (veri hattı olmayan) kablo veya OTG adaptörü",
                    "Host telefonun USB OTG desteklememesi veya pil tasarrufu kısıtı",
                    "USB erişim izninin verilmemesi veya gevşek soket"
                ),
                confidence = confidence,
                safeUserChecks = listOf("Veri destekli OTG kablosu kullanın ve pil tasarrufunu kapatın"),
                safeTechnicianChecks = listOf("Ana paneldeki Host OTG, cihaz adedi, VID/PID, Bulk IN/OUT ve USB izin satırlarını ayrı ayrı doğrulayın"),
                serviceRecommended = false,
                serviceReason = "Farklı veri kablolarıyla da cihaz sayısı 0 kalıyorsa USB-C soket kontrolü önerilir.",
                riskyActionsToAvoid = listOf("Windows .sys sürücüsü veya harici 'USB driver' APK'sı kurmaya çalışmayın")
            )
        }
    }

    override fun analyzeMiFlashError(errorCode: String, rawResponse: String): AiDiagnosticResult {
        val code = errorCode.trim().uppercase()
        val safeRaw = SensitiveDataRedactor.redact(rawResponse.trim()).take(220)
        val evidence = if (safeRaw.isNotEmpty()) "Hata kodu: $code • Ham yanıt: $safeRaw" else "Hata kodu: $code (ham cihaz yanıtı yok)"

        val (title, causes, userSteps, techSteps, serviceNeeded, avoid) = when (code) {
            "FASTBOOT_NOT_VISIBLE" -> ErrorTemplate(
                "Fastboot cihazı algılanmadı",
                listOf("Hedef telefon Fastboot modunda değil", "Kablo yalnızca şarj destekliyor", "OTG bağlantısı tanınmadı"),
                listOf("Hedefi Güç + Ses Kısma ile Fastboot ekranına alın", "Farklı veri destekli OTG kablosu deneyin"),
                listOf("USB cihaz adedinin > 0 olduğunu ve arayüz protokolünün 0x03 olduğunu doğrulayın"),
                false,
                listOf("Cihaz görünmüyorken flash planı zorlamayın")
            )
            "USB_PERMISSION_DENIED" -> ErrorTemplate(
                "Android USB izni reddedildi",
                listOf("İzin penceresi iptal edildi", "Sistem kısıtlaması devreye girdi"),
                listOf("Kabloyu çıkarıp yeniden takın ve izin penceresini onaylayın"),
                listOf("Android sistem ayarlarından uygulamanın ön planda olduğundan emin olun"),
                false,
                listOf("İzin olmadan bağlantı açmayı denemeyin")
            )
            "USB_MANAGER_MISSING" -> ErrorTemplate(
                "UsbManager hizmetine erişilemiyor",
                listOf("Host telefon USB Host API desteklemiyor veya kısıtlı ortamda çalışıyor"),
                listOf("USB OTG destekleyen farklı bir Android host telefon kullanın"),
                listOf("PackageManager FEATURE_USB_HOST desteğini kontrol edin"),
                false,
                listOf("Sahte veya harici USB sürücü APK'sı yüklemeyin")
            )
            "PRODUCT_MISMATCH" -> ErrorTemplate(
                "Codename / ürün uyuşmazlığı",
                listOf("Seçilen ROM farklı Xiaomi/Redmi/POCO modeline ait"),
                listOf("ROM paketini derhal değiştirin ve hedef getvar:product değeriyle birebir eşleştirin"),
                listOf("ROM Bulucu üzerinden yalnızca doğrulanmış codename paketini seçin"),
                false,
                listOf("Uyuşmayan ROM'u hiçbir koşulda flashlamayın")
            )
            "ROM_REGION_MISMATCH" -> ErrorTemplate(
                "ROM bölge kodu uyuşmazlığı",
                listOf("Global / EEA / TR / IN / RU varyantı hedef cihazdan farklı"),
                listOf("Cihazın gerçek bölge ailesine ait resmî Fastboot paketini edinin"),
                listOf("android-info.txt ve bölge etiketini deterministik olarak doğrulayın"),
                false,
                listOf("Farklı bölge ROM'u üzerine kilitleme/flash yapmayın")
            )
            "ROM_ARCHIVE_INVALID", "ROM_HASH_MISMATCH" -> ErrorTemplate(
                "ROM arşivi bozuk veya hash uyuşmuyor",
                listOf("Eksik indirme", "Path traversal / arşiv bombası güvenlik engeli", "SHA-256 uyuşmazlığı"),
                listOf("Dosyayı güvenilir kaynaktan yeniden indirip ROM Sağlığı ekranında tekrar tarayın"),
                listOf("images/ klasörü, boyutlar ve sağlayıcı SHA-256 listesini karşılaştırın"),
                false,
                listOf("Doğrulanmamış veya bozuk arşivi çıkarmayın / flashlamayın")
            )
            "FASTBOOTD_REQUIRED" -> ErrorTemplate(
                "FastbootD (userspace) modu gerekli",
                listOf("Dinamik bölüm (system/product/vendor) işlemi standart bootloader modunda desteklenmez"),
                listOf("Hedef cihazı FastbootD ekranına almadan devam etmeyin"),
                listOf("getvar:is-userspace yanıtının 'yes' olduğunu doğrulayın"),
                false,
                listOf("Yanlış modda kritik bölümlere yazma denemeyin")
            )
            "BOOTLOADER_LOCKED" -> ErrorTemplate(
                "Bootloader kilitli veya UNKNOWN",
                listOf("getvar:unlocked 'yes/true' yanıtı vermedi"),
                listOf("Resmî Xiaomi Bootloader rehberini takip edin"),
                listOf("Fastboot Komut Merkezi'nden getvar unlocked çıktısını inceleyin"),
                false,
                listOf("Kilitli bootloader güvenliğini aşmaya çalışmayın")
            )
            "ANTI_ROLLBACK_UNKNOWN" -> ErrorTemplate(
                "Anti-rollback (ARB) durumu bilinmiyor",
                listOf("Bootloader getvar:anti yanıtı vermedi veya sürüm bilgisi eksik"),
                listOf("Sürüm düşürme yapmayın ve güncel resmî sürümü tercih edin"),
                listOf("ARB bilgisi doğrulanmadan downgrade kapısını açmayın"),
                false,
                listOf("ARB belirsizken eski ROM flashlamayın")
            )
            "INSUFFICIENT_STORAGE", "LOW_HOST_BATTERY" -> ErrorTemplate(
                "Host telefon kaynağı yetersiz",
                listOf("Host pil %40 altında veya boş depolama 5 GB altında"),
                listOf("Host telefonu şarj edin ve en az 5 GB boş alan açın"),
                listOf("Pil tasarrufunu kapatıp Sağlık Kontrollerini yenileyin"),
                false,
                listOf("Düşük pilde OTG aktarımı başlatmayın")
            )
            "USB_DISCONNECTED" -> ErrorTemplate(
                "USB bağlantısı kesildi",
                listOf("Kablo temassızlığı, gevşek OTG adaptörü veya host güç kesintisi"),
                listOf("Kabloyu sabitleyin, otomatik devam etmeyin; önce cihaz durumunu yeniden sorgulayın"),
                listOf("Tamamlanan ve durumu bilinmeyen partition kayıtlarını inceleyin"),
                true,
                listOf("Kesilen aktarımı körlemesine otomatik tekrar başlatmayın")
            )
            else -> ErrorTemplate(
                MiFlashErrorCode.entries.firstOrNull { it.code == code }?.titleTr ?: "MiFlash / Fastboot Hatası",
                listOf("Bootloader komutu reddetti", "Desteklenmeyen bölüm/mod", "USB zaman aşımı"),
                listOf("Ham hata çıktısını kaydedip veri silmeyen salt-okunur sorgularla durumu kontrol edin"),
                listOf("getvar:product, unlocked, current-slot, is-userspace ve anti yanıtlarını yeniden alın"),
                false,
                listOf("Bilinmeyen komutu veya erase işlemini zorlamayın")
            )
        }

        return AiDiagnosticResult(
            symptomTitle = "$code — ${title}",
            evidenceSummary = evidence,
            possibleCauses = causes,
            confidence = if (safeRaw.isNotEmpty()) ConfidenceLevel.MEDIUM else ConfidenceLevel.LOW,
            safeUserChecks = userSteps,
            safeTechnicianChecks = techSteps,
            serviceRecommended = serviceNeeded,
            serviceReason = if (serviceNeeded) "Aktarım sırasında kopma veya kritik hata durumunda uzman servis kontrolü önerilir." else "Önce veri silmeyen güvenli kontrol adımlarını uygulayın.",
            riskyActionsToAvoid = avoid,
            sourceLabel = "Yerel Kural Motoru (AI servisi bağlı değil — deterministik kapıları etkilemez)",
            isRemoteLlm = false
        )
    }

    private fun isRelevantEvidence(symptom: DiagnosticSymptom, res: ServiceTestResult): Boolean {
        return when (symptom) {
            DiagnosticSymptom.TOUCH_DEAD_ZONES, DiagnosticSymptom.GHOST_TOUCH, DiagnosticSymptom.DISPLAY_COLOR_UNIFORMITY ->
                res.id.contains("display") || res.id.contains("torch")
            DiagnosticSymptom.PROXIMITY_SENSOR, DiagnosticSymptom.MOTION_SENSORS -> res.id.contains("sensor")
            DiagnosticSymptom.FINGERPRINT -> res.id.contains("bio")
            DiagnosticSymptom.CAMERA_FAILURE -> res.id.contains("cam")
            DiagnosticSymptom.AUDIO_MIC_SPEAKER -> res.id.contains("audio")
            DiagnosticSymptom.SIM_NETWORK -> res.id.contains("sim")
            DiagnosticSymptom.USB_OTG -> res.id.contains("adb") || res.id.contains("wifi")
            else -> false
        }
    }

    private data class ErrorTemplate(
        val title: String,
        val causes: List<String>,
        val userSteps: List<String>,
        val techSteps: List<String>,
        val serviceNeeded: Boolean,
        val avoid: List<String>
    )
}

/**
 * Placeholder adapter for an optional future remote AI backend.
 * Zero API keys are embedded in the APK; when unconfigured it falls back transparently
 * to LocalDiagnosticAssistant without claiming remote LLM execution.
 */
class RemoteAiDiagnosticAssistant(
    private val endpointConfigured: Boolean = false,
    private val fallback: LocalDiagnosticAssistant = LocalDiagnosticAssistant()
) : DiagnosticAssistant {

    override val isRemoteProviderConfigured: Boolean = endpointConfigured
    override val statusBannerTr: String
        get() = if (endpointConfigured) {
            "Uzak AI sağlayıcı yapılandırıldı (veri gönderimi öncesi onay ve redaksiyon zorunlu)"
        } else {
            "AI servisi bağlı değil — yerel teşhis motoru çalışıyor"
        }

    override fun analyzeSymptom(
        symptom: DiagnosticSymptom,
        recentResults: List<ServiceTestResult>,
        userLogExcerpt: String
    ): AiDiagnosticResult {
        // Without a verified backend provider and explicit consent, always use local rules honestly.
        return fallback.analyzeSymptom(symptom, recentResults, userLogExcerpt)
    }

    override fun analyzeMiFlashError(errorCode: String, rawResponse: String): AiDiagnosticResult {
        return fallback.analyzeMiFlashError(errorCode, rawResponse)
    }
}
