package com.example.fastboot

import com.example.core.model.ProtocolMode
import com.example.core.model.TargetDeviceInfo
import java.io.InputStream
import java.nio.charset.StandardCharsets

data class FastbootCommandResult(
    val command: String,
    val succeeded: Boolean,
    val payload: String,
    val infoLines: List<String>,
    val errorMessage: String? = null
)

/**
 * Pure Fastboot wire protocol engine running on top of FastbootTransport.
 * IMPORTANT: V1.0 has unit-test coverage with a fake transport, but is NOT yet
 * verified on physical Xiaomi hardware.
 */
class FastbootProtocol(private val transport: FastbootTransport) {

    fun sendCommand(command: String, timeoutMs: Int = FastbootTransport.DEFAULT_TIMEOUT_MS): FastbootCommandResult {
        if (!transport.isOpen) {
            return FastbootCommandResult(
                command = command,
                succeeded = false,
                payload = "",
                infoLines = emptyList(),
                errorMessage = "USB transport kapalı."
            )
        }

        return try {
            val bytes = command.toByteArray(StandardCharsets.UTF_8)
            val writeError = writeFully(bytes, timeoutMs)
            if (writeError != null) {
                return FastbootCommandResult(
                    command = command,
                    succeeded = false,
                    payload = "",
                    infoLines = emptyList(),
                    errorMessage = writeError
                )
            }
            readResponseLoop(command, timeoutMs)
        } catch (e: FastbootTransportException) {
            FastbootCommandResult(
                command = command,
                succeeded = false,
                payload = "",
                infoLines = emptyList(),
                errorMessage = e.message ?: "USB iletişim hatası"
            )
        }
    }

    fun getVar(variable: String): FastbootCommandResult {
        return sendCommand("getvar:$variable")
    }

    fun queryTargetDeviceInfo(usbSummaryLabel: String): TargetDeviceInfo {
        val rawVars = linkedMapOf<String, String>()

        fun readVar(key: String): String {
            val res = getVar(key)
            val value = if (res.succeeded && res.payload.isNotBlank()) res.payload.trim() else "UNKNOWN"
            rawVars[key] = value
            return value
        }

        val product = readVar("product")
        val unlocked = readVar("unlocked")
        val slot = readVar("current-slot")
        val maxDlRaw = readVar("max-download-size")
        val bootloaderVer = readVar("version-bootloader")
        val basebandVer = readVar("version-baseband")
        val isUserspace = readVar("is-userspace")
        val anti = readVar("anti")

        val mode = when {
            isUserspace.equals("yes", ignoreCase = true) || isUserspace.equals("true", ignoreCase = true) ->
                ProtocolMode.FASTBOOTD
            isUserspace.equals("no", ignoreCase = true) || isUserspace.equals("false", ignoreCase = true) ->
                ProtocolMode.FASTBOOT_BOOTLOADER
            product != "UNKNOWN" || bootloaderVer != "UNKNOWN" ->
                ProtocolMode.FASTBOOT_BOOTLOADER
            else ->
                ProtocolMode.UNKNOWN_USB
        }

        return TargetDeviceInfo(
            manufacturer = if (product != "UNKNOWN") "Xiaomi / Fastboot (sorgulanan)" else "UNKNOWN",
            product = product,
            versionBootloader = bootloaderVer,
            versionBaseband = basebandVer,
            unlocked = unlocked,
            currentSlot = slot,
            maxDownloadSizeBytes = FastbootResponseParser.parseMaxDownloadSize(maxDlRaw),
            maxDownloadSizeRaw = maxDlRaw,
            isUserspaceFastbootd = isUserspace,
            antiRollbackVersion = anti,
            protocolMode = mode,
            usbInfo = usbSummaryLabel,
            lastQueriedAtMillis = System.currentTimeMillis(),
            rawGetVarMap = rawVars
        )
    }

    /**
     * Streams a partition image from InputStream using fixed chunks so large images
     * never load completely into memory. Checks bootloader's DATA size acknowledgement.
     */
    fun downloadStream(
        inputStream: InputStream,
        totalBytes: Long,
        maxDownloadSize: Long?,
        chunkSize: Int = DEFAULT_CHUNK_BYTES,
        isCancelled: () -> Boolean = { false },
        onProgressBytes: (sentBytes: Long, totalBytes: Long) -> Unit = { _, _ -> }
    ): FastbootCommandResult {
        if (totalBytes <= 0L) {
            return FastbootCommandResult("download", false, "", emptyList(), "Geçersiz dosya boyutu: $totalBytes bayt.")
        }
        if (maxDownloadSize != null && totalBytes > maxDownloadSize) {
            return FastbootCommandResult(
                "download",
                false,
                "",
                emptyList(),
                "İmaj boyutu ($totalBytes B) cihaz max-download-size sınırını ($maxDownloadSize B) aşıyor."
            )
        }

        val cmd = "download:%08x".format(totalBytes)
        return try {
            val cmdBytes = cmd.toByteArray(StandardCharsets.UTF_8)
            val cmdWriteErr = writeFully(cmdBytes, FastbootTransport.DEFAULT_TIMEOUT_MS)
            if (cmdWriteErr != null) {
                return FastbootCommandResult(cmd, false, "", emptyList(), cmdWriteErr)
            }

            val buf = ByteArray(256)
            val readLen = transport.read(buf)
            if (readLen <= 0) {
                return FastbootCommandResult(cmd, false, "", emptyList(), "Cihaz download komutu için boş yanıt döndürdü.")
            }
            val packet = FastbootResponseParser.parsePacket(buf, readLen)
            if (packet !is FastbootPacket.Data) {
                return when (packet) {
                    is FastbootPacket.Fail -> FastbootCommandResult(cmd, false, "", emptyList(), packet.reason)
                    else -> FastbootCommandResult(cmd, false, "", emptyList(), "Beklenmeyen download yanıtı: $packet")
                }
            }

            if (packet.expectedBytes != totalBytes) {
                return FastbootCommandResult(
                    cmd,
                    false,
                    "",
                    emptyList(),
                    "Cihaz farklı veri boyutu bildirdi (beklenen=${packet.expectedBytes}, dosya=$totalBytes)."
                )
            }

            val transferBuf = ByteArray(chunkSize.coerceAtLeast(512))
            var sent = 0L
            while (sent < totalBytes) {
                if (isCancelled()) {
                    return FastbootCommandResult(cmd, false, "", emptyList(), "Aktarım kullanıcı tarafından iptal edildi.")
                }
                val toRead = minOf(transferBuf.size.toLong(), totalBytes - sent).toInt()
                val n = inputStream.read(transferBuf, 0, toRead)
                if (n <= 0) {
                    return FastbootCommandResult(cmd, false, "", emptyList(), "Dosya akışı beklenenden erken bitti ($sent/$totalBytes).")
                }
                var writtenOffset = 0
                while (writtenOffset < n) {
                    val w = transport.write(transferBuf, writtenOffset, n - writtenOffset)
                    if (w <= 0) {
                        return FastbootCommandResult(cmd, false, "", emptyList(), "USB yazma sıfır bayt döndürdü.")
                    }
                    writtenOffset += w
                }
                sent += n
                onProgressBytes(sent, totalBytes)
            }

            readResponseLoop(cmd, DOWNLOAD_FINISH_TIMEOUT_MS)
        } catch (e: FastbootTransportException) {
            FastbootCommandResult(cmd, false, "", emptyList(), e.message ?: "Download sırasında USB bağlantısı koptu.")
        }
    }

    private fun writeFully(data: ByteArray, timeoutMs: Int): String? {
        var offset = 0
        while (offset < data.size) {
            val w = transport.write(data, offset, data.size - offset, timeoutMs)
            if (w <= 0) {
                return "USB yazma sıfır bayt döndürdü ($offset/${data.size} bayt gönderildi)."
            }
            offset += w
        }
        return null
    }

    private fun readResponseLoop(command: String, timeoutMs: Int): FastbootCommandResult {
        val infoLines = mutableListOf<String>()
        val readBuffer = ByteArray(MAX_RESPONSE_BYTES)

        for (attempt in 0 until MAX_RESPONSE_PACKETS) {
            val len = transport.read(readBuffer, timeoutMs)
            if (len <= 0) {
                return FastbootCommandResult(command, false, "", infoLines, "Cihaz boş yanıt döndürdü.")
            }
            when (val packet = FastbootResponseParser.parsePacket(readBuffer, len)) {
                is FastbootPacket.Okay -> return FastbootCommandResult(
                    command = command,
                    succeeded = true,
                    payload = packet.payload,
                    infoLines = infoLines
                )
                is FastbootPacket.Fail -> return FastbootCommandResult(
                    command = command,
                    succeeded = false,
                    payload = "",
                    infoLines = infoLines,
                    errorMessage = packet.reason
                )
                is FastbootPacket.Info -> infoLines.add(packet.message)
                is FastbootPacket.Text -> infoLines.add(packet.message)
                is FastbootPacket.Data -> return FastbootCommandResult(
                    command = command,
                    succeeded = true,
                    payload = "DATA:${packet.rawHex}",
                    infoLines = infoLines
                )
                is FastbootPacket.Unknown -> return FastbootCommandResult(
                    command = command,
                    succeeded = false,
                    payload = packet.raw,
                    infoLines = infoLines,
                    errorMessage = "Ayrıştırılamayan yanıt: ${packet.raw}"
                )
            }
        }

        return FastbootCommandResult(
            command = command,
            succeeded = false,
            payload = "",
            infoLines = infoLines,
            errorMessage = "Cihaz çok fazla INFO paketi gönderdi; yanıt sonlanmadı."
        )
    }

    companion object {
        const val MAX_RESPONSE_BYTES = 1024
        const val MAX_RESPONSE_PACKETS = 512
        const val DEFAULT_CHUNK_BYTES = 64 * 1024
        const val DOWNLOAD_FINISH_TIMEOUT_MS = 15_000
    }
}
