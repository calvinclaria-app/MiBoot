package com.example.flash

import com.example.core.model.CheckStatus
import com.example.core.model.FlashOption
import com.example.core.model.ProtocolMode
import com.example.core.model.RomManifest
import com.example.core.model.SafetyGate
import com.example.core.model.TargetDeviceInfo

/**
 * Enforces all 10 mandatory pre-flash safety gates.
 * In V1.0, full ROM flashing also requires a physically validated device profile
 * and Clean All & Lock is always blocked.
 */
object FlashSafetyEngine {

    fun evaluateGates(
        hasUsbPermission: Boolean,
        targetDevice: TargetDeviceInfo,
        manifest: RomManifest?,
        selectedOption: FlashOption,
        batteryPercent: Int,
        freeStorageBytes: Long,
        userConfirmedDataWipe: Boolean,
        finalUserApproved: Boolean,
        hasVerifiedDeviceProfile: Boolean = false,
        softwareBuildHint: String? = null
    ): List<SafetyGate> {
        val isFastbootReady = hasUsbPermission &&
            (targetDevice.protocolMode == ProtocolMode.FASTBOOT_BOOTLOADER ||
                targetDevice.protocolMode == ProtocolMode.FASTBOOTD)

        val productRead = targetDevice.product.isNotBlank() && targetDevice.product != "UNKNOWN"

        val regionAndCodenameMatch = if (manifest != null && productRead) {
            val targetProd = targetDevice.product.lowercase()
            val romCodename = manifest.codenameCandidate?.lowercase()
            romCodename != null &&
                (romCodename == targetProd || romCodename.split("|", ",").any { it.trim() == targetProd }) &&
                manifest.regionCandidate != null
        } else {
            false
        }

        val archiveHealthy = manifest != null &&
            manifest.errors.isEmpty() &&
            manifest.hasImagesFolder &&
            manifest.images.isNotEmpty() &&
            manifest.images.none { it.status == CheckStatus.FAIL } &&
            manifest.scripts.none { it.unrecognizedLines.isNotEmpty() }

        val hashesReady = manifest != null &&
            manifest.images.isNotEmpty() &&
            manifest.images.all { it.sha256 != null } &&
            manifest.sha256ManifestFound

        val antiKnown = targetDevice.antiRollbackVersion.isNotBlank() &&
            targetDevice.antiRollbackVersion != "UNKNOWN"

        val powerAndStorageOk = (batteryPercent >= 40) &&
            (freeStorageBytes >= 5L * 1024L * 1024L * 1024L)

        val bootloaderKnown = targetDevice.unlocked.isNotBlank() && targetDevice.unlocked != "UNKNOWN"
        val isC10OrPatchedHint = softwareBuildHint?.contains("c10", ignoreCase = true) == true ||
            manifest?.sourceLabel?.contains("c10", ignoreCase = true) == true ||
            manifest?.sourceLabel?.contains("patch", ignoreCase = true) == true

        val lockAllowed = !selectedOption.locksBootloader

        val lockBlockDetail = when {
            isC10OrPatchedHint -> "Clean All & Lock kapalı: C10/yamalı veya özel imaj ihtimali varken bootloader kilitleme engellenir."
            !hasVerifiedDeviceProfile -> "Clean All & Lock kapalı: doğrulanmış cihaz/bölüm profili bulunmuyor."
            !bootloaderKnown -> "Clean All & Lock kapalı: gerçek bootloader durumu (UNKNOWN) okunamadı."
            !regionAndCodenameMatch -> "Clean All & Lock kapalı: codename/bölge eşleşmesi doğrulanmadı."
            else -> "Clean All & Lock V1.0'da varsayılan olarak devre dışıdır."
        }

        return listOf(
            SafetyGate(
                index = 1,
                title = "USB bağlantısı ve Fastboot modu",
                status = if (isFastbootReady) CheckStatus.PASS else CheckStatus.FAIL,
                detail = if (isFastbootReady) {
                    "Cihaz ${targetDevice.protocolMode.labelTr} modunda ve USB izni onaylı."
                } else {
                    "İzinli bir Fastboot cihaz bağlantısı doğrulanmadı."
                }
            ),
            SafetyGate(
                index = 2,
                title = "Hedef product / codename okuma",
                status = if (productRead) CheckStatus.PASS else CheckStatus.FAIL,
                detail = if (productRead) "Okunan product: ${targetDevice.product}" else "Cihaz codename henüz Fastboot'tan okunamadı (UNKNOWN). Referans profil yeterli değildir."
            ),
            SafetyGate(
                index = 3,
                title = "ROM cihaz / varyant / bölge eşleşmesi",
                status = if (regionAndCodenameMatch) CheckStatus.PASS else CheckStatus.FAIL,
                detail = if (regionAndCodenameMatch) {
                    "ROM codename ve bölge (${manifest?.regionCandidate}) eşleşti."
                } else {
                    "Codename veya bölge uyuşmazlığı var ya da ROM/cihaz eksik."
                }
            ),
            SafetyGate(
                index = 4,
                title = "Arşiv okunabilirliği ve gerekli dosyalar",
                status = if (archiveHealthy) CheckStatus.PASS else CheckStatus.FAIL,
                detail = if (archiveHealthy) {
                    "images/ klasörü ve güvenli ayrıştırılan betikler hazır."
                } else {
                    "Arşiv eksik, okunamıyor, güvenlik kontrolüne takıldı veya tanınmayan betik komutu içeriyor."
                }
            ),
            SafetyGate(
                index = 5,
                title = "Dosya SHA-256 doğrulaması",
                status = when {
                    hashesReady -> CheckStatus.PASS
                    manifest != null && manifest.images.any { it.sha256 != null } -> CheckStatus.WARNING
                    else -> CheckStatus.FAIL
                },
                detail = when {
                    hashesReady -> "Tüm imajların SHA-256 değeri ve manifest mevcut (tek başına resmîlik kanıtı değildir)."
                    manifest != null && manifest.images.any { it.sha256 != null } ->
                        "Bazı büyük imajların veya resmî SHA-256 manifestinin kontrolü eksik."
                    else -> "SHA-256 hesapları henüz tamamlanmadı."
                }
            ),
            SafetyGate(
                index = 6,
                title = "Doğrulanmış cihaz bölüm profili",
                status = if (hasVerifiedDeviceProfile) CheckStatus.PASS else CheckStatus.FAIL,
                detail = if (hasVerifiedDeviceProfile) {
                    "Cihaz profili doğrulandı."
                } else {
                    "Donanımda doğrulanmış cihaz/partition profili yok (obsidian yalnızca referans profilidir; tam ROM flash kapalı)."
                }
            ),
            SafetyGate(
                index = 7,
                title = "Anti-rollback kontrolü",
                status = if (antiKnown) CheckStatus.PASS else CheckStatus.WARNING,
                detail = if (antiKnown) {
                    "Cihaz anti-rollback yanıtı: ${targetDevice.antiRollbackVersion}"
                } else {
                    "Anti-rollback bilgisi UNKNOWN — sürüm düşürme riski doğrulanamıyor."
                },
                blocking = !antiKnown
            ),
            SafetyGate(
                index = 8,
                title = "Veri silme bilgilendirmesi",
                status = if (!selectedOption.wipesUserData || userConfirmedDataWipe) CheckStatus.PASS else CheckStatus.FAIL,
                detail = if (!lockAllowed) {
                    lockBlockDetail
                } else if (selectedOption.wipesUserData) {
                    if (userConfirmedDataWipe) "Kullanıcı veri silme uyarısını onayladı." else "Clean All veri silme onayı bekleniyor."
                } else {
                    "Veriyi koru modu seçili."
                }
            ),
            SafetyGate(
                index = 9,
                title = "Son kullanıcı onayı",
                status = if (finalUserApproved && lockAllowed) CheckStatus.PASS else CheckStatus.FAIL,
                detail = when {
                    !lockAllowed -> lockBlockDetail
                    finalUserApproved -> "İşlem planı kullanıcı tarafından onaylandı."
                    else -> "Son onay kutusu işaretlenmedi."
                }
            ),
            SafetyGate(
                index = 10,
                title = "Host pil ve depolama koşulları",
                status = if (powerAndStorageOk) CheckStatus.PASS else CheckStatus.FAIL,
                detail = "Pil: ${if (batteryPercent >= 0) "%$batteryPercent" else "UNKNOWN"} (min %40) • Boş alan koşulu: min 5 GB."
            )
        )
    }
}
