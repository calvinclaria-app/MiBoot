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
 * Distinguishes ADB USB interfaces from Fastboot mode and reports honest status.
 * Full ADB protocol framing & Android Keystore RSA key manager are implemented in code,
 * NOT yet physically validated on Xiaomi hardware (DONANIMDA DOĞRULANMADI).
 */
object AdbAvailabilityChecker {

    fun inspect(devices: List<UsbDeviceSummary>): AdbStatusReport {
        val adbDevice = devices.firstOrNull { it.detectedMode == ProtocolMode.ADB }
        return if (adbDevice != null) {
            AdbStatusReport(
                isAdbInterfacePresent = true,
                isRsaAuthClientSupported = true,
                message = "ADB USB arayüzü algılandı (${adbDevice.vendorHex}:${adbDevice.productHex}).",
                note = "ADB çerçeve motoru ve Keystore RSA anahtar yöneticisi eklendi (DONANIMDA DOĞRULANMADI). Hedef cihazda USB hata ayıklama onayını kabul etmeden erişim sağlanamaz."
            )
        } else {
            AdbStatusReport(
                isAdbInterfacePresent = false,
                isRsaAuthClientSupported = true,
                message = "ADB modunda bağlı USB cihaz bulunamadı.",
                note = "Fastboot işlemleri için USB hata ayıklama gerekmez; Servisler → ADB / Wi-Fi ADB menüsünden bağlantı durumunu kontrol edebilirsiniz."
            )
        }
    }
}
