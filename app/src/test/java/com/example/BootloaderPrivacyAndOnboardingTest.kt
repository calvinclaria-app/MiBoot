package com.example

import com.example.bootloader.BootloaderApplicationHelper
import com.example.bootloader.BootloaderApplicationStatus
import com.example.bootloader.BootloaderDeviceState
import com.example.bootloader.BootloaderPolicyLinks
import com.example.bootloader.BootloaderRecordCodec
import com.example.bootloader.BootloaderTrackerRecord
import com.example.bootloader.OnboardingQuotes
import com.example.core.AppConstants
import com.example.core.model.ProtocolMode
import com.example.core.model.TargetDeviceInfo
import com.example.core.model.UsbDeviceSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BootloaderPrivacyAndOnboardingTest {

    private fun fakeUsb(
        mode: ProtocolMode = ProtocolMode.FASTBOOT_BOOTLOADER,
        hasPermission: Boolean = true
    ): UsbDeviceSummary = UsbDeviceSummary(
        deviceName = "/dev/bus/usb/001/002",
        vendorId = 0x18D1,
        productId = 0xD00D,
        manufacturerName = "Xiaomi",
        productName = "Android Bootloader",
        serialNumber = "masked",
        deviceClass = 0,
        deviceSubclass = 0,
        hasPermission = hasPermission,
        isXiaomiFamily = true,
        detectedMode = mode,
        interfaces = emptyList(),
        fastbootInterfaceId = 0
    )

    @Test
    fun bootloaderApplicationStatusHasAllTenManualStatesAndHonestAttribution() {
        assertEquals(10, BootloaderApplicationStatus.entries.size)
        val record = BootloaderTrackerRecord(status = BootloaderApplicationStatus.APPROVED)
        assertTrue(record.userSelectedAttribution.contains("Kullanıcı tarafından seçildi"))
        assertTrue(record.userSelectedAttribution.contains("sunucu doğrulaması yapmaz"))
    }

    @Test
    fun policyLinksPointStrictlyToOfficialXiaomiPortals() {
        assertEquals("https://www.mi.com/tr/support/faq/details/KA-773778/", BootloaderPolicyLinks.XIAOMI_TR_FAQ)
        assertEquals("https://www.mi.com/global/support/faq/details/KA-07238/", BootloaderPolicyLinks.XIAOMI_GLOBAL_FAQ)
        assertEquals("https://new.c.mi.com/global/", BootloaderPolicyLinks.XIAOMI_COMMUNITY_GLOBAL)
        assertEquals("com.mi.global.bbs", BootloaderPolicyLinks.XIAOMI_COMMUNITY_PACKAGE)
        assertEquals("Asia/Shanghai", BootloaderPolicyLinks.CHINA_STANDARD_TIME_ZONE_ID)
        assertEquals("V4.8", AppConstants.UPDATE_PACK_LABEL)
        assertEquals("2026-12-25", AppConstants.SOURCE_CHECK_DATE)
    }

    @Test
    fun resolveDeviceStateCoversAllSevenHonestStates() {
        assertEquals(
            BootloaderDeviceState.DISCONNECTED,
            BootloaderApplicationHelper.resolveDeviceState(emptyList(), TargetDeviceInfo())
        )
        assertEquals(
            BootloaderDeviceState.PERMISSION_PENDING,
            BootloaderApplicationHelper.resolveDeviceState(
                listOf(fakeUsb(hasPermission = false)),
                TargetDeviceInfo(protocolMode = ProtocolMode.FASTBOOT_BOOTLOADER)
            )
        )
        assertEquals(
            BootloaderDeviceState.NO_RESPONSE,
            BootloaderApplicationHelper.resolveDeviceState(
                listOf(fakeUsb(hasPermission = true)),
                TargetDeviceInfo(protocolMode = ProtocolMode.FASTBOOT_BOOTLOADER, lastQueriedAtMillis = null)
            )
        )
        assertEquals(
            BootloaderDeviceState.LOCKED,
            BootloaderApplicationHelper.resolveDeviceState(
                listOf(fakeUsb(hasPermission = true)),
                TargetDeviceInfo(
                    protocolMode = ProtocolMode.FASTBOOT_BOOTLOADER,
                    product = "obsidian",
                    unlocked = "no",
                    lastQueriedAtMillis = 1234L
                )
            )
        )
        assertEquals(
            BootloaderDeviceState.UNLOCKED,
            BootloaderApplicationHelper.resolveDeviceState(
                listOf(fakeUsb(hasPermission = true)),
                TargetDeviceInfo(
                    protocolMode = ProtocolMode.FASTBOOT_BOOTLOADER,
                    product = "obsidian",
                    unlocked = "yes",
                    lastQueriedAtMillis = 1234L
                )
            )
        )
        assertEquals(
            BootloaderDeviceState.PARTIAL,
            BootloaderApplicationHelper.resolveDeviceState(
                listOf(fakeUsb(hasPermission = true)),
                TargetDeviceInfo(
                    protocolMode = ProtocolMode.FASTBOOT_BOOTLOADER,
                    product = "UNKNOWN",
                    unlocked = "yes",
                    lastQueriedAtMillis = 1234L
                )
            )
        )
        assertEquals(
            BootloaderDeviceState.UNREADABLE,
            BootloaderApplicationHelper.resolveDeviceState(
                listOf(fakeUsb(hasPermission = true)),
                TargetDeviceInfo(
                    protocolMode = ProtocolMode.FASTBOOT_BOOTLOADER,
                    product = "UNKNOWN",
                    unlocked = "UNKNOWN",
                    lastQueriedAtMillis = 1234L
                )
            )
        )
    }

    @Test
    fun interpretPastedCommunityMessageRedactsSecretsAndNeverGrantsAuthority() {
        val sample = "Quota limit reached for imei=123456789012345 password=mySecret123 otp=998877 token=abc123"
        val out = BootloaderApplicationHelper.interpretPastedCommunityMessage(sample)
        assertFalse(out.contains("123456789012345"))
        assertFalse(out.contains("mySecret123"))
        assertFalse(out.contains("998877"))
        assertFalse(out.contains("abc123"))
        assertTrue(out.contains("[REDACTED"))
        assertTrue(out.contains("otomatik deneme yapmaz"))

        val encoded = BootloaderRecordCodec.encode(
            BootloaderTrackerRecord(
                status = BootloaderApplicationStatus.WAITING_REVIEW,
                statusNote = "password=superSecret imei=998877665544332"
            )
        )
        assertFalse(encoded.contains("superSecret"))
        assertFalse(encoded.contains("998877665544332"))
    }

    @Test
    fun onboardingQuotesAreShortNaturalAndContainNoMetaDisclaimers() {
        val banned = listOf(
            "mizah içeriğidir",
            "mizah kısa tutulur",
            "mizah burada biter",
            "bu sadece şakadır",
            "şaka"
        )
        assertTrue(OnboardingQuotes.lines.size >= 5)
        for (line in OnboardingQuotes.lines) {
            assertTrue(line.isNotBlank())
            assertTrue("Line too long: $line", line.length <= 72)
            val lower = line.lowercase()
            for (term in banned) {
                assertFalse("Forbidden disclaimer '$term' in '$line'", lower.contains(term))
            }
        }
        assertEquals(OnboardingQuotes.lines[0], OnboardingQuotes.quoteForDay(0))
        assertEquals(OnboardingQuotes.lines[0], OnboardingQuotes.quoteForDay(OnboardingQuotes.lines.size))
    }
}
