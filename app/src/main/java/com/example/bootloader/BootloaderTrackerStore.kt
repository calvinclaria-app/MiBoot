package com.example.bootloader

import com.example.core.security.EncryptedTechnicianVault
import com.example.core.security.SensitiveDataRedactor

/**
 * Pure JVM-testable codec for BootloaderTrackerRecord.
 * Uses strict key-value encoding so no passwords, cookies, or tokens can ever be serialized.
 */
object BootloaderRecordCodec {

    private fun escape(value: String): String {
        return value
            .replace("\\", "\\\\")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("=", "\\e")
    }

    private fun unescape(value: String): String {
        val sb = StringBuilder(value.length)
        var i = 0
        while (i < value.length) {
            val ch = value[i]
            if (ch == '\\' && i + 1 < value.length) {
                when (val next = value[i + 1]) {
                    '\\' -> sb.append('\\')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    'e' -> sb.append('=')
                    else -> sb.append(next)
                }
                i += 2
            } else {
                sb.append(ch)
                i += 1
            }
        }
        return sb.toString()
    }

    fun encode(record: BootloaderTrackerRecord): String {
        val safeNote = SensitiveDataRedactor.redact(record.statusNote.trim()).take(300)
        return buildString {
            appendLine("status=${record.status.name}")
            appendLine("statusNote=${escape(safeNote)}")
            appendLine("updatedAt=${record.updatedAtMillis ?: 0L}")
            val rem = record.reminder
            if (rem != null) {
                val safeRemNote = SensitiveDataRedactor.redact(rem.note.trim()).take(160)
                appendLine("hasReminder=true")
                appendLine("remId=${escape(rem.id)}")
                appendLine("remTargetMs=${rem.targetEpochMillis}")
                appendLine("remZone=${escape(rem.zoneId)}")
                appendLine("remLeadMin=${rem.leadMinutes}")
                appendLine("remNote=${escape(safeRemNote)}")
                appendLine("remCreatedMs=${rem.createdAtMillis}")
            } else {
                appendLine("hasReminder=false")
            }
        }
    }

    fun decode(raw: String): BootloaderTrackerRecord {
        val map = mutableMapOf<String, String>()
        raw.lineSequence().forEach { line ->
            val idx = line.indexOf('=')
            if (idx > 0) {
                map[line.substring(0, idx)] = line.substring(idx + 1)
            }
        }
        val status = runCatching {
            BootloaderApplicationStatus.valueOf(map["status"] ?: BootloaderApplicationStatus.NOT_APPLIED.name)
        }.getOrDefault(BootloaderApplicationStatus.NOT_APPLIED)
        val note = map["statusNote"]?.let(::unescape).orEmpty()
        val updatedAt = map["updatedAt"]?.toLongOrNull()?.takeIf { it > 0L }

        val reminder = if (map["hasReminder"] == "true") {
            val targetMs = map["remTargetMs"]?.toLongOrNull()
            if (targetMs != null && targetMs > 0L) {
                UnlockReminder(
                    id = map["remId"]?.let(::unescape).orEmpty().ifBlank { UnlockReminder.DEFAULT_ID },
                    targetEpochMillis = targetMs,
                    zoneId = map["remZone"]?.let(::unescape).orEmpty()
                        .ifBlank { BootloaderPolicyLinks.CHINA_STANDARD_TIME_ZONE_ID },
                    leadMinutes = map["remLeadMin"]?.toIntOrNull()?.coerceIn(0, 120) ?: 5,
                    note = map["remNote"]?.let(::unescape).orEmpty(),
                    createdAtMillis = map["remCreatedMs"]?.toLongOrNull() ?: 0L
                )
            } else null
        } else null

        return BootloaderTrackerRecord(
            status = status,
            statusNote = note,
            reminder = reminder,
            updatedAtMillis = updatedAt
        )
    }
}

/**
 * Stores minimal Bootloader manual status and local reminder inside the existing
 * Android Keystore AES-256-GCM vault (never plaintext SharedPreferences).
 */
class BootloaderTrackerStore(private val vault: EncryptedTechnicianVault) {

    fun load(): BootloaderTrackerRecord {
        return vault.readReport(RECORD_ID)
            .map { BootloaderRecordCodec.decode(it) }
            .getOrDefault(BootloaderTrackerRecord())
    }

    fun save(record: BootloaderTrackerRecord): Result<Unit> {
        val sanitized = record.copy(
            statusNote = SensitiveDataRedactor.redact(record.statusNote.trim()).take(300),
            reminder = record.reminder?.copy(
                note = SensitiveDataRedactor.redact(record.reminder.note.trim()).take(160)
            )
        )
        return vault.saveRedactedReport(RECORD_ID, BootloaderRecordCodec.encode(sanitized)).map { }
    }

    fun deleteAll(): Result<Unit> = vault.deleteReport(RECORD_ID)

    companion object {
        const val RECORD_ID = "bootloader_tracker_v1"
    }
}
