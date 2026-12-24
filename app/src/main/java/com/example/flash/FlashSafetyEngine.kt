package com.example.flash

import com.example.core.model.CheckStatus
import com.example.core.model.FlashOption
import com.example.core.model.PackageType
import com.example.core.model.ProtocolMode
import com.example.core.model.RomManifest
import com.example.core.model.SafetyGate
import com.example.core.model.TargetDeviceInfo

/**
 * Deterministic mandatory pre-flash safety gate engine.
 * Strict rules:
 * - No bootloader relocking option exists anywhere in MiGoat.
 * - UNKNOWN, WARNING, or FAIL on ANY mandatory gate blocks execution.
 * - AI outputs can NEVER override, soften, or pass any gate.
 */
object FlashSafetyEngine {

    val ALLOWED_FLASH_PARTITIONS = setOf(
        "boot", "boot_a", "boot_b",
        "init_boot", "init_boot_a", "init_boot_b",
        "vendor_boot", "vendor_boot_a", "vendor_boot_b",
        "dtbo", "dtbo_a", "dtbo_b",
        "recovery", "recovery_a", "recovery_b",
        "system", "system_a", "system_b",
        "system_ext", "system_ext_a", "system_ext_b",
        "product", "product_a", "product_b",
        "vendor", "vendor_a", "vendor_b",
        "odm", "odm_a", "odm_b",
        "super",
        "rescue",
        "misc"
    )

    val CRITICAL_PROTECTED_PARTITIONS = setOf(
        "userdata", "persist", "modem", "radio", "bootloader", "xbl", "abl", "tz", "vbmeta", "vbmeta_system", "vbmeta_vendor"
    )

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
        isUsbHostSupported: Boolean = true,
        isUsbDeviceAttached: Boolean = hasUsbPermission || targetDevice.protocolMode != ProtocolMode.DISCONNECTED,
        isUsbInterfaceReady: Boolean = hasUsbPermission && targetDevice.protocolMode != ProtocolMode.DISCONNECTED,
        targetRegionHint: String? = null,
        isFlashEngineAvailableAndTested: Boolean = false,
        isHardwareProfileVerifiedOnDevice: Boolean = hasVerifiedDeviceProfile
    ): List<SafetyGate> {
        val isFastbootMode = targetDevice.protocolMode == ProtocolMode.FASTBOOT_BOOTLOADER ||
            targetDevice.protocolMode == ProtocolMode.FASTBOOTD
        val fastbootResponded = targetDevice.lastQueriedAtMillis != null && isFastbootMode
        val productRead = targetDevice.product.isNotBlank() && !targetDevice.product.equals("UNKNOWN", ignoreCase = true)

        val codenameMatches = if (manifest != null && productRead) {
            val targetProd = targetDevice.product.trim().lowercase()
            val romCodename = manifest.codenameCandidate?.trim()?.lowercase()
            romCodename != null &&
                (romCodename == targetProd || romCodename.split("|", ",").any { it.trim() == targetProd })
        } else {
            false
        }

        val regionMatches = if (manifest?.regionCandidate != null) {
            val hint = targetRegionHint?.trim()?.lowercase()
            if (hint.isNullOrBlank() || hint == "unknown") {
                true // region extracted from ROM and no conflicting target hint reported
            } else {
                manifest.regionCandidate.lowercase().contains(hint) || hint.contains(manifest.regionCandidate.lowercase())
            }
        } else {
            false
        }

        val isFastbootRom = manifest?.packageType == PackageType.FASTBOOT_ROM

        val archiveHealthy = manifest != null &&
            manifest.errors.isEmpty() &&
            manifest.hasImagesFolder &&
            manifest.images.isNotEmpty() &&
            manifest.images.none { it.status == CheckStatus.FAIL } &&
            manifest.scripts.none { it.unrecognizedLines.isNotEmpty() } &&
            manifest.scripts.none { it.containsLockCommand }

        val hashesVerified = manifest != null &&
            manifest.images.isNotEmpty() &&
            manifest.images.all { it.sha256 != null } &&
            manifest.sha256ManifestFound

        val scriptSteps = selectScriptSteps(selectedOption, manifest)
        val partitionPlanSafe = if (manifest == null || scriptSteps.isEmpty()) {
            false
        } else {
            scriptSteps.all { step ->
                when {
                    !step.recognized -> false
                    step.command.contains("lock", ignoreCase = true) -> false
                    step.command.startsWith("flash:") -> {
                        val p = step.partition?.lowercase().orEmpty()
                        p in ALLOWED_FLASH_PARTITIONS && p !in CRITICAL_PROTECTED_PARTITIONS
                    }
                    step.command.startsWith("erase:") -> false // disallow unverified erase in automated plan
                    else -> true
                }
            }
        }

        val requiresFastbootd = scriptSteps.any { step ->
            val p = step.partition?.lowercase().orEmpty()
            p in setOf("system", "system_ext", "product", "vendor", "odm", "system_a", "system_b", "vendor_a", "vendor_b")
        }
        val modeMatchesPlan = isFastbootMode && (!requiresFastbootd || targetDevice.protocolMode == ProtocolMode.FASTBOOTD)

        val bootloaderUnlocked = targetDevice.unlocked.equals("yes", ignoreCase = true) ||
            targetDevice.unlocked.equals("true", ignoreCase = true)

        val antiKnown = targetDevice.antiRollbackVersion.isNotBlank() &&
            !targetDevice.antiRollbackVersion.equals("UNKNOWN", ignoreCase = true)

        val hostBatteryOk = batteryPercent >= 40
        val hostStorageOk = freeStorageBytes >= 5L * 1024L * 1024L * 1024L
        val wipeConfirmedOrNotNeeded = !selectedOption.wipesUserData || userConfirmedDataWipe

        return listOf(
            SafetyGate(
                index = 1,
                title = "Host Android USB Host desteği",
                status = if (isUsbHostSupported) CheckStatus.PASS else CheckStatus.FAIL,
                detail = if (isUsbHostSupported) "FEATURE_USB_HOST mevcut." else "Host telefon USB OTG desteklemiyor."
            ),
            SafetyGate(
                index = 2,
                title = "Hedef USB cihaz fiziksel bağlantısı",
                status = if (isUsbDeviceAttached) CheckStatus.PASS else CheckStatus.FAIL,
                detail = if (isUsbDeviceAttached) "USB cihazı UsbManager.deviceList içinde algılandı." else "Bağlı USB cihazı yok (0)."
            ),
            SafetyGate(
                index = 3,
                title = "Android USB erişim izni",
                status = if (hasUsbPermission) CheckStatus.PASS else CheckStatus.FAIL,
                detail = if (hasUsbPermission) "Kullanıcı USB erişim izni verildi." else "USB izni bekleniyor veya reddedildi."
            ),
            SafetyGate(
                index = 4,
                title = "USB arayüzü ve Bulk IN/OUT uç noktaları",
                status = if (isUsbInterfaceReady) CheckStatus.PASS else CheckStatus.FAIL,
                detail = if (isUsbInterfaceReady) "Uygun Fastboot Bulk IN/OUT arayüzü bulundu." else "Fastboot Bulk IN/OUT arayüzü doğrulanmadı."
            ),
            SafetyGate(
                index = 5,
                title = "Fastboot protokol yanıtı",
                status = if (fastbootResponded) CheckStatus.PASS else CheckStatus.FAIL,
                detail = if (fastbootResponded) "Cihaz ${targetDevice.protocolMode.labelTr} yanıtı verdi." else "Fastboot'tan henüz gerçek yanıt alınmadı."
            ),
            SafetyGate(
                index = 6,
                title = "Hedef getvar:product okunması",
                status = if (productRead) CheckStatus.PASS else CheckStatus.FAIL,
                detail = if (productRead) "Okunan product: ${targetDevice.product}" else "Cihaz codename UNKNOWN — kullanıcı profili yeterli değildir."
            ),
            SafetyGate(
                index = 7,
                title = "Doğrulanmış cihaz profili eşleşmesi",
                status = if (hasVerifiedDeviceProfile && productRead) CheckStatus.PASS else CheckStatus.FAIL,
                detail = if (hasVerifiedDeviceProfile && productRead) {
                    "Doğrulanmış profil eşleşti."
                } else {
                    "Doğrulanmış cihaz profili yok (obsidian yalnızca kullanıcı bildirimi referans profilidir)."
                }
            ),
            SafetyGate(
                index = 8,
                title = "ROM codename eşleşmesi",
                status = if (codenameMatches) CheckStatus.PASS else CheckStatus.FAIL,
                detail = if (codenameMatches) "ROM codename hedef cihazla birebir eşleşti." else "ROM codename eksik veya hedef cihazla uyuşmuyor."
            ),
            SafetyGate(
                index = 9,
                title = "ROM bölge uyumluluğu",
                status = if (regionMatches) CheckStatus.PASS else CheckStatus.FAIL,
                detail = if (regionMatches) "ROM bölgesi: ${manifest?.regionCandidate}" else "ROM bölgesi doğrulanamadı veya hedef bölgeyle çelişiyor."
            ),
            SafetyGate(
                index = 10,
                title = "ROM paket türü (Fastboot ROM)",
                status = if (isFastbootRom) CheckStatus.PASS else CheckStatus.FAIL,
                detail = manifest?.let { "Seçili tür: ${it.packageType.labelTr}" } ?: "ROM seçilmedi."
            ),
            SafetyGate(
                index = 11,
                title = "Arşiv bütünlüğü ve betik güvenliği",
                status = if (archiveHealthy) CheckStatus.PASS else CheckStatus.FAIL,
                detail = if (archiveHealthy) {
                    "images/ klasörü okundu; yasaklı kilit veya bilinmeyen betik satırı yok."
                } else {
                    "Arşiv eksik/hatalı, tanınmayan komut veya engellenen kilitleme komutu içeriyor."
                }
            ),
            SafetyGate(
                index = 12,
                title = "SHA-256 ve kaynak manifest kontrolü",
                status = when {
                    hashesVerified -> CheckStatus.PASS
                    manifest != null && manifest.images.any { it.sha256 != null } -> CheckStatus.WARNING
                    else -> CheckStatus.FAIL
                },
                detail = when {
                    hashesVerified -> "Tüm imajların SHA-256 değeri ve manifest mevcut (tek başına resmî imza kanıtı değildir)."
                    manifest != null && manifest.images.any { it.sha256 != null } ->
                        "Yerel SHA-256 hesaplandı; sağlayıcı hash manifesti eksik veya kaynak imzası doğrulanmadı."
                    else -> "SHA-256 hesaplanmadı."
                }
            ),
            SafetyGate(
                index = 13,
                title = "Partition allowlist ve güvenli plan",
                status = if (partitionPlanSafe) CheckStatus.PASS else CheckStatus.FAIL,
                detail = if (partitionPlanSafe) {
                    "Tüm bölüm komutları allowlist içinde."
                } else {
                    "Doğrulanmamış, kritik (userdata/persist/modem/vbmeta vb.) veya erase komutu içeriyor; plan durduruldu."
                }
            ),
            SafetyGate(
                index = 14,
                title = "Fastboot / FastbootD mod uyumu",
                status = if (modeMatchesPlan) CheckStatus.PASS else CheckStatus.FAIL,
                detail = if (modeMatchesPlan) {
                    "Aktif mod (${targetDevice.protocolMode.labelTr}) planla uyumlu."
                } else if (requiresFastbootd) {
                    "Dinamik bölümler için FastbootD (userspace) modu gerekiyor."
                } else {
                    "Uygun Fastboot modu doğrulanmadı."
                }
            ),
            SafetyGate(
                index = 15,
                title = "Bootloader kilidi açık mı (unlocked)?",
                status = if (bootloaderUnlocked) CheckStatus.PASS else CheckStatus.FAIL,
                detail = if (bootloaderUnlocked) "getvar unlocked: ${targetDevice.unlocked}" else "Bootloader kilitli veya UNKNOWN (${targetDevice.unlocked})."
            ),
            SafetyGate(
                index = 16,
                title = "Anti-rollback (ARB) doğrulaması",
                status = if (antiKnown) CheckStatus.PASS else CheckStatus.WARNING,
                detail = if (antiKnown) {
                    "getvar anti: ${targetDevice.antiRollbackVersion}"
                } else {
                    "Anti-rollback UNKNOWN — riskli downgrade/flash engellendi."
                },
                blocking = true
            ),
            SafetyGate(
                index = 17,
                title = "Host telefon pil seviyesi (min %40)",
                status = if (hostBatteryOk) CheckStatus.PASS else CheckStatus.FAIL,
                detail = "Host pil: ${if (batteryPercent >= 0) "%$batteryPercent" else "UNKNOWN"} (hedef pil olarak kullanılmaz)."
            ),
            SafetyGate(
                index = 18,
                title = "Host boş depolama alanı (min 5 GB)",
                status = if (hostStorageOk) CheckStatus.PASS else CheckStatus.FAIL,
                detail = if (hostStorageOk) "Host depolama yeterli." else "En az 5 GB boş alan gerekli."
            ),
            SafetyGate(
                index = 19,
                title = "Hedef cihaz pil bilgisi dürüstlüğü",
                status = if (targetDevice.targetBatteryPercent != null && targetDevice.targetBatteryPercent >= 40) CheckStatus.PASS else CheckStatus.WARNING,
                detail = targetDevice.targetBatteryPercent?.let { "Hedef pil: %$it" }
                    ?: "Fastboot modunda ölçülemedi — lütfen hedef cihazı yeterli şarja takın (host pili kullanılmaz).",
                blocking = targetDevice.targetBatteryPercent == null || targetDevice.targetBatteryPercent < 40
            ),
            SafetyGate(
                index = 20,
                title = "Veri silme bilgilendirme ve onayı",
                status = if (wipeConfirmedOrNotNeeded) CheckStatus.PASS else CheckStatus.FAIL,
                detail = if (selectedOption.wipesUserData) {
                    if (userConfirmedDataWipe) "Clean All veri silme onayı verildi." else "Clean All için açık yedek/veri silme onayı bekleniyor."
                } else {
                    "Veriyi Koru (except_storage) seçili — yine de yedek önerilir."
                }
            ),
            SafetyGate(
                index = 21,
                title = "Son kullanıcı plan onayı",
                status = if (finalUserApproved) CheckStatus.PASS else CheckStatus.FAIL,
                detail = if (finalUserApproved) "Kullanıcı flash planını ve riskleri onayladı." else "Son onay kutusu işaretlenmedi."
            ),
            SafetyGate(
                index = 22,
                title = "Flash yürütme motoru hazırlığı",
                status = if (isFlashEngineAvailableAndTested) CheckStatus.PASS else CheckStatus.FAIL,
                detail = if (isFlashEngineAvailableAndTested) {
                    "FlashExecutionEngine mevcut ve JVM birim testleri geçti."
                } else {
                    "Flash yürütme motoru henüz test edilmedi / etkin değil."
                }
            ),
            SafetyGate(
                index = 23,
                title = "Fiziksel cihaz donanım doğrulaması",
                status = if (isHardwareProfileVerifiedOnDevice) CheckStatus.PASS else CheckStatus.FAIL,
                detail = if (isHardwareProfileVerifiedOnDevice) {
                    "İlgili cihaz profili fiziksel donanımda doğrulandı."
                } else {
                    "DONANIMDA DOĞRULANMADI — fiziksel Xiaomi OTG/Fastboot testi yapılmadan flash başlatılamaz."
                }
            )
        )
    }

    /**
     * Strict gate check: UNKNOWN, WARNING, or FAIL NEVER passes.
     */
    fun canExecute(gates: List<SafetyGate>): Boolean {
        return gates.isNotEmpty() && gates.all { it.status == CheckStatus.PASS }
    }

    private fun selectScriptSteps(option: FlashOption, manifest: RomManifest?) = when (option) {
        FlashOption.CLEAN_ALL -> manifest?.scripts?.firstOrNull { it.fileName.equals("flash_all.bat", ignoreCase = true) }
        FlashOption.SAVE_USER_DATA -> manifest?.scripts?.firstOrNull { it.fileName.equals("flash_all_except_storage.bat", ignoreCase = true) }
    }?.steps ?: manifest?.scripts?.firstOrNull()?.steps.orEmpty()
}
