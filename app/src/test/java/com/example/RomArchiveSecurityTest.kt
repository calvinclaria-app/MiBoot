package com.example

import com.example.data.rom.RomArchiveInspector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets

class RomArchiveSecurityTest {

    @Test
    fun validateArchiveEntryPathBlocksTraversalAndAbsolutePaths() {
        assertNull(RomArchiveInspector.validateArchiveEntryPath("../evil.img"))
        assertNull(RomArchiveInspector.validateArchiveEntryPath("images/../../system.img"))
        assertNull(RomArchiveInspector.validateArchiveEntryPath("/etc/passwd"))
        assertNull(RomArchiveInspector.validateArchiveEntryPath("\\windows\\system32\\cmd.exe"))
        assertNull(RomArchiveInspector.validateArchiveEntryPath("C:/boot.img"))
        assertNull(RomArchiveInspector.validateArchiveEntryPath("images/boot\u0000.img"))
        assertNull(RomArchiveInspector.validateArchiveEntryPath("   "))

        assertEquals(
            "obsidian_global_images/images/boot.img",
            RomArchiveInspector.validateArchiveEntryPath("./obsidian_global_images/images/boot.img")
        )
        assertEquals(
            "images/init_boot.img",
            RomArchiveInspector.validateArchiveEntryPath("images\\init_boot.img")
        )
    }

    @Test
    fun excessiveExpansionGuardsArchiveBombs() {
        assertFalse(RomArchiveInspector.isExcessiveExpansion(100L * 1024 * 1024, 500L * 1024 * 1024))
        assertTrue(RomArchiveInspector.isExcessiveExpansion(1024L * 1024, 200L * 1024 * 1024)) // >100x
        assertTrue(RomArchiveInspector.isExcessiveExpansion(-1L, 30L * 1024 * 1024 * 1024)) // >24GB cap
    }

    @Test
    fun regionDetectionDistinguishesWofmixm() {
        assertEquals("Global (WOFMIXM)", RomArchiveInspector.extractRegionFromName("obsidian_OS3.0.305.0.WOFMIXM.tgz"))
        assertEquals("TR (Türkiye)", RomArchiveInspector.extractRegionFromName("sweet_tr_global_TRXM.tgz"))
        assertEquals("EEA (Avrupa)", RomArchiveInspector.extractRegionFromName("sweet_eea_EUXM.tgz"))
    }

    @Test
    fun sha256VectorAndManifestParsingAreExact() {
        val digest = RomArchiveInspector.computeSha256(
            ByteArrayInputStream("abc".toByteArray(StandardCharsets.UTF_8))
        )
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", digest)

        val parsed = RomArchiveInspector.parseSha256Manifest(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad  images/boot.img\n" +
                "invalid line"
        )
        assertEquals(1, parsed.size)
        assertEquals(digest, parsed["boot.img"])
    }
}
