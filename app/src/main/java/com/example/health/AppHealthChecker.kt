package com.example.health

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.provider.Settings
import com.example.core.model.CheckStatus
import com.example.core.model.HealthCheckItem
import com.example.core.model.ProtocolMode
import com.example.core.model.UsbDeviceSummary
import com.example.data.rom.RomArchiveInspector

/**
 * Performs genuine Android host health diagnostics without guessing or faking inaccessible settings.
 */
class AppHealthChecker(private val context: Context) {

    data class HostSnapshot(
        val batteryPercent: Int,
        val isCharging: Boolean,
        val isPowerSaveEnabled: Boolean,
        val freeStorageBytes: Long,
        val checks: List<HealthCheckItem>,
        val batteryTemperatureC: Float? = null,
        val batteryVoltageMv: Int? = null
    )

    fun evaluateHost(
        isUsbHostSupported: Boolean,
        attachedDevices: List<UsbDeviceSummary>,
        romLoaded: Boolean
    ): HostSnapshot {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val plugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val isCharging = plugged != 0
        val rawTemp = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        val batteryTempC = if (rawTemp > 0) rawTemp / 10f else null
        val rawVoltage = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
        val batteryVoltageMv = if (rawVoltage > 0) rawVoltage else null

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isPowerSave = powerManager?.isPowerSaveMode ?: false

        val statFs = runCatching { StatFs(context.filesDir.absolutePath) }.getOrNull()
        val freeBytes = statFs?.availableBytes ?: -1L
        val freeGb = freeBytes / (1024.0 * 1024.0 * 1024.0)

        val fastbootDevice = attachedDevices.firstOrNull {
            it.detectedMode == ProtocolMode.FASTBOOT_BOOTLOADER || it.detectedMode == ProtocolMode.FASTBOOTD
        }
        val adbDevice = attachedDevices.firstOrNull { it.detectedMode == ProtocolMode.ADB }
        val anyPermissionGranted = attachedDevices.any { it.hasPermission }

        val checks = listOf(
            HealthCheckItem(
                id = "otg_support",
                title = "Host USB Host / OTG Desteği",
                value = if (isUsbHostSupported) "Destekleniyor" else "Desteklenmiyor",
                detail = if (isUsbHostSupported) {
                    "Android sistem özelliği FEATURE_USB_HOST mevcut."
                } else {
                    "Bu telefon donanım veya ROM düzeyinde USB Host özelliğini bildirmiyor."
                },
                status = if (isUsbHostSupported) CheckStatus.PASS else CheckStatus.FAIL
            ),
            HealthCheckItem(
                id = "usb_device",
                title = "OTG Bağlantısı ve USB Cihazı",
                value = when {
                    fastbootDevice != null -> "Fastboot algılandı (${fastbootDevice.vendorHex}:${fastbootDevice.productHex})"
                    adbDevice != null -> "ADB algılandı (${adbDevice.vendorHex}:${adbDevice.productHex})"
                    attachedDevices.isNotEmpty() -> "${attachedDevices.size} USB cihaz bağlı"
                    else -> "Cihaz yok"
                },
                detail = when {
                    fastbootDevice != null -> "Fastboot Bulk IN/OUT arayüzü bulundu."
                    adbDevice != null -> "ADB arayüzü algılandı. Fastboot için hedef cihazı Fastboot moduna alın."
                    attachedDevices.isNotEmpty() -> "Bağlı USB cihazında Fastboot/ADB arayüzü doğrulanamadı."
                    else -> "USB-C OTG kablosuyla hedef Xiaomi/Redmi/POCO cihazı bağlayın."
                },
                status = when {
                    fastbootDevice != null -> CheckStatus.PASS
                    adbDevice != null || attachedDevices.isNotEmpty() -> CheckStatus.WARNING
                    else -> CheckStatus.UNKNOWN
                }
            ),
            HealthCheckItem(
                id = "usb_permission",
                title = "USB İzin Durumu",
                value = when {
                    attachedDevices.isEmpty() -> "Bekleniyor"
                    anyPermissionGranted -> "Onaylandı"
                    else -> "Onaylanmadı"
                },
                detail = "USB izni Android tarafından uygulama bazında verilir; sistem çapında sürücü kurulmaz.",
                status = when {
                    attachedDevices.isEmpty() -> CheckStatus.UNKNOWN
                    anyPermissionGranted -> CheckStatus.PASS
                    else -> CheckStatus.WARNING
                }
            ),
            HealthCheckItem(
                id = "usb_debugging",
                title = "USB Hata Ayıklama (Hedef Cihaz)",
                value = "Doğrudan okunamıyor",
                detail = "Android güvenlik modeli nedeniyle hedef cihazın USB hata ayıklama ayarı uzaktan okunamaz. Fastboot modunda bu ayar gerekli değildir; yalnızca ADB modunda gerekir.",
                status = CheckStatus.UNKNOWN,
                actionLabel = "Geliştirici Ayarları",
                settingsAction = Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
            ),
            HealthCheckItem(
                id = "battery",
                title = "Host Pil Seviyesi",
                value = if (batteryPct >= 0) "%$batteryPct${if (isCharging) " (Şarjda)" else ""}" else "UNKNOWN",
                detail = buildString {
                    append("Uzun süren ROM doğrulama ve OTG güç beslemesi için en az %40 pil önerilir.")
                    if (batteryTempC != null) append(" Sıcaklık: %.1f °C.".format(batteryTempC))
                    if (batteryVoltageMv != null) append(" Voltaj: $batteryVoltageMv mV.")
                },
                status = when {
                    batteryPct < 0 -> CheckStatus.UNKNOWN
                    batteryPct >= 40 -> CheckStatus.PASS
                    batteryPct >= 20 -> CheckStatus.WARNING
                    else -> CheckStatus.FAIL
                }
            ),
            HealthCheckItem(
                id = "power_save",
                title = "Pil Tasarrufu Durumu",
                value = if (isPowerSave) "Açık (Risk)" else "Kapalı",
                detail = "Pil tasarrufu açıkken USB OTG iletişimi ve arka plan okuma hızı kısıtlanabilir. Normal uygulamalar bu ayarı gizlice değiştiremez.",
                status = if (isPowerSave) CheckStatus.WARNING else CheckStatus.PASS,
                actionLabel = "Pil Ayarları",
                settingsAction = Settings.ACTION_BATTERY_SAVER_SETTINGS
            ),
            HealthCheckItem(
                id = "storage",
                title = "Host Boş Depolama",
                value = if (freeBytes >= 0) RomArchiveInspector.formatBytes(freeBytes) else "UNKNOWN",
                detail = "Fastboot ROM arşivi analizi ve önbellek için en az 5 GB boş alan önerilir (mevcut: ${if (freeBytes >= 0) "%.2f GB".format(freeGb) else "bilinmiyor"}).",
                status = when {
                    freeBytes < 0L -> CheckStatus.UNKNOWN
                    freeBytes >= 5L * 1024L * 1024L * 1024L -> CheckStatus.PASS
                    freeBytes >= 2L * 1024L * 1024L * 1024L -> CheckStatus.WARNING
                    else -> CheckStatus.FAIL
                }
            ),
            HealthCheckItem(
                id = "rom_readability",
                title = "ROM Dosya Okunabilirliği",
                value = if (romLoaded) "Taranmış paket var" else "Seçilmedi",
                detail = "Depolama Erişim Çerçevesi (SAF) üzerinden .tgz/.tar.gz arşivi veya çıkarılmış ROM klasörü seçin.",
                status = if (romLoaded) CheckStatus.PASS else CheckStatus.UNKNOWN
            )
        )

        return HostSnapshot(
            batteryPercent = batteryPct,
            isCharging = isCharging,
            isPowerSaveEnabled = isPowerSave,
            freeStorageBytes = freeBytes,
            checks = checks,
            batteryTemperatureC = batteryTempC,
            batteryVoltageMv = batteryVoltageMv
        )
    }

    fun openSystemSettings(action: String) {
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val fallback = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
            runCatching { context.startActivity(fallback) }
        }
    }
}
