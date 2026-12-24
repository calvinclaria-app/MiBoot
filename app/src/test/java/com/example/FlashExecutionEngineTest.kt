package com.example

import com.example.core.model.CheckStatus
import com.example.core.model.FlashOption
import com.example.core.model.FlashPlan
import com.example.core.model.SafetyGate
import com.example.fastboot.FastbootProtocol
import com.example.fastboot.FastbootTransport
import com.example.fastboot.FastbootTransportException
import com.example.flash.FlashExecutionEngine
import com.example.flash.FlashFileStatus
import com.example.flash.FlashOperation
import com.example.flash.FlashSessionPhase
import com.example.flash.FlashSessionState
import com.example.flash.TransferRateEstimator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets

class FlashExecutionEngineTest {

    private class FakeFlashTransport(
        private val responder: (command: String) -> List<String>,
        private val disconnectOnWritePrefix: String? = null
    ) : FastbootTransport {
        override var isOpen: Boolean = true
        override val description: String = "fake-transport"
        val commands = mutableListOf<String>()
        private val queue = ArrayDeque<ByteArray>()

        override fun write(data: ByteArray, offset: Int, length: Int, timeoutMs: Int): Int {
            val slice = data.copyOfRange(offset, offset + length)
            val text = String(slice, StandardCharsets.US_ASCII)
            if (disconnectOnWritePrefix != null && text.startsWith(disconnectOnWritePrefix)) {
                isOpen = false
                throw FastbootTransportException("USB bağlantısı koptu", isDisconnected = true)
            }
            if (text.startsWith("getvar:") || text.startsWith("download:") || text.startsWith("flash:")) {
                commands.add(text)
                responder(text).forEach { queue.addLast(it.toByteArray(StandardCharsets.US_ASCII)) }
            }
            return length
        }

        override fun read(buffer: ByteArray, timeoutMs: Int): Int {
            if (queue.isEmpty()) {
                throw FastbootTransportException("Beklenen yanıt yok")
            }
            val next = queue.removeFirst()
            val count = minOf(next.size, buffer.size)
            System.arraycopy(next, 0, buffer, 0, count)
            return count
        }

        override fun close() {
            isOpen = false
        }
    }

    private fun passingGates(count: Int = 23): List<SafetyGate> =
        (1..count).map { SafetyGate(it, "Gate $it", CheckStatus.PASS, "ok") }

    private fun samplePlan(allowed: Boolean = true) = FlashPlan(
        option = FlashOption.SAVE_USER_DATA,
        targetProduct = "sweet",
        romLabel = "sweet_images.tgz",
        regionLabel = "Global",
        steps = emptyList(),
        affectedPartitions = listOf("boot"),
        wipesData = false,
        knownRisks = emptyList(),
        isAllowedToExecute = allowed,
        blockReason = if (allowed) null else "blocked"
    )

    private fun bootOp(partition: String = "boot", bytes: ByteArray = ByteArray(16) { 0x11 }) = FlashOperation(
        fileName = "boot.img",
        partition = partition,
        totalBytes = bytes.size.toLong(),
        openStream = { ByteArrayInputStream(bytes) }
    )

    @Test
    fun gateFailureBlocksBeforeSendingAnyCommand() {
        val transport = FakeFlashTransport({ listOf("OKAYsweet") })
        val gates = passingGates().toMutableList().apply {
            this[18] = SafetyGate(19, "Target Battery", CheckStatus.WARNING, "unknown")
        }
        val engine = FlashExecutionEngine(FastbootProtocol(transport), isSimulatedTransport = true)
        val result = engine.execute(samplePlan(), gates, listOf(bootOp()), "sweet") {}
        assertEquals(FlashSessionPhase.FAILED, result.phase)
        assertTrue(transport.commands.isEmpty())
    }

    @Test
    fun blocksDuplicateAndCriticalPartitions() {
        val transport = FakeFlashTransport({ listOf("OKAYsweet") })
        val engine = FlashExecutionEngine(FastbootProtocol(transport), isSimulatedTransport = true)

        val dupResult = engine.execute(samplePlan(), passingGates(), listOf(bootOp("boot"), bootOp("boot")), "sweet") {}
        assertEquals(FlashSessionPhase.FAILED, dupResult.phase)
        assertTrue(transport.commands.isEmpty())

        for (critical in listOf("userdata", "persist", "vbmeta")) {
            val critResult = engine.execute(samplePlan(), passingGates(), listOf(bootOp(critical)), "sweet") {}
            assertEquals(FlashSessionPhase.FAILED, critResult.phase)
            assertTrue(transport.commands.isEmpty())
        }
    }

    @Test
    fun dataMismatchAbortsBeforeWriteCommand() {
        val transport = FakeFlashTransport({ cmd ->
            when {
                cmd == "getvar:product" -> listOf("OKAYsweet")
                cmd == "getvar:max-download-size" -> listOf("OKAY0x20000000")
                cmd.startsWith("download:") -> listOf("DATA00000008") // expects 16 bytes
                else -> listOf("OKAY")
            }
        })
        val engine = FlashExecutionEngine(FastbootProtocol(transport), isSimulatedTransport = true)
        val result = engine.execute(samplePlan(), passingGates(), listOf(bootOp()), "sweet") {}
        assertEquals(FlashSessionPhase.FAILED, result.phase)
        assertFalse(transport.commands.any { it.startsWith("flash:") })
    }

    @Test
    fun separatesRamTransferFromBootloaderOkayWrite() {
        val seenStatuses = mutableListOf<FlashFileStatus>()
        val transport = FakeFlashTransport({ cmd ->
            when {
                cmd == "getvar:product" -> listOf("OKAYsweet")
                cmd == "getvar:max-download-size" -> listOf("OKAY0x20000000")
                cmd.startsWith("download:") -> listOf("DATA00000010", "OKAY")
                cmd == "flash:boot" -> listOf("OKAY")
                else -> listOf("FAILunknown")
            }
        })
        var now = 1_000L
        val engine = FlashExecutionEngine(
            protocol = FastbootProtocol(transport),
            clockMs = { now += 200L; now },
            isSimulatedTransport = true
        )
        val finalState = engine.execute(samplePlan(), passingGates(), listOf(bootOp()), "sweet") { st ->
            st.files.firstOrNull()?.status?.let { seenStatuses.add(it) }
        }
        assertEquals(FlashSessionPhase.COMPLETED, finalState.phase)
        assertTrue(seenStatuses.contains(FlashFileStatus.DOWNLOADED_TO_RAM))
        assertTrue(seenStatuses.contains(FlashFileStatus.WRITING_PARTITION))
        assertEquals(FlashFileStatus.OKAY, finalState.files.first().status)
    }

    @Test
    fun bootloaderFailAndDisconnectAreReportedHonestly() {
        val failTransport = FakeFlashTransport({ cmd ->
            when {
                cmd == "getvar:product" -> listOf("OKAYsweet")
                cmd == "getvar:max-download-size" -> listOf("OKAY0x20000000")
                cmd.startsWith("download:") -> listOf("DATA00000010", "OKAY")
                cmd == "flash:boot" -> listOf("FAILnot allowed")
                else -> listOf("FAIL")
            }
        })
        val failResult = FlashExecutionEngine(FastbootProtocol(failTransport), isSimulatedTransport = true)
            .execute(samplePlan(), passingGates(), listOf(bootOp()), "sweet") {}
        assertEquals(FlashSessionPhase.FAILED, failResult.phase)
        assertEquals(FlashFileStatus.FAILED, failResult.files.first().status)

        val discTransport = FakeFlashTransport(
            responder = { cmd ->
                when {
                    cmd == "getvar:product" -> listOf("OKAYsweet")
                    cmd == "getvar:max-download-size" -> listOf("OKAY0x20000000")
                    cmd.startsWith("download:") -> listOf("DATA00000010", "OKAY")
                    else -> listOf("OKAY")
                }
            },
            disconnectOnWritePrefix = "flash:"
        )
        val discResult = FlashExecutionEngine(FastbootProtocol(discTransport), isSimulatedTransport = true)
            .execute(samplePlan(), passingGates(), listOf(bootOp()), "sweet") {}
        assertEquals(FlashSessionPhase.DISCONNECTED, discResult.phase)
        assertEquals(FlashFileStatus.UNKNOWN_INTERRUPTED, discResult.files.first().status)
    }

    @Test
    fun boundaryCancelStopsCleanlyBeforeNextOperation() {
        var cancel = false
        val transport = FakeFlashTransport({ cmd ->
            when {
                cmd == "getvar:product" -> listOf("OKAYsweet")
                cmd == "getvar:max-download-size" -> listOf("OKAY0x20000000")
                cmd.startsWith("download:") -> listOf("DATA00000010", "OKAY")
                cmd == "flash:boot" -> {
                    cancel = true
                    listOf("OKAY")
                }
                else -> listOf("OKAY")
            }
        })
        val result = FlashExecutionEngine(FastbootProtocol(transport), isSimulatedTransport = true)
            .execute(
                plan = samplePlan(),
                gates = passingGates(),
                operations = listOf(bootOp("boot"), bootOp("dtbo")),
                expectedProduct = "sweet",
                isCancelledAtBoundary = { cancel }
            ) {}
        assertEquals(FlashSessionPhase.CANCELLED, result.phase)
        assertEquals(FlashFileStatus.OKAY, result.files[0].status)
        assertEquals(FlashFileStatus.PENDING, result.files[1].status)
    }

    @Test
    fun transferRateEstimatorReturnsZeroIdleAndComputesRealDeltaSpeed() {
        val idle = FlashSessionState()
        assertEquals("0 KB/s", idle.speedLabel)

        val est = TransferRateEstimator()
        assertEquals(0L, est.record(0L, 1_000L))
        val speed = est.record(1024L * 1024L, 2_000L) // 1 MB in 1 sec
        assertTrue(speed > 0L)
        assertEquals(1_048_576L, speed)
    }
}
