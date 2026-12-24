package com.example.ui.romhealth

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.model.RomSuitability
import com.example.data.rom.RomArchiveInspector
import com.example.ui.MiGoatUiState
import com.example.ui.components.AdaptiveContentContainer
import com.example.ui.components.KeyValueRow
import com.example.ui.components.MiGoatTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.ServiceCard
import com.example.ui.components.StatusIcon
import com.example.ui.components.StatusPill
import com.example.ui.components.StructuredErrorCard
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.GraphiteBg
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun RomHealthScreen(
    uiState: MiGoatUiState,
    onBack: () -> Unit,
    onArchivePicked: (Uri) -> Unit,
    onFolderPicked: (Uri) -> Unit
) {
    val context = LocalContext.current
    val archiveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onArchivePicked(uri)
    }
    val folderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) onFolderPicked(uri)
    }

    Scaffold(
        containerColor = GraphiteBg,
        topBar = {
            MiGoatTopBar(
                title = "ROM Sağlığı",
                subtitle = "Canlı Paket & SHA-256 Analizi",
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { archiveLauncher.launch(arrayOf("*/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("rom_health_pick_archive"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(".TGZ / .ZIP", color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = { folderLauncher.launch(null) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("rom_health_pick_folder"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ROM Klasörü", color = TextPrimary)
                        }
                    }

                    if (uiState.isScanningRom) {
                        ServiceCard {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = CrimsonAccent, strokeWidth = 2.dp)
                                Text(uiState.romScanStatus.ifBlank { "Paket analiz ediliyor..." }, color = TextPrimary)
                            }
                        }
                    }

                    val report = uiState.romHealthReport
                    val manifest = uiState.romManifest

                    if (report != null && manifest != null) {
                        val (pillColor, pillBg) = when (report.suitability) {
                            RomSuitability.SUITABLE -> StatusGreen to StatusGreenBg
                            RomSuitability.CONDITIONAL -> StatusAmber to StatusAmberBg
                            RomSuitability.UNSUITABLE -> StatusRed to StatusRedBg
                        }
                        ServiceCard(containerColor = pillBg, borderColor = pillColor.copy(alpha = 0.45f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Genel Sonuç", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                StatusPill(label = report.suitability.labelTr, color = pillColor, backgroundColor = pillBg)
                            }
                            Text(report.summaryMessage, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Text(report.caveatNote, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }

                        manifest.errors.forEach { StructuredErrorCard(it) }

                        SectionHeader(title = "Doğrulama Adımları")
                        ServiceCard {
                            report.checks.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    StatusIcon(item.status, modifier = Modifier.padding(top = 2.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(item.value, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        Text(item.detail, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                    }
                                }
                            }
                        }

                        if (manifest.images.isNotEmpty()) {
                            SectionHeader(title = "Bulunan İmajlar (${manifest.images.size})")
                            manifest.images.take(25).forEach { img ->
                                ServiceCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        StatusIcon(img.status)
                                        Text(img.fileName, style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f))
                                        Text(RomArchiveInspector.formatBytes(img.sizeBytes), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                    img.sha256?.let { hash ->
                                        KeyValueRow("SHA-256", hash, monospaceValue = true)
                                    }
                                    Text(img.note, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                }
                            }
                        }
                    } else {
                        ServiceCard {
                            Text("Henüz taranmış ROM yok", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                text = "Bir Fastboot ROM (.tgz/.tar.gz), Recovery/OTA (.zip) veya önceden çıkarılmış ROM klasörü seçin. MiGoat paket türünü, metadata'yı, betik güvenliğini ve SHA-256 özetini canlı hesaplar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    SectionHeader(title = "HyperOS 4 Kaynak Notu")
                    ServiceCard {
                        Text(
                            text = "HyperOS 4 tüm Xiaomi / Redmi / POCO modellerine evrensel olarak sunulmaz. Sabit veya eksiksiz olduğu iddia edilen cihaz listesi gömülmez.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "Son kaynak kontrol tarihi: 2026-12-24",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.mi.com/global/hyperos/")))
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Text("Resmî Xiaomi HyperOS Sayfası", color = TextPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}
