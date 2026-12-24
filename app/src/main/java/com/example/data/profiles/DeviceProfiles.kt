package com.example.data.profiles

/**
 * Target device profile metadata.
 * IMPORTANT: A profile with verified = false is ONLY a user-reported reference point.
 * It must NEVER bypass getvar:product verification or unlock flashing / Clean All & Lock.
 */
data class DeviceProfile(
    val marketingName: String,
    val reportedCodename: String,
    val regionFamily: String,
    val reportedRegionCode: String,
    val reportedSoftwareExample: String,
    val reportedAndroidVersion: String,
    val reportedBootloaderUnlocked: Boolean?,
    val reportedRootStatus: String,
    val verified: Boolean = false,
    val verificationSource: String = "Kullanıcı bildirimi (Fastboot ile doğrulanmadı)",
    val allowedPartitions: List<String> = emptyList(),
    val note: String
)

object DeviceProfiles {
    val REDMI_NOTE_14_PRO_4G_OBSIDIAN_REF = DeviceProfile(
        marketingName = "Redmi Note 14 Pro 4G",
        reportedCodename = "obsidian",
        regionFamily = "Global",
        reportedRegionCode = "WOFMIXM",
        reportedSoftwareExample = "3.0.305.0.WOFMIXM.C10",
        reportedAndroidVersion = "16",
        reportedBootloaderUnlocked = true,
        reportedRootStatus = "Root yok (Magisk/APatch kurulu değil — normal durum)",
        verified = false,
        verificationSource = "Başlangıç referans profili — Fastboot getvar:product doğrulaması gerekli",
        allowedPartitions = emptyList(),
        note = "Bu profil yalnızca başlangıç veri noktasıdır. Gerçek Fastboot getvar:product yanıtı 'obsidian' ile eşleşmeden ve resmî ROM/partition profili ayrıca doğrulanmadan verified=true yapılmaz ve flash açılmaz."
    )

    val allReferenceProfiles: List<DeviceProfile> = listOf(
        REDMI_NOTE_14_PRO_4G_OBSIDIAN_REF
    )

    fun matchesVerifiedProduct(profile: DeviceProfile, fastbootProduct: String): Boolean {
        if (!profile.verified) return false
        val normalized = fastbootProduct.trim().lowercase()
        if (normalized.isEmpty() || normalized == "unknown") return false
        return normalized == profile.reportedCodename.trim().lowercase()
    }
}
