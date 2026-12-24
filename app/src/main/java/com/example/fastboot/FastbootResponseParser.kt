package com.example.fastboot

import java.nio.charset.StandardCharsets

sealed interface FastbootPacket {
    data class Okay(val payload: String) : FastbootPacket
    data class Fail(val reason: String) : FastbootPacket
    data class Data(val expectedBytes: Long, val rawHex: String) : FastbootPacket
    data class Info(val message: String) : FastbootPacket
    data class Text(val message: String) : FastbootPacket
    data class Unknown(val raw: String) : FastbootPacket
}

/**
 * Parses standard Fastboot wire responses (OKAY, FAIL, DATA, INFO, TEXT).
 */
object FastbootResponseParser {

    fun parsePacket(bytes: ByteArray, length: Int = bytes.size): FastbootPacket {
        if (length <= 0) return FastbootPacket.Unknown("")
        val safeLen = length.coerceAtMost(bytes.size)
        val raw = String(bytes, 0, safeLen, StandardCharsets.UTF_8).trimEnd('\u0000')
        if (raw.length < 4) return FastbootPacket.Unknown(raw)

        val prefix = raw.substring(0, 4)
        val body = raw.substring(4)

        return when (prefix) {
            "OKAY" -> FastbootPacket.Okay(body)
            "FAIL" -> FastbootPacket.Fail(body.ifBlank { "Bilinmeyen Fastboot hatası" })
            "INFO" -> FastbootPacket.Info(body)
            "TEXT" -> FastbootPacket.Text(body)
            "DATA" -> {
                val hex = body.trim().take(8)
                val expected = hex.toLongOrNull(16)
                if (expected != null && expected >= 0L) {
                    FastbootPacket.Data(expectedBytes = expected, rawHex = hex)
                } else {
                    FastbootPacket.Unknown(raw)
                }
            }
            else -> FastbootPacket.Unknown(raw)
        }
    }

    /**
     * Parses `max-download-size` returned as hex (e.g., "0x20000000" or "20000000") or decimal bytes.
     */
    fun parseMaxDownloadSize(rawValue: String): Long? {
        val cleaned = rawValue.trim()
        if (cleaned.isEmpty()) return null
        return if (cleaned.startsWith("0x", ignoreCase = true)) {
            cleaned.substring(2).toLongOrNull(16)
        } else {
            cleaned.toLongOrNull(16)?.takeIf { cleaned.any { ch -> ch in 'a'..'f' || ch in 'A'..'F' } }
                ?: cleaned.toLongOrNull(10)
        }
    }

    /**
     * Parses `getvar:all` INFO lines formatted like "product: sweet" or "(bootloader) version: 0.5".
     */
    fun parseGetVarInfoLine(line: String): Pair<String, String>? {
        val normalized = line.removePrefix("(bootloader)").trim()
        val colonIdx = normalized.indexOf(':')
        if (colonIdx <= 0) return null
        val key = normalized.substring(0, colonIdx).trim().lowercase()
        val value = normalized.substring(colonIdx + 1).trim()
        if (key.isEmpty()) return null
        return key to value
    }
}
