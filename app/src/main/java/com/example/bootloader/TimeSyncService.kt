package com.example.bootloader

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.TimeZone
import kotlin.math.abs

/**
 * Injectable SNTP client interface so unit tests verify multi-server sync,
 * outlier filtering, timeouts, and monotonic behavior without network calls.
 */
interface NtpClient {
    fun query(host: String, timeoutMs: Int): Result<NtpSample>
}

/**
 * Pure RFC 4330 SNTP UDP port 123 client using built-in java.net APIs.
 * Used strictly for local time display and reminders — never for Xiaomi API requests.
 */
class UdpSntpClient(
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) : NtpClient {

    override fun query(host: String, timeoutMs: Int): Result<NtpSample> = runCatching {
        val requestBytes = ByteArray(NTP_PACKET_SIZE)
        requestBytes[0] = 0x1B // LI = 0, VN = 3, Mode = 3 (client)

        val address = InetAddress.getByName(host)
        DatagramSocket().use { socket ->
            socket.soTimeout = timeoutMs
            val t1 = clockMs()
            writeTimestamp(requestBytes, TRANSMIT_TIME_OFFSET, t1)
            socket.send(DatagramPacket(requestBytes, requestBytes.size, address, NTP_PORT))

            val responseBytes = ByteArray(NTP_PACKET_SIZE)
            val responsePacket = DatagramPacket(responseBytes, responseBytes.size)
            socket.receive(responsePacket)
            val t4 = clockMs()

            parseSntpResponse(
                host = host,
                packet = responseBytes,
                length = responsePacket.length,
                t1Ms = t1,
                t4Ms = t4
            )
        }
    }

    companion object {
        const val NTP_PORT = 123
        const val NTP_PACKET_SIZE = 48
        private const val ORIGIN_TIME_OFFSET = 24
        private const val RECEIVE_TIME_OFFSET = 32
        private const val TRANSMIT_TIME_OFFSET = 40
        private const val OFFSET_1900_TO_1970_SEC = 2_208_988_800L

        internal fun writeTimestamp(buffer: ByteArray, offset: Int, timeMs: Long) {
            var seconds = (timeMs / 1000L) + OFFSET_1900_TO_1970_SEC
            var millis = timeMs % 1000L
            if (millis < 0) {
                seconds -= 1
                millis += 1000L
            }
            buffer[offset] = (seconds shr 24).toByte()
            buffer[offset + 1] = (seconds shr 16).toByte()
            buffer[offset + 2] = (seconds shr 8).toByte()
            buffer[offset + 3] = seconds.toByte()
            val fraction = (millis * 0x100000000L) / 1000L
            buffer[offset + 4] = (fraction shr 24).toByte()
            buffer[offset + 5] = (fraction shr 16).toByte()
            buffer[offset + 6] = (fraction shr 8).toByte()
            buffer[offset + 7] = fraction.toByte()
        }

        internal fun readTimestamp(buffer: ByteArray, offset: Int): Long {
            val s0 = buffer[offset].toLong() and 0xFF
            val s1 = buffer[offset + 1].toLong() and 0xFF
            val s2 = buffer[offset + 2].toLong() and 0xFF
            val s3 = buffer[offset + 3].toLong() and 0xFF
            val f0 = buffer[offset + 4].toLong() and 0xFF
            val f1 = buffer[offset + 5].toLong() and 0xFF
            val f2 = buffer[offset + 6].toLong() and 0xFF
            val f3 = buffer[offset + 7].toLong() and 0xFF

            val seconds = (s0 shl 24) or (s1 shl 16) or (s2 shl 8) or s3
            val fraction = (f0 shl 24) or (f1 shl 16) or (f2 shl 8) or f3
            if (seconds == 0L && fraction == 0L) {
                error("Geçersiz NTP zaman damgası (0).")
            }
            return (seconds - OFFSET_1900_TO_1970_SEC) * 1000L + ((fraction * 1000L) / 0x100000000L)
        }

        fun parseSntpResponse(
            host: String,
            packet: ByteArray,
            length: Int,
            t1Ms: Long,
            t4Ms: Long
        ): NtpSample {
            require(length >= NTP_PACKET_SIZE) { "Eksik NTP paketi ($length bayt)." }
            val leap = (packet[0].toInt() shr 6) and 0x03
            val mode = packet[0].toInt() and 0x07
            val stratum = packet[1].toInt() and 0xFF
            require(leap != 3) { "NTP sunucusu senkronize değil (LI=3)." }
            require(mode == 4 || mode == 5) { "Beklenmeyen NTP modu: $mode" }
            require(stratum in 1..15) { "Geçersiz NTP stratum: $stratum" }

            val t2 = readTimestamp(packet, RECEIVE_TIME_OFFSET)
            val t3 = readTimestamp(packet, TRANSMIT_TIME_OFFSET)
            val roundTrip = (t4Ms - t1Ms) - (t3 - t2)
            require(roundTrip >= 0L && roundTrip <= 5_000L) { "Aşırı NTP gecikmesi: $roundTrip ms" }
            val offset = ((t2 - t1Ms) + (t3 - t4Ms)) / 2L
            return NtpSample(
                serverHost = host,
                offsetMs = offset,
                roundTripMs = roundTrip,
                sampledAtSystemMs = t4Ms
            )
        }
    }
}

/**
 * Multi-server NTP synchronizer with outlier rejection, jitter reporting, and
 * honest confidence grading. Never guarantees Xiaomi server-side request timing.
 */
class TimeSyncService(
    private val client: NtpClient = UdpSntpClient(),
    private val servers: List<String> = DEFAULT_NTP_SERVERS,
    private val wallClockMs: () -> Long = { System.currentTimeMillis() },
    private val elapsedRealtimeMs: () -> Long = { System.nanoTime() / 1_000_000L }
) {
    fun sync(timeoutMs: Int = 2_500): TimeSyncState {
        val rawSamples = mutableListOf<NtpSample>()
        val failed = mutableListOf<String>()

        for (host in servers) {
            client.query(host, timeoutMs)
                .onSuccess { rawSamples.add(it) }
                .onFailure { failed.add("$host (${it.message ?: "hata"})") }
        }

        val syncWall = wallClockMs()
        val syncElapsed = elapsedRealtimeMs()

        if (rawSamples.isEmpty()) {
            return TimeSyncState(
                failedServers = failed,
                confidence = TimeConfidence.UNAVAILABLE,
                statusMessage = "Kesin zaman doğrulanamadı — NTP yanıtı alınamadı, sistem saati gösteriliyor."
            )
        }

        val sortedOffsets = rawSamples.map { it.offsetMs }.sorted()
        val roughMedian = median(sortedOffsets)

        // Outlier rejection only when we have at least 3 samples
        val accepted = mutableListOf<NtpSample>()
        val rejected = mutableListOf<String>()
        if (rawSamples.size >= 3) {
            val deviations = rawSamples.map { abs(it.offsetMs - roughMedian) }.sorted()
            val mad = median(deviations).coerceAtLeast(OUTLIER_MIN_THRESHOLD_MS)
            val limit = (mad * 3L).coerceAtLeast(OUTLIER_ABSOLUTE_FLOOR_MS)
            for (s in rawSamples) {
                if (abs(s.offsetMs - roughMedian) <= limit) {
                    accepted.add(s)
                } else {
                    rejected.add("${s.serverHost} (aykırı: ${s.offsetMs} ms)")
                }
            }
        } else {
            accepted.addAll(rawSamples)
        }

        if (accepted.isEmpty()) {
            accepted.addAll(rawSamples)
            rejected.clear()
        }

        val acceptedOffsets = accepted.map { it.offsetMs }.sorted()
        val finalMedianOffset = median(acceptedOffsets)
        val jitterMs = if (acceptedOffsets.size >= 2) {
            acceptedOffsets.last() - acceptedOffsets.first()
        } else {
            0L
        }

        val confidence = when {
            accepted.size >= 3 && jitterMs <= HIGH_CONFIDENCE_JITTER_MS -> TimeConfidence.VERIFIED
            accepted.size >= 2 && jitterMs <= PARTIAL_CONFIDENCE_JITTER_MS -> TimeConfidence.PARTIAL
            accepted.size >= 1 -> TimeConfidence.PARTIAL
            else -> TimeConfidence.UNAVAILABLE
        }

        val statusMessage = when {
            accepted.size < 3 ->
                "Kesin zaman doğrulanamadı (${accepted.size} kaynak yanıtladı) — kısmi tahmin gösteriliyor."
            jitterMs > HIGH_CONFIDENCE_JITTER_MS ->
                "Zaman belirsizliği yüksek (sapma: $jitterMs ms) — yalnızca yaklaşık gösterim."
            else ->
                "${accepted.size} bağımsız NTP kaynağından medyan saat farkı hesaplandı (sunucuya kesin ulaşım garantisi yoktur)."
        }

        return TimeSyncState(
            offsetMs = finalMedianOffset,
            jitterMs = jitterMs,
            acceptedSamples = accepted,
            rejectedSamples = rejected,
            failedServers = failed,
            confidence = confidence,
            lastSyncWallClockMs = syncWall,
            elapsedRealtimeAtSyncMs = syncElapsed,
            statusMessage = statusMessage
        )
    }

    companion object {
        val DEFAULT_NTP_SERVERS = listOf(
            "pool.ntp.org",
            "time.google.com",
            "time.cloudflare.com"
        )
        const val HIGH_CONFIDENCE_JITTER_MS = 150L
        const val PARTIAL_CONFIDENCE_JITTER_MS = 500L
        private const val OUTLIER_MIN_THRESHOLD_MS = 100L
        private const val OUTLIER_ABSOLUTE_FLOOR_MS = 350L

        fun chinaTimeZone(): TimeZone = TimeZone.getTimeZone(BootloaderPolicyLinks.CHINA_STANDARD_TIME_ZONE_ID)
        fun utcTimeZone(): TimeZone = TimeZone.getTimeZone(BootloaderPolicyLinks.UTC_ZONE_ID)

        fun median(sortedValues: List<Long>): Long {
            if (sortedValues.isEmpty()) return 0L
            val mid = sortedValues.size / 2
            return if (sortedValues.size % 2 == 1) {
                sortedValues[mid]
            } else {
                (sortedValues[mid - 1] + sortedValues[mid]) / 2L
            }
        }
    }
}
