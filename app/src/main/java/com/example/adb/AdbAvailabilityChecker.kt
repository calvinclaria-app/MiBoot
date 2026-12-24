package com.example.adb

import com.example.core.model.ProtocolMode
import com.example.core.model.UsbDeviceSummary

data class AdbStatusReport(
    val isAdbInterfacePresent: Boolean,
    val isRsaAuthClientSupported: Boolean,
    val message: String,
    val note: String
)

/**
 * Distinguishes ADB USB interfaces from Fastboot mode.
 * V1.0 intentionally does NOT claim full ADB RSA key-handshake support over OTG.
 */
object AdbAvailabilityChecker {

    fun inspect(devices: List<UsbDeviceSummary>): AdbStatusReport {
        val adbDevice = devices.firstOrNull { it.detectedMode == ProtocolMode.ADB }
        return if (adbDevice != null) {
            AdbStatusReport(
                isAdbInterfacePresent = true,
                isRsaAuthClientSupported = false,
                message = "ADB USB arayüzü algılandı (${adbDevice.vendorHex}:${adbDevice.productHex}).",
                note = "Bu mod Android açıkken USB hata ayıklama ile kullanılır. V1.0'da OTG üzerinden tam ADB RSA yetkilendirme istemcisi henüz desteklenmiyor."
            )
        } else {
            AdbStatusReport(
                isAdbInterfacePresent = false,
                isRsaAuthClientSupported = false,
                message = "ADB modunda bağlı USB cihaz bulunamadı.",
                note = "Fastboot işlemleri için hedef cihazda USB hata ayıklama açık olması şart değildir; cihazın Fastboot ekranında olması yeterlidir."
            )
        }
    }
}
