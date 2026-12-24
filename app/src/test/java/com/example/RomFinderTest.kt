package com.example

import com.example.core.model.PackageType
import com.example.data.rom.RomFinderHelper
import com.example.data.rom.RomFinderRegion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RomFinderTest {

    @Test
    fun buildsObsidianRegionUrlsCorrectly() {
        RomFinderRegion.entries.forEach { region ->
            val lookup = RomFinderHelper.buildTargetLookup(
                targetProductFromHardware = "obsidian",
                fallbackCodename = "obsidian",
                region = region
            )
            assertEquals("obsidian", lookup.codename)
            assertEquals("Redmi Note 14 Pro 4G", lookup.displayModel)
            assertTrue(lookup.isFromVerifiedHardware)
            assertEquals(
                "https://miuirom.org/phones/redmi-note-14-pro-4g#${region.anchor}",
                lookup.pageUrl
            )
        }
    }

    @Test
    fun unknownHardwareUsesUnverifiedFallbackCleanly() {
        val lookup = RomFinderHelper.buildTargetLookup(
            targetProductFromHardware = "UNKNOWN",
            fallbackCodename = "obsidian",
            region = RomFinderRegion.GLOBAL
        )
        assertFalse(lookup.isFromVerifiedHardware)
        assertEquals("obsidian", lookup.codename)
        assertTrue(lookup.redirectVerificationNote.contains("doğrulanmadı", ignoreCase = true))

        val trulyUnknown = RomFinderHelper.buildTargetLookup(
            targetProductFromHardware = "UNKNOWN",
            fallbackCodename = "custom_unknown",
            region = RomFinderRegion.TURKEY
        )
        assertFalse(trulyUnknown.isFromVerifiedHardware)
        assertEquals("https://miuirom.org/phones/", trulyUnknown.pageUrl)
    }

    @Test
    fun onlyFastbootRomIsAllowedForFastbootFlash() {
        assertTrue(RomFinderHelper.isAllowedAsFastbootFlash(PackageType.FASTBOOT_ROM))
        assertFalse(RomFinderHelper.isAllowedAsFastbootFlash(PackageType.RECOVERY_ROM))
        assertFalse(RomFinderHelper.isAllowedAsFastbootFlash(PackageType.OTA_PACKAGE))
        assertFalse(RomFinderHelper.isAllowedAsFastbootFlash(PackageType.SINGLE_IMAGE))
        assertFalse(RomFinderHelper.isAllowedAsFastbootFlash(PackageType.UNKNOWN))
    }
}
