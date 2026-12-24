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
            FlashOption.CLEAN_ALL_AND_LOCK -> "flash_all_lock.bat"
        }

        val matchingScript = manifest?.scripts?.firstOrNull {
            it.fileName.equals(targetScriptName, ignoreCase = true)
        } ?: manifest?.scripts?.firstOrNull()

        val steps = matchingScript?.steps.orEmpty()
        val partitions = steps.mapNotNull { it.partition }.distinct()

        val failedGates = gates.filter { it.status == CheckStatus.FAIL || (it.blocking && it.status == CheckStatus.WARNING) }
        val blockReason = when {
            option.locksBootloader -> "Clean All & Lock V1.0'da varsayılan olarak devre dışıdır (C10/yamalı sistem, doğrulanmamış profil, bölge uyuşmazlığı veya UNKNOWN bootloader durumunda kilit açılmaz)."
            failedGates.isNotEmpty() -> "Güvenlik kapısı geçilmedi (#${failedGates.first().index}: ${failedGates.first().title})."
            else -> null
        }

        val risks = buildList {
            if (option.wipesUserData) add("Tüm kullanıcı verileri, uygulamalar ve fotoğraflar kalıcı olarak silinir.")
            if (option.locksBootloader) add("Yanlış bölge, C10 veya yamalı bölümde bootloader kilitleme cihazı açılmaz hâle getirebilir.")
            if (targetDevice.antiRollbackVersion == "UNKNOWN") add("Anti-rollback bilgisi okunamadı (UNKNOWN); eski ROM yazmak kritik risk taşır.")
            add("V1.0 tam ROM flash motoru henüz fiziksel Xiaomi donanımında doğrulanmamıştır.")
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
            isAllowedToExecute = blockReason == null,
            blockReason = blockReason
        )
    }
}
