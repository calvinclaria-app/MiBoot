package com.example.data.rom

import com.example.core.AppConstants
import com.example.core.model.PackageType

enum class RomFinderRegion(val labelTr: String, val anchor: String) {
    GLOBAL("Global", "Global"),
    EEA("EEA / Avrupa", "Europe"),
    TURKEY("Türkiye (TR)", "Turkey"),
    RUSSIA("Rusya (RU)", "Russia"),
    INDIA("Hindistan (IN)", "India")
}

data class RomFinderTargetInfo(
    val displayModel: String,
    val codename: String,
    val selectedRegion: RomFinderRegion,
    val pageUrl: String,
    val sourceCheckDate: String,
    val requestedType: PackageType,
    val redirectVerificationNote: String,
    val isFromVerifiedHardware: Boolean
)

/**
 * Honest ROM Finder helper.
 * IMPORTANT: miuirom.org is a web page, NOT a documented JSON API.
 * MiGoat never invents API endpoints or silently auto-downloads unverified ROM archives.
 */
object RomFinderHelper {

    fun buildTargetLookup(
        targetProductFromHardware: String?,
        fallbackCodename: String?,
        region: RomFinderRegion,
        requestedType: PackageType = PackageType.FASTBOOT_ROM
    ): RomFinderTargetInfo {
        val hwVerified = !targetProductFromHardware.isNullOrBlank() &&
            !targetProductFromHardware.equals("UNKNOWN", ignoreCase = true)
        val effectiveCodename = if (hwVerified) {
            targetProductFromHardware!!.trim().lowercase()
        } else {
            fallbackCodename?.trim()?.lowercase().orEmpty().ifBlank { "UNKNOWN" }
        }

        val url = when (effectiveCodename) {
            "obsidian" -> "https://miuirom.org/phones/redmi-note-14-pro-4g#${region.anchor}"
            else -> AppConstants.ROM_FINDER_OBSIDIAN_URL.substringBefore("#") + "#${region.anchor}"
        }

        val displayModel = when (effectiveCodename) {
            "obsidian" -> "Redmi Note 14 Pro 4G"
            else -> "Codename: $effectiveCodename"
        }

        return RomFinderTargetInfo(
            displayModel = displayModel,
            codename = effectiveCodename,
            selectedRegion = region,
            pageUrl = if (effectiveCodename == "obsidian") url else "https://miuirom.org/phones/",
            sourceCheckDate = AppConstants.SOURCE_CHECK_DATE,
            requestedType = requestedType,
            redirectVerificationNote = "Kaynak yönlendirmesi doğrulanmadı — indirmeden önce doğrudan resmî Xiaomi sunucu bağlantısını ve SHA-256 değerini kontrol edin.",
            isFromVerifiedHardware = hwVerified
        )
    }

    fun isAllowedAsFastbootFlash(type: PackageType): Boolean {
        return type == PackageType.FASTBOOT_ROM
    }
}
