package com.example

import com.example.core.model.CommandImpact
import com.example.fastboot.CommandPolicyDecision
import com.example.fastboot.FastbootCommandPolicy
import com.example.fastboot.FastbootPacket
import com.example.fastboot.FastbootProtocol
import com.example.fastboot.FastbootResponseParser
import com.example.fastboot.FastbootTransport
import com.example.fastboot.FastbootTransportException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets

/**
 * Unit tests using a clearly labeled fake transport (NOT real hardware verification).
 */
class FastbootProtocolTest {

    private class FakeFastbootTransport(
        private val responses: ArrayDeque<ByteArray>,
        private val failOnWrite: Boolean = false
    ) : FastbootTransport {
        val writtenCommands = mutableListOf<String>()
        var bytesWrittenTotal = 0L
        override var isOpen: Boolean = true
        override val description: String = "FAKE_TEST_TRANSPORT"

        override fun write(data: ByteArray, offset: Int, length: Int, timeoutMs: Int): Int {
            if (failOnWrite) throw FastbootTransportException("Simulated disconnect", isDisconnected = true)
            bytesWrittenTotal += length
            if (length < 128) {
                writtenCommands.add(String(data, offset, length, StandardCharsets.UTF_8))
            }
            return length
        }

        override fun read(buffer: ByteArray, timeoutMs: Int): Int {
            val next = responses.removeFirstOrNull()
                ?: throw FastbootTransportException("No queued response", isDisconnected = true)
            System.arraycopy(next, 0, buffer, 0, next.size)
            return next.size
        }

        override fun close() {
            isOpen = false
        }
    }

    @Test
    fun parsePacketHandlesStandardFastbootPrefixes() {
        assertEquals(FastbootPacket.Okay("sweet"), FastbootResponseParser.parsePacket("OKAYsweet".toByteArray()))
        assertEquals(FastbootPacket.Fail("partition not found"), FastbootResponseParser.parsePacket("FAILpartition not found".toByteArray()))
        assertEquals(FastbootPacket.Info("product: sweet"), FastbootResponseParser.parsePacket("INFOproduct: sweet".toByteArray()))
        val dataPkt = FastbootResponseParser.parsePacket("DATA00000040".toByteArray())
        assertTrue(dataPkt is FastbootPacket.Data)
        assertEquals(64L, (dataPkt as FastbootPacket.Data).expectedBytes)
    }

    @Test
    fun parseMaxDownloadSizeSupportsHexAndDecimal() {
        assertEquals(0x20000000L, FastbootResponseParser.parseMaxDownloadSize("0x20000000"))
        assertEquals(0x10000000L, FastbootResponseParser.parseMaxDownloadSize("0x10000000"))
        assertEquals(536870912L, FastbootResponseParser.parseMaxDownloadSize("536870912"))
    }

    @Test
    fun queryTargetDeviceInfoReadsMockedGetVarsCorrectly() {
        val fake = FakeFastbootTransport(
            ArrayDeque(
                listOf(
                    "OKAYsweet".toByteArray(),       // product
                    "OKAYno".toByteArray(),          // unlocked
                    "OKAYa".toByteArray(),           // current-slot
                    "OKAY0x20000000".toByteArray(),  // max-download-size
                    "OKAY1.0".toByteArray(),         // version-bootloader
                    "FAILunknown".toByteArray(),     // version-baseband
                    "OKAYno".toByteArray(),          // is-userspace
                    "OKAY1".toByteArray()            // anti
                )
            )
        )
        val info = FastbootProtocol(fake).queryTargetDeviceInfo("USB_TEST")
        assertEquals("sweet", info.product)
        assertEquals("no", info.unlocked)
        assertEquals("a", info.currentSlot)
        assertEquals(0x20000000L, info.maxDownloadSizeBytes)
        assertEquals("UNKNOWN", info.versionBaseband)
        assertEquals("1", info.antiRollbackVersion)
    }

    @Test
    fun downloadStreamChecksDataAckAndChunksPayload() {
        val payload = ByteArray(1500) { (it % 127).toByte() }
        val fake = FakeFastbootTransport(
            ArrayDeque(
                listOf(
                    ("DATA%08x".format(payload.size)).toByteArray(),
                    "OKAY".toByteArray()
                )
            )
        )
        var lastSent = 0L
        val res = FastbootProtocol(fake).downloadStream(
            inputStream = ByteArrayInputStream(payload),
            totalBytes = payload.size.toLong(),
            maxDownloadSize = 4096L,
            chunkSize = 512,
            onProgressBytes = { sent, _ -> lastSent = sent }
        )
        assertTrue(res.succeeded)
        assertEquals(payload.size.toLong(), lastSent)
    }

    @Test
    fun downloadStreamRejectsOversizedImage() {
        val fake = FakeFastbootTransport(ArrayDeque())
        val res = FastbootProtocol(fake).downloadStream(
            inputStream = ByteArrayInputStream(ByteArray(128)),
            totalBytes = 128L,
            maxDownloadSize = 64L
        )
        assertFalse(res.succeeded)
    }

    @Test
    fun commandPolicyAllowsReadOnlyAndBlocksDestructiveCommands() {
        val ok = FastbootCommandPolicy.evaluate("getvar product")
        assertTrue(ok is CommandPolicyDecision.Allowed)
        assertEquals(CommandImpact.READ_ONLY, (ok as CommandPolicyDecision.Allowed).impact)

        val blockedFlash = FastbootCommandPolicy.evaluate("flash boot boot.img")
        assertTrue(blockedFlash is CommandPolicyDecision.Blocked)

        val blockedLock = FastbootCommandPolicy.evaluate("oem lock")
        assertTrue(blockedLock is CommandPolicyDecision.Blocked)

        val blockedErase = FastbootCommandPolicy.evaluate("erase userdata")
        assertTrue(blockedErase is CommandPolicyDecision.Blocked)
    }
}
