package com.example.ui.miflash

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.rom.RomArchiveInspector
import com.example.flash.FlashFileStatus
import com.example.flash.FlashSessionPhase
import com.example.flash.FlashSessionState
import com.example.ui.components.AdaptiveContentContainer
import com.example.ui.components.KeyValueRow
import com.example.ui.components.MiGoatTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.ServiceCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardElevated
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.GraphiteBg
import com.example.ui.theme.JetBrainsMonoFamily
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FlashExecutionScreen(
    session: FlashSessionState,
    hostBatteryPercent: Int,
    hostCharging: Boolean,
    targetBatteryPercent: Int?,
    usbPermissionGranted: Boolean,
    usbConnected: Boolean,
    onRequestCancel: () -> Unit,
    onBack: () -> Unit
) {
    val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    Scaffold(
        containerColor = GraphiteBg,
        topBar = {
            MiGoatTopBar(
                title = "Canlı Flash İşlem Ekranı",
                subtitle = session.phase.labelTr,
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
                    // Top status card (Host & Target strictly separated)
                    ServiceCard(borderColor = when (session.phase) {
                        FlashSessionPhase.COMPLETED -> StatusGreen.copy(alpha = 0.5f)
                        FlashSessionPhase.FAILED, FlashSessionPhase.DISCONNECTED -> StatusRed.copy(alpha = 0.5f)
                        else -> StatusAmber.copy(alpha = 0.45f)
                    }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("İşlem Durumu", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            StatusPill(
                                label = if (session.simulatedTransport) "SIMÜLASYON" else "DONANIMDA DOĞRULANMADI",
                                color = StatusAmber,
                                backgroundColor = StatusAmberBg
                            )
                        }
                        KeyValueRow("Genel Durum", session.phase.labelTr)
                        KeyValueRow("Aktif İşlem", session.activeOperation)
                        KeyValueRow("Hedef Model / Codename", session.targetProduct, monospaceValue = true)
                        KeyValueRow("ROM / Bölge", "${session.romLabel} (${session.regionLabel})")
                        KeyValueRow("Fastboot Modu", session.fastbootModeLabel)
                        KeyValueRow("OTG / USB İzin", "${if (usbConnected) "Bağlı" else "Bağlı değil"} • ${if (usbPermissionGranted) "İzin Verildi" else "İzin Yok"}")
                        KeyValueRow("Host Pil", "${if (hostBatteryPercent >= 0) "%$hostBatteryPercent" else "UNKNOWN"}${if (hostCharging) " (Şarjda)" else ""}")
                        KeyValueRow(
                            "Hedef Pil",
                            targetBatteryPercent?.let { "%$it" } ?: "Okunamıyor / Fastboot API sağlamıyor"
                        )
                        session.errorMessage?.let {
                            Text("Hata: $it", style = MaterialTheme.typography.bodySmall, color = StatusRed)
                        }
                    }

                    // Terminal 1: Transferred files & partition writes
                    SectionHeader(
                        title = "1. Terminal — Aktarılan Dosyalar",
                        subtitle = "RAM transferi ile bootloader OKAY yazma yanıtı ayrı gösterilir"
                    )
                    ServiceCard(containerColor = CardElevated) {
                        if (session.files.isEmpty()) {
                            Text(
                                "Henüz yürütülen dosya/bölüm kaydı yok. Tüm güvenlik kapıları geçilmeden aktarım başlamaz.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        } else {
                            session.files.forEach { file ->
                                val (pillColor, pillBg) = when (file.status) {
                                    FlashFileStatus.OKAY -> StatusGreen to StatusGreenBg
                                    FlashFileStatus.FAILED, FlashFileStatus.UNKNOWN_INTERRUPTED -> StatusRed to StatusRedBg
                                    FlashFileStatus.DOWNLOADING_TO_RAM, FlashFileStatus.WRITING_PARTITION, FlashFileStatus.DOWNLOADED_TO_RAM -> StatusAmber to StatusAmberBg
                                    else -> StatusSlate to StatusSlateBg
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${file.fileName} → ${file.partition}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily), color = TextPrimary)
                                        StatusPill(file.status.labelTr, pillColor, pillBg)
                                    }
                                    KeyValueRow(
                                        "Boyut / Aktarılan",
                                        "${RomArchiveInspector.formatBytes(file.transferredBytes)} / ${RomArchiveInspector.formatBytes(file.totalBytes)}",
                                        monospaceValue = true
                                    )
                                    KeyValueRow("Transfer", file.transferResult)
                                    KeyValueRow("Yazma Yanıtı", file.writeResponse, monospaceValue = true)
                                    if (file.startedAtMillis != null) {
                                        val endTxt = file.finishedAtMillis?.let { timeFmt.format(Date(it)) } ?: "devam"
                                        KeyValueRow("Zaman", "${timeFmt.format(Date(file.startedAtMillis))} → $endTxt", monospaceValue = true)
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }
                    }

                    // Terminal 2: Live speed and progress
                    SectionHeader(
                        title = "2. Terminal — Canlı Hız ve Aktarım",
                        subtitle = "Gerçek bayt/zaman farkından yumuşatılarak hesaplanır (boşta 0 KB/s)"
                    )
                    ServiceCard(containerColor = CardElevated) {
                        KeyValueRow("Gerçek Aktarım Hızı", session.speedLabel, monospaceValue = true)
                        KeyValueRow(
                            "Anlık / Toplam",
                            "${RomArchiveInspector.formatBytes(session.currentTransferredBytes)} / ${RomArchiveInspector.formatBytes(session.currentTotalBytes)}",
                            monospaceValue = true
                        )
                        KeyValueRow("Yüzde", "${(session.progressFraction * 100f).toInt()}%", monospaceValue = true)
                        KeyValueRow(
                            "Tahmini Kalan Süre",
                            session.estimatedRemainingSeconds?.let { "${it} sn" } ?: "Bekliyor",
                            monospaceValue = true
                        )
                        LinearProgressIndicator(
                            progress = { session.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp),
                            color = CrimsonAccent,
                            trackColor = CardBorder
                        )
                    }

                    // Masked terminal logs
                    SectionHeader(title = "Komut & Yanıt Günlüğü (${session.terminalLogs.size})")
                    ServiceCard {
                        if (session.terminalLogs.isEmpty()) {
                            Text("Günlük kaydı bekleniyor...", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        } else {
                            session.terminalLogs.takeLast(40).forEach { entry ->
                                Text(
                                    text = "[${timeFmt.format(Date(entry.timestampMillis))}] [${entry.stepName}] ${entry.maskedCommand} → ${entry.response}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = if (entry.isError) StatusRed else TextSecondary
                                )
                            }
                        }
                    }

                    if (session.phase == FlashSessionPhase.RUNNING) {
                        OutlinedButton(
                            onClick = onRequestCancel,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("flash_execution_cancel_btn"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, StatusAmber)
                        ) {
                            Text("Güvenli Komut Sınırında İptal İste", color = StatusAmber)
                        }
                        Text(
                            "Uyarı: Aktarım ortasında ani USB çekmek cihazı bozabilir; iptal yalnızca güvenli komut sınırında uygulanır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusAmber
                        )
                    }
                }
            }
        }
    }
}
