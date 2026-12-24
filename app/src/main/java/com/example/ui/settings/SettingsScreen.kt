package com.example.ui.settings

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
import com.example.core.model.LogEntry
import com.example.ui.components.AdaptiveContentContainer
import com.example.ui.components.KeyValueRow
import com.example.ui.components.MiGoatTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.ServiceCard
import com.example.ui.components.StatusIcon
import com.example.ui.theme.CardBorder
import com.example.ui.theme.GraphiteBg
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    logs: List<LogEntry>,
    onBack: () -> Unit,
    onResetOnboarding: () -> Unit,
    onClearLogs: () -> Unit
) {
    val context = LocalContext.current
    fun openUrl(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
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
        topBar = {
            MiGoatTopBar(
                title = "Yardım ve Ayarlar",
                subtitle = "Kaynaklar, Günlük ve Lisanslar",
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
                    SectionHeader(title = "Uygulama Bilgisi")
                    ServiceCard {
                        KeyValueRow("Sürüm", "MiGoat V1.0")
                        KeyValueRow("Paket Kimliği", context.packageName, monospaceValue = true)
                        KeyValueRow("Kaynak Kontrol Tarihi", "2026-12-24")
                        KeyValueRow("Doğrulama Durumu", "Fiziksel cihazda test edilmedi")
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
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Son kayıtlar", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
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
                            logs.take(20).forEach { entry ->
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
                    }

                    SectionHeader(title = "Açık Kaynak Bileşenler")
                    ServiceCard {
                        Text(
                            text = "• AndroidX Compose, Navigation, Lifecycle, DataStore, DocumentFile (Apache 2.0)\n" +
                                "• Kotlin Coroutines (Apache 2.0)\n" +
                                "• Apache Commons Compress 1.27.1 (Apache 2.0)\n" +
                                "• Coil Compose 2.7.0 (Apache 2.0)\n" +
                                "Tam lisans listesi proje kökündeki THIRD_PARTY_NOTICES.md dosyasındadır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}
