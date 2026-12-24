package com.example.ui.root

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Warning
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
import com.example.data.rom.RomArchiveInspector
import com.example.ui.MiGoatUiState
import com.example.ui.components.AdaptiveContentContainer
import com.example.ui.components.KeyValueRow
import com.example.ui.components.MiGoatTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.ServiceCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StructuredErrorCard
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.GraphiteBg
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun RootScreen(
    uiState: MiGoatUiState,
    onBack: () -> Unit,
    onPickImage: (Uri) -> Unit
) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onPickImage(uri)
    }

    fun openUrl(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    Scaffold(
        containerColor = GraphiteBg,
        topBar = {
            MiGoatTopBar(
                title = "Root — Magisk / APatch",
                subtitle = "İmaj Analizi ve Resmî Rehber",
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
                    StatusPill(
                        label = "Otomatik patch: Henüz desteklenmiyor (Salt-okunur analiz)",
                        color = StatusAmber,
                        backgroundColor = StatusAmberBg
                    )

                    uiState.lastError?.let { StructuredErrorCard(it) }

                    SectionHeader(title = "Hedef Cihaz Özeti")
                    ServiceCard {
                        KeyValueRow("Product / Codename", uiState.targetDevice.product, monospaceValue = true)
                        KeyValueRow("Referans Profil", "${uiState.referenceProfile.marketingName} (${uiState.referenceProfile.reportedCodename})")
                        KeyValueRow("Mevcut Root Durumu", uiState.referenceProfile.reportedRootStatus)
                        KeyValueRow("Aktif Slot", uiState.targetDevice.currentSlot, monospaceValue = true)
                        KeyValueRow("Bootloader Unlocked", uiState.targetDevice.unlocked, monospaceValue = true)
                        KeyValueRow("Taranan ROM", uiState.romManifest?.sourceLabel ?: "Seçilmedi")
                        Text(
                            text = "Not: Root bulunmaması ve Magisk/APatch kurulu olmaması bir hata değildir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }

                    SectionHeader(title = "Boot / init_boot İmaj İnceleme")
                    ServiceCard {
                        Text(
                            text = "Yalnızca kendi cihazınıza ve mevcut ROM sürümünüze ait boot.img, init_boot.img veya vendor_boot.img dosyasını seçin. Başka cihaza ait hazır patched imaj kullanmayın.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Button(
                            onClick = { launcher.launch(arrayOf("*/*")) },
                            enabled = !uiState.isInspectingRootImage,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("root_pick_image_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
                        ) {
                            if (uiState.isInspectingRootImage) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = TextPrimary, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text("SAF ile İmaj Seç ve SHA-256 Hesapla", color = TextPrimary)
                        }

                        uiState.rootImageReport?.let { report ->
                            KeyValueRow("Dosya", report.fileName)
                            KeyValueRow("Boyut", RomArchiveInspector.formatBytes(report.sizeBytes), monospaceValue = true)
                            KeyValueRow("ANDROID! Başlığı", if (report.hasAndroidBootMagic) "Doğrulandı (v${report.headerVersion ?: "?"})" else "Bulunamadı", valueColor = if (report.hasAndroidBootMagic) StatusGreen else StatusAmber)
                            KeyValueRow("Tahmini Bölüm", report.inferredImageRole)
                            KeyValueRow("SHA-256", report.sha256, monospaceValue = true)
                            Text(report.warning, style = MaterialTheme.typography.bodySmall, color = StatusAmber)
                        }
                    }

                    SectionHeader(title = "Yöntemler ve Resmî Kaynaklar")
                    ServiceCard {
                        Text("Magisk", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = "Açık kaynak root çözümü. Hangi bölümün (boot / init_boot) yamalanacağını cihaz profili ve resmî belgelere göre doğrulayın.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        OutlinedButton(
                            onClick = { openUrl("https://github.com/topjohnwu/Magisk") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Text("Magisk Resmî GitHub", color = TextPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextSecondary)
                        }
                    }

                    ServiceCard {
                        Text("APatch", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = "Çekirdek (kernel) tabanlı alternatif root yaklaşımı. Yalnızca desteklenen kernel sürümlerinde ve resmî dokümantasyonla kullanın.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        OutlinedButton(
                            onClick = { openUrl("https://github.com/bmax121/APatch") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Text("APatch Resmî GitHub", color = TextPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextSecondary)
                        }
                    }

                    ServiceCard(containerColor = StatusAmberBg, borderColor = StatusAmber.copy(alpha = 0.4f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = StatusAmber)
                            Text("Root İşleminin Bilinen Etkileri", style = MaterialTheme.typography.titleSmall, color = StatusAmber)
                        }
                        Text(
                            text = "• OTA güncellemeleri doğrudan yüklenmeyebilir.\n• Play Integrity ve bankacılık/ödeme uygulamaları kısıtlanabilir.\n• Üretici garantisi ve cihaz güvenliği etkilenebilir.\n• Bootloader kilitliyken root uygulanamaz.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                        StatusPill(label = "Hazır patched imaj önerilmez", color = StatusGreen, backgroundColor = StatusGreenBg)
                    }
                    Text(
                        text = "MiGoat V1.0 hiçbir sahte 'Patch successful' sonucu üretmez.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }
        }
    }
}
