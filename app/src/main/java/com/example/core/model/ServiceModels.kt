package com.example.core.model

import java.util.UUID

/**
 * 3-part user-facing error representation required across all MiGoat modules:
 * Ne oldu? / Neden olabilir? / Güvenli sonraki adım ne?
 */
data class StructuredError(
    val code: String,
    val whatHappened: String,
    val possibleCause: String,
    val safeNextStep: String
)

enum class CheckStatus {
    PASS,
    WARNING,
    FAIL,
    UNKNOWN
}

enum class VerificationStatus(val labelTr: String) {
    VERIFIED("Doğrulandı"),
    PROBABLE("Olası"),
    UNKNOWN("Bilinmiyor")
}

enum class ProtocolMode(val labelTr: String) {
    FASTBOOT_BOOTLOADER("Fastboot (Bootloader)"),
    FASTBOOTD("FastbootD (Userspace)"),
    ADB("ADB"),
    UNKNOWN_USB("Bilinmeyen USB Arayüzü"),
    DISCONNECTED("Bağlı Değil")
}

enum class PackageType(val labelTr: String) {
    FASTBOOT_ROM("Fastboot ROM"),
    RECOVERY_ROM("Recovery ROM"),
    OTA_PACKAGE("OTA Paketi"),
    SINGLE_IMAGE("Tekil IMG"),
    UNKNOWN("Bilinmiyor")
}

enum class RomSuitability(val labelTr: String) {
    SUITABLE("Uygun"),
    CONDITIONAL("Koşullu"),
    UNSUITABLE("Uygun Değil")
}

enum class FlashOption(val labelTr: String, val wipesUserData: Boolean, val locksBootloader: Boolean) {
    SAVE_USER_DATA("Veriyi Koru (except_storage)", wipesUserData = false, locksBootloader = false),
    CLEAN_ALL("Clean All (Tüm Verileri Sil)", wipesUserData = true, locksBootloader = false),
    CLEAN_ALL_AND_LOCK("Clean All & Lock (Devre Dışı)", wipesUserData = true, locksBootloader = true)
}

enum class CommandImpact(val labelTr: String) {
    READ_ONLY("Salt-okunur"),
    REBOOT("Yeniden başlatma"),
    DESTRUCTIVE("Yıkıcı / Engelli")
}

data class UsbInterfaceSummary(
    val interfaceId: Int,
    val interfaceClass: Int,
    val interfaceSubclass: Int,
    val interfaceProtocol: Int,
    val hasBulkIn: Boolean,
    val hasBulkOut: Boolean,
    val detectedMode: ProtocolMode
)

data class UsbDeviceSummary(
    val deviceName: String,
    val vendorId: Int,
    val productId: Int,
    val manufacturerName: String,
    val productName: String,
    val serialNumber: String,
    val deviceClass: Int,
    val deviceSubclass: Int,
    val hasPermission: Boolean,
    val isXiaomiFamily: Boolean,
    val detectedMode: ProtocolMode,
    val interfaces: List<UsbInterfaceSummary>,
    val fastbootInterfaceId: Int? = null
) {
    val vendorHex: String get() = "0x%04X".format(vendorId)
    val productHex: String get() = "0x%04X".format(productId)
}

data class TargetDeviceInfo(
    val manufacturer: String = "UNKNOWN",
    val product: String = "UNKNOWN",
    val versionBootloader: String = "UNKNOWN",
    val versionBaseband: String = "UNKNOWN",
    val unlocked: String = "UNKNOWN",
    val currentSlot: String = "UNKNOWN",
    val maxDownloadSizeBytes: Long? = null,
    val maxDownloadSizeRaw: String = "UNKNOWN",
    val isUserspaceFastbootd: String = "UNKNOWN",
    val antiRollbackVersion: String = "UNKNOWN",
    val protocolMode: ProtocolMode = ProtocolMode.DISCONNECTED,
    val usbInfo: String = "UNKNOWN",
    val lastQueriedAtMillis: Long? = null,
    val rawGetVarMap: Map<String, String> = emptyMap()
)

data class HealthCheckItem(
    val id: String,
    val title: String,
    val value: String,
    val detail: String,
    val status: CheckStatus,
    val actionLabel: String? = null,
    val settingsAction: String? = null
)

data class RomImageEntry(
    val relativePath: String,
    val fileName: String,
    val sizeBytes: Long,
    val readable: Boolean,
    val sha256: String?,
    val status: CheckStatus,
    val note: String
)

data class ParsedFlashStep(
    val rawLine: String,
    val command: String,
    val partition: String?,
    val imageFileName: String?,
    val recognized: Boolean,
    val destructive: Boolean,
    val note: String
)

data class ParsedScriptSummary(
    val fileName: String,
    val steps: List<ParsedFlashStep>,
    val unrecognizedLines: List<String>,
    val targetProductCheck: String?,
    val containsLockCommand: Boolean
)

data class RomManifest(
    val sourceLabel: String,
    val isArchive: Boolean,
    val packageType: PackageType,
    val codenameCandidate: String?,
    val regionCandidate: String?,
    val androidVersionCandidate: String?,
    val hyperOsVersionCandidate: String?,
    val hasImagesFolder: Boolean,
    val images: List<RomImageEntry>,
    val scripts: List<ParsedScriptSummary>,
    val androidInfoText: String?,
    val sha256ManifestFound: Boolean,
    val expectedSha256Map: Map<String, String> = emptyMap(),
    val errors: List<StructuredError> = emptyList(),
    val warnings: List<String> = emptyList(),
    val scannedAtMillis: Long = System.currentTimeMillis()
)

data class RomHealthReport(
    val suitability: RomSuitability,
    val checks: List<HealthCheckItem>,
    val summaryMessage: String,
    val caveatNote: String
)

data class SafetyGate(
    val index: Int,
    val title: String,
    val status: CheckStatus,
    val detail: String,
    val blocking: Boolean = true
)

data class FlashPlan(
    val option: FlashOption,
    val targetProduct: String,
    val romLabel: String,
    val regionLabel: String,
    val steps: List<ParsedFlashStep>,
    val affectedPartitions: List<String>,
    val wipesData: Boolean,
    val knownRisks: List<String>,
    val isAllowedToExecute: Boolean,
    val blockReason: String?
)

data class RootImageReport(
    val fileName: String,
    val sizeBytes: Long,
    val sha256: String,
    val hasAndroidBootMagic: Boolean,
    val headerVersion: Int?,
    val inferredImageRole: String,
    val warning: String
)

data class DiagnosticFinding(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val status: VerificationStatus,
    val detail: String,
    val nextStep: String
)

data class ConsoleEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestampMillis: Long = System.currentTimeMillis(),
    val protocol: ProtocolMode,
    val command: String,
    val responseLines: List<String>,
    val isError: Boolean,
    val isSimulated: Boolean = false
)

data class LogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestampMillis: Long = System.currentTimeMillis(),
    val tag: String,
    val message: String,
    val status: CheckStatus = CheckStatus.PASS
)

data class CommandTemplate(
    val command: String,
    val title: String,
    val description: String,
    val impact: CommandImpact,
    val protocol: ProtocolMode
)
