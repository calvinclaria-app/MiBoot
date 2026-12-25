package com.example.ui.bootloader

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.bootloader.BootloaderApplicationHelper
import com.example.bootloader.BootloaderApplicationStatus
import com.example.bootloader.BootloaderPolicyLinks
import com.example.bootloader.BootloaderTrackerRecord
import com.example.bootloader.ReminderScheduleCalculator
import com.example.bootloader.TimeConfidence
import com.example.bootloader.TimeSyncService
import com.example.bootloader.TimeSyncState
import com.example.bootloader.UnlockReminder
import com.example.ui.components.KeyValueRow
import com.example.ui.components.ServiceCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardElevated
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusSlate
import com.example.ui.theme.StatusSlateBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.TimeZone

@Composable
fun ChinaClockSyncCard(
    timeSyncState: TimeSyncState,
    onSyncNtp: () -> Unit,
    activeReminder: UnlockReminder?
) {
    var tickWallMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var tickElapsedMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    LaunchedEffect(Unit) {
        while (true) {
            tickWallMs = System.currentTimeMillis()
            tickElapsedMs = SystemClock.elapsedRealtime()
            delay(250L)
        }
    }

    val estimatedNowMs = timeSyncState.estimatedNowMillis(tickElapsedMs, tickWallMs)
    val chinaTz = remember { TimeSyncService.chinaTimeZone() }
    val utcTz = remember { TimeSyncService.utcTimeZone() }
    val localTz = remember { TimeZone.getDefault() }

    val (badgeColor, badgeBg) = when (timeSyncState.confidence) {
        TimeConfidence.VERIFIED -> StatusGreen to StatusGreenBg
        TimeConfidence.PARTIAL -> StatusAmber to StatusAmberBg
        TimeConfidence.UNAVAILABLE -> StatusSlate to StatusSlateBg
    }

    ServiceCard(containerColor = CardElevated) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Schedule, contentDescription = null, tint = StatusAmber)
                Text("Çin Saati (Asia/Shanghai)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            }
            StatusPill(timeSyncState.confidence.labelTr, badgeColor, badgeBg)
        }

        KeyValueRow(
            "Çin Saati (CST)",
            BootloaderApplicationHelper.formatTimeOnly(estimatedNowMs, chinaTz, includeMillis = true),
            monospaceValue = true,
            valueColor = if (timeSyncState.isNtpVerified) StatusGreen else TextPrimary
        )
        KeyValueRow("UTC", BootloaderApplicationHelper.formatTimeOnly(estimatedNowMs, utcTz, includeMillis = false), monospaceValue = true)
        KeyValueRow("Yerel Saat", BootloaderApplicationHelper.formatTimeOnly(tickWallMs, localTz, includeMillis = false), monospaceValue = true)
        KeyValueRow(
            "NTP Offset Tahmini",
            if (timeSyncState.isNtpVerified) BootloaderApplicationHelper.formatSignedOffset(timeSyncState.offsetMs) else "Ölçülmedi",
            monospaceValue = true
        )
        KeyValueRow(
            "Sapma / Kaynak",
            if (timeSyncState.acceptedSamples.isNotEmpty()) "${timeSyncState.jitterMs} ms • ${timeSyncState.acceptedSamples.size} kaynak" else "0 kaynak",
            monospaceValue = true
        )
        if (timeSyncState.acceptedSamples.isNotEmpty()) {
            KeyValueRow(
                "NTP Sunucuları",
                timeSyncState.acceptedSamples.joinToString(", ") { it.serverHost },
                monospaceValue = true
            )
        }
        timeSyncState.lastSyncWallClockMs?.let { syncedAt ->
            KeyValueRow("Son Kontrol", BootloaderApplicationHelper.formatInstant(syncedAt, localTz), monospaceValue = true)
        }
        activeReminder?.let { rem ->
            val remMs = rem.targetEpochMillis - estimatedNowMs
            KeyValueRow(
                "Hatırlatma Geri Sayımı",
                BootloaderApplicationHelper.formatCountdown(remMs),
                monospaceValue = true,
                valueColor = if (remMs > 0L) StatusAmber else StatusGreen
            )
        }
        Text(timeSyncState.statusMessage, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(
            "Başvuru gönderimi otomatik yapılmaz; NTP yalnızca zaman gösterimi ve yerel hatırlatma içindir.",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )

        Button(
            onClick = onSyncNtp,
            enabled = !timeSyncState.isSyncing,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("bootloader_sync_ntp_btn"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
        ) {
            if (timeSyncState.isSyncing) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = TextPrimary, strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("NTP Kontrol Ediliyor...", color = TextPrimary)
            } else {
                Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("NTP ile Saati Kontrol Et", color = TextPrimary)
            }
        }
    }
}

@Composable
fun UnlockReminderCard(
    savedReminder: UnlockReminder?,
    scheduleMessage: String?,
    onSaveReminder: (UnlockReminder) -> Unit,
    onDeleteReminder: () -> Unit
) {
    val context = LocalContext.current
    var useShanghaiZone by remember(savedReminder?.zoneId) {
        mutableStateOf(savedReminder?.zoneId != TimeZone.getDefault().id)
    }
    val activeZoneId = if (useShanghaiZone) {
        BootloaderPolicyLinks.CHINA_STANDARD_TIME_ZONE_ID
    } else {
        TimeZone.getDefault().id
    }
    val initialCal = remember(savedReminder?.targetEpochMillis, activeZoneId) {
        Calendar.getInstance(TimeZone.getTimeZone(activeZoneId)).apply {
            if (savedReminder != null) {
                timeInMillis = savedReminder.targetEpochMillis
            } else {
                add(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
            }
        }
    }

    var year by remember(savedReminder) { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var month by remember(savedReminder) { mutableIntStateOf(initialCal.get(Calendar.MONTH)) }
    var day by remember(savedReminder) { mutableIntStateOf(initialCal.get(Calendar.DAY_OF_MONTH)) }
    var hour by remember(savedReminder) { mutableIntStateOf(initialCal.get(Calendar.HOUR_OF_DAY)) }
    var minute by remember(savedReminder) { mutableIntStateOf(initialCal.get(Calendar.MINUTE)) }
    var leadMinutes by remember(savedReminder) { mutableIntStateOf(savedReminder?.leadMinutes ?: 5) }
    var note by remember(savedReminder) { mutableStateOf(savedReminder?.note.orEmpty()) }
    var pendingSave by remember { mutableStateOf(false) }

    fun commitSave() {
        val targetMs = ReminderScheduleCalculator.toEpochMillis(year, month, day, hour, minute, activeZoneId)
        onSaveReminder(
            UnlockReminder(
                targetEpochMillis = targetMs,
                zoneId = activeZoneId,
                leadMinutes = leadMinutes,
                note = note.trim()
            )
        )
    }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
        if (pendingSave) {
            pendingSave = false
            commitSave()
        }
    }

    ServiceCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Alarm, contentDescription = null, tint = StatusAmber)
            Text("Yerel Başvuru Hatırlatması", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        }
        Text(
            "Xiaomi Community ekranında gördüğünüz tarihi girin. Hatırlatma bildirimi hesap adı/telefon/not içermez ve otomatik başvuru göndermez.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = useShanghaiZone,
                onClick = { useShanghaiZone = true },
                label = { Text("Asia/Shanghai") },
                modifier = Modifier.testTag("reminder_zone_shanghai")
            )
            FilterChip(
                selected = !useShanghaiZone,
                onClick = { useShanghaiZone = false },
                label = { Text("Yerel Saat") },
                modifier = Modifier.testTag("reminder_zone_local")
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    DatePickerDialog(context, { _, y, m, d -> year = y; month = m; day = d }, year, month, day).show()
                },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Text("%04d-%02d-%02d".format(year, month + 1, day), color = TextPrimary)
            }
            OutlinedButton(
                onClick = {
                    TimePickerDialog(context, { _, h, min -> hour = h; minute = min }, hour, minute, true).show()
                },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Text("%02d:%02d".format(hour, minute), color = TextPrimary)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(15, 5, 1).forEach { lead ->
                FilterChip(
                    selected = leadMinutes == lead,
                    onClick = { leadMinutes = lead },
                    label = { Text("$lead dk önce") }
                )
            }
        }

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Kısa not (kişisel bilgi/parola yazmayın)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        savedReminder?.let { rem ->
            val targetTz = TimeZone.getTimeZone(rem.zoneId)
            KeyValueRow(
                "Kayıtlı Hedef",
                "${BootloaderApplicationHelper.formatInstant(rem.targetEpochMillis, targetTz)} (${rem.zoneId})",
                monospaceValue = true
            )
        }
        scheduleMessage?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = StatusAmber)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val needsNotifPerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    if (needsNotifPerm) {
                        pendingSave = true
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        commitSave()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("bootloader_save_reminder_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
            ) {
                Text("Hatırlatmayı Kaydet", color = TextPrimary)
            }
            if (savedReminder != null) {
                OutlinedButton(
                    onClick = onDeleteReminder,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("bootloader_delete_reminder_btn"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Hatırlatmayı sil", tint = StatusRed)
                }
            }
        }
    }
}

@Composable
fun ManualApplicationStatusCard(
    record: BootloaderTrackerRecord,
    onSaveStatus: (BootloaderApplicationStatus, String) -> Unit
) {
    var selectedStatus by remember(record.status) { mutableStateOf(record.status) }
    var pastedMessage by remember(record.statusNote) { mutableStateOf(record.statusNote) }
    var localGuidance by remember { mutableStateOf<String?>(null) }

    ServiceCard {
        StatusPill(record.userSelectedAttribution, StatusAmber, StatusAmberBg)
        Text(
            "Xiaomi Community ekranında gördüğünüz sonucu seçin. MiGoat sunucu doğrulaması yapmaz ve hiçbir zaman otomatik onaylı göstermez.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BootloaderApplicationStatus.entries.forEach { st ->
                FilterChip(
                    selected = selectedStatus == st,
                    onClick = { selectedStatus = st },
                    label = { Text(st.labelTr, maxLines = 1) },
                    modifier = Modifier.testTag("bootloader_status_${st.name.lowercase()}")
                )
            }
        }
        OutlinedTextField(
            value = pastedMessage,
            onValueChange = { pastedMessage = it },
            label = { Text("İsteğe bağlı başvuru mesajı (redakte edilerek saklanır)") },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 3
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onSaveStatus(selectedStatus, pastedMessage) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("bootloader_save_status_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
            ) {
                Text("Durumu Kaydet (Şifreli)", color = TextPrimary)
            }
            OutlinedButton(
                onClick = {
                    localGuidance = BootloaderApplicationHelper.interpretPastedCommunityMessage(pastedMessage)
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("bootloader_interpret_msg_btn"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Text("Yerel Yorumla", color = TextPrimary)
            }
        }
        localGuidance?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Text(
            "Gizlilik: Xiaomi hesabı parolası, SMS/OTP kodu, serviceToken veya cookie hiçbir zaman istenmez ve saklanmaz.",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
    }
}
