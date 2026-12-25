package com.example

import com.example.bootloader.BootloaderApplicationHelper
import com.example.bootloader.BootloaderPolicyLinks
import com.example.bootloader.BootloaderRecordCodec
import com.example.bootloader.BootloaderTrackerRecord
import com.example.bootloader.BootloaderApplicationStatus
import com.example.bootloader.NtpClient
import com.example.bootloader.NtpSample
import com.example.bootloader.ReminderScheduleCalculator
import com.example.bootloader.TimeConfidence
import com.example.bootloader.TimeSyncService
import com.example.bootloader.UdpSntpClient
import com.example.bootloader.UnlockReminder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException
import java.util.TimeZone

class TimeSyncAndReminderTest {

    private class FakeNtpClient(
        private val responses: Map<String, Result<NtpSample>>
    ) : NtpClient {
        val queriedHosts = mutableListOf<String>()
        override fun query(host: String, timeoutMs: Int): Result<NtpSample> {
            queriedHosts.add(host)
            return responses[host] ?: Result.failure(SocketTimeoutException("Zaman aşımı"))
        }
    }

    @Test
    fun asiaShanghaiIsUtcPlusEightWithoutDst() {
        val cst = TimeSyncService.chinaTimeZone()
        val utc = TimeSyncService.utcTimeZone()
        assertEquals(8 * 3_600_000, cst.rawOffset)
        assertFalse(cst.useDaylightTime())
        // 2026-07-15 16:00:00 UTC -> 2026-07-16 00:00:00 Asia/Shanghai
        val utcMs = ReminderScheduleCalculator.toEpochMillis(2026, 6, 15, 16, 0, "UTC")
        assertEquals("2026-07-15 16:00:00", BootloaderApplicationHelper.formatInstant(utcMs, utc))
        assertEquals("2026-07-16 00:00:00", BootloaderApplicationHelper.formatInstant(utcMs, cst))
        // Winter check (no DST shift)
        val winterUtcMs = ReminderScheduleCalculator.toEpochMillis(2026, 0, 15, 16, 0, "UTC")
        assertEquals("2026-01-16 00:00:00", BootloaderApplicationHelper.formatInstant(winterUtcMs, cst))
    }

    @Test
    fun threeHealthyServersReturnVerifiedConfidenceAndMedianOffset() {
        val client = FakeNtpClient(
            mapOf(
                "pool.ntp.org" to Result.success(NtpSample("pool.ntp.org", 120L, 40L, 1_000L)),
                "time.google.com" to Result.success(NtpSample("time.google.com", 100L, 35L, 1_000L)),
                "time.cloudflare.com" to Result.success(NtpSample("time.cloudflare.com", 140L, 45L, 1_000L))
            )
        )
        val service = TimeSyncService(
            client = client,
            wallClockMs = { 10_000L },
            elapsedRealtimeMs = { 5_000L }
        )
        val state = service.sync()
        assertEquals(TimeConfidence.VERIFIED, state.confidence)
        assertTrue(state.isNtpVerified)
        assertEquals(120L, state.offsetMs)
        assertEquals(40L, state.jitterMs)
        assertEquals(3, state.acceptedSamples.size)
        assertTrue(state.rejectedSamples.isEmpty())
        assertTrue(state.failedServers.isEmpty())
        assertTrue(state.statusMessage.contains("garantisi yoktur"))
    }

    @Test
    fun singleServerFailureDegradesToPartialConfidence() {
        val client = FakeNtpClient(
            mapOf(
                "pool.ntp.org" to Result.success(NtpSample("pool.ntp.org", 200L, 50L, 1_000L)),
                "time.google.com" to Result.failure(SocketTimeoutException("timeout")),
                "time.cloudflare.com" to Result.success(NtpSample("time.cloudflare.com", 220L, 60L, 1_000L))
            )
        )
        val state = TimeSyncService(client = client, wallClockMs = { 10_000L }, elapsedRealtimeMs = { 2_000L }).sync()
        assertEquals(TimeConfidence.PARTIAL, state.confidence)
        assertEquals(210L, state.offsetMs)
        assertEquals(20L, state.jitterMs)
        assertEquals(2, state.acceptedSamples.size)
        assertEquals(1, state.failedServers.size)
        assertTrue(state.statusMessage.contains("Kesin zaman doğrulanamadı"))
    }

    @Test
    fun outlierSampleIsRejectedWhenThreeServersRespond() {
        val client = FakeNtpClient(
            mapOf(
                "pool.ntp.org" to Result.success(NtpSample("pool.ntp.org", 50L, 30L, 1_000L)),
                "time.google.com" to Result.success(NtpSample("time.google.com", 60L, 32L, 1_000L)),
                "time.cloudflare.com" to Result.success(NtpSample("time.cloudflare.com", 4_500L, 90L, 1_000L))
            )
        )
        val state = TimeSyncService(client = client, wallClockMs = { 10_000L }, elapsedRealtimeMs = { 1_000L }).sync()
        assertEquals(2, state.acceptedSamples.size)
        assertEquals(1, state.rejectedSamples.size)
        assertTrue(state.rejectedSamples.first().contains("time.cloudflare.com"))
        assertEquals(55L, state.offsetMs)
        assertEquals(TimeConfidence.PARTIAL, state.confidence)
    }

    @Test
    fun zeroResponsesReturnUnavailableAndUseSystemClock() {
        val client = FakeNtpClient(emptyMap())
        val state = TimeSyncService(client = client, wallClockMs = { 10_000L }, elapsedRealtimeMs = { 1_000L }).sync()
        assertEquals(TimeConfidence.UNAVAILABLE, state.confidence)
        assertFalse(state.isNtpVerified)
        assertEquals(3, state.failedServers.size)
        assertEquals(99_999L, state.estimatedNowMillis(currentElapsedRealtimeMs = 2_000L, fallbackWallClockMs = 99_999L))
        assertTrue(state.statusMessage.contains("NTP yanıtı alınamadı"))
    }

    @Test
    fun highJitterProducesWarningMessage() {
        val client = FakeNtpClient(
            mapOf(
                "pool.ntp.org" to Result.success(NtpSample("pool.ntp.org", -120L, 100L, 1_000L)),
                "time.google.com" to Result.success(NtpSample("time.google.com", 0L, 110L, 1_000L)),
                "time.cloudflare.com" to Result.success(NtpSample("time.cloudflare.com", 120L, 120L, 1_000L))
            )
        )
        val state = TimeSyncService(client = client, wallClockMs = { 10_000L }, elapsedRealtimeMs = { 1_000L }).sync()
        assertEquals(240L, state.jitterMs)
        assertEquals(TimeConfidence.PARTIAL, state.confidence)
        assertTrue(state.statusMessage.contains("Zaman belirsizliği yüksek"))
    }

    @Test
    fun monotonicElapsedRealtimeIgnoresManualWallClockJump() {
        val client = FakeNtpClient(
            mapOf(
                "pool.ntp.org" to Result.success(NtpSample("pool.ntp.org", 1_000L, 20L, 1_000L)),
                "time.google.com" to Result.success(NtpSample("time.google.com", 1_000L, 20L, 1_000L)),
                "time.cloudflare.com" to Result.success(NtpSample("time.cloudflare.com", 1_000L, 20L, 1_000L))
            )
        )
        val state = TimeSyncService(
            client = client,
            wallClockMs = { 100_000L },
            elapsedRealtimeMs = { 10_000L }
        ).sync()
        // Advance monotonic clock by 5,000 ms while wall clock jumps forward by 999,999 ms
        val estimated = state.estimatedNowMillis(
            currentElapsedRealtimeMs = 15_000L,
            fallbackWallClockMs = 999_999L
        )
        assertEquals(106_000L, estimated)
    }

    @Test
    fun reminderScheduleCalculatorHandlesFuturePastZoneAndLeadTime() {
        val cstTargetMs = ReminderScheduleCalculator.toEpochMillis(
            year = 2026,
            monthZeroBased = 11,
            dayOfMonth = 31,
            hourOfDay = 0,
            minute = 0,
            zoneId = BootloaderPolicyLinks.CHINA_STANDARD_TIME_ZONE_ID
        )
        val reminder = UnlockReminder(
            targetEpochMillis = cstTargetMs,
            zoneId = BootloaderPolicyLinks.CHINA_STANDARD_TIME_ZONE_ID,
            leadMinutes = 15,
            note = "Resmî başvuru kontrolü"
        )
        assertEquals(cstTargetMs - 15 * 60_000L, reminder.triggerEpochMillis)
        assertNotNull(ReminderScheduleCalculator.validateTrigger(reminder, cstTargetMs - 20 * 60_000L))
        assertNull(ReminderScheduleCalculator.validateTrigger(reminder, cstTargetMs - 10 * 60_000L))
        assertNull(ReminderScheduleCalculator.validateTrigger(reminder, cstTargetMs + 1_000L))
        assertEquals(
            "2026-12-30 16:00:00",
            BootloaderApplicationHelper.formatInstant(cstTargetMs, TimeZone.getTimeZone("UTC"))
        )
    }

    @Test
    fun sntpPacketRoundTripParsesValidServerResponseAndRejectsUnsynced() {
        val packet = ByteArray(UdpSntpClient.NTP_PACKET_SIZE)
        packet[0] = ((0 shl 6) or (3 shl 3) or 4).toByte() // LI=0, VN=3, Mode=4 (server)
        packet[1] = 2 // Stratum 2
        val baseMs = 1_760_000_000_000L
        UdpSntpClient.writeTimestamp(packet, 32, baseMs + 500L) // t2
        UdpSntpClient.writeTimestamp(packet, 40, baseMs + 510L) // t3
        val sample = UdpSntpClient.parseSntpResponse("test.ntp", packet, packet.size, baseMs, baseMs + 50L)
        assertEquals("test.ntp", sample.serverHost)
        assertTrue("Unexpected roundTrip=${sample.roundTripMs}", kotlin.math.abs(sample.roundTripMs - 40L) <= 1L)
        assertTrue("Unexpected offset=${sample.offsetMs}", kotlin.math.abs(sample.offsetMs - 480L) <= 1L)

        packet[0] = ((3 shl 6) or (3 shl 3) or 4).toByte() // LI=3 (unsynchronized)
        val result = runCatching {
            UdpSntpClient.parseSntpResponse("bad.ntp", packet, packet.size, baseMs, baseMs + 50L)
        }
        assertTrue(result.isFailure)
    }

    @Test
    fun trackerRecordCodecRoundTripsWithoutCredentialFields() {
        val original = BootloaderTrackerRecord(
            status = BootloaderApplicationStatus.WAIT_PERIOD_SHOWN,
            statusNote = "Kontrol notu=2026\nSatır2",
            reminder = UnlockReminder(
                id = "rem_1",
                targetEpochMillis = 1_800_000_000_000L,
                zoneId = BootloaderPolicyLinks.CHINA_STANDARD_TIME_ZONE_ID,
                leadMinutes = 5,
                note = "Xiaomi Community aç",
                createdAtMillis = 1_790_000_000_000L
            ),
            updatedAtMillis = 1_790_000_000_123L
        )
        val encoded = BootloaderRecordCodec.encode(original)
        assertFalse(encoded.contains("password", ignoreCase = true))
        assertFalse(encoded.contains("cookie", ignoreCase = true))
        assertFalse(encoded.contains("serviceToken", ignoreCase = true))
        assertFalse(encoded.contains("otp", ignoreCase = true))

        val decoded = BootloaderRecordCodec.decode(encoded)
        assertEquals(original.status, decoded.status)
        assertEquals(original.statusNote, decoded.statusNote)
        assertEquals(original.updatedAtMillis, decoded.updatedAtMillis)
        assertEquals(original.reminder?.targetEpochMillis, decoded.reminder?.targetEpochMillis)
        assertEquals(original.reminder?.zoneId, decoded.reminder?.zoneId)
        assertEquals(original.reminder?.leadMinutes, decoded.reminder?.leadMinutes)
        assertEquals(original.reminder?.note, decoded.reminder?.note)
    }
}
