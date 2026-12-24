package com.example.adb

sealed class AdbCommandDecision {
    data class AllowedReadOnly(val command: String) : AdbCommandDecision()
    data class AllowedPackageAction(val command: String, val packageName: String, val action: String) : AdbCommandDecision()
    data class Blocked(val reason: String) : AdbCommandDecision()
}

/**
 * Centralized ADB shell allowlist preventing destructive commands or policy bypasses.
 */
object AdbCommandPolicy {

    private val validPackageRegex = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+$")
    private val validPropRegex = Regex("^[a-zA-Z0-9._-]+$")
    private val forbiddenShellMeta = listOf(";", "&&", "||", "|", "`", "\$(", ">", "<", "\n", "\r")

    fun evaluateShell(rawCommand: String): AdbCommandDecision {
        val cmd = rawCommand.trim()
        if (cmd.isEmpty()) {
            return AdbCommandDecision.Blocked("Boş ADB komutu çalıştırılamaz.")
        }
        if (forbiddenShellMeta.any { cmd.contains(it) }) {
            return AdbCommandDecision.Blocked("Kabuk zincirleme / yönlendirme karakterleri güvenlik nedeniyle engellendi.")
        }

        val lower = cmd.lowercase()
        val readOnlyExact = setOf(
            "pm list packages",
            "pm list packages -3",
            "pm list packages -s",
            "pm list packages -u",
            "dumpsys battery",
            "wm size",
            "wm density",
            "uname -a"
        )
        if (lower in readOnlyExact) {
            return AdbCommandDecision.AllowedReadOnly(cmd)
        }

        if (lower.startsWith("getprop ")) {
            val prop = cmd.substringAfter(" ").trim()
            return if (prop.isNotEmpty() && validPropRegex.matches(prop)) {
                AdbCommandDecision.AllowedReadOnly("getprop $prop")
            } else {
                AdbCommandDecision.Blocked("Geçersiz getprop özellik adı: $prop")
            }
        }

        if (lower.startsWith("dumpsys package ")) {
            val pkg = cmd.substringAfter("dumpsys package ").trim()
            return if (validPackageRegex.matches(pkg)) {
                AdbCommandDecision.AllowedReadOnly("dumpsys package $pkg")
            } else {
                AdbCommandDecision.Blocked("Geçersiz paket adı: $pkg")
            }
        }

        // Package uninstall/disable MUST go through AdbPackagePolicy separately
        if (lower.startsWith("pm uninstall") || lower.startsWith("pm disable") || lower.startsWith("pm clear")) {
            return AdbCommandDecision.Blocked("Paket kaldırma/devre dışı bırakma işlemleri genel shell yerine ADB Uygulama Yöneticisi üzerinden yapılmalıdır.")
        }

        return AdbCommandDecision.Blocked("Bu komut MiGoat ADB izin listesinde değil: '${cmd.take(64)}'")
    }

    fun buildSafeUserUninstallCommand(packageName: String): AdbCommandDecision {
        val policy = AdbPackagePolicy.evaluateAction(packageName)
        return if (!policy.allowed) {
            AdbCommandDecision.Blocked(policy.reason)
        } else {
            AdbCommandDecision.AllowedPackageAction(
                command = "pm uninstall --user 0 $packageName",
                packageName = packageName,
                action = "uninstall_user_0"
            )
        }
    }

    fun buildSafeUserDisableCommand(packageName: String): AdbCommandDecision {
        val policy = AdbPackagePolicy.evaluateAction(packageName)
        return if (!policy.allowed) {
            AdbCommandDecision.Blocked(policy.reason)
        } else {
            AdbCommandDecision.AllowedPackageAction(
                command = "pm disable-user --user 0 $packageName",
                packageName = packageName,
                action = "disable_user_0"
            )
        }
    }
}
