package com.example.adb

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Standard Android Debug Bridge (ADB) 24-byte wire protocol message.
 * Reference: platform/packages/modules/adb protocol framing (CNXN, AUTH, OPEN, OKAY, WRTE, CLSE, STLS).
 */
data class AdbMessage(
    val command: Int,
    val arg0: Int,
    val arg1: Int,
    val payload: ByteArray = ByteArray(0)
) {
    val commandName: String
        get() = commandToString(command)

    fun computeChecksum(): Int {
        var sum = 0
        for (b in payload) {
            sum += (b.toInt() and 0xFF)
        }
        return sum
    }

    fun encodeHeader(): ByteArray {
        val buf = ByteBuffer.allocate(HEADER_SIZE_BYTES).order(ByteOrder.LITTLE_ENDIAN)
        buf.putInt(command)
        buf.putInt(arg0)
        buf.putInt(arg1)
        buf.putInt(payload.size)
        buf.putInt(computeChecksum())
        buf.putInt(command xor -0x1)
        return buf.array()
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AdbMessage) return false
        return command == other.command &&
            arg0 == other.arg0 &&
            arg1 == other.arg1 &&
            payload.contentEquals(other.payload)
    }

    override fun hashCode(): Int {
        var result = command
        result = 31 * result + arg0
        result = 31 * result + arg1
        result = 31 * result + payload.contentHashCode()
        return result
    }

    companion object {
        const val HEADER_SIZE_BYTES = 24
        const val PROTOCOL_VERSION = 0x01000001
        const val MAX_DATA_BYTES = 1024 * 1024 // 1 MiB safe framing limit

        val A_SYNC = stringToCommand("SYNC")
        val A_CNXN = stringToCommand("CNXN")
        val A_AUTH = stringToCommand("AUTH")
        val A_OPEN = stringToCommand("OPEN")
        val A_OKAY = stringToCommand("OKAY")
        val A_CLSE = stringToCommand("CLSE")
        val A_WRTE = stringToCommand("WRTE")
        val A_STLS = stringToCommand("STLS")

        const val AUTH_TOKEN = 1
        const val AUTH_SIGNATURE = 2
        const val AUTH_RSAPUBLICKEY = 3

        fun stringToCommand(cmd: String): Int {
            require(cmd.length == 4) { "ADB command must be 4 ASCII chars: $cmd" }
            return (cmd[0].code and 0xFF) or
                ((cmd[1].code and 0xFF) shl 8) or
                ((cmd[2].code and 0xFF) shl 16) or
                ((cmd[3].code and 0xFF) shl 24)
        }

        fun commandToString(cmd: Int): String {
            val chars = charArrayOf(
                (cmd and 0xFF).toChar(),
                ((cmd ushr 8) and 0xFF).toChar(),
                ((cmd ushr 16) and 0xFF).toChar(),
                ((cmd ushr 24) and 0xFF).toChar()
            )
            return String(chars)
        }

        fun decodeHeader(headerBytes: ByteArray): DecodedHeader {
            require(headerBytes.size == HEADER_SIZE_BYTES) {
                "Geçersiz ADB başlık boyutu: ${headerBytes.size}"
            }
            val buf = ByteBuffer.wrap(headerBytes).order(ByteOrder.LITTLE_ENDIAN)
            val command = buf.int
            val arg0 = buf.int
            val arg1 = buf.int
            val dataLength = buf.int
            val dataCheck = buf.int
            val magic = buf.int
            require(magic == (command xor -0x1)) {
                "ADB magic doğrulaması başarısız (command=0x%08X, magic=0x%08X)".format(command, magic)
            }
            require(dataLength in 0..MAX_DATA_BYTES) {
                "Geçersiz ADB payload boyutu: $dataLength"
            }
            return DecodedHeader(command, arg0, arg1, dataLength, dataCheck)
        }

        fun verifyChecksum(payload: ByteArray, expectedCheck: Int): Boolean {
            var sum = 0
            for (b in payload) {
                sum += (b.toInt() and 0xFF)
            }
            return sum == expectedCheck
        }
    }

    data class DecodedHeader(
        val command: Int,
        val arg0: Int,
        val arg1: Int,
        val dataLength: Int,
        val dataCheck: Int
    )
}
