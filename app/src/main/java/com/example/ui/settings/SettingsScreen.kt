package com.example.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.core.AppConstants
import com.example.core.model.LogEntry
import com.example.ui.components.AdaptiveContentContainer
import com.example.ui.components.KeyValueRow
import com.example.ui.components.MiGoatTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.ServiceCard
import com.example.ui.components.StatusIcon
import com.example.ui.components.StatusPill
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.GraphiteBg
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    logs: List<LogEntry>,
    vaultCount: Int,
    vaultHasKey: Boolean,
    onBack: () -> Unit,
    onResetOnboarding: () -> Unit,
    onClearLogs: () -> Unit,
    onClearVault: () -> Unit,
    onExportRedactedLogs: () -> String,
    onOpenHistory: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var showClearVaultDialog by remember { mutableStateOf(false) }
    val copiedMessage = stringResource(R.string.settings_open_source_copied)
    val openErrorMessage = stringResource(R.string.settings_open_source_error)

    fun showMessage(msg: String) {
        coroutineScope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun openUrl(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            showMessage(openErrorMessage)
        }
    }

    fun copyUrl(url: String) {
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("MiGoat Depo", url))
            showMessage(copiedMessage)
        }.onFailure {
            showMessage("Bağlantı panoya kopyalanamadı.")
        }
    }

    fun shareRedactedLogs() {
        runCatching {
            val redacted = onExportRedactedLogs()
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "${AppConstants.APP_DISPLAY_NAME} Redakte Günlük")
                putExtra(Intent.EXTRA_TEXT, redacted)
            }
            context.startActivity(Intent.createChooser(intent, "Redakte Edilmiş Günlüğü Paylaş"))
        }.onFailure {
            showMessage("Paylaşım ekranı açılamadı.")
        }
    }

    val officialLinks = listOf(
        "Android USB Host Belgeleri" to "https://developer.android.com/develop/connectivity/usb/host",
        "Android USB Bağlantı Rehberi" to "https://developer.android.com/develop/connectivity/usb",
        "Xiaomi HyperOS Resmî Sayfa" to "https://www.mi.com/global/hyperos/",
        "Xiaomi Türkiye Bootloader SSS" to "https://www.mi.com/tr/support/faq/details/KA-773778/",
        "Xiaomi Global Bootloader SSS" to "https://www.mi.com/global/support/faq/details/KA-07238/",
        "Magisk Resmî Kaynak" to "https://github.com/topjohnwu/Magisk",
        "APatch Resmî Kaynak" to "https://github.com/bmax121/APatch"
    )

    Scaffold(
        containerColor = GraphiteBg,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            MiGoatTopBar(
                title = "Ayarlar / Hakkında",
                subtitle = "${AppConstants.APP_DISPLAY_NAME} · v${BuildConfig.VERSION_NAME}",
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
                    SectionHeader(title = stringResource(R.string.settings_open_source_title))
                    ServiceCard(borderColor = CrimsonAccent.copy(alpha = 0.45f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Code, contentDescription = null, tint = CrimsonAccent)
                            Text(
                                text = "Açık Kaynak Kod",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = AppConstants.OPEN_SOURCE_REPO_URL,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = TextSecondary,
                            modifier = Modifier.testTag("settings_open_source_url")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { openUrl(AppConstants.OPEN_SOURCE_REPO_URL) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_open_source_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
                            ) {
                                Text(stringResource(R.string.settings_open_source_open), color = TextPrimary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = TextPrimary
                                )
                            }
                            OutlinedButton(
                                onClick = { copyUrl(AppConstants.OPEN_SOURCE_REPO_URL) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("settings_copy_repo_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, CardBorder)
                            ) {
                                Icon(
                                    Icons.Default.ContentCopy,
                                    contentDescription = stringResource(R.string.settings_open_source_copy),
                                    modifier = Modifier.size(18.dp),
                                    tint = TextPrimary
                                )
                            }
                        }
                    }

                    SectionHeader(title = "Hakkında")
                    ServiceCard {
                        KeyValueRow("Uygulama Adı", AppConstants.APP_DISPLAY_NAME)
                        KeyValueRow("Sürüm Adı", BuildConfig.VERSION_NAME, monospaceValue = true)
                        KeyValueRow("Sürüm Kodu", BuildConfig.VERSION_CODE.toString(), monospaceValue = true)
                        KeyValueRow("Paket Kimliği", context.packageName, monospaceValue = true)
                        KeyValueRow("Açık Kaynak Depo", AppConstants.OPEN_SOURCE_REPO_URL, monospaceValue = true)
                        KeyValueRow("Kaynak Kontrol Tarihi", AppConstants.SOURCE_CHECK_DATE)
                        KeyValueRow("Doğrulama Durumu", "Donanımda doğrulanmadı")
                        StatusPill(
                            label = "Apache License 2.0",
                            color = StatusGreen,
                            backgroundColor = StatusGreenBg
                        )
                        Text(
                            text = AppConstants.LICENSE_STATUS_NOTE,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        OutlinedButton(
                            onClick = onResetOnboarding,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_reset_onboarding"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Text("3 Adımlık Tanıtımı Tekrar Göster", color = TextPrimary)
                        }
                    }

                    SectionHeader(title = "Resmî ve Birincil Kaynaklar")
                    ServiceCard {
                        officialLinks.forEach { (title, url) ->
                            OutlinedButton(
                                onClick = { openUrl(url) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CardBorder)
                            ) {
                                Text(title, color = TextPrimary, modifier = Modifier.weight(1f))
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextSecondary)
                            }
                        }
                    }

                    SectionHeader(title = "Oturum İşlem Günlüğü (${logs.size})")
                    ServiceCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onOpenHistory,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_open_history"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CardBorder)
                            ) {
                                Text("Tüm Geçmişi Aç", color = TextPrimary)
                            }
                            OutlinedButton(
                                onClick = onClearLogs,
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CardBorder)
                            ) {
                                Text("Temizle", color = TextSecondary)
                            }
                        }
                        if (logs.isEmpty()) {
                            Text("Henüz günlük kaydı yok.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        } else {
                            logs.take(5).forEach { entry ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StatusIcon(entry.status, modifier = Modifier.padding(top = 2.dp))
                                    Text(
                                        text = "[${entry.tag}] ${entry.message}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { shareRedactedLogs() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_export_redacted_logs"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp), tint = TextPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Redakte Edilmiş Günlük Dışa Aktar", color = TextPrimary)
                        }
                    }

                    SectionHeader(title = "Çevrimdışı Mod ve Şifreli Yerel Kasa")
                    ServiceCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(18.dp))
                                Text("Çevrimdışı Öncelikli", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            }
                            StatusPill("AKTİF", StatusGreen, StatusGreenBg)
                        }
                        Text(
                            text = "Çevrimdışı çalışır: Donanım/sensör testleri, USB OTG/Fastboot/ADB, ROM analizi ve AES-256-GCM şifreli raporlama. İnternet yalnızca resmî bağlantıları açmak veya bulut doğrulama gerektiğinde kullanılır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        KeyValueRow("Şifreli Rapor Sayısı", "$vaultCount", monospaceValue = true)
                        KeyValueRow("Keystore Anahtarı", if (vaultHasKey) "Aktif" else "Oluşturulmadı")
                        OutlinedButton(
                            onClick = { showClearVaultDialog = true },
                            enabled = vaultCount > 0 || vaultHasKey,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_clear_vault_btn"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (vaultCount > 0 || vaultHasKey) StatusRed.copy(alpha = 0.6f) else CardBorder)
                        ) {
                            Icon(
                                Icons.Default.DeleteForever,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = if (vaultCount > 0 || vaultHasKey) StatusRed else TextMuted
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Şifreli Kayıtları ve Anahtarı Sil",
                                color = if (vaultCount > 0 || vaultHasKey) StatusRed else TextMuted
                            )
                        }
                    }

                    SectionHeader(title = "Üçüncü Taraf Bileşenler")
                    ServiceCard {
                        Text(
                            text = "• AndroidX Compose, Navigation, Lifecycle, DataStore, DocumentFile (Apache 2.0)\n" +
                                "• Kotlin Coroutines (Apache 2.0)\n" +
                                "• Apache Commons Compress 1.27.1 (Apache 2.0)\n" +
                                "• Coil Compose 2.7.0 (Apache 2.0)\n" +
                                "• Yeni harici Maven bağımlılığı eklenmemiştir (yerleşik Android SDK API'leri).\n" +
                                "Tam liste proje kökündeki THIRD_PARTY_NOTICES.md dosyasındadır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }

    if (showClearVaultDialog) {
        AlertDialog(
            onDismissRequest = { showClearVaultDialog = false },
            title = { Text("Geri Alınamaz Silme Onayı") },
            text = {
                Text("Tüm şifreli yerel teknisyen raporları ve Android Keystore AES-256-GCM anahtarı kalıcı olarak silinecektir. Bu işlem geri alınamaz.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearVaultDialog = false
                        onClearVault()
                        showMessage("Şifreli kayıtlar ve Keystore anahtarı silindi.")
                    },
                    modifier = Modifier.testTag("settings_confirm_clear_vault")
                ) {
                    Text("Kalıcı Olarak Sil", color = StatusRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearVaultDialog = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }
}
