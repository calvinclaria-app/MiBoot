package com.example.flash

import java.io.InputStream

enum class FlashFileStatus(val labelTr: String) {
    PENDING("Bekliyor"),
    READING_IMAGE("İmaj okunuyor"),
    DOWNLOADING_TO_RAM("Cihaza RAM aktarımı sürüyor"),
    DOWNLOADED_TO_RAM("Cihaza aktarıldı (henüz yazılmadı)"),
    WRITING_PARTITION("Partition yazılıyor"),
    OKAY("Bootloader OKAY döndürdü"),
    FAILED("Hata"),
    UNKNOWN_INTERRUPTED("Durumu bilinmiyor (kesildi)")
}

enum class FlashSessionPhase(val labelTr: String) {
    IDLE("Hazır / Bekliyor"),
    PRECHECK("Son güvenlik kontrolü"),
    RUNNING("Flash yürütülüyor"),
    CANCELLED("Güvenli sınırda iptal edildi"),
    DISCONNECTED("USB bağlantısı koptu — durduruldu"),
    FAILED("Hata ile durduruldu"),
    COMPLETED("Tüm planlanan bölümler OKAY döndürdü")
}

data class FlashOperation(
    val fileName: String,
    val partition: String,
    val totalBytes: Long,
    val openStream: () -> InputStream
)

data class FlashFileResult(
    val fileName: String,
    val partition: String,
    val totalBytes: Long,
    val transferredBytes: Long = 0L,
    val status: FlashFileStatus = FlashFileStatus.PENDING,
    val transferResult: String = "Bekliyor",
    val writeResponse: String = "Bekliyor",
    val startedAtMillis: Long? = null,
    val finishedAtMillis: Long? = null
)

data class FlashLogLine(
    val timestampMillis: Long = System.currentTimeMillis(),
    val stepName: String,
    val maskedCommand: String,
    val response: String,
    val isError: Boolean = false
)

data class FlashSessionState(
    val phase: FlashSessionPhase = FlashSessionPhase.IDLE,
    val activeOperation: String = "Bekliyor",
    val targetProduct: String = "UNKNOWN",
    val romLabel: String = "ROM seçilmedi",
    val regionLabel: String = "UNKNOWN",
    val fastbootModeLabel: String = "Bağlı Değil",
    val files: List<FlashFileResult> = emptyList(),
    val currentFileIndex: Int = -1,
    val currentTransferredBytes: Long = 0L,
    val currentTotalBytes: Long = 0L,
    val currentSpeedBytesPerSec: Long = 0L,
    val estimatedRemainingSeconds: Long? = null,
    val terminalLogs: List<FlashLogLine> = emptyList(),
    val errorMessage: String? = null,
    val simulatedTransport: Boolean = false
) {
    val progressFraction: Float
        get() = if (currentTotalBytes > 0L) {
            (currentTransferredBytes.toFloat() / currentTotalBytes.toFloat()).coerceIn(0f, 1f)
        } else 0f

    val speedLabel: String
        get() = when {
            phase != FlashSessionPhase.RUNNING || currentSpeedBytesPerSec <= 0L -> "0 KB/s"
            currentSpeedBytesPerSec >= 1024L * 1024L -> "%.2f MB/s".format(currentSpeedBytesPerSec / (1024.0 * 1024.0))
            else -> "%.1f KB/s".format(currentSpeedBytesPerSec / 1024.0)
        }
}

/**
 * Computes real smoothed transfer speed from actual (bytesDelta, elapsedMs) samples.
 * Never fabricates constant or random speeds; returns 0 when idle.
 */
class TransferRateEstimator(private val windowMillis: Long = 2_000L) {
    private data class Sample(val timestampMs: Long, val totalBytes: Long)
    private val samples = ArrayDeque<Sample>()

    fun reset() {
        samples.clear()
    }

    fun record(totalBytesSent: Long, timestampMs: Long): Long {
        samples.addLast(Sample(timestampMs, totalBytesSent))
        while (samples.size > 2 && timestampMs - samples.first().timestampMs > windowMillis) {
            samples.removeFirst()
        }
        if (samples.size < 2) return 0L
        val first = samples.first()
        val last = samples.last()
        val dtMs = last.timestampMs - first.timestampMs
        val dBytes = last.totalBytes - first.totalBytes
        if (dtMs <= 0L || dBytes <= 0L) return 0L
        return (dBytes * 1000L) / dtMs
    }

    fun estimateEtaSeconds(remainingBytes: Long, bytesPerSec: Long): Long? {
        if (remainingBytes <= 0L || bytesPerSec <= 0L) return null
        return remainingBytes / bytesPerSec
    }
}
