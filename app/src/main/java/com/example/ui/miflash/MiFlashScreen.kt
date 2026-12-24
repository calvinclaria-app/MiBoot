package com.example.ui.miflash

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
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.model.CheckStatus
import com.example.core.model.FlashOption
import com.example.core.model.ProtocolMode
import com.example.data.rom.RomArchiveInspector
import com.example.diagnostics.LocalDiagnosticAssistant
import com.example.diagnostics.MiFlashErrorCode
import com.example.ui.MiGoatUiState
import com.example.ui.components.AdaptiveContentContainer
import com.example.ui.components.KeyValueRow
import com.example.ui.components.MiGoatTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.ServiceCard
import com.example.ui.components.StatusIcon
import com.example.ui.components.StatusPill
import com.example.ui.components.StructuredErrorCard
import com.example.ui.services.AiDiagnosticResultCard
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardElevated
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.GraphiteBg
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MiFlashScreen(
    uiState: MiGoatUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onRequestPermission: (String) -> Unit,
    onQueryDevice: () -> Unit,
    onArchivePicked: (android.net.Uri) -> Unit,
    onFolderPicked: (android.net.Uri) -> Unit,
    onSelectOption: (FlashOption) -> Unit,
    onDataWipeConfirmed: (Boolean) -> Unit,
    onFinalApproved: (Boolean) -> Unit,
    onOpenSettingsAction: (String) -> Unit,
    onOpenFlashExecution: () -> Unit
) {
    val localAssistant = remember { LocalDiagnosticAssistant() }
    var selectedErrorCode by remember { mutableStateOf<MiFlashErrorCode?>(null) }
    val archiveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onArchivePicked(uri)
    }
    val folderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) onFolderPicked(uri)
    }

    val fastbootDev = uiState.attachedDevices.firstOrNull {
        it.detectedMode == ProtocolMode.FASTBOOT_BOOTLOADER || it.detectedMode == ProtocolMode.FASTBOOTD
    }

    Scaffold(
        containerColor = GraphiteBg,
        topBar = {
            MiGoatTopBar(
                title = "Mi Flash Tool",
                subtitle = "Ana Servis & Güvenli Flash Paneli",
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
                    uiState.lastError?.let { StructuredErrorCard(it) }

                    // A. Health checks
                    SectionHeader(title = "A. Sağlık Kontrolleri", subtitle = "Host telefon ve bağlantı ön kontrolü")
                    ServiceCard {
                        uiState.healthChecks.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatusIcon(item.status, modifier = Modifier.padding(top = 2.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(item.value, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    if (item.settingsAction != null && item.actionLabel != null) {
                                        OutlinedButton(
                                            onClick = { onOpenSettingsAction(item.settingsAction) },
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .height(48.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, CardBorder)
                                        ) {
                                            Text(item.actionLabel, color = TextPrimary, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = onRefresh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("miflash_refresh_health"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Text("Kontrolleri Yenile", color = TextPrimary)
                        }
                    }

                    // B. Target device visibility
                    SectionHeader(title = "B. Hedef Cihaz Görünürlüğü", badge = "Fiziksel test edilmedi")
                    ServiceCard {
                        val d = uiState.targetDevice
                        KeyValueRow("Mod", d.protocolMode.labelTr)
                        KeyValueRow("Üretici", d.manufacturer)
                        KeyValueRow("Product / Codename", d.product, monospaceValue = true)
                        KeyValueRow("Fastboot / Bootloader", d.versionBootloader, monospaceValue = true)
                        KeyValueRow("Bootloader Unlocked", d.unlocked, monospaceValue = true)
                        KeyValueRow("Aktif Slot", d.currentSlot, monospaceValue = true)
                        KeyValueRow(
                            "Max Download Size",
                            d.maxDownloadSizeBytes?.let { "${RomArchiveInspector.formatBytes(it)} (${d.maxDownloadSizeRaw})" }
                                ?: d.maxDownloadSizeRaw,
                            monospaceValue = true
                        )
                        KeyValueRow("Anti-Rollback (anti)", d.antiRollbackVersion, monospaceValue = true)
                        KeyValueRow("USB Bilgisi", d.usbInfo, monospaceValue = true)

                        if (fastbootDev != null && !fastbootDev.hasPermission) {
                            Button(
                                onClick = { onRequestPermission(fastbootDev.deviceName) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
                            ) {
                                Text("Fastboot USB İznini Onayla", color = TextPrimary)
                            }
                        } else {
                            Button(
                                onClick = onQueryDevice,
                                enabled = !uiState.isQueryingDevice,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("miflash_query_device"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
                            ) {
                                if (uiState.isQueryingDevice) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = TextPrimary, strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text("Gerçek Cihaz Bilgilerini Oku (getvar)", color = TextPrimary)
                            }
                        }
                    }

                    // C. ROM selection
                    SectionHeader(title = "C. ROM Arşivi veya Klasörü", subtitle = "fastboot.exe klasörü değil, ROM paketi seçin")
                    ServiceCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { archiveLauncher.launch(arrayOf("*/*")) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("miflash_pick_tgz"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, CardBorder)
                            ) {
                                Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(".TGZ Seç", color = TextPrimary)
                            }
                            OutlinedButton(
                                onClick = { folderLauncher.launch(null) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("miflash_pick_folder"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, CardBorder)
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Klasör Seç", color = TextPrimary)
                            }
                        }

                        if (uiState.isScanningRom) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = CrimsonBright, strokeWidth = 2.dp)
                                Text(uiState.romScanStatus.ifBlank { "Taranıyor..." }, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }

                        uiState.romManifest?.let { manifest ->
                            KeyValueRow("Seçili Paket", manifest.sourceLabel)
                            KeyValueRow("Tür", manifest.packageType.labelTr)
                            KeyValueRow("Codename / Bölge", "${manifest.codenameCandidate ?: "UNKNOWN"} / ${manifest.regionCandidate ?: "UNKNOWN"}")
                            KeyValueRow("images/ Dosyaları", "${manifest.images.size} imaj")
                            KeyValueRow("Betik Analizi", "${manifest.scripts.size} betik (çalıştırılmadı)")
                            manifest.errors.forEach { StructuredErrorCard(it) }
                            manifest.warnings.forEach { w ->
                                Text("• $w", style = MaterialTheme.typography.bodySmall, color = StatusAmber)
                            }
                        } ?: Text(
                            text = "Henüz ROM paketi seçilmedi. Arşiv içindeki .bat / .sh dosyaları asla çalıştırılmaz; yalnızca güvenli ayrıştırılır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }

                    // ROM Finder (manual web redirection — no fake JSON API)
                    SectionHeader(
                        title = "ROM Bulucu (Manuel Web Kaynağı)",
                        subtitle = "Doğrulanmış donanım codename'i önceliklidir"
                    )
                    RomFinderCard(
                        hardwareProduct = uiState.targetDevice.product,
                        referenceCodename = uiState.referenceProfile.reportedCodename
                    )

                    // D. Flash options (no bootloader relocking option)
                    SectionHeader(
                        title = "D. Flash Seçenekleri",
                        subtitle = "Bootloader kilitleme seçeneği güvenlik nedeniyle kaldırılmıştır"
                    )
                    ServiceCard {
                        FlashOption.entries.forEach { opt ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = uiState.selectedFlashOption == opt,
                                    onClick = { onSelectOption(opt) },
                                    colors = RadioButtonDefaults.colors(selectedColor = CrimsonAccent)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = opt.labelTr,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = when (opt) {
                                            FlashOption.SAVE_USER_DATA -> "Mümkünse kullanıcı verilerini korumaya çalışır; yalnızca uyumlu profillerde önerilir."
                                            FlashOption.CLEAN_ALL -> "Tüm kullanıcı verilerini siler. Yalnızca doğrulanmış codename, bölge ve 23 güvenlik kapısı geçilirse açılır."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                            }
                        }

                        if (uiState.selectedFlashOption.wipesUserData) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = uiState.userConfirmedDataWipe,
                                    onCheckedChange = onDataWipeConfirmed,
                                    colors = CheckboxDefaults.colors(checkedColor = CrimsonAccent)
                                )
                                Text(
                                    text = "Tüm kullanıcı verilerinin silineceğini anladım ve yedeğimi aldım.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = uiState.finalUserApproved,
                                onCheckedChange = onFinalApproved,
                                colors = CheckboxDefaults.colors(checkedColor = CrimsonAccent)
                            )
                            Text(
                                text = "Flash planını ve riskleri kontrol ettim.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }

                    // Safety Gates (23 strict mandatory gates)
                    SectionHeader(
                        title = "Güvenlik Motoru — ${uiState.safetyGates.size} Flash Kapısı",
                        subtitle = "UNKNOWN, WARNING veya FAIL olan tek kapı bile flash'ı engeller"
                    )
                    ServiceCard {
                        uiState.safetyGates.forEach { gate ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusIcon(gate.status, modifier = Modifier.padding(top = 2.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${gate.index}. ${gate.title}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(gate.detail, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                }
                            }
                        }
                    }

                    // AI Sorun Analizi (local deterministic assistant)
                    SectionHeader(
                        title = "AI Sorun Analizi (Yerel)",
                        subtitle = "Hata kodu seçin veya son hatayı inceleyin — kapıları asla atlatmaz"
                    )
                    ServiceCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Psychology, contentDescription = null, tint = StatusAmber)
                            Text("MiFlash / Fastboot Hata Açıklayıcı", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MiFlashErrorCode.entries.forEach { code ->
                                FilterChip(
                                    selected = selectedErrorCode == code,
                                    onClick = { selectedErrorCode = if (selectedErrorCode == code) null else code },
                                    label = { Text(code.titleTr, maxLines = 1) },
                                    modifier = Modifier.testTag("miflash_ai_err_${code.name.lowercase()}")
                                )
                            }
                        }
                        val activeAiResult = selectedErrorCode?.let {
                            localAssistant.analyzeMiFlashError(it.code, uiState.lastError?.whatHappened ?: "")
                        }
                        if (activeAiResult != null) {
                            AiDiagnosticResultCard(activeAiResult)
                        } else if (uiState.lastError != null) {
                            Text(
                                text = "Aktif hata için yukarıdan en yakın hata kodunu seçerek yerel teşhis önerilerini görüntüleyin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusAmber
                            )
                        } else {
                            Text(
                                text = "Uzak LLM yapılandırılmadı; analiz tamamen yerel kural tabanlı çalışır.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }

                    // E. Flash execution & live dual-terminal entry
                    SectionHeader(title = "E. İşlem Planı ve Flash Başlatma")
                    ServiceCard(
                        containerColor = CardElevated,
                        borderColor = StatusRed.copy(alpha = 0.4f)
                    ) {
                        val plan = uiState.flashPlan
                        if (plan != null) {
                            KeyValueRow("Seçenek", plan.option.labelTr)
                            KeyValueRow("Değiştirilecek Bölümler", if (plan.affectedPartitions.isEmpty()) "Henüz plan yok" else plan.affectedPartitions.joinToString(", "))
                            KeyValueRow("Veri Silme", if (plan.wipesData) "EVET (Tüm veriler silinir)" else "Hayır", valueColor = if (plan.wipesData) StatusRed else StatusGreen)
                            if (plan.blockReason != null) {
                                Text(
                                    text = "Engelleme Nedeni: ${plan.blockReason}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusAmber
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        val allowed = uiState.flashPlan?.isAllowedToExecute == true
                        Button(
                            onClick = onOpenFlashExecution,
                            enabled = allowed,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("miflash_execute_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonAccent,
                                disabledContainerColor = StatusRedBg
                            )
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (allowed) "Flash Başlat" else "Flash Başlat (Tüm 23 Kapı & Donanım Doğrulaması Gerekli)",
                                color = if (allowed) TextPrimary else TextMuted
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenFlashExecution,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("miflash_open_execution_screen"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(18.dp), tint = TextPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Canlı Flash Ekranını İncele (Hazır/Bekliyor)", color = TextPrimary)
                        }
                        StatusPill(
                            label = "Tam ROM flash: Fiziksel cihazda henüz doğrulanmadı",
                            color = StatusAmber,
                            backgroundColor = StatusAmberBg
                        )
                    }
                }
            }
        }
    }
}
