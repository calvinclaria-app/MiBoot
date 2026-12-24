package com.example.ui.apphealth

import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.MiGoatUiState
import com.example.ui.components.AdaptiveContentContainer
import com.example.ui.components.CheckStatusBadge
import com.example.ui.components.KeyValueRow
import com.example.ui.components.MiGoatTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.ServiceCard
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.GraphiteBg
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AppHealthScreen(
    uiState: MiGoatUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettingsAction: (String) -> Unit
) {
    Scaffold(
        containerColor = GraphiteBg,
        topBar = {
            MiGoatTopBar(
                title = "Uygulama Sağlığı",
                subtitle = "Host Cihaz ve Bileşen Kontrolleri",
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
                    Button(
                        onClick = onRefresh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("app_health_refresh"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
                    ) {
                        Text("Canlı Sistem Kontrolünü Yenile", color = TextPrimary)
                    }

                    uiState.healthChecks.forEach { check ->
                        ServiceCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(check.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(check.value, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                                CheckStatusBadge(check.status)
                            }
                            Text(check.detail, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            if (check.settingsAction != null && check.actionLabel != null) {
                                OutlinedButton(
                                    onClick = { onOpenSettingsAction(check.settingsAction) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, CardBorder)
                                ) {
                                    Text(check.actionLabel, color = TextPrimary)
                                }
                            }
                        }
                    }

                    SectionHeader(title = "ADB / Fastboot Ayrımı ve Rehber")
                    ServiceCard {
                        Text(
                            text = uiState.adbReport.message,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = uiState.adbReport.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        OutlinedButton(
                            onClick = { onOpenSettingsAction(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Text("Geliştirici Seçeneklerini Aç", color = TextPrimary)
                        }
                    }

                    SectionHeader(title = "MiGoat Bileşen Sağlık Özeti")
                    ServiceCard {
                        KeyValueRow("Sürüm", "V1.0 (build 1)")
                        KeyValueRow("USB Host Motoru", if (uiState.isUsbHostSupported) "Aktif" else "Desteklenmiyor")
                        KeyValueRow("Fastboot Protokolü", "Birim testi hazır • Fiziksel test bekleniyor", valueColor = StatusAmber)
                        KeyValueRow("ADB RSA İstemcisi", "Henüz desteklenmiyor", valueColor = StatusAmber)
                    }
                }
            }
        }
    }
}
