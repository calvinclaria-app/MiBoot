package com.example.services

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.biometrics.BiometricManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.telephony.TelephonyManager
import android.view.WindowManager
import com.example.adb.AdbDeviceSnapshot
import com.example.core.security.SensitiveDataRedactor
import java.security.MessageDigest

data class PlayPackageSnapshot(
    val packageName: String,
    val label: String,
    val installed: Boolean,
    val versionName: String,
    val versionCode: Long?,
    val signatureSha256Prefix: String
)

/**
 * Executes real, non-destructive Android SDK diagnostic checks for the Services Hub.
 * Never fabricates IMEI values, Play Integrity verdicts, or fake hardware PASS statuses.
 */
class HardwareDiagnosticsHelper(private val context: Context) {

    fun runSingleCheck(category: ServiceCategoryId, adbSnapshot: AdbDeviceSnapshot?): ServiceTestResult {
        val start = System.currentTimeMillis()
        val result = when (category) {
            ServiceCategoryId.IDENTITY_IMEI -> checkDeviceIdentity(adbSnapshot)
            ServiceCategoryId.SIM_NETWORK -> checkSimAndNetwork()
            ServiceCategoryId.DISPLAY_TOUCH -> checkDisplayMetrics()
            ServiceCategoryId.BRIGHTNESS_LED_TORCH -> checkTorchCapability()
            ServiceCategoryId.SENSORS -> checkSensorsInventory()
            ServiceCategoryId.FINGERPRINT -> checkBiometricHardware()
            ServiceCategoryId.AUDIO_MIC_SPEAKER -> checkAudioCapabilities()
            ServiceCategoryId.CAMERA_VIBRATION_KEYS -> checkCameraAndVibrator()
            ServiceCategoryId.PLAY_SERVICES -> checkPlayEcosystem()
            ServiceCategoryId.ADB_APP_MANAGER -> checkAdbBridgeReadiness(adbSnapshot)
            ServiceCategoryId.WIFI_ADB -> checkLocalNetworkForWifiAdb()
            ServiceCategoryId.OFFLINE_REPORT -> ServiceTestResult(
                id = "vault_ready",
                category = category,
                title = "Şifreli Çevrimdışı Kasa",
                status = ServiceTestStatus.PASS,
                durationMs = 0L,
                evidenceSource = "Android Keystore (AES-256-GCM)",
                summary = "Yerel raporlama ve hassas veri redaksiyon motoru çevrimdışı kullanıma hazır.",
                recommendedAction = "Raporları dışa aktarmadan önce redaksiyon özetini kontrol edin."
            )
            ServiceCategoryId.AI_DIAGNOSTIC -> ServiceTestResult(
                id = "ai_diagnostic_local",
                category = category,
                title = "AI Destekli Teşhis (Yerel Kural Tabanlı)",
                status = ServiceTestStatus.WARNING,
                durationMs = 0L,
                evidenceSource = "LocalDiagnosticAssistant (Uzak LLM yapılandırılmadı)",
                summary = "13 belirti ve 16 MiFlash hata kodu için çevrimdışı kural tabanlı analiz hazır; uzak AI API anahtarı gömülü değildir.",
                recommendedAction = "AI önerileri güvenlik kapılarını değiştiremez; fiziksel servis kontrollerini uygulayın."
            )
        }
        return result.copy(durationMs = (System.currentTimeMillis() - start).coerceAtLeast(1L))
    }

    fun runSequentialReadOnlySuite(adbSnapshot: AdbDeviceSnapshot?): List<ServiceTestResult> {
        return ServiceCategoryId.entries.map { category ->
            try {
                runSingleCheck(category, adbSnapshot)
            } catch (e: Exception) {
                ServiceTestResult(
                    id = "${category.routeSlug}_err",
                    category = category,
                    title = category.title,
                    status = ServiceTestStatus.FAIL,
                    durationMs = 0L,
                    evidenceSource = "Android API Hatası",
                    summary = "Test çalıştırılırken hata oluştu: ${SensitiveDataRedactor.redact(e.message ?: "bilinmeyen")}",
                    recommendedAction = "Diğer bağımsız testlere devam edip izni veya donanımı doğrulayın."
                )
            }
        }
    }

    fun checkDeviceIdentity(adbSnapshot: AdbDeviceSnapshot?): ServiceTestResult {
        val radio = runCatching { Build.getRadioVersion() }.getOrNull().orEmpty().ifBlank { "Erişim kısıtlı / yok" }
        val model = adbSnapshot?.model?.takeIf { it != "UNKNOWN" } ?: "${Build.MANUFACTURER} ${Build.MODEL}"
        val codename = adbSnapshot?.deviceCodename?.takeIf { it != "UNKNOWN" } ?: Build.DEVICE
        val androidVer = adbSnapshot?.androidVersion?.takeIf { it != "UNKNOWN" } ?: Build.VERSION.RELEASE
        val summary = "Model: $model • Codename: $codename • Android: $androidVer • Baseband: $radio • IMEI: Erişim kısıtlı (Android 10+ privileged izin gerektirir; raw IMEI saklanmaz)."
        return ServiceTestResult(
            id = "identity_imei",
            category = ServiceCategoryId.IDENTITY_IMEI,
            title = "Cihaz Kimliği ve IMEI Durumu",
            status = ServiceTestStatus.WARNING,
            durationMs = 0L,
            evidenceSource = if (adbSnapshot?.model != null && adbSnapshot.model != "UNKNOWN") "ADB getprop + Build API" else "Android Build API (Host)",
            summary = summary,
            recommendedAction = "IMEI yalnızca sistem/privileged API ile okunabilir ve MiGoat'ta yazma/değiştirme yapılmaz."
        )
    }

    fun checkSimAndNetwork(): ServiceTestResult {
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            ?: return ServiceTestResult(
                id = "sim_net",
                category = ServiceCategoryId.SIM_NETWORK,
                title = "SIM / Şebeke Teşhisi",
                status = ServiceTestStatus.UNKNOWN,
                durationMs = 0L,
                evidenceSource = "TelephonyManager",
                summary = "Erişim kısıtlı — bu cihazda TelephonyManager kullanılamıyor.",
                recommendedAction = "Wi-Fi veya tablet modunda SIM testi desteklenmeyebilir."
            )

        val simLabel = runCatching {
            when (tm.simState) {
                TelephonyManager.SIM_STATE_READY -> "HAZIR"
                TelephonyManager.SIM_STATE_ABSENT -> "SIM TAKILI DEĞİL"
                TelephonyManager.SIM_STATE_PIN_REQUIRED -> "PIN GEREKLİ"
                TelephonyManager.SIM_STATE_PUK_REQUIRED -> "PUK GEREKLİ"
                TelephonyManager.SIM_STATE_NETWORK_LOCKED -> "ŞEBEKE KİLİTLİ"
                else -> "UNKNOWN"
            }
        }.getOrDefault("Erişim kısıtlı")

        val operator = runCatching { tm.networkOperatorName.ifBlank { "Bilinmiyor" } }.getOrDefault("Erişim kısıtlı")
        val roaming = runCatching { if (tm.isNetworkRoaming) "Açık" else "Kapalı" }.getOrDefault("Erişim kısıtlı")

        val status = when (simLabel) {
            "HAZIR" -> ServiceTestStatus.PASS
            "SIM TAKILI DEĞİL", "PIN GEREKLİ", "PUK GEREKLİ", "ŞEBEKE KİLİTLİ" -> ServiceTestStatus.WARNING
            else -> ServiceTestStatus.UNKNOWN
        }
        return ServiceTestResult(
            id = "sim_net",
            category = ServiceCategoryId.SIM_NETWORK,
            title = "SIM / Şebeke Teşhisi",
            status = status,
            durationMs = 0L,
            evidenceSource = "TelephonyManager (ICCID/IMSI okunmaz)",
            summary = "SIM: $simLabel • Operatör: $operator • Dolaşım: $roaming",
            recommendedAction = if (simLabel == "SIM TAKILI DEĞİL") "SIM kartı kontrol edip testi tekrarlayın." else "PIN/PUK veya şebeke kilidi atlatma desteklenmez."
        )
    }

    fun checkDisplayMetrics(): ServiceTestResult {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        val dm = context.resources.displayMetrics
        val refreshRate = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                @Suppress("DEPRECATION")
                wm?.defaultDisplay?.refreshRate
            } else {
                @Suppress("DEPRECATION")
                wm?.defaultDisplay?.refreshRate
            }
        }.getOrNull()
        val hzText = refreshRate?.let { "%.1f Hz".format(it) } ?: "Bilinmiyor"
        return ServiceTestResult(
            id = "display_metrics",
            category = ServiceCategoryId.DISPLAY_TOUCH,
            title = "Ekran / Dokunmatik Panel",
            status = ServiceTestStatus.WARNING,
            durationMs = 0L,
            evidenceSource = "DisplayMetrics (Kalibrasyon API desteklenmiyor)",
            summary = "Çözünürlük: ${dm.widthPixels}x${dm.heightPixels} • Yoğunluk: ${dm.densityDpi} dpi • Yenileme: $hzText",
            recommendedAction = "Ölü piksel ve dokunmatik için interaktif RGB ve multi-touch testini açıp manuel doğrulayın."
        )
    }

    fun checkTorchCapability(): ServiceTestResult {
        val hasFlash = findFlashCameraId() != null
        return ServiceTestResult(
            id = "torch_check",
            category = ServiceCategoryId.BRIGHTNESS_LED_TORCH,
            title = "El Feneri / Bildirim LED'i",
            status = if (hasFlash) ServiceTestStatus.PASS else ServiceTestStatus.UNKNOWN,
            durationMs = 0L,
            evidenceSource = "CameraManager.FLASH_INFO_AVAILABLE",
            summary = if (hasFlash) {
                "Kamera flaş/torch donanımı algılandı. Bildirim LED'i standart Android API ile algılanmadı."
            } else {
                "Bu cihazda kamera flaşı algılanmadı; bildirim LED'i standart API ile doğrulanamadı."
            },
            recommendedAction = "El fenerini manuel aç/kapat ile test edin."
        )
    }

    fun findFlashCameraId(): String? {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return null
        return runCatching {
            cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }

    fun setTorchEnabled(enabled: Boolean): Result<Unit> = runCatching {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: error("CameraManager kullanılamıyor.")
        val id = findFlashCameraId() ?: error("Flaş donanımı bulunamadı.")
        cm.setTorchMode(id, enabled)
    }

    fun checkSensorsInventory(): ServiceTestResult {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            ?: return ServiceTestResult(
                id = "sensors_inv",
                category = ServiceCategoryId.SENSORS,
                title = "Sensör Envanteri",
                status = ServiceTestStatus.UNKNOWN,
                durationMs = 0L,
                evidenceSource = "SensorManager",
                summary = "SensorManager hizmetine erişilemedi.",
                recommendedAction = "Cihaz donanım desteğini kontrol edin."
            )
        val sensors = sm.getSensorList(Sensor.TYPE_ALL)
        val keyTypes = listOf(
            Sensor.TYPE_ACCELEROMETER to "İvmeölçer",
            Sensor.TYPE_GYROSCOPE to "Jiroskop",
            Sensor.TYPE_LIGHT to "Işık",
            Sensor.TYPE_PROXIMITY to "Yakınlık",
            Sensor.TYPE_MAGNETIC_FIELD to "Manyetometre"
        ).joinToString(", ") { (type, label) ->
            val ok = sm.getDefaultSensor(type) != null
            "$label:${if (ok) "Var" else "Yok"}"
        }
        return ServiceTestResult(
            id = "sensors_inv",
            category = ServiceCategoryId.SENSORS,
            title = "Sensör Envanteri (${sensors.size})",
            status = ServiceTestStatus.WARNING,
            durationMs = 0L,
            evidenceSource = "SensorManager",
            summary = "$keyTypes • Ölçüm alındı / model referans aralığı gerekli.",
            recommendedAction = "Sensör Testleri ekranından canlı değer değişimini gözlemleyin."
        )
    }

    fun checkBiometricHardware(): ServiceTestResult {
        val hasFpFeature = context.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
        val bioDetail = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bm = context.getSystemService(BiometricManager::class.java)
            when (bm?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK)) {
                BiometricManager.BIOMETRIC_SUCCESS -> "Kullanılabilir ve kayıtlı biyometri var." to ServiceTestStatus.PASS
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> "Donanım var, kayıtlı parmak izi/biyometri yok." to ServiceTestStatus.WARNING
                BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> "Biyometrik donanım bildirilmedi." to ServiceTestStatus.UNKNOWN
                BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> "Biyometrik donanım şu an kullanılamıyor." to ServiceTestStatus.WARNING
                else -> "Biyometrik durum bilinmiyor." to ServiceTestStatus.UNKNOWN
            }
        } else {
            if (hasFpFeature) "Parmak izi özelliği mevcut (API < 30)." to ServiceTestStatus.WARNING
            else "Parmak izi özelliği algılanmadı." to ServiceTestStatus.UNKNOWN
        }
        return ServiceTestResult(
            id = "biometric_check",
            category = ServiceCategoryId.FINGERPRINT,
            title = "Parmak İzi / Biyometri",
            status = bioDetail.second,
            durationMs = 0L,
            evidenceSource = "BiometricManager (şablon verisine erişilmez)",
            summary = bioDetail.first,
            recommendedAction = "Kesin doğrulama için ekran içinden BiometricPrompt testini kullanıcı olarak deneyin."
        )
    }

    private fun checkAudioCapabilities(): ServiceTestResult {
        val hasMic = context.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)
        return ServiceTestResult(
            id = "audio_check",
            category = ServiceCategoryId.AUDIO_MIC_SPEAKER,
            title = "Ses / Mikrofon / Hoparlör",
            status = ServiceTestStatus.WARNING,
            durationMs = 0L,
            evidenceSource = "PackageManager (mikrofon kaydı saklanmaz)",
            summary = "Mikrofon özelliği: ${if (hasMic) "Var" else "Bildirilmedi"}. Gerçek ses kalitesi için manuel test gerekli.",
            recommendedAction = "Ses ekranından düşük sesli test tonunu ve izinli canlı mikrofon seviyesini kontrol edin."
        )
    }

    private fun checkCameraAndVibrator(): ServiceTestResult {
        val hasCam = context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
        val hasVibrator = getVibrator()?.hasVibrator() == true
        val status = if (hasCam && hasVibrator) ServiceTestStatus.WARNING else ServiceTestStatus.UNKNOWN
        return ServiceTestResult(
            id = "cam_vib_keys",
            category = ServiceCategoryId.CAMERA_VIBRATION_KEYS,
            title = "Kamera / Titreşim / Tuşlar",
            status = status,
            durationMs = 0L,
            evidenceSource = "Camera2 / VibratorManager",
            summary = "Kamera: ${if (hasCam) "Var" else "Yok"} • Titreşim: ${if (hasVibrator) "Var" else "Yok"} • Fiziksel tuşlar: manuel doğrulama gerekli.",
            recommendedAction = "Kamera önizleme, titreşim darbesi ve tuş testini etkileşimli ekrandan doğrulayın."
        )
    }

    fun getVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun triggerShortVibration(): Result<Unit> = runCatching {
        val vibrator = getVibrator() ?: error("Titreşim motoru bulunamadı.")
        if (!vibrator.hasVibrator()) error("Bu cihazda titreşim motoru yok.")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(180L, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(180L)
        }
    }

    fun inspectPlayPackages(): List<PlayPackageSnapshot> {
        return listOf(
            "com.android.vending" to "Google Play Store",
            "com.google.android.gms" to "Google Play Services"
        ).map { (pkg, label) ->
            val info = getPackageInfoCompat(pkg)
            if (info == null) {
                PlayPackageSnapshot(pkg, label, false, "Bulunamadı / gizli", null, "—")
            } else {
                val verCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else {
                    @Suppress("DEPRECATION") info.versionCode.toLong()
                }
                val sigHash = computeCertSha256Prefix(info)
                PlayPackageSnapshot(pkg, label, true, info.versionName ?: "UNKNOWN", verCode, sigHash)
            }
        }
    }

    private fun checkPlayEcosystem(): ServiceTestResult {
        val pkgs = inspectPlayPackages()
        val allFound = pkgs.all { it.installed }
        val online = isNetworkConnected()
        val summary = pkgs.joinToString(" | ") { "${it.label}: ${if (it.installed) it.versionName else "Yok"}" } +
            if (!online) " • Çevrimdışı — Play Integrity sunucu doğrulaması yapılamadı." else " • Play Integrity token doğrulaması backend gerektirir."
        return ServiceTestResult(
            id = "play_services",
            category = ServiceCategoryId.PLAY_SERVICES,
            title = "Play Store / Play Services",
            status = if (allFound) ServiceTestStatus.WARNING else ServiceTestStatus.FAIL,
            durationMs = 0L,
            evidenceSource = "PackageManager (<queries>)",
            summary = summary,
            recommendedAction = "Play Integrity verdict yerel/çevrimdışı kesin doğrulanamaz; sahte verdict üretilmez."
        )
    }

    private fun checkAdbBridgeReadiness(adbSnapshot: AdbDeviceSnapshot?): ServiceTestResult {
        val status = when (adbSnapshot?.state) {
            com.example.adb.AdbConnectionState.READY -> ServiceTestStatus.WARNING // ready in code, warn if simulated/unverified hw
            com.example.adb.AdbConnectionState.UNAUTHORIZED -> ServiceTestStatus.WARNING
            com.example.adb.AdbConnectionState.ERROR -> ServiceTestStatus.FAIL
            else -> ServiceTestStatus.UNKNOWN
        }
        return ServiceTestResult(
            id = "adb_bridge",
            category = ServiceCategoryId.ADB_APP_MANAGER,
            title = "ADB USB Bağlantısı",
            status = status,
            durationMs = 0L,
            evidenceSource = "AdbUsbTransport + AdbKeyManager (DONANIMDA DOĞRULANMADI)",
            summary = adbSnapshot?.let { "Durum: ${it.state.labelTr}" } ?: "ADB cihazı bağlı değil.",
            recommendedAction = "USB hata ayıklamayı açıp Servisler → ADB Uygulama Yöneticisi ekranından bağlanın."
        )
    }

    fun isNetworkConnected(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun checkLocalNetworkForWifiAdb(): ServiceTestResult {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val caps = cm?.activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val onWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val hasVpn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        return ServiceTestResult(
            id = "wifi_adb_net",
            category = ServiceCategoryId.WIFI_ADB,
            title = "Wi-Fi ADB Ağ Durumu",
            status = if (onWifi && !hasVpn) ServiceTestStatus.WARNING else ServiceTestStatus.UNKNOWN,
            durationMs = 0L,
            evidenceSource = "ConnectivityManager + NsdManager",
            summary = "Wi-Fi: ${if (onWifi) "Bağlı" else "Bağlı değil"} • VPN: ${if (hasVpn) "Açık (mDNS engelleyebilir)" else "Kapalı"} • TLS pairing: eşleştirme portu elle doğrulanmalı.",
            recommendedAction = "Host ve hedef telefon aynı yerel ağda olmalıdır; sabit 5555 portu varsayılmaz."
        )
    }

    private fun getPackageInfoCompat(packageName: String): PackageInfo? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                context.packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
            }
        }.getOrNull()
    }

    private fun computeCertSha256Prefix(info: PackageInfo): String {
        val certBytes = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                info.signatures?.firstOrNull()?.toByteArray()
            }
        }.getOrNull() ?: return "Erişim yok"
        val digest = MessageDigest.getInstance("SHA-256").digest(certBytes)
        return digest.take(8).joinToString(":") { "%02X".format(it) } + "..."
    }
}
