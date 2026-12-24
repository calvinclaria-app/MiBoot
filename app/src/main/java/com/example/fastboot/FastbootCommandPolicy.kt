package com.example.fastboot

import com.example.core.model.CommandImpact
import com.example.core.model.CommandTemplate
import com.example.core.model.ProtocolMode

sealed class CommandPolicyDecision {
    data class Allowed(val normalizedCommand: String, val impact: CommandImpact) : CommandPolicyDecision()
    data class Blocked(val reason: String, val suggestion: String) : CommandPolicyDecision()
}

/**
 * Strict allowlist for the Fastboot Command Center console.
 * Flash/erase/lock/format commands are strictly blocked from free terminal input
 * and must pass through FlashSafetyEngine instead.
 */
object FastbootCommandPolicy {

    private val allowedReadOnlyPrefixes = listOf(
        "getvar:"
    )

    private val allowedReadOnlyExact = setOf(
        "getvar:all",
        "getvar:product",
        "getvar:unlocked",
        "getvar:current-slot",
        "getvar:slot-count",
        "getvar:max-download-size",
        "getvar:version-bootloader",
        "getvar:version-baseband",
        "getvar:is-userspace",
        "getvar:secure",
        "getvar:anti",
        "getvar:serialno",
        "oem device-info"
    )

    private val allowedRebootExact = setOf(
        "reboot",
        "reboot-bootloader",
        "reboot-fastboot",
        "reboot-recovery"
    )

    private val destructiveKeywords = listOf(
        "flash", "erase", "format", "lock", "unlock", "set_active", "boot ", "update", "flashing", "oem edl", "continue"
    )

    val quickFastbootTemplates = listOf(
        CommandTemplate(
            command = "getvar product",
            title = "Product / Codename",
            description = "Hedef cihazın kod adını okur.",
            impact = CommandImpact.READ_ONLY,
            protocol = ProtocolMode.FASTBOOT_BOOTLOADER
        ),
        CommandTemplate(
            command = "getvar unlocked",
            title = "Bootloader Kilidi",
            description = "Bootloader kilit durumunu sorgular (yes/no).",
            impact = CommandImpact.READ_ONLY,
            protocol = ProtocolMode.FASTBOOT_BOOTLOADER
        ),
        CommandTemplate(
            command = "getvar current-slot",
            title = "Aktif Slot (A/B)",
            description = "A/B bölüm düzeninde aktif slotu okur.",
            impact = CommandImpact.READ_ONLY,
            protocol = ProtocolMode.FASTBOOT_BOOTLOADER
        ),
        CommandTemplate(
            command = "getvar max-download-size",
            title = "Max Download Size",
            description = "Bootloader'ın tek seferde kabul ettiği maksimum bayt sınırını sorgular.",
            impact = CommandImpact.READ_ONLY,
            protocol = ProtocolMode.FASTBOOT_BOOTLOADER
        ),
        CommandTemplate(
            command = "getvar is-userspace",
            title = "Fastboot / FastbootD",
            description = "Cihazın userspace FastbootD modunda olup olmadığını ayırt eder.",
            impact = CommandImpact.READ_ONLY,
            protocol = ProtocolMode.FASTBOOT_BOOTLOADER
        ),
        CommandTemplate(
            command = "getvar anti",
            title = "Anti-Rollback (anti)",
            description = "Cihaz yanıt veriyorsa anti-rollback sürüm bilgisini sorgular.",
            impact = CommandImpact.READ_ONLY,
            protocol = ProtocolMode.FASTBOOT_BOOTLOADER
        ),
        CommandTemplate(
            command = "getvar all",
            title = "Tüm Değişkenler",
            description = "Cihazın desteklediği salt-okunur değişken listesini getirir.",
            impact = CommandImpact.READ_ONLY,
            protocol = ProtocolMode.FASTBOOT_BOOTLOADER
        ),
        CommandTemplate(
            command = "oem device-info",
            title = "OEM Device Info",
            description = "Destekleyen cihazlarda temel kilit/doğrulama bilgisini okur.",
            impact = CommandImpact.READ_ONLY,
            protocol = ProtocolMode.FASTBOOT_BOOTLOADER
        ),
        CommandTemplate(
            command = "reboot-bootloader",
            title = "Bootloader'a Yeniden Başlat",
            description = "Hedef cihazı tekrar Fastboot bootloader moduna alır.",
            impact = CommandImpact.REBOOT,
            protocol = ProtocolMode.FASTBOOT_BOOTLOADER
        ),
        CommandTemplate(
            command = "reboot",
            title = "Sisteme Yeniden Başlat",
            description = "Hedef cihazı normal Android sistemine yeniden başlatır.",
            impact = CommandImpact.REBOOT,
            protocol = ProtocolMode.FASTBOOT_BOOTLOADER
        )
    )

    val quickAdbReferenceTemplates = listOf(
        CommandTemplate(
            command = "adb devices",
            title = "ADB Cihaz Listesi (Referans)",
            description = "V1.0'da OTG üzerinden tam ADB RSA istemcisi henüz desteklenmiyor. USB hata ayıklama yalnızca Android açıkken kullanılır.",
            impact = CommandImpact.READ_ONLY,
            protocol = ProtocolMode.ADB
        ),
        CommandTemplate(
            command = "adb shell getprop ro.product.device",
            title = "Cihaz Kod Adı (Referans)",
            description = "Android çalışırken codename okumak için referans ADB komutu.",
            impact = CommandImpact.READ_ONLY,
            protocol = ProtocolMode.ADB
        ),
        CommandTemplate(
            command = "adb reboot bootloader",
            title = "Fastboot Moduna Geçiş (Referans)",
            description = "Yetkili ADB bağlantısı varken cihazı bootloader moduna alır.",
            impact = CommandImpact.REBOOT,
            protocol = ProtocolMode.ADB
        )
    )

    fun evaluate(rawInput: String): CommandPolicyDecision {
        val trimmed = rawInput.trim()
            .removePrefix("fastboot ")
            .trim()
            .replace(Regex("\\s+"), " ")
        if (trimmed.isEmpty()) {
            return CommandPolicyDecision.Blocked(
                reason = "Boş komut gönderilemez.",
                suggestion = "Listeden bir salt-okunur komut seçin."
            )
        }

        val lower = trimmed.lowercase()
        val wireNormalized = if (lower.startsWith("getvar ")) {
            "getvar:" + trimmed.substring(7).trim()
        } else {
            trimmed
        }
        val wireLower = wireNormalized.lowercase()

        if (destructiveKeywords.any { lower.startsWith(it) || wireLower.startsWith(it) }) {
            return CommandPolicyDecision.Blocked(
                reason = "Yıkıcı veya güvenlik riski taşıyan komut ('$trimmed') serbest konsoldan engellendi.",
                suggestion = "Flash, silme veya kilitleme komutları serbest terminalden çalıştırılamaz; yalnızca Mi Flash Tool güvenlik kapılarından geçmelidir."
            )
        }

        if (wireLower in allowedReadOnlyExact) {
            return CommandPolicyDecision.Allowed(wireNormalized, CommandImpact.READ_ONLY)
        }

        if (allowedReadOnlyPrefixes.any { wireLower.startsWith(it) }) {
            val variable = wireNormalized.substringAfter(":")
            if (variable.matches(Regex("^[a-zA-Z0-9._-]+$"))) {
                return CommandPolicyDecision.Allowed(wireNormalized, CommandImpact.READ_ONLY)
            }
        }

        if (wireLower in allowedRebootExact) {
            return CommandPolicyDecision.Allowed(wireNormalized, CommandImpact.REBOOT)
        }

        return CommandPolicyDecision.Blocked(
            reason = "'$trimmed' komutu V1.0 güvenlik izin listesinde (allowlist) bulunmuyor.",
            suggestion = "Yalnızca salt-okunur 'getvar <değişken>', 'oem device-info' veya güvenli 'reboot*' komutlarını kullanın."
        )
    }
}
