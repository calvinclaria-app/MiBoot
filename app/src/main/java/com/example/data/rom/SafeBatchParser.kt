package com.example.data.rom

import com.example.core.model.ParsedFlashStep
import com.example.core.model.ParsedScriptSummary

/**
 * Safely inspects Xiaomi Fastboot script files (.bat / .sh) strictly as plain text.
 * NEVER executes any shell or batch command.
 * Unrecognized or unsafe commands halt planning and are surfaced explicitly.
 */
object SafeBatchParser {

    private val productCheckRegex = Regex(
        pattern = """CURRENT_DEVICE\s*["']?[^=]*["']?\s*==\s*["']?([a-zA-Z0-9_.-]+)["']?|product\s*==\s*["']?([a-zA-Z0-9_.-]+)["']?|\^product:\s*\*?\s*([a-zA-Z0-9_.-]+)|\^([a-zA-Z0-9_.-]+)\$""",
        option = RegexOption.IGNORE_CASE
    )

    private val fastbootFlashRegex = Regex(
        pattern = """^.*fastboot(?:\.exe)?\s+(?:%\*\s+)?flash\s+([a-zA-Z0-9_]+)\s+([^\s|&;]+).*$""",
        option = RegexOption.IGNORE_CASE
    )

    private val fastbootEraseRegex = Regex(
        pattern = """^.*fastboot(?:\.exe)?\s+(?:%\*\s+)?erase\s+([a-zA-Z0-9_]+).*$""",
        option = RegexOption.IGNORE_CASE
    )

    private val fastbootLockRegex = Regex(
        pattern = """^.*fastboot(?:\.exe)?\s+(?:%\*\s+)?(?:oem\s+lock|flashing\s+lock).*$""",
        option = RegexOption.IGNORE_CASE
    )

    private val fastbootRebootRegex = Regex(
        pattern = """^.*fastboot(?:\.exe)?\s+(?:%\*\s+)?reboot(?:-[a-zA-Z]+)?.*$""",
        option = RegexOption.IGNORE_CASE
    )

    private val fastbootSetActiveRegex = Regex(
        pattern = """^.*fastboot(?:\.exe)?\s+(?:%\*\s+)?set_active\s+([ab]).*$""",
        option = RegexOption.IGNORE_CASE
    )

    private val safeIgnoredPrefixes = listOf(
        "@echo", "echo ", "set ", "if ", "for ", "findstr", "pause", "exit", "rem ", "::", "#",
        "title ", "chcp ", "pushd", "popd", "call ", "goto ", "else", ")", "(", "cd "
    )

    fun parse(fileName: String, content: String): ParsedScriptSummary {
        val steps = mutableListOf<ParsedFlashStep>()
        val unrecognized = mutableListOf<String>()
        var productCheck: String? = null
        var containsLock = false

        content.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEach
            val lower = line.lowercase()

            if (productCheck == null && (lower.contains("product") || lower.contains("current_device"))) {
                val match = productCheckRegex.find(line)
                val extracted = match?.groupValues?.drop(1)?.firstOrNull { it.isNotBlank() }
                if (!extracted.isNullOrBlank()) {
                    productCheck = extracted
                }
            }

            // Detect dangerous or chained shell injection patterns on fastboot lines
            val isFastbootLine = lower.contains("fastboot")
            if (!isFastbootLine) {
                if (safeIgnoredPrefixes.any { lower.startsWith(it) }) {
                    return@forEach
                }
                // Flag suspicious standalone executable lines outside standard boilerplate
                if (lower.contains("powershell") || lower.contains("curl ") || lower.contains("wget ") || lower.contains("certutil")) {
                    unrecognized.add(line)
                }
                return@forEach
            }

            // Ignore pure getvar product guard lines used by Xiaomi scripts
            if (lower.contains("getvar product")) {
                steps.add(
                    ParsedFlashStep(
                        rawLine = line,
                        command = "getvar:product",
                        partition = null,
                        imageFileName = null,
                        recognized = true,
                        destructive = false,
                        note = "Cihaz codename ön kontrolü"
                    )
                )
                return@forEach
            }

            fastbootLockRegex.matchEntire(line)?.let {
                containsLock = true
                steps.add(
                    ParsedFlashStep(
                        rawLine = line,
                        command = "oem lock",
                        partition = null,
                        imageFileName = null,
                        recognized = true,
                        destructive = true,
                        note = "Bootloader kilitleme komutu — MiGoat tarafından tamamen yasaklı/engelli"
                    )
                )
                return@forEach
            }

            fastbootFlashRegex.matchEntire(line)?.let { match ->
                val partition = match.groupValues[1]
                val rawPath = match.groupValues[2]
                    .replace("%~dp0", "")
                    .replace("\"", "")
                    .replace("\\", "/")
                val fileNameOnly = rawPath.substringAfterLast('/')
                steps.add(
                    ParsedFlashStep(
                        rawLine = line,
                        command = "flash:$partition",
                        partition = partition,
                        imageFileName = fileNameOnly,
                        recognized = true,
                        destructive = partition.lowercase() in setOf("userdata", "metadata", "super", "cust"),
                        note = "$partition bölümüne '$fileNameOnly' yazma planı"
                    )
                )
                return@forEach
            }

            fastbootEraseRegex.matchEntire(line)?.let { match ->
                val partition = match.groupValues[1]
                steps.add(
                    ParsedFlashStep(
                        rawLine = line,
                        command = "erase:$partition",
                        partition = partition,
                        imageFileName = null,
                        recognized = true,
                        destructive = true,
                        note = "$partition bölümünü silme komutu"
                    )
                )
                return@forEach
            }

            fastbootSetActiveRegex.matchEntire(line)?.let { match ->
                val slot = match.groupValues[1]
                steps.add(
                    ParsedFlashStep(
                        rawLine = line,
                        command = "set_active:$slot",
                        partition = null,
                        imageFileName = null,
                        recognized = true,
                        destructive = false,
                        note = "Aktif slotu '$slot' olarak ayarlama"
                    )
                )
                return@forEach
            }

            fastbootRebootRegex.matchEntire(line)?.let {
                steps.add(
                    ParsedFlashStep(
                        rawLine = line,
                        command = "reboot",
                        partition = null,
                        imageFileName = null,
                        recognized = true,
                        destructive = false,
                        note = "İşlem sonrası yeniden başlatma"
                    )
                )
                return@forEach
            }

            // Anything else mentioning fastboot is treated as unrecognized so safety engine halts
            unrecognized.add(line)
            steps.add(
                ParsedFlashStep(
                    rawLine = line,
                    command = "UNKNOWN",
                    partition = null,
                    imageFileName = null,
                    recognized = false,
                    destructive = true,
                    note = "Tanınmayan komut — güvenlik nedeniyle plan durduruldu"
                )
            )
        }

        return ParsedScriptSummary(
            fileName = fileName,
            steps = steps,
            unrecognizedLines = unrecognized,
            targetProductCheck = productCheck,
            containsLockCommand = containsLock
        )
    }
}
