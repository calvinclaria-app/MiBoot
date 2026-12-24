package com.example

import com.example.core.model.CheckStatus
import com.example.core.model.FlashOption
import com.example.core.model.PackageType
import com.example.core.model.ProtocolMode
import com.example.core.model.RomImageEntry
import com.example.core.model.RomManifest
import com.example.core.model.TargetDeviceInfo
import com.example.flash.FlashPlanner
import com.example.flash.FlashSafetyEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlashSafetyEngineTest {

    private fun sampleManifest(codename: String = "sweet", region: String = "TR (Türkiye)") = RomManifest(
        sourceLabel = "sweet_tr_global_images.tgz",
        isArchive = true,
        packageType = PackageType.FASTBOOT_ROM,
        codenameCandidate = codename,
        regionCandidate = region,
        androidVersionCandidate = "Android 14",
        hyperOsVersionCandidate = "HyperOS 2.0",
        hasImagesFolder = true,
        images = listOf(
            RomImageEntry("images/boot.img", "boot.img", 1024L, true, "abcd".repeat(16), CheckStatus.PASS, "ok")
        ),
        scripts = emptyList(),
        androidInfoText = "require board=$codename",
        sha256ManifestFound = true
    )

    @Test
    fun blocksFlashOnCodenameMismatchAndCleanAllLock() {
        val device = TargetDeviceInfo(
            product = "sapphire",
            antiRollbackVersion = "1",
            protocolMode = ProtocolMode.FASTBOOT_BOOTLOADER
        )
        val gates = FlashSafetyEngine.evaluateGates(
            hasUsbPermission = true,
            targetDevice = device,
            manifest = sampleManifest(codename = "sweet"),
            selectedOption = FlashOption.CLEAN_ALL_AND_LOCK,
            batteryPercent = 80,
            freeStorageBytes = 10L * 1024 * 1024 * 1024,
            userConfirmedDataWipe = true,
            finalUserApproved = true,
            hasVerifiedDeviceProfile = false
        )
        assertEquals(10, gates.size)
        assertEquals(CheckStatus.FAIL, gates[2].status) // codename/region mismatch
        assertEquals(CheckStatus.FAIL, gates[5].status) // missing verified device profile
        assertEquals(CheckStatus.FAIL, gates[8].status) // lock disabled in V1.0

        val plan = FlashPlanner.buildPlan(FlashOption.CLEAN_ALL_AND_LOCK, device, sampleManifest(), gates)
        assertFalse(plan.isAllowedToExecute)
    }

    @Test
    fun allowsPlanOnlyWhenAllTenGatesPass() {
        val device = TargetDeviceInfo(
            product = "sweet",
            antiRollbackVersion = "1",
            protocolMode = ProtocolMode.FASTBOOT_BOOTLOADER
        )
        val gates = FlashSafetyEngine.evaluateGates(
            hasUsbPermission = true,
            targetDevice = device,
            manifest = sampleManifest(codename = "sweet"),
            selectedOption = FlashOption.CLEAN_ALL,
            batteryPercent = 85,
            freeStorageBytes = 10L * 1024 * 1024 * 1024,
            userConfirmedDataWipe = true,
            finalUserApproved = true,
            hasVerifiedDeviceProfile = true
        )
        assertTrue(gates.all { it.status == CheckStatus.PASS })
        val plan = FlashPlanner.buildPlan(FlashOption.CLEAN_ALL, device, sampleManifest(), gates)
        assertTrue(plan.isAllowedToExecute)
    }

    @Test
    fun blocksCleanAllLockOnC10OrUnverifiedProfileEvenWhenProductMatches() {
        val device = TargetDeviceInfo(
            product = "obsidian",
            unlocked = "yes",
            antiRollbackVersion = "1",
            protocolMode = ProtocolMode.FASTBOOT_BOOTLOADER
        )
        val gates = FlashSafetyEngine.evaluateGates(
            hasUsbPermission = true,
            targetDevice = device,
            manifest = sampleManifest(codename = "obsidian", region = "Global (WOFMIXM)"),
            selectedOption = FlashOption.CLEAN_ALL_AND_LOCK,
            batteryPercent = 90,
            freeStorageBytes = 10L * 1024 * 1024 * 1024,
            userConfirmedDataWipe = true,
            finalUserApproved = true,
            hasVerifiedDeviceProfile = false,
            softwareBuildHint = "3.0.305.0.WOFMIXM.C10"
        )
        assertEquals(CheckStatus.FAIL, gates[5].status) // Gate 6: unverified profile
        assertEquals(CheckStatus.FAIL, gates[8].status) // Gate 9: lock blocked
        assertTrue(gates[8].detail.contains("C10"))
        val plan = FlashPlanner.buildPlan(FlashOption.CLEAN_ALL_AND_LOCK, device, sampleManifest("obsidian", "Global (WOFMIXM)"), gates)
        assertFalse(plan.isAllowedToExecute)
    }
}
