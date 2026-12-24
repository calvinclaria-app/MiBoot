package com.example.adb

import java.nio.charset.StandardCharsets

enum class AdbConnectionState(val labelTr: String) {
    DISCONNECTED("Bağlı Değil"),
    CONNECTING("Bağlanıyor"),
    UNAUTHORIZED("Yetkisiz (RSA onayı gerekli)"),
    READY("Yetkilendirildi"),
    ERROR("Bağlantı Hatası")
}

data class AdbDeviceSnapshot(
    val state: AdbConnectionState = AdbConnectionState.DISCONNECTED,
    val banner: String = "",
    val model: String = "UNKNOWN",
    val deviceCodename: String = "UNKNOWN",
    val androidVersion: String = "UNKNOWN",
    val sdkLevel: String = "UNKNOWN",
    val buildFingerprint: String = "UNKNOWN",
    val vendorDevice: String = "UNKNOWN",
    val incrementalVersion: String = "UNKNOWN",
    val slotSuffix: String = "UNKNOWN",
    val targetBatteryPercent: Int? = null,
    val targetBatteryStatus: String = "UNKNOWN",
    val errorMessage: String? = null,
    val simulated: Boolean = false
)

data class AdbInstalledPackage(
    val packageName: String,
    val isSystemApp: Boolean,
    val policy: PackageActionPolicyResult = AdbPackagePolicy.evaluateAction(packageName)
)

data class AdbShellResult(
    val command: String,
    val succeeded: Boolean,
    val output: String,
    val errorMessage: String? = null
)

/**
 * Pure ADB protocol state machine (CNXN -> AUTH -> OPEN -> OKAY/WRTE/CLSE).
 * Note: Unit-tested with a simulated transport; physical Xiaomi USB RSA handshake
 * remains labeled DONANIMDA DOĞRULANMADI until verified on hardware.
 */
class AdbClient(
    private val transport: AdbTransport,
    private val signToken: (ByteArray) -> Result<ByteArray>,
    private val exportPublicKey: () -> Result<ByteArray>
) {
    private var nextLocalId = 1

    fun connect(): AdbDeviceSnapshot {
        return try {
            val hostBanner = "host::features=shell_v2,cmd\u0000".toByteArray(StandardCharsets.UTF_8)
            transport.writeMessage(
                AdbMessage(
                    command = AdbMessage.A_CNXN,
                    arg0 = AdbMessage.PROTOCOL_VERSION,
                    arg1 = AdbMessage.MAX_DATA_BYTES,
                    payload = hostBanner
                )
            )

            var triedPublicKey = false
            repeat(6) {
                val msg = transport.readMessage()
                when (msg.command) {
                    AdbMessage.A_CNXN -> {
                        val banner = String(msg.payload, StandardCharsets.UTF_8).trimEnd('\u0000')
                        return AdbDeviceSnapshot(state = AdbConnectionState.READY, banner = banner)
                    }
                    AdbMessage.A_AUTH -> {
                        if (msg.arg0 == AdbMessage.AUTH_TOKEN) {
                            if (!triedPublicKey) {
                                val signed = signToken(msg.payload)
                                if (signed.isSuccess) {
                                    transport.writeMessage(
                                        AdbMessage(
                                            command = AdbMessage.A_AUTH,
                                            arg0 = AdbMessage.AUTH_SIGNATURE,
                                            arg1 = 0,
                                            payload = signed.getOrThrow()
                                        )
                                    )
                                }
                                triedPublicKey = true
                            } else {
                                val pubKeyBytes = exportPublicKey()
                                    .getOrElse { err ->
                                        return AdbDeviceSnapshot(
                                            state = AdbConnectionState.ERROR,
                                            errorMessage = "RSA açık anahtarı hazırlanamadı: ${err.message}"
                                        )
                                    }
                                transport.writeMessage(
                                    AdbMessage(
                                        command = AdbMessage.A_AUTH,
                                        arg0 = AdbMessage.AUTH_RSAPUBLICKEY,
                                        arg1 = 0,
                                        payload = pubKeyBytes
                                    )
                                )
                                return AdbDeviceSnapshot(
                                    state = AdbConnectionState.UNAUTHORIZED,
                                    errorMessage = "Hedef cihazdaki 'USB hata ayıklamaya izin ver' penceresini onaylayıp yeniden deneyin."
                                )
                            }
                        }
                    }
                    else -> {
                        return AdbDeviceSnapshot(
                            state = AdbConnectionState.ERROR,
                            errorMessage = "Beklenmeyen ADB yanıtı: ${msg.commandName}"
                        )
                    }
                }
            }
            AdbDeviceSnapshot(
                state = AdbConnectionState.UNAUTHORIZED,
                errorMessage = "ADB yetkilendirme zaman aşımına uğradı."
            )
        } catch (e: Exception) {
            AdbDeviceSnapshot(
                state = AdbConnectionState.ERROR,
                errorMessage = e.message ?: "ADB bağlantı hatası."
            )
        }
    }

    fun executeAllowedShell(command: String): AdbShellResult {
        return when (val decision = AdbCommandPolicy.evaluateShell(command)) {
            is AdbCommandDecision.Blocked -> AdbShellResult(command, false, "", decision.reason)
            is AdbCommandDecision.AllowedReadOnly -> openAndReadShell(decision.command)
            is AdbCommandDecision.AllowedPackageAction -> openAndReadShell(decision.command)
        }
    }

    fun executeValidatedPackageAction(decision: AdbCommandDecision.AllowedPackageAction): AdbShellResult {
        return openAndReadShell(decision.command)
    }

    fun queryReadOnlyProperties(baseBanner: String): AdbDeviceSnapshot {
        fun prop(name: String): String {
            val res = executeAllowedShell("getprop $name")
            return if (res.succeeded && res.output.isNotBlank()) res.output.trim() else "UNKNOWN"
        }
        val batteryRes = executeAllowedShell("dumpsys battery")
        val (batteryLevel, batteryStatus) = if (batteryRes.succeeded) {
            parseDumpsysBattery(batteryRes.output)
        } else {
            null to "UNKNOWN"
        }
        return AdbDeviceSnapshot(
            state = AdbConnectionState.READY,
            banner = baseBanner,
            model = prop("ro.product.model"),
            deviceCodename = prop("ro.product.device"),
            androidVersion = prop("ro.build.version.release"),
            sdkLevel = prop("ro.build.version.sdk"),
            buildFingerprint = prop("ro.build.fingerprint"),
            vendorDevice = prop("ro.product.vendor.device"),
            incrementalVersion = prop("ro.build.version.incremental"),
            slotSuffix = prop("ro.boot.slot_suffix"),
            targetBatteryPercent = batteryLevel,
            targetBatteryStatus = batteryStatus
        )
    }

    fun listPackages(): Result<List<AdbInstalledPackage>> = runCatching {
        val userRes = executeAllowedShell("pm list packages -3")
        val sysRes = executeAllowedShell("pm list packages -s")
        if (!userRes.succeeded && !sysRes.succeeded) {
            error(userRes.errorMessage ?: sysRes.errorMessage ?: "Paket listesi okunamadı.")
        }
        val userPkgs = parsePackageList(userRes.output, isSystem = false)
        val sysPkgs = parsePackageList(sysRes.output, isSystem = true)
        (userPkgs + sysPkgs).distinctBy { it.packageName }.sortedWith(
            compareBy<AdbInstalledPackage> { it.isSystemApp }.thenBy { it.packageName }
        )
    }

    private fun openAndReadShell(command: String): AdbShellResult {
        val localId = nextLocalId++
        return try {
            val dest = "shell:$command\u0000".toByteArray(StandardCharsets.UTF_8)
            transport.writeMessage(AdbMessage(AdbMessage.A_OPEN, localId, 0, dest))

            val output = StringBuilder()
            var remoteId = 0
            repeat(128) {
                val msg = transport.readMessage()
                when (msg.command) {
                    AdbMessage.A_OKAY -> {
                        if (msg.arg1 == localId) remoteId = msg.arg0
                    }
                    AdbMessage.A_WRTE -> {
                        if (msg.arg1 == localId) {
                            remoteId = msg.arg0
                            output.append(String(msg.payload, StandardCharsets.UTF_8))
                            transport.writeMessage(AdbMessage(AdbMessage.A_OKAY, localId, remoteId))
                        }
                    }
                    AdbMessage.A_CLSE -> {
                        if (msg.arg1 == localId) {
                            transport.writeMessage(AdbMessage(AdbMessage.A_CLSE, localId, msg.arg0))
                            return AdbShellResult(command, true, output.toString().trim())
                        }
                    }
                }
            }
            AdbShellResult(command, false, output.toString().trim(), "ADB shell yanıtı sonlanmadı.")
        } catch (e: Exception) {
            AdbShellResult(command, false, "", e.message ?: "ADB shell hatası.")
        }
    }

    companion object {
        fun parsePackageList(rawOutput: String, isSystem: Boolean): List<AdbInstalledPackage> {
            return rawOutput.lineSequence()
                .map { it.trim() }
                .filter { it.startsWith("package:") }
                .map { it.removePrefix("package:").trim() }
                .filter { it.isNotEmpty() }
                .map { AdbInstalledPackage(packageName = it, isSystemApp = isSystem) }
                .toList()
        }

        fun parseDumpsysBattery(rawOutput: String): Pair<Int?, String> {
            var level: Int? = null
            var statusCode: Int? = null
            rawOutput.lineSequence().forEach { line ->
                val trimmed = line.trim()
                if (trimmed.startsWith("level:")) {
                    level = trimmed.substringAfter("level:").trim().toIntOrNull()?.takeIf { it in 0..100 }
                } else if (trimmed.startsWith("status:")) {
                    statusCode = trimmed.substringAfter("status:").trim().toIntOrNull()
                }
            }
            val statusLabel = when (statusCode) {
                2 -> "Şarj Oluyor"
                3 -> "Deşarj Oluyor"
                4 -> "Şarj Olmuyor"
                5 -> "Dolu"
                else -> "UNKNOWN"
            }
            return level to statusLabel
        }
    }
}
