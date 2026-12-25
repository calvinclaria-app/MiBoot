package com.example.bootloader

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.security.EncryptedTechnicianVault
import java.util.Calendar
import java.util.TimeZone

sealed class ReminderScheduleResult {
    data class ScheduledExact(val triggerEpochMillis: Long, val message: String) : ReminderScheduleResult()
    data class ScheduledBestEffort(val triggerEpochMillis: Long, val message: String) : ReminderScheduleResult()
    data class Rejected(val reason: String) : ReminderScheduleResult()
}

/**
 * Pure JVM-testable schedule math for Asia/Shanghai and local timezone reminders.
 * Never performs any network request or automated unlock submission.
 */
object ReminderScheduleCalculator {

    fun toEpochMillis(
        year: Int,
        monthZeroBased: Int,
        dayOfMonth: Int,
        hourOfDay: Int,
        minute: Int,
        zoneId: String
    ): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(zoneId)).apply {
            clear()
            set(year, monthZeroBased, dayOfMonth, hourOfDay, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun validateTrigger(
        reminder: UnlockReminder,
        nowEpochMillis: Long
    ): Long? {
        val trigger = reminder.triggerEpochMillis
        return if (trigger > nowEpochMillis) trigger else null
    }
}

/**
 * Schedules privacy-friendly local Android notifications using AlarmManager.
 * Uses setExactAndAllowWhileIdle only when permitted; otherwise transparently falls
 * back to best-effort setAndAllowWhileIdle without requesting restricted permissions.
 * NEVER sends automated HTTP POST requests to Xiaomi.
 */
class UnlockReminderScheduler(private val context: Context) {

    fun schedule(
        reminder: UnlockReminder,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): ReminderScheduleResult {
        val triggerMs = ReminderScheduleCalculator.validateTrigger(reminder, nowEpochMillis)
            ?: return ReminderScheduleResult.Rejected(
                "Seçilen tarih/saat (ve erken uyarı süresi) geçmişte kalıyor. İleri bir zaman seçin."
            )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return ReminderScheduleResult.Rejected("Sistem AlarmManager hizmetine erişilemedi.")

        val pendingIntent = buildReceiverPendingIntent(context)
        val hasNotifPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val permSuffix = if (!hasNotifPerm) " (Bildirim izni verilmedi; uyarı görünmeyebilir.)" else ""

        val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        return try {
            if (canUseExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pendingIntent)
                ReminderScheduleResult.ScheduledExact(
                    triggerEpochMillis = triggerMs,
                    message = "Yerel hatırlatma planlandı (kesin alarm modu). Başvuru otomatik gönderilmez.$permSuffix"
                )
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pendingIntent)
                ReminderScheduleResult.ScheduledBestEffort(
                    triggerEpochMillis = triggerMs,
                    message = "Kesin alarm izni yok; en iyi çaba (esnek) yerel hatırlatma planlandı.$permSuffix"
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pendingIntent)
            ReminderScheduleResult.ScheduledBestEffort(
                triggerEpochMillis = triggerMs,
                message = "Kesin alarm kısıtlandı; en iyi çaba (esnek) yerel hatırlatma planlandı.$permSuffix"
            )
        }
    }

    fun cancel() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildReceiverPendingIntent(context))
    }

    companion object {
        const val CHANNEL_ID = "migoat_bootloader_reminders"
        private const val REQUEST_CODE = 4801

        fun buildReceiverPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, UnlockReminderReceiver::class.java)
            return PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Bootloader Hatırlatmaları",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Kullanıcının kaydettiği resmî Xiaomi Community başvuru hatırlatmaları"
                }
                nm.createNotificationChannel(channel)
            }
        }
    }
}

/**
 * Privacy-friendly local notification receiver.
 * Shows NO Xiaomi account name, phone number, token, or user note in notification text.
 * Tapping opens the official Xiaomi Community portal so the user completes the step manually.
 */
class UnlockReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        UnlockReminderScheduler.ensureChannel(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val openCommunity = Intent(Intent.ACTION_VIEW, Uri.parse(BootloaderPolicyLinks.XIAOMI_COMMUNITY_GLOBAL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            4802,
            openCommunity,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, UnlockReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Bootloader Başvuru Hatırlatması")
            .setContentText("Kaydettiğiniz zaman yaklaştı. Resmî işlemi Xiaomi Community uygulamasında tamamlayın.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        runCatching { nm.notify(4801, notification) }
    }
}

/**
 * Re-schedules any user-saved future reminder after device reboot.
 */
class UnlockReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val store = BootloaderTrackerStore(EncryptedTechnicianVault(context))
        val reminder = store.load().reminder ?: return
        UnlockReminderScheduler(context).schedule(reminder)
    }
}
