package com.example.core.security

/**
 * Redacts sensitive device/account identifiers before logging, saving, or exporting reports.
 * Never retains raw IMEI, IMSI, ICCID, serial numbers, phone numbers, Wi-Fi passwords,
 * or private keys.
 */
object SensitiveDataRedactor {

    private val privateKeyBlockRegex = Regex(
        """-----BEGIN [A-Z0-9 ]*PRIVATE KEY-----[\s\S]*?-----END [A-Z0-9 ]*PRIVATE KEY-----""",
        RegexOption.IGNORE_CASE
    )
    private val labeledSecretRegex = Regex(
        """(?i)(imei\d*|imsi|iccid|serial(?:no|\s*number)?|password|passphrase|psk|wifi[_\s-]*pass|token|otp|phone(?:[_\s-]*number)?|ro\.serialno|ro\.boot\.serialno)\s*([:=])\s*([^\s,;]+)""",
    )
    private val longDigitsRegex = Regex("""\b\d{14,22}\b""")
    private val phoneLikeRegex = Regex("""(?<!\d)(?:\+?\d{1,3}[\s-]?)?\(?\d{3}\)?[\s-]\d{3}[\s-]\d{2,4}(?!\d)""")

    fun maskIdentifierKeepingLast4(raw: String?): String {
        val cleaned = raw?.trim().orEmpty()
        if (cleaned.isEmpty()) return "Erişim kısıtlı / yok"
        val digitsOnly = cleaned.filter { it.isLetterOrDigit() }
        if (digitsOnly.length <= 4) return "****"
        val tail = digitsOnly.takeLast(4)
        return "${"*".repeat((digitsOnly.length - 4).coerceAtLeast(4))}$tail"
    }

    fun redact(text: String): String {
        if (text.isEmpty()) return text
        var result = privateKeyBlockRegex.replace(text, "[REDACTED_PRIVATE_KEY]")
        result = phoneLikeRegex.replace(result, "[REDACTED_PHONE]")
        result = labeledSecretRegex.replace(result) { match ->
            val label = match.groupValues[1]
            val sep = match.groupValues[2]
            val value = match.groupValues[3]
            val lower = label.lowercase()
            if (lower.startsWith("imei") || lower.contains("serial")) {
                "$label$sep[REDACTED:${maskIdentifierKeepingLast4(value)}]"
            } else {
                "$label$sep[REDACTED]"
            }
        }
        result = longDigitsRegex.replace(result) { match ->
            val digits = match.value
            if (digits.length in 14..22) {
                "[REDACTED_ID:${maskIdentifierKeepingLast4(digits)}]"
            } else {
                digits
            }
        }
        return result
    }
}
