package com.example.flash

import com.example.core.model.CheckStatus
import com.example.core.model.FlashOption
import com.example.core.model.FlashPlan
import com.example.core.model.RomManifest
import com.example.core.model.SafetyGate
import com.example.core.model.TargetDeviceInfo

object FlashPlanner {

    fun buildPlan(
        option: FlashOption,
        targetDevice: TargetDeviceInfo,
        manifest: RomManifest?,
        gates: List<SafetyGate>
    ): FlashPlan {
        val targetScriptName = when (option) {
            FlashOption.CLEAN_ALL -> "flash_all.bat"
            FlashOption.SAVE_USER_DATA -> "flash_all_except_storage.bat"
        }

        val matchingScript = manifest?.scripts?.firstOrNull {
            it.fileName.equals(targetScriptName, ignoreCase = true)
        } ?: manifest?.scripts?.firstOrNull()

        val steps = matchingScript?.steps.orEmpty()
        val partitions = steps.mapNotNull { it.partition }.distinct()

        val blockedGate = gates.firstOrNull { it.status != CheckStatus.PASS }
        val blockReason = when {
            steps.any { it.command.contains("lock", ignoreCase = true) } ->
                "Güvenlik engeli: ROM betiği bootloader kilitleme komutu içeriyor; MiGoat içinde kilit komutu tamamen kaldırılmıştır."
            blockedGate != null ->
                "Güvenlik kapısı geçilmedi (#${blockedGate.index}: ${blockedGate.title} — ${blockedGate.status.name})."
            else -> null
        }

        val risks = buildList {
            if (option.wipesUserData) {
                add("Tüm kullanıcı verileri, uygulamalar ve fotoğraflar kalıcı olarak silinir.")
            } else {
                add("Veriyi Koru seçeneği her cihazda veya sürüm geçişinde verileri garanti olarak korumayabilir; yedek alın.")
            }
            if (targetDevice.antiRollbackVersion.equals("UNKNOWN", ignoreCase = true)) {
                add("Anti-rollback bilgisi okunamadı (UNKNOWN); eski ROM yazmak kritik risk taşır.")
            }
            if (targetDevice.targetBatteryPercent == null) {
                add("Hedef cihaz pili Fastboot modunda ölçülemedi; cihazı yeterli şarja takın.")
            }
            add("DONANIMDA DOĞRULANMADI: fiziksel Xiaomi donanım testi henüz tamamlanmadı.")
        }

        return FlashPlan(
            option = option,
            targetProduct = targetDevice.product,
            romLabel = manifest?.sourceLabel ?: "ROM seçilmedi",
            regionLabel = manifest?.regionCandidate ?: "UNKNOWN",
            steps = steps,
            affectedPartitions = partitions,
            wipesData = option.wipesUserData,
            knownRisks = risks,
            isAllowedToExecute = blockReason == null && FlashSafetyEngine.canExecute(gates),
            blockReason = blockReason
        )
    }
}
