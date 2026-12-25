package com.example.bootloader

import com.example.core.model.ProtocolMode
import com.example.core.model.TargetDeviceInfo
import com.example.core.model.UsbDeviceSummary
import com.example.core.security.SensitiveDataRedactor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Pure helper for honest Bootloader state mapping, timezone formatting (API 24+),
 * and privacy-redacted local interpretation of pasted Xiaomi Community messages.
 */
object BootloaderApplicationHelper {

    fun resolveDeviceState(
        attachedDevices: List<UsbDeviceSummary>,
        targetDevice: TargetDeviceInfo
    ): BootloaderDeviceState {
        val fastbootDev = attachedDevices.firstOrNull {
            it.detectedMode == ProtocolMode.FASTBOOT_BOOTLOADER || it.detectedMode == ProtocolMode.FASTBOOTD
        }
        if (fastbootDev == null && targetDevice.protocolMode == ProtocolMode.DISCONNECTED) {
            return BootloaderDeviceState.DISCONNECTED
        }
        if (fastbootDev != null && !fastbootDev.hasPermission) {
            return BootloaderDeviceState.PERMISSION_PENDING
        }
        if (targetDevice.lastQueriedAtMillis == null) {
            return BootloaderDeviceState.NO_RESPONSE
        }

        val unlockedRaw = targetDevice.unlocked.trim().lowercase(Locale.ROOT)
        val productKnown = targetDevice.product.isNotBlank() &&
            !targetDevice.product.equals("UNKNOWN", ignoreCase = true)

        return when (unlockedRaw) {
            "yes", "true" -> if (productKnown) BootloaderDeviceState.UNLOCKED else BootloaderDeviceState.PARTIAL
            "no", "false" -> if (productKnown) BootloaderDeviceState.LOCKED else BootloaderDeviceState.PARTIAL
            else -> if (productKnown) BootloaderDeviceState.PARTIAL else BootloaderDeviceState.UNREADABLE
        }
    }

    fun formatInstant(epochMillis: Long, timeZone: TimeZone, includeMillis: Boolean = false): String {
        val pattern = if (includeMillis) "yyyy-MM-dd HH:mm:ss.SSS" else "yyyy-MM-dd HH:mm:ss"
        return SimpleDateFormat(pattern, Locale.ROOT).apply {
            this.timeZone = timeZone
        }.format(Date(epochMillis))
    }

    fun formatTimeOnly(epochMillis: Long, timeZone: TimeZone, includeMillis: Boolean = true): String {
        val pattern = if (includeMillis) "HH:mm:ss.SSS" else "HH:mm:ss"
        return SimpleDateFormat(pattern, Locale.ROOT).apply {
            this.timeZone = timeZone
        }.format(Date(epochMillis))
    }

    /**
     * Redacts account/device identifiers before offering offline rule-based guidance.
     * NEVER predicts approval, bypasses limits, or issues unlock authority.
     */
    fun interpretPastedCommunityMessage(rawText: String): String {
        val redacted = SensitiveDataRedactor.redact(rawText.trim())
        if (redacted.isBlank()) {
            return "Metin girilmedi. Xiaomi Community ekranında gördüğünüz sonucu yukarıdan manuel seçin."
        }
        val lower = redacted.lowercase(Locale.ROOT)
        val guidance = when {
            lower.contains("limit") || lower.contains("quota") || lower.contains("kota") ->
                "Kota / başvuru limiti ifadesi görüldü. Xiaomi Community ekranındaki güncel şartları esas alın; MiGoat bu sınırı aşmaz ve otomatik deneme yapmaz."
            lower.contains("wait") || lower.contains("bekle") || lower.contains("hour") || lower.contains("saat") || lower.contains("day") || lower.contains("gün") ->
                "Bekleme süresi ifadesi görüldü. Ekranda yazan gerçek tarihi aşağıdan manuel hatırlatma olarak kaydedebilirsiniz; MiGoat süre uydurmaz."
            lower.contains("approved") || lower.contains("granted") || lower.contains("izin") || lower.contains("onay") ->
                "İzin / onay ifadesi görüldü. Bu yalnızca yapıştırdığınız metne dayalı yorumdur; resmî durum için Xiaomi Community ve Geliştirici seçenekleri → Mi Unlock status ekranını kontrol edin."
            lower.contains("reject") || lower.contains("denied") || lower.contains("red") || lower.contains("ineligible") || lower.contains("uygun değil") ->
                "Red veya uygunluk sorunu ifadesi görüldü. Hesap/bölge uygunluğu Xiaomi tarafından belirlenir; MiGoat bu kararı değiştiremez."
            else ->
                "Metin yerelde incelendi ancak kesin bir kalıp eşleşmedi. En doğru durum için Xiaomi Community ekranındaki güncel açıklamayı esas alın."
        }
        return "$guidance\n(Redakte edilen özet: ${redacted.take(180)})"
    }

    fun formatSignedOffset(offsetMs: Long): String {
        return if (offsetMs >= 0) "+$offsetMs ms" else "$offsetMs ms"
    }

    fun formatCountdown(remainingMs: Long): String {
        if (remainingMs <= 0L) return "Süre doldu"
        val totalSec = remainingMs / 1000L
        val days = totalSec / 86_400L
        val hours = (totalSec % 86_400L) / 3_600L
        val minutes = (totalSec % 3_600L) / 60L
        val seconds = totalSec % 60L
        return if (days > 0) {
            "%d gün %02d:%02d:%02d".format(Locale.ROOT, days, hours, minutes, seconds)
        } else {
            "%02d:%02d:%02d".format(Locale.ROOT, hours, minutes, seconds)
        }
    }
}
