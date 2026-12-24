package com.example

import com.example.data.rom.SafeBatchParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeBatchParserTest {

    @Test
    fun parsesXiaomiFlashAllScriptWithoutExecuting() {
        val script = """
            @echo off
            fastboot %* getvar product 2>&1 | findstr /r /c:"^product: *sweet" || echo Missmatching image
            fastboot %* flash boot %~dp0images\boot.img || @echo "Flash boot error" && exit /B 1
            fastboot %* flash vbmeta %~dp0images\vbmeta.img
            fastboot %* erase misc
            fastboot %* reboot
        """.trimIndent()

        val result = SafeBatchParser.parse("flash_all.bat", script)
        assertEquals("sweet", result.targetProductCheck)
        assertFalse(result.containsLockCommand)
        assertTrue(result.unrecognizedLines.isEmpty())
        assertTrue(result.steps.any { it.command == "flash:boot" && it.imageFileName == "boot.img" })
        assertTrue(result.steps.any { it.command == "erase:misc" && it.destructive })
        assertTrue(result.steps.any { it.command == "reboot" })
    }

    @Test
    fun flagsLockCommandAndUnknownFastbootLines() {
        val script = """
            fastboot oem lock
            fastboot mystery_vendor_cmd arg1
        """.trimIndent()

        val result = SafeBatchParser.parse("flash_all_lock.bat", script)
        assertTrue(result.containsLockCommand)
        assertEquals(1, result.unrecognizedLines.size)
        assertTrue(result.unrecognizedLines.first().contains("mystery_vendor_cmd"))
    }
}
