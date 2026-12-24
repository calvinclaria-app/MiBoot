package com.example

import com.example.adb.AdbClient
import com.example.adb.AdbCommandDecision
import com.example.adb.AdbCommandPolicy
import com.example.adb.AdbConnectionState
import com.example.adb.AdbMessage
import com.example.adb.AdbPackagePolicy
import com.example.adb.AdbTransport
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets

/**
 * Unit tests using an in-memory simulated ADB transport (simulated = true).
 * Passing these tests does NOT prove physical Xiaomi USB RSA compatibility.
 */
class AdbProtocolAndPolicyTest {

    private class SimulatedAdbTransport(
        private val responder: (AdbMessage) -> List<AdbMessage>
    ) : AdbTransport {
        override var isOpen: Boolean = true
        override val description: String = "simulated://adb-test"
        private val inbox = ArrayDeque<AdbMessage>()
        val sentMessages = mutableListOf<AdbMessage>()

        override fun writeMessage(message: AdbMessage, timeoutMs: Int) {
            sentMessages.add(message)
            responder(message).forEach { inbox.addLast(it) }
        }

        override fun readMessage(timeoutMs: Int): AdbMessage {
            check(inbox.isNotEmpty()) { "Simulated ADB transport inbox is empty" }
            return inbox.removeFirst()
        }

        override fun close() {
            isOpen = false
        }
    }

    @Test
    fun adbMessageHeaderEncodeDecodeAndChecksum() {
        val payload = "host::features=shell_v2\u0000".toByteArray(StandardCharsets.UTF_8)
        val msg = AdbMessage(AdbMessage.A_CNXN, AdbMessage.PROTOCOL_VERSION, AdbMessage.MAX_DATA_BYTES, payload)

        val header = msg.encodeHeader()
        assertEquals(AdbMessage.HEADER_SIZE_BYTES, header.size)

        val decoded = AdbMessage.decodeHeader(header)
        assertEquals(AdbMessage.A_CNXN, decoded.command)
        assertEquals(AdbMessage.PROTOCOL_VERSION, decoded.arg0)
        assertEquals(AdbMessage.MAX_DATA_BYTES, decoded.arg1)
        assertEquals(payload.size, decoded.dataLength)
        assertTrue(AdbMessage.verifyChecksum(payload, decoded.dataCheck))
        assertFalse(AdbMessage.verifyChecksum(payload, decoded.dataCheck + 1))
    }

    @Test(expected = IllegalArgumentException::class)
    fun adbMessageRejectsCorruptedMagic() {
        val msg = AdbMessage(AdbMessage.A_OPEN, 1, 0, "shell:uname -a".toByteArray(StandardCharsets.UTF_8))
        val header = msg.encodeHeader()
        header[header.lastIndex] = (header[header.lastIndex].toInt() xor 0xFF).toByte()
        AdbMessage.decodeHeader(header)
    }

    @Test
    fun commandPolicyAllowsReadOnlyAndBlocksChainingOrDirectUninstall() {
        assertTrue(AdbCommandPolicy.evaluateShell("getprop ro.product.model") is AdbCommandDecision.AllowedReadOnly)
        assertTrue(AdbCommandPolicy.evaluateShell("pm list packages -3") is AdbCommandDecision.AllowedReadOnly)
        assertTrue(AdbCommandPolicy.evaluateShell("getprop ro.product.model; rm -rf /") is AdbCommandDecision.Blocked)
        assertTrue(AdbCommandPolicy.evaluateShell("pm uninstall --user 0 com.example.app") is AdbCommandDecision.Blocked)
        assertTrue(AdbCommandPolicy.evaluateShell("reboot bootloader") is AdbCommandDecision.Blocked)
    }

    @Test
    fun packagePolicyProtectsCriticalSystemAndAllowsNormalUserApps() {
        assertFalse(AdbPackagePolicy.evaluateAction("com.android.systemui").allowed)
        assertFalse(AdbPackagePolicy.evaluateAction("com.google.android.gms").allowed)
        assertFalse(AdbPackagePolicy.evaluateAction("com.miui.securitycenter").allowed)
        assertFalse(AdbPackagePolicy.evaluateAction("com.miui.home").allowed)
        assertFalse(AdbPackagePolicy.evaluateAction("com.android.providers.telephony").allowed)
        assertTrue(AdbPackagePolicy.evaluateAction("com.example.samplebloat").allowed)
        assertTrue(AdbCommandPolicy.buildSafeUserUninstallCommand("com.example.samplebloat") is AdbCommandDecision.AllowedPackageAction)
        assertTrue(AdbCommandPolicy.buildSafeUserDisableCommand("com.android.settings") is AdbCommandDecision.Blocked)
    }

    @Test
    fun simulatedClientHandshakeAuthAndPackageList() {
        val transport = SimulatedAdbTransport { msg ->
            when (msg.command) {
                AdbMessage.A_CNXN -> listOf(
                    AdbMessage(AdbMessage.A_AUTH, AdbMessage.AUTH_TOKEN, 0, byteArrayOf(1, 2, 3, 4))
                )
                AdbMessage.A_AUTH -> listOf(
                    AdbMessage(AdbMessage.A_CNXN, AdbMessage.PROTOCOL_VERSION, 4096, "device::ro.product.model=Test\u0000".toByteArray(StandardCharsets.UTF_8))
                )
                AdbMessage.A_OPEN -> {
                    val cmd = String(msg.payload, StandardCharsets.UTF_8).trimEnd('\u0000')
                    val body = when (cmd) {
                        "shell:pm list packages -3" -> "package:com.example.userapp\n"
                        "shell:pm list packages -s" -> "package:com.android.settings\n"
                        else -> "obsidian\n"
                    }.toByteArray(StandardCharsets.UTF_8)
                    listOf(
                        AdbMessage(AdbMessage.A_OKAY, 99, msg.arg0),
                        AdbMessage(AdbMessage.A_WRTE, 99, msg.arg0, body),
                        AdbMessage(AdbMessage.A_CLSE, 99, msg.arg0)
                    )
                }
                else -> emptyList()
            }
        }

        val client = AdbClient(
            transport = transport,
            signToken = { token -> Result.success(token.reversedArray()) },
            exportPublicKey = { Result.success("PUBKEY\u0000".toByteArray(StandardCharsets.UTF_8)) }
        )

        val snap = client.connect().copy(simulated = true)
        assertTrue(snap.simulated)
        assertEquals(AdbConnectionState.READY, snap.state)

        val pkgs = client.listPackages().getOrThrow()
        assertEquals(2, pkgs.size)
        assertEquals("com.example.userapp", pkgs[0].packageName)
        assertTrue(pkgs[0].policy.allowed)
        assertEquals("com.android.settings", pkgs[1].packageName)
        assertFalse(pkgs[1].policy.allowed)

        // Confirm token signing path ran with AUTH_SIGNATURE
        val authMsg = transport.sentMessages.first { it.command == AdbMessage.A_AUTH }
        assertEquals(AdbMessage.AUTH_SIGNATURE, authMsg.arg0)
        assertArrayEquals(byteArrayOf(4, 3, 2, 1), authMsg.payload)
    }

    @Test
    fun simulatedClientReportsUnauthorizedAfterPublicKeyFallback() {
        val transport = SimulatedAdbTransport { msg ->
            when (msg.command) {
                AdbMessage.A_CNXN -> listOf(AdbMessage(AdbMessage.A_AUTH, AdbMessage.AUTH_TOKEN, 0, byteArrayOf(9, 8)))
                AdbMessage.A_AUTH -> if (msg.arg0 == AdbMessage.AUTH_SIGNATURE) {
                    listOf(AdbMessage(AdbMessage.A_AUTH, AdbMessage.AUTH_TOKEN, 0, byteArrayOf(9, 8)))
                } else {
                    emptyList()
                }
                else -> emptyList()
            }
        }
        val client = AdbClient(
            transport = transport,
            signToken = { Result.success(byteArrayOf(0)) },
            exportPublicKey = { Result.success("FAKEKEY\u0000".toByteArray(StandardCharsets.UTF_8)) }
        )
        val snap = client.connect().copy(simulated = true)
        assertTrue(snap.simulated)
        assertEquals(AdbConnectionState.UNAUTHORIZED, snap.state)
    }
}
