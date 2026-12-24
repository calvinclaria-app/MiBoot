package com.example.health

import com.example.core.model.CheckStatus
import com.example.core.model.HealthCheckItem
import com.example.core.model.PackageType
import com.example.core.model.RomHealthReport
import com.example.core.model.RomManifest
import com.example.core.model.RomSuitability
import com.example.core.model.TargetDeviceInfo

/**
 * Evaluates a scanned RomManifest honestly against target device info.
 * Never claims a package is risk-free or guarantees HyperOS 4 compatibility.
 */
object RomHealthChecker {

    private val coreExpectedImages = listOf("boot.img", "init_boot.img", "vbmeta.img", "super.img")

    fun evaluate(manifest: RomManifest, targetDevice: TargetDeviceInfo): RomHealthReport {
        val checks = mutableListOf<HealthCheckItem>()

        // 1. Archive / Readability
        val readable = manifest.errors.isEmpty()
        checks.add(
            HealthCheckItem(
                id = "rom_open",
                title = "Arşiv / Klasör Okunabilirliği",
                value = if (readable) "Okunabilir" else "Hata (${manifest.errors.size})",
                detail = if (readable) manifest.sourceLabel else manifest.errors.first().whatHappened,
                status = if (readable) CheckStatus.PASS else CheckStatus.FAIL
            )
        )

        // 2. Package type
        val isFastboot = manifest.packageType == PackageType.FASTBOOT_ROM
        checks.add(
            HealthCheckItem(
                id = "pkg_type",
                title = "Paket Türü",
                value = manifest.packageType.labelTr,
                detail = if (isFastboot) {
                    "Fastboot ROM yapısı algılandı."
                } else {
                    "OTA veya Recovery paketleri Fastboot üzerinden flashlanamaz."
                },
                status = when (manifest.packageType) {
                    PackageType.FASTBOOT_ROM -> CheckStatus.PASS
                    PackageType.RECOVERY_ROM, PackageType.OTA_PACKAGE, PackageType.SINGLE_IMAGE -> CheckStatus.WARNING
                    PackageType.UNKNOWN -> CheckStatus.FAIL
                }
            )
        )

        // 3. images/ folder
        checks.add(
            HealthCheckItem(
                id = "images_dir",
                title = "images/ Klasörü ve İmajlar",
                value = if (manifest.hasImagesFolder) "${manifest.images.size} dosya" else "Bulunamadı",
                detail = if (manifest.hasImagesFolder) {
                    val foundCore = manifest.images.map { it.fileName.lowercase() }
                        .filter { it in coreExpectedImages }
                    "Tespit edilen temel imajlar: ${foundCore.ifEmpty { listOf("yok") }.joinToString()}"
                } else {
                    "Beklenen 'images/' dizini bulunamadı."
                },
                status = when {
                    !manifest.hasImagesFolder -> CheckStatus.FAIL
                    manifest.images.isEmpty() -> CheckStatus.FAIL
                    manifest.images.any { it.status == CheckStatus.FAIL } -> CheckStatus.FAIL
                    else -> CheckStatus.PASS
                }
            )
        )

        // 4. Metadata & Script safety
        val hasUnrecognizedScriptCmd = manifest.scripts.any { it.unrecognizedLines.isNotEmpty() }
        checks.add(
            HealthCheckItem(
                id = "metadata_scripts",
                title = "Metadata ve Betik Güvenlik Analizi",
                value = when {
                    hasUnrecognizedScriptCmd -> "Tanınmayan komut!"
                    manifest.scripts.isNotEmpty() || manifest.androidInfoText != null -> "${manifest.scripts.size} betik analiz edildi"
                    else -> "Metadata eksik"
                },
                detail = if (hasUnrecognizedScriptCmd) {
                    "Betik içinde izin listesi dışı komut tespit edildi. Güvenlik için işlem durduruldu."
                } else {
                    "Betikler asla çalıştırılmaz; yalnızca izin listesine göre salt-okunur ayrıştırılır."
                },
                status = when {
                    hasUnrecognizedScriptCmd -> CheckStatus.FAIL
                    manifest.scripts.isNotEmpty() || manifest.androidInfoText != null -> CheckStatus.PASS
                    else -> CheckStatus.WARNING
                }
            )
        )

        // 5. Codename & Region match
        val targetProduct = targetDevice.product.takeIf { it.isNotBlank() && it != "UNKNOWN" }?.lowercase()
        val romCodename = manifest.codenameCandidate?.lowercase()
        val codenameStatus = when {
            romCodename == null || targetProduct == null -> CheckStatus.WARNING
            romCodename == targetProduct || romCodename.split("|", ",").any { it.trim() == targetProduct } -> CheckStatus.PASS
            else -> CheckStatus.FAIL
        }
        checks.add(
            HealthCheckItem(
                id = "codename_match",
                title = "Codename / Bölge Eşleşmesi",
                value = "${manifest.codenameCandidate ?: "UNKNOWN"} / ${manifest.regionCandidate ?: "UNKNOWN"}",
                detail = when (codenameStatus) {
                    CheckStatus.PASS -> "Hedef cihaz ($targetProduct) ile ROM codename eşleşiyor."
                    CheckStatus.FAIL -> "UYUŞMAZLIK! Hedef cihaz '$targetProduct', ROM '$romCodename'."
                    CheckStatus.WARNING -> "Hedef cihaz bağlı değil veya metadata yetersiz; kesin eşleşme doğrulanamadı."
                    CheckStatus.UNKNOWN -> "Bilinmiyor"
                },
                status = codenameStatus
            )
        )

        // 6. SHA-256 manifest
        checks.add(
            HealthCheckItem(
                id = "sha256",
                title = "SHA-256 Bütünlük Manifesti",
                value = if (manifest.sha256ManifestFound) "Manifest var" else "Manifest yok",
                detail = "SHA-256 bütünlüğü tek başına ROM'un resmî veya doğru olduğunu kanıtlamaz; yalnızca güvenilir kaynak hash değeriyle karşılaştırılırsa anlamlıdır.",
                status = if (manifest.sha256ManifestFound) CheckStatus.PASS else CheckStatus.WARNING
            )
        )

        // 7. HyperOS / Android hint
        checks.add(
            HealthCheckItem(
                id = "os_version",
                title = "Android / HyperOS İpucu",
                value = listOfNotNull(manifest.hyperOsVersionCandidate, manifest.androidVersionCandidate)
                    .joinToString(" • ").ifBlank { "UNKNOWN" },
                detail = "HyperOS 4 tüm cihazlar için evrensel değildir; destek yalnızca tam model ve bölgeye göre resmî kaynaklardan doğrulanmalıdır.",
                status = if (manifest.hyperOsVersionCandidate != null || manifest.androidVersionCandidate != null) {
                    CheckStatus.PASS
                } else {
                    CheckStatus.WARNING
                }
            )
        )

        val hasFail = checks.any { it.status == CheckStatus.FAIL }
        val hasWarning = checks.any { it.status == CheckStatus.WARNING }

        val suitability = when {
            hasFail -> RomSuitability.UNSUITABLE
            hasWarning -> RomSuitability.CONDITIONAL
            else -> RomSuitability.SUITABLE
        }

        val summary = when (suitability) {
            RomSuitability.SUITABLE -> "Mevcut doğrulanabilen kontroller geçti. Bu sonuç risksiz olma garantisi vermez."
            RomSuitability.CONDITIONAL -> "Paket kısmen doğrulandı; eksik metadata, hash manifesti veya bağlı cihaz kontrolü nedeniyle koşullu."
            RomSuitability.UNSUITABLE -> "Kritik eksiklik veya uyumsuzluk tespit edildi. Bu paketle flash işlemi engellenmiştir."
        }

        return RomHealthReport(
            suitability = suitability,
            checks = checks,
            summaryMessage = summary,
            caveatNote = "Not: 'Uygun' sonucu yalnızca eldeki doğrulanabilen kontrolleri ifade eder; brick olmama veya HyperOS 4 açılış garantisi değildir."
        )
    }
}
