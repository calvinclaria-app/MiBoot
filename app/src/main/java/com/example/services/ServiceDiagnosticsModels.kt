package com.example.services

import com.example.core.model.CheckStatus

enum class ServiceCategoryId(
    val title: String,
    val subtitle: String,
    val routeSlug: String
) {
    IDENTITY_IMEI("Cihaz Kimliği ve IMEI", "Model, build ve gizlilik-maskeli IMEI durumu", "identity"),
    SIM_NETWORK("SIM / Şebeke Teşhisi", "SIM durumu, operatör, dolaşım ve erişim kısıtları", "sim"),
    DISPLAY_TOUCH("Ekran / Dokunmatik", "RGB, gri tonlama, multi-touch ve ölü piksel", "display"),
    BRIGHTNESS_LED_TORCH("Parlaklık / LED / Fener", "Pencere parlaklığı, el feneri ve LED durumu", "torch"),
    SENSORS("Sensör Testleri", "Canlı ivmeölçer, jiroskop, ışık ve yakınlık", "sensors"),
    FINGERPRINT("Parmak İzi Durumu", "BiometricManager ve kullanıcı doğrulama testi", "fingerprint"),
    AUDIO_MIC_SPEAKER("Ses / Mikrofon / Hoparlör", "Güvenli test tonu ve canlı mikrofon seviyesi", "audio"),
    CAMERA_VIBRATION_KEYS("Kamera / Titreşim / Tuşlar", "Camera2 önizleme, titreşim ve manuel tuş testi", "camera"),
    PLAY_SERVICES("Play Store / Play Services", "Paket sürümü, imza özeti ve çevrimdışı not", "play"),
    ADB_APP_MANAGER("ADB Uygulama Yöneticisi", "USB ADB bağlantısı ve güvenli paket kaldırma", "adb_apps"),
    WIFI_ADB("Wi-Fi ADB Bağlantısı", "Android 11+ mDNS keşfi ve eşleştirme rehberi", "wifi_adb"),
    OFFLINE_REPORT("Servis Raporu / Kasa", "AES-256-GCM şifreli yerel kayıt ve dışa aktarım", "vault"),
    AI_DIAGNOSTIC("AI Destekli Teşhis", "Çevrimdışı kural tabanlı arıza analizi ve kalibrasyon notları", "ai_diagnostic")
}

enum class ServiceTestStatus(val labelTr: String) {
    PASS("Doğrulandı"),
    FAIL("Hata"),
    WARNING("Uyarı / Kontrol"),
    UNKNOWN("Ölçülemedi");

    fun toCheckStatus(): CheckStatus = when (this) {
        PASS -> CheckStatus.PASS
        FAIL -> CheckStatus.FAIL
        WARNING -> CheckStatus.WARNING
        UNKNOWN -> CheckStatus.UNKNOWN
    }
}

data class ServiceTestResult(
    val id: String,
    val category: ServiceCategoryId,
    val title: String,
    val status: ServiceTestStatus,
    val durationMs: Long,
    val evidenceSource: String,
    val summary: String,
    val recommendedAction: String,
    val simulated: Boolean = false
)

data class ServiceRunSummary(
    val passCount: Int,
    val failCount: Int,
    val warningCount: Int,
    val unknownCount: Int
) {
    val total: Int get() = passCount + failCount + warningCount + unknownCount
}

object ServiceStatusMapper {
    fun summarize(results: List<ServiceTestResult>): ServiceRunSummary {
        return ServiceRunSummary(
            passCount = results.count { it.status == ServiceTestStatus.PASS },
            failCount = results.count { it.status == ServiceTestStatus.FAIL },
            warningCount = results.count { it.status == ServiceTestStatus.WARNING },
            unknownCount = results.count { it.status == ServiceTestStatus.UNKNOWN }
        )
    }

    /**
     * Never converts UNKNOWN or restricted results into PASS.
     */
    fun statusFromNullableMeasurement(hasRealMeasurement: Boolean, isHealthy: Boolean?): ServiceTestStatus {
        if (!hasRealMeasurement) return ServiceTestStatus.UNKNOWN
        return when (isHealthy) {
            true -> ServiceTestStatus.PASS
            false -> ServiceTestStatus.FAIL
            null -> ServiceTestStatus.WARNING
        }
    }
}
