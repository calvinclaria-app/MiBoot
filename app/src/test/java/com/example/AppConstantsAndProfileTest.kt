package com.example

import com.example.core.AppConstants
import com.example.data.profiles.DeviceProfiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppConstantsAndProfileTest {

    @Test
    fun openSourceRepoUrlMatchesExpectedRepository() {
        assertEquals("https://github.com/calvinclaria-app/MiBoot", AppConstants.OPEN_SOURCE_REPO_URL)
        assertEquals("MiGoat Service Suite", AppConstants.APP_DISPLAY_NAME)
        assertTrue(AppConstants.LICENSE_STATUS_NOTE.contains("LICENSE"))
        assertTrue(AppConstants.LICENSE_STATUS_NOTE.contains("Apache License 2.0"))
    }

    @Test
    fun obsidianReferenceProfileIsUnverifiedAndHasNoAllowedPartitions() {
        val profile = DeviceProfiles.REDMI_NOTE_14_PRO_4G_OBSIDIAN_REF
        assertEquals("Redmi Note 14 Pro 4G", profile.marketingName)
        assertEquals("obsidian", profile.reportedCodename)
        assertEquals("WOFMIXM", profile.reportedRegionCode)
        assertEquals("3.0.305.0.WOFMIXM.C10", profile.reportedSoftwareExample)
        assertEquals("16", profile.reportedAndroidVersion)
        assertFalse(profile.verified)
        assertTrue(profile.allowedPartitions.isEmpty())
        assertFalse(DeviceProfiles.matchesVerifiedProduct(profile, "obsidian"))
    }
}
