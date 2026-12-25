package com.example.ui.bootloader

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.bootloader.BootloaderApplicationHelper
import com.example.bootloader.BootloaderApplicationStatus
import com.example.bootloader.BootloaderDeviceState
import com.example.bootloader.BootloaderPolicyLinks
import com.example.bootloader.UnlockReminder
import com.example.ui.MiGoatUiState
import com.example.ui.components.AdaptiveContentContainer
import com.example.ui.components.KeyValueRow
import com.example.ui.components.MiGoatTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.ServiceCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.GraphiteBg
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.StatusSlate
import com.example.ui.theme.StatusSlateBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun BootloaderScreen(
    uiState: MiGoatUiState,
    onBack: () -> Unit,
    onQueryDevice: () -> Unit,
    onSyncNtp: () -> Unit,
    onSaveStatus: (BootloaderApplicationStatus, String) -> Unit,
    onSaveReminder: (UnlockReminder) -> Unit,
    onDeleteReminder: () -> Unit
) {
    val context = LocalContext.current
    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    val deviceState = remember(uiState.attachedDevices, uiState.targetDevice) {
        BootloaderApplicationHelper.resolveDeviceState(uiState.attachedDevices, uiState.targetDevice)
    }
    val (stateColor, stateBg) = when (deviceState) {
        BootloaderDeviceState.UNLOCKED -> StatusGreen to StatusGreenBg
        BootloaderDeviceState.LOCKED -> StatusRed to StatusRedBg
        BootloaderDeviceState.DISCONNECTED, BootloaderDeviceState.UNREADABLE -> StatusSlate to StatusSlateBg
        else -> StatusAmber to StatusAmberBg
    }

    Scaffold(
        containerColor = GraphiteBg,
        topBar = {
            MiGoatTopBar(
                title = "Bootloader Rehberi",
                subtitle = "Resmî Xiaomi Süreci, Çin Saati ve Hatırlatma",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                AdaptiveContentContainer {
                    // 1. Cihaz Durumu
                    SectionHeader(title = "1. Cihaz Durumu")
                    ServiceCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = stateColor)
                                Text(deviceState.labelTr, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            }
                            StatusPill("Fastboot Kaynağı", stateColor, stateBg)
                        }
                        Text(deviceState.detailTr, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        KeyValueRow("Referans Model (Doğrulanmadı)", uiState.referenceProfile.marketingName)
                        KeyValueRow("Fastboot product", uiState.targetDevice.product, monospaceValue = true)
                        KeyValueRow("unlocked", uiState.targetDevice.unlocked, monospaceValue = true)
                        KeyValueRow("current-slot", uiState.targetDevice.currentSlot, monospaceValue = true)
                        KeyValueRow("version-bootloader", uiState.targetDevice.versionBootloader, monospaceValue = true)
                        KeyValueRow("version-baseband", uiState.targetDevice.versionBaseband, monospaceValue = true)
                        KeyValueRow("is-userspace", uiState.targetDevice.isUserspaceFastbootd, monospaceValue = true)
                        KeyValueRow("Anti-Rollback (anti)", uiState.targetDevice.antiRollbackVersion, monospaceValue = true)
                        KeyValueRow(
                            "ADB Model (Ayrı Kaynak)",
                            if (uiState.adbSnapshot.model != "UNKNOWN") uiState.adbSnapshot.model else "ADB okunmadı",
                            monospaceValue = true
                        )
                        KeyValueRow("Kaynak Kontrol Tarihi", BootloaderPolicyLinks.SOURCE_CHECK_DATE)
                        Button(
                            onClick = onQueryDevice,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("bootloader_query_status"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
                        ) {
                            Text("Fastboot'tan Durumu Sorgula", color = TextPrimary)
                        }
                    }

                    // 2. Resmi Başvuru
                    SectionHeader(title = "2. Resmî Başvuru (Xiaomi Community)")
                    ServiceCard(containerColor = StatusRedBg, borderColor = StatusRed.copy(alpha = 0.4f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = StatusRed)
                            Text("Veri Silme ve Gizlilik", style = MaterialTheme.typography.titleSmall, color = StatusRed)
                        }
                        Text(
                            text = "Bootloader kilidini açmak tüm kullanıcı verilerini siler. MiGoat Xiaomi hesabı parolanızı, OTP kodunuzu veya token bilginizi istemez; başvuru Xiaomi'nin resmî Community uygulamasında sizin tarafınızdan yapılır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                    ServiceCard {
                        val steps = listOf(
                            "1. Xiaomi Community uygulamasını açın.",
                            "2. Resmî Xiaomi hesabınızla kendiniz oturum açın.",
                            "3. Bootloader Unlock başvuru alanını kendiniz kullanın.",
                            "4. Başvuru veya uygunluk mesajını inceleyin.",
                            "5. Gördüğünüz sonucu aşağıdan MiGoat'a manuel kaydedin.",
                            "6. Ayarlar → Geliştirici seçenekleri → Mi Unlock status ekranındaki eşleştirme adımlarını izleyin.",
                            "7. Bekleme süresi gösterildiyse tarihi yerel hatırlatma olarak kaydedin.",
                            "8. Süre dolduğunda resmî unlock işlemini Xiaomi'nin resmî aracıyla tamamlayın."
                        )
                        steps.forEach { line ->
                            Text(line, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Text(
                            "Kurallar bölgeye, yazılıma ve hesap durumuna göre değişir; sabit gün/kota vaat edilmez. Xiaomi Community ekranındaki güncel açıklamayı esas alın.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }

                    // 3. Çin Saati / Zaman Kontrolü
                    SectionHeader(title = "3. Çin Saati / Zaman Kontrolü")
                    ChinaClockSyncCard(
                        timeSyncState = uiState.timeSyncState,
                        onSyncNtp = onSyncNtp,
                        activeReminder = uiState.bootloaderRecord.reminder
                    )

                    // 4. Başvuru Hatırlatması
                    SectionHeader(title = "4. Başvuru Hatırlatması")
                    UnlockReminderCard(
                        savedReminder = uiState.bootloaderRecord.reminder,
                        scheduleMessage = uiState.reminderScheduleMessage,
                        onSaveReminder = onSaveReminder,
                        onDeleteReminder = onDeleteReminder
                    )

                    // 5. Başvuru Durumum
                    SectionHeader(title = "5. Başvuru Durumum")
                    ManualApplicationStatusCard(
                        record = uiState.bootloaderRecord,
                        onSaveStatus = onSaveStatus
                    )

                    // 6. Xiaomi Resmi Kaynakları
                    SectionHeader(title = "6. Xiaomi Resmî Kaynakları")
                    ServiceCard {
                        listOf(
                            "Xiaomi Community (Resmî)" to BootloaderPolicyLinks.XIAOMI_COMMUNITY_GLOBAL,
                            "Xiaomi Türkiye Bootloader SSS (KA-773778)" to BootloaderPolicyLinks.XIAOMI_TR_FAQ,
                            "Xiaomi Global Bootloader SSS (KA-07238)" to BootloaderPolicyLinks.XIAOMI_GLOBAL_FAQ
                        ).forEach { (title, url) ->
                            OutlinedButton(
                                onClick = { openUrl(url) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, CardBorder)
                            ) {
                                Text(title, color = TextPrimary, modifier = Modifier.weight(1f))
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextSecondary)
                            }
                        }
                    }

                    ServiceCard(containerColor = StatusAmberBg, borderColor = StatusAmber.copy(alpha = 0.35f)) {
                        Text(
                            text = "Kilitleme Politikası: MiGoat içinde bootloader yeniden kilitleme seçeneği bulunmaz ve desteklenmez. Başvuru takip modülü Flash güvenlik kapılarından tamamen bağımsızdır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusAmber
                        )
                    }
                }
            }
        }
    }
}
