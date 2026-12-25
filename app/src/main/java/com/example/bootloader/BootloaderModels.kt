package com.example.bootloader

import com.example.core.AppConstants

/**
 * Centralized official Xiaomi Bootloader reference links.
 * MiGoat never calls private/undocumented Xiaomi APIs or collects account credentials.
 */
object BootloaderPolicyLinks {
    const val XIAOMI_TR_FAQ = "https://www.mi.com/tr/support/faq/details/KA-773778/"
    const val XIAOMI_GLOBAL_FAQ = "https://www.mi.com/global/support/faq/details/KA-07238/"
    const val XIAOMI_COMMUNITY_GLOBAL = "https://new.c.mi.com/global/"
    const val XIAOMI_COMMUNITY_PACKAGE = "com.mi.global.bbs"
    const val CHINA_STANDARD_TIME_ZONE_ID = "Asia/Shanghai"
    const val UTC_ZONE_ID = "UTC"
    const val SOURCE_CHECK_DATE = AppConstants.SOURCE_CHECK_DATE
}

/**
 * Distinct, honest Fastboot/USB Bootloader status states displayed at the top of BootloaderScreen.
 */
enum class BootloaderDeviceState(val labelTr: String, val detailTr: String) {
    DISCONNECTED(
        "Cihaz bağlı değil",
        "USB OTG ile hedef Xiaomi/Redmi/POCO cihazı bağlayın."
    ),
    PERMISSION_PENDING(
        "USB izni bekleniyor",
        "Android USB erişim izni onaylanmadan Fastboot sorgulanamaz."
    ),
    NO_RESPONSE(
        "Fastboot yanıtı yok",
        "Cihaz bağlı görünüyor ancak henüz getvar yanıtı alınmadı."
    ),
    LOCKED(
        "Bootloader kilitli",
        "getvar:unlocked değeri kilitli olarak bildirildi."
    ),
    UNLOCKED(
        "Bootloader açık",
        "getvar:unlocked değeri açık olarak bildirildi."
    ),
    PARTIAL(
        "Sorgu kısmen tamamlandı",
        "Bazı Fastboot alanları okundu ancak unlocked/product eksik."
    ),
    UNREADABLE(
        "Bilgi okunamadı",
        "Bootloader durumu UNKNOWN döndürdü; tahmin yapılmadı."
    )
}

/**
 * Manual application status tracked locally by the user.
 * MiGoat never fetches or verifies application status from Xiaomi's servers.
 */
enum class BootloaderApplicationStatus(val labelTr: String) {
    NOT_APPLIED("Henüz başvuru yapılmadı"),
    PAGE_OPENED("Başvuru sayfası açıldı"),
    SUBMITTED_BY_USER("Kullanıcı başvuruyu gönderdi"),
    WAITING_REVIEW("İnceleme bekleniyor"),
    APPROVED("İzin verildi"),
    WAIT_PERIOD_SHOWN("Bekleme süresi gösterildi"),
    REJECTED("Başvuru reddedildi"),
    LIMIT_OR_ELIGIBILITY_ISSUE("Başvuru limiti / uygunluk sorunu"),
    EXPIRED("Süre doldu"),
    UNKNOWN("Bilinmiyor olarak işaretlendi")
}

enum class TimeConfidence(val labelTr: String) {
    VERIFIED("Doğrulandı (Yüksek)"),
    PARTIAL("Kısmen doğrulandı (Orta)"),
    UNAVAILABLE("Bağlantı yok (Sistem saati)")
}

data class NtpSample(
    val serverHost: String,
    val offsetMs: Long,
    val roundTripMs: Long,
    val sampledAtSystemMs: Long
)

data class TimeSyncState(
    val offsetMs: Long = 0L,
    val jitterMs: Long = 0L,
    val acceptedSamples: List<NtpSample> = emptyList(),
    val rejectedSamples: List<String> = emptyList(),
    val failedServers: List<String> = emptyList(),
    val confidence: TimeConfidence = TimeConfidence.UNAVAILABLE,
    val lastSyncWallClockMs: Long? = null,
    val elapsedRealtimeAtSyncMs: Long? = null,
    val statusMessage: String = "Henüz NTP doğrulaması yapılmadı; telefonun sistem saati gösteriliyor.",
    val isSyncing: Boolean = false
) {
    val isNtpVerified: Boolean get() = confidence == TimeConfidence.VERIFIED || confidence == TimeConfidence.PARTIAL

    /**
     * Computes estimated current UTC epoch using monotonic elapsedRealtime delta after sync
     * so manual wall-clock edits do not corrupt countdowns within the same boot session.
     */
    fun estimatedNowMillis(
        currentElapsedRealtimeMs: Long,
        fallbackWallClockMs: Long
    ): Long {
        val syncedWall = lastSyncWallClockMs
        val syncedElapsed = elapsedRealtimeAtSyncMs
        return if (isNtpVerified && syncedWall != null && syncedElapsed != null && currentElapsedRealtimeMs >= syncedElapsed) {
            syncedWall + offsetMs + (currentElapsedRealtimeMs - syncedElapsed)
        } else {
            fallbackWallClockMs
        }
    }
}

data class UnlockReminder(
    val id: String = DEFAULT_ID,
    val targetEpochMillis: Long,
    val zoneId: String = BootloaderPolicyLinks.CHINA_STANDARD_TIME_ZONE_ID,
    val leadMinutes: Int = 5,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val triggerEpochMillis: Long
        get() = targetEpochMillis - (leadMinutes.coerceAtLeast(0) * 60_000L)

    companion object {
        const val DEFAULT_ID = "bootloader_unlock_reminder_v1"
    }
}

/**
 * Minimal, privacy-friendly local tracker record.
 * Strictly excludes passwords, OTP codes, session cookies, service tokens, or raw IMEI.
 */
data class BootloaderTrackerRecord(
    val status: BootloaderApplicationStatus = BootloaderApplicationStatus.NOT_APPLIED,
    val statusNote: String = "",
    val reminder: UnlockReminder? = null,
    val updatedAtMillis: Long? = null
) {
    val userSelectedAttribution: String
        get() = "Kullanıcı tarafından seçildi (MiGoat sunucu doğrulaması yapmaz)"
}

/**
 * Short, natural Turkish workshop lines for onboarding — zero meta humor disclaimers.
 */
object OnboardingQuotes {
    val lines: List<String> = listOf(
        "Kabloyu tanı, cihazı yorma.",
        "Önce yedek, sonra cesaret.",
        "Keçi sabırlıdır; Fastboot acele sevmez.",
        "Bir sorun varsa önce loglara bakalım.",
        "Şarj dolu, kablo sağlam, usta hazır.",
        "Her cihazın bir hikâyesi, her hatanın bir kaydı var."
    )

    fun quoteForDay(dayOfYear: Int): String {
        val idx = Math.floorMod(dayOfYear, lines.size)
        return lines[idx]
    }
}
