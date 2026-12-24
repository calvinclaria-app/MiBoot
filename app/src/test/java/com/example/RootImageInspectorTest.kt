package com.example

import com.example.root.RootImageInspector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class RootImageInspectorTest {

    @Test
    fun detectsAndroidBootMagicAndHeaderVersion() {
        val bytes = ByteArray(128)
        System.arraycopy("ANDROID!".toByteArray(Charsets.US_ASCII), 0, bytes, 0, 8)
        ByteBuffer.wrap(bytes, 40, 4).order(ByteOrder.LITTLE_ENDIAN).putInt(4)

        val report = RootImageInspector.analyzeStream("init_boot.img", ByteArrayInputStream(bytes))
        assertTrue(report.hasAndroidBootMagic)
        assertEquals(4, report.headerVersion)
        assertEquals(128L, report.sizeBytes)
        assertEquals(64, report.sha256.length)
    }

    @Test
    fun flagsMissingBootMagic() {
        val report = RootImageInspector.analyzeStream("random.bin", ByteArrayInputStream(ByteArray(32)))
        assertFalse(report.hasAndroidBootMagic)
        assertEquals(null, report.headerVersion)
    }
}
