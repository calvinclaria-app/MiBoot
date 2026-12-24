package com.example

import com.example.core.model.CheckStatus
import com.example.core.model.FlashOption
import com.example.core.model.PackageType
import com.example.core.model.ParsedFlashStep
import com.example.core.model.ParsedScriptSummary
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

    private fun sampleScript(
        fileName: String = "flash_all.bat",
        partition: String = "boot",
        containsLock: Boolean = false
    ) = ParsedScriptSummary(
        fileName = fileName,
        steps = listOf(
            ParsedFlashStep(
                rawLine = "fastboot flash $partition images/boot.img",
                command = "flash:$partition",
                partition = partition,
                imageFileName = "boot.img",
                recognized = true,
                destructive = false,
                note = "test"
            )
        ),
        unrecognizedLines = emptyList(),
        targetProductCheck = null,
        containsLockCommand = containsLock
    )

    private fun sampleManifest(
        codename: String = "sweet",
        region: String = "TR (Türkiye)",
        scripts: List<ParsedScriptSummary> = listOf(sampleScript())
    ) = RomManifest(
        sourceLabel = "${codename}_images.tgz",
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
        scripts = scripts,
        androidInfoText = "require board=$codename",
        sha256ManifestFound = true
    )

    private fun verifiedDevice(
        product: String = "sweet",
        targetBattery: Int? = 75,
        anti: String = "1",
        unlocked: String = "yes"
    ) = TargetDeviceInfo(
        product = product,
        unlocked = unlocked,
        antiRollbackVersion = anti,
        protocolMode = ProtocolMode.FASTBOOT_BOOTLOADER,
        targetBatteryPercent = targetBattery,
        lastQueriedAtMillis = 123456L
    )

    @Test
    fun flashOptionsDoNotExposeBootloaderRelocking() {
        assertEquals(listOf(FlashOption.SAVE_USER_DATA, FlashOption.CLEAN_ALL), FlashOption.entries)
        assertTrue(FlashOption.entries.none { it.name.contains("LOCK", ignoreCase = true) })
    }

    @Test
    fun evaluatesAllTwentyThreeStrictGatesAndAllowsOnlyWhenEveryGatePasses() {
        val device = verifiedDevice()
        val manifest = sampleManifest()
        val gates = FlashSafetyEngine.evaluateGates(
            hasUsbPermission = true,
            targetDevice = device,
            manifest = manifest,
            selectedOption = FlashOption.CLEAN_ALL,
            batteryPercent = 85,
            freeStorageBytes = 10L * 1024 * 1024 * 1024,
            userConfirmedDataWipe = true,
            finalUserApproved = true,
            hasVerifiedDeviceProfile = true,
            isUsbHostSupported = true,
            isUsbDeviceAttached = true,
            isUsbInterfaceReady = true,
            isFlashEngineAvailableAndTested = true,
            isHardwareProfileVerifiedOnDevice = true
        )
        assertEquals(23, gates.size)
        assertTrue(gates.all { it.status == CheckStatus.PASS })
        assertTrue(FlashSafetyEngine.canExecute(gates))

        val plan = FlashPlanner.buildPlan(FlashOption.CLEAN_ALL, device, manifest, gates)
        assertTrue(plan.isAllowedToExecute)
    }

    @Test
    fun unknownOrWarningOnTargetBatteryOrArbBlocksExecution() {
        val deviceUnknownBattery = verifiedDevice(targetBattery = null)
        val gates = FlashSafetyEngine.evaluateGates(
            hasUsbPermission = true,
            targetDevice = deviceUnknownBattery,
            manifest = sampleManifest(),
            selectedOption = FlashOption.SAVE_USER_DATA,
            batteryPercent = 90,
            freeStorageBytes = 10L * 1024 * 1024 * 1024,
            userConfirmedDataWipe = false,
            finalUserApproved = true,
            hasVerifiedDeviceProfile = true,
            isFlashEngineAvailableAndTested = true,
            isHardwareProfileVerifiedOnDevice = true
        )
        assertEquals(23, gates.size)
        assertEquals(CheckStatus.WARNING, gates.first { it.index == 19 }.status)
        assertFalse(FlashSafetyEngine.canExecute(gates))

        val deviceUnknownArb = verifiedDevice(anti = "UNKNOWN")
        val arbGates = FlashSafetyEngine.evaluateGates(
            hasUsbPermission = true,
            targetDevice = deviceUnknownArb,
            manifest = sampleManifest(),
            selectedOption = FlashOption.SAVE_USER_DATA,
            batteryPercent = 90,
            freeStorageBytes = 10L * 1024 * 1024 * 1024,
            userConfirmedDataWipe = false,
            finalUserApproved = true,
            hasVerifiedDeviceProfile = true,
            isFlashEngineAvailableAndTested = true,
            isHardwareProfileVerifiedOnDevice = true
        )
        assertEquals(CheckStatus.WARNING, arbGates.first { it.index == 16 }.status)
        assertFalse(FlashSafetyEngine.canExecute(arbGates))
    }

    @Test
    fun blocksUnverifiedObsidianProfileCodenameMismatchAndLockScript() {
        val device = verifiedDevice(product = "obsidian")
        val lockManifest = sampleManifest(
            codename = "sweet",
            region = "Global (WOFMIXM)",
            scripts = listOf(sampleScript(containsLock = true))
        )
        val gates = FlashSafetyEngine.evaluateGates(
            hasUsbPermission = true,
            targetDevice = device,
            manifest = lockManifest,
            selectedOption = FlashOption.CLEAN_ALL,
            batteryPercent = 80,
            freeStorageBytes = 10L * 1024 * 1024 * 1024,
            userConfirmedDataWipe = true,
            finalUserApproved = true,
            hasVerifiedDeviceProfile = false,
            isFlashEngineAvailableAndTested = true,
            isHardwareProfileVerifiedOnDevice = false
        )
        assertEquals(CheckStatus.FAIL, gates.first { it.index == 7 }.status)
        assertEquals(CheckStatus.FAIL, gates.first { it.index == 8 }.status)
        assertEquals(CheckStatus.FAIL, gates.first { it.index == 11 }.status)
        assertEquals(CheckStatus.FAIL, gates.first { it.index == 23 }.status)

        val plan = FlashPlanner.buildPlan(FlashOption.CLEAN_ALL, device, lockManifest, gates)
        assertFalse(plan.isAllowedToExecute)
    }

    @Test
    fun blocksCriticalPartitionInAutomatedPlan() {
        val device = verifiedDevice()
        val criticalManifest = sampleManifest(scripts = listOf(sampleScript(partition = "persist")))
        val gates = FlashSafetyEngine.evaluateGates(
            hasUsbPermission = true,
            targetDevice = device,
            manifest = criticalManifest,
            selectedOption = FlashOption.SAVE_USER_DATA,
            batteryPercent = 85,
            freeStorageBytes = 10L * 1024 * 1024 * 1024,
            userConfirmedDataWipe = false,
            finalUserApproved = true,
            hasVerifiedDeviceProfile = true,
            isFlashEngineAvailableAndTested = true,
            isHardwareProfileVerifiedOnDevice = true
        )
        assertEquals(CheckStatus.FAIL, gates.first { it.index == 13 }.status)
        assertFalse(FlashSafetyEngine.canExecute(gates))
    }
}
