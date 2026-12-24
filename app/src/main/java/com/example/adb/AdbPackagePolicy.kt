package com.example.adb

data class PackageActionPolicyResult(
    val allowed: Boolean,
    val isCriticalSystem: Boolean,
    val reason: String
)

/**
 * Protects critical Android, Xiaomi HyperOS/MIUI, telephony, security, and Play Services
 * packages from accidental removal or disabling through ADB App Manager.
 */
object AdbPackagePolicy {

    private val validPackageRegex = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+$")

    val CRITICAL_EXACT_PACKAGES = setOf(
        "android",
        "com.android.systemui",
        "com.android.settings",
        "com.android.phone",
        "com.android.server.telecom",
        "com.android.providers.telephony",
        "com.android.providers.settings",
        "com.android.providers.contacts",
        "com.android.providers.media",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.google.android.gms",
        "com.google.android.gsf",
        "com.android.vending",
        "com.miui.home",
        "com.mi.android.globallauncher",
        "com.miui.securitycenter",
        "com.miui.core",
        "com.xiaomi.account",
        "com.xiaomi.finddevice",
        "com.android.keychain",
        "com.android.inputmethod.latin",
        "com.google.android.inputmethod.latin"
    )

    val CRITICAL_PREFIXES = listOf(
        "android.",
        "com.android.providers.",
        "com.android.internal.",
        "com.qualcomm.qti.telephony",
        "com.mediatek.telephony"
    )

    fun evaluateAction(packageName: String): PackageActionPolicyResult {
        val pkg = packageName.trim()
        if (!validPackageRegex.matches(pkg)) {
            return PackageActionPolicyResult(
                allowed = false,
                isCriticalSystem = true,
                reason = "Geçersiz paket adı biçimi."
            )
        }
        val lower = pkg.lowercase()
        val isExact = lower in CRITICAL_EXACT_PACKAGES
        val isPrefix = CRITICAL_PREFIXES.any { lower.startsWith(it) }
        val isSecurityHint = lower.contains("security") && (lower.startsWith("com.miui.") || lower.startsWith("com.android."))
        val isLauncherHint = lower.contains("launcher") && (lower.startsWith("com.miui.") || lower.startsWith("com.android.") || lower.startsWith("com.google."))

        return if (isExact || isPrefix || isSecurityHint || isLauncherHint) {
            PackageActionPolicyResult(
                allowed = false,
                isCriticalSystem = true,
                reason = "Kritik sistem/güvenlik/başlatıcı paketi varsayılan olarak koruma altındadır ($pkg)."
            )
        } else {
            PackageActionPolicyResult(
                allowed = true,
                isCriticalSystem = false,
                reason = "Kullanıcı onayıyla işlem yapılabilir. Geri yükleme her cihazda garanti edilemez."
            )
        }
    }
}
