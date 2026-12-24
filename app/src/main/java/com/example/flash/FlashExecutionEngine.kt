package com.example.flash

import com.example.core.model.FlashPlan
import com.example.core.model.SafetyGate
import com.example.core.security.SensitiveDataRedactor
import com.example.fastboot.FastbootProtocol

/**
 * Real Fastboot flash execution engine.
 * Strict guarantees:
 * - Re-checks all mandatory safety gates before sending ANY command.
 * - Requires actual bootloader DATA acknowledgement before transferring bytes.
 * - Never marks a partition OKAY until the write command returns OKAY (RAM download != write).
 * - Blocks duplicate partition writes, critical/unknown partitions, lock commands, and erase.
 * - Halts immediately on disconnect; never auto-retries interrupted flashes.
 */
class FlashExecutionEngine(
    private val protocol: FastbootProtocol,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val isSimulatedTransport: Boolean = false
) {
    private val rateEstimator = TransferRateEstimator()

    fun execute(
        plan: FlashPlan,
        gates: List<SafetyGate>,
        operations: List<FlashOperation>,
        expectedProduct: String,
        isCancelledAtBoundary: () -> Boolean = { false },
        onStateUpdate: (FlashSessionState) -> Unit
    ): FlashSessionState {
        rateEstimator.reset()
        val logs = mutableListOf<FlashLogLine>()
        val fileResults = operations.map {
            FlashFileResult(fileName = it.fileName, partition = it.partition, totalBytes = it.totalBytes)
        }.toMutableList()

        fun emit(
            phase: FlashSessionPhase,
            activeOp: String,
            idx: Int = -1,
            sentBytes: Long = 0L,
            totalBytes: Long = 0L,
            speedBps: Long = 0L,
            etaSec: Long? = null,
            error: String? = null
        ): FlashSessionState {
            val state = FlashSessionState(
                phase = phase,
                activeOperation = activeOp,
                targetProduct = expectedProduct,
                romLabel = plan.romLabel,
                regionLabel = plan.regionLabel,
                fastbootModeLabel = if (isSimulatedTransport) "Simüle Transport (Unit Test)" else "Fastboot (Gerçek USB)",
                files = fileResults.toList(),
                currentFileIndex = idx,
                currentTransferredBytes = sentBytes,
                currentTotalBytes = totalBytes,
                currentSpeedBytesPerSec = speedBps,
                estimatedRemainingSeconds = etaSec,
                terminalLogs = logs.toList(),
                errorMessage = error,
                simulatedTransport = isSimulatedTransport
            )
            onStateUpdate(state)
            return state
        }

        fun log(step: String, cmd: String, response: String, isError: Boolean = false) {
            logs.add(
                FlashLogLine(
                    timestampMillis = clockMs(),
                    stepName = step,
                    maskedCommand = SensitiveDataRedactor.redact(cmd),
                    response = SensitiveDataRedactor.redact(response),
                    isError = isError
                )
            )
        }

        emit(FlashSessionPhase.PRECHECK, "Güvenlik kapıları yeniden doğrulanıyor")

        if (!FlashSafetyEngine.canExecute(gates)) {
            val failed = gates.firstOrNull { it.status != com.example.core.model.CheckStatus.PASS }
            val msg = "Güvenlik kapısı geçilmedi (#${failed?.index}: ${failed?.title ?: "bilinmiyor"})."
            log("Precheck", "gate-check", msg, isError = true)
            return emit(FlashSessionPhase.FAILED, "Bloke edildi", error = msg)
        }

        if (operations.isEmpty()) {
            val msg = "Yürütülecek doğrulanmış bölüm işlemi bulunmuyor."
            log("Precheck", "plan-check", msg, isError = true)
            return emit(FlashSessionPhase.FAILED, "Bloke edildi", error = msg)
        }

        // Prevent duplicate writes to the same partition & block unsafe/critical partitions
        val seenPartitions = mutableSetOf<String>()
        for (op in operations) {
            val p = op.partition.trim().lowercase()
            if (p.contains("lock") || p !in FlashSafetyEngine.ALLOWED_FLASH_PARTITIONS || p in FlashSafetyEngine.CRITICAL_PROTECTED_PARTITIONS) {
                val msg = "Güvenlik engeli: '${op.partition}' izinli bölüm listesinde değil veya korumalı."
                log("Precheck", "partition-policy:$p", msg, isError = true)
                return emit(FlashSessionPhase.FAILED, "Bloke edildi", error = msg)
            }
            if (!seenPartitions.add(p)) {
                val msg = "Yinelenen bölüm yazma engellendi: '${op.partition}'."
                log("Precheck", "dup-check:$p", msg, isError = true)
                return emit(FlashSessionPhase.FAILED, "Bloke edildi", error = msg)
            }
        }

        // Final live getvar:product & max-download-size verification
        val productRes = protocol.getVar("product")
        if (!productRes.succeeded || productRes.payload.trim().lowercase() != expectedProduct.trim().lowercase()) {
            val msg = "Son Fastboot getvar:product doğrulaması başarısız (beklenen=$expectedProduct, alınan=${productRes.payload.ifBlank { productRes.errorMessage ?: "UNKNOWN" }})."
            log("VerifyTarget", "getvar:product", msg, isError = true)
            return emit(FlashSessionPhase.FAILED, "Hedef doğrulama hatası", error = msg)
        }
        log("VerifyTarget", "getvar:product", "OKAY: ${productRes.payload}")

        val maxDlRes = protocol.getVar("max-download-size")
        val maxDownloadSize = if (maxDlRes.succeeded) {
            com.example.fastboot.FastbootResponseParser.parseMaxDownloadSize(maxDlRes.payload)
        } else {
            null
        }
        log("VerifyTarget", "getvar:max-download-size", if (maxDlRes.succeeded) "OKAY: ${maxDlRes.payload}" else "UNKNOWN")

        for (index in operations.indices) {
            if (isCancelledAtBoundary()) {
                log("Cancel", "boundary-cancel", "Güvenli komut sınırında iptal edildi.")
                return emit(FlashSessionPhase.CANCELLED, "İptal edildi", idx = index)
            }

            val op = operations[index]
            val startMs = clockMs()
            rateEstimator.reset()
            fileResults[index] = fileResults[index].copy(
                status = FlashFileStatus.READING_IMAGE,
                startedAtMillis = startMs,
                transferResult = "İmaj akışı açılıyor..."
            )
            emit(FlashSessionPhase.RUNNING, "${op.partition}: imaj okunuyor", idx = index, totalBytes = op.totalBytes)

            val downloadRes = try {
                op.openStream().use { stream ->
                    fileResults[index] = fileResults[index].copy(
                        status = FlashFileStatus.DOWNLOADING_TO_RAM,
                        transferResult = "RAM aktarımı sürüyor"
                    )
                    protocol.downloadStream(
                        inputStream = stream,
                        totalBytes = op.totalBytes,
                        maxDownloadSize = maxDownloadSize,
                        isCancelled = isCancelledAtBoundary,
                        onProgressBytes = { sent, total ->
                            val speed = rateEstimator.record(sent, clockMs())
                            val eta = rateEstimator.estimateEtaSeconds(total - sent, speed)
                            fileResults[index] = fileResults[index].copy(transferredBytes = sent)
                            emit(
                                phase = FlashSessionPhase.RUNNING,
                                activeOp = "${op.partition}: cihaza aktarılıyor",
                                idx = index,
                                sentBytes = sent,
                                totalBytes = total,
                                speedBps = speed,
                                etaSec = eta
                            )
                        }
                    )
                }
            } catch (e: Exception) {
                fileResults[index] = fileResults[index].copy(
                    status = FlashFileStatus.FAILED,
                    transferResult = "İmaj okuma hatası",
                    writeResponse = e.message ?: "Stream hatası",
                    finishedAtMillis = clockMs()
                )
                log("Download", "download:${op.fileName}", e.message ?: "Stream error", isError = true)
                return emit(FlashSessionPhase.FAILED, "${op.partition} hatası", idx = index, error = e.message)
            }

            if (!downloadRes.succeeded) {
                val disconnected = downloadRes.errorMessage?.contains("kop", ignoreCase = true) == true ||
                    downloadRes.errorMessage?.contains("kapalı", ignoreCase = true) == true
                fileResults[index] = fileResults[index].copy(
                    status = if (disconnected) FlashFileStatus.UNKNOWN_INTERRUPTED else FlashFileStatus.FAILED,
                    transferResult = "Başarısız",
                    writeResponse = downloadRes.errorMessage ?: "Download reddedildi",
                    finishedAtMillis = clockMs()
                )
                log("Download", "download:${op.totalBytes}", downloadRes.errorMessage ?: "FAIL", isError = true)
                return emit(
                    phase = if (disconnected) FlashSessionPhase.DISCONNECTED else FlashSessionPhase.FAILED,
                    activeOp = "${op.partition} aktarımı durdu",
                    idx = index,
                    error = downloadRes.errorMessage
                )
            }

            // Stage 1 complete: transferred to target RAM ONLY — NOT yet written to partition!
            fileResults[index] = fileResults[index].copy(
                transferredBytes = op.totalBytes,
                status = FlashFileStatus.DOWNLOADED_TO_RAM,
                transferResult = "RAM'e aktarıldı (OKAY)"
            )
            log("Download", "download:${op.fileName}", "OKAY (RAM aktarımı tamamlandı; bölüm henüz yazılmadı)")
            emit(
                phase = FlashSessionPhase.RUNNING,
                activeOp = "${op.partition}: RAM'e aktarıldı (henüz yazılmadı)",
                idx = index,
                sentBytes = op.totalBytes,
                totalBytes = op.totalBytes,
                speedBps = 0L
            )

            // Stage 2: actual partition write command
            fileResults[index] = fileResults[index].copy(
                status = FlashFileStatus.WRITING_PARTITION,
                writeResponse = "Yazılıyor..."
            )
            emit(
                phase = FlashSessionPhase.RUNNING,
                activeOp = "${op.partition}: partition yazılıyor",
                idx = index,
                sentBytes = op.totalBytes,
                totalBytes = op.totalBytes,
                speedBps = 0L
            )

            val flashCmd = "flash:${op.partition}"
            val flashRes = protocol.sendCommand(flashCmd)
            val endMs = clockMs()
            if (!flashRes.succeeded) {
                val disconnected = flashRes.errorMessage?.contains("kop", ignoreCase = true) == true ||
                    flashRes.errorMessage?.contains("kapalı", ignoreCase = true) == true
                fileResults[index] = fileResults[index].copy(
                    status = if (disconnected) FlashFileStatus.UNKNOWN_INTERRUPTED else FlashFileStatus.FAILED,
                    writeResponse = flashRes.errorMessage ?: "Bootloader FAIL döndürdü",
                    finishedAtMillis = endMs
                )
                log("Flash", flashCmd, flashRes.errorMessage ?: "FAIL", isError = true)
                return emit(
                    phase = if (disconnected) FlashSessionPhase.DISCONNECTED else FlashSessionPhase.FAILED,
                    activeOp = "${op.partition} yazma hatası",
                    idx = index,
                    error = flashRes.errorMessage
                )
            }

            fileResults[index] = fileResults[index].copy(
                status = FlashFileStatus.OKAY,
                writeResponse = "OKAY: ${flashRes.payload}".trimEnd(':', ' '),
                finishedAtMillis = endMs
            )
            log("Flash", flashCmd, "OKAY: ${flashRes.payload}")
        }

        return emit(
            phase = FlashSessionPhase.COMPLETED,
            activeOp = "Tamamlandı (${fileResults.size}/${fileResults.size} OKAY)",
            idx = fileResults.lastIndex
        )
    }
}
