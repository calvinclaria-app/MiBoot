package com.example.ui.problems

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
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.model.VerificationStatus
import com.example.ui.MiGoatUiState
import com.example.ui.components.AdaptiveContentContainer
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
import com.example.ui.theme.StatusSlate
import com.example.ui.theme.StatusSlateBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ProblemsScreen(
    uiState: MiGoatUiState,
    onBack: () -> Unit,
    onInputChanged: (String) -> Unit,
    onRunAnalysis: () -> Unit,
    onPickLogFile: (Uri) -> Unit
) {
    val logLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onPickLogFile(uri)
    }

    Scaffold(
        containerColor = GraphiteBg,
        topBar = {
            MiGoatTopBar(
                title = "Sorunlar / C10 Tanılama",
                subtitle = "Salt-okunur WOFMIXM.C10 ve Log Analizi",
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
                    ServiceCard(borderColor = StatusAmber.copy(alpha = 0.35f)) {
                        Text(
                            text = "Başlangıç Profili: ${uiState.referenceProfile.marketingName} (${uiState.referenceProfile.reportedCodename})",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "Yazılım örneği: ${uiState.referenceProfile.reportedSoftwareExample} • Android ${uiState.referenceProfile.reportedAndroidVersion} • Root yok (normal durum) • Doğrulanmadı",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusAmber
                        )
                        Text(
                            text = "C10 ibaresi tek başına bozuk ROM veya zararlı mod kanıtı değildir. Önce veri silmeyen teşhis adımlarını uygulayın.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }

                    ServiceCard {
                        Text("Bilinmeyen ibare veya hata satırı girin", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        OutlinedTextField(
                            value = uiState.diagnosticInput,
                            onValueChange = onInputChanged,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("problems_input_field"),
                            label = { Text("Dosya adı, paket veya log satırı") },
                            placeholder = { Text("Örn: 3.0.305.0.WOFMIXM.C10") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CrimsonAccent,
                                unfocusedBorderColor = CardBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedContainerColor = CardElevated,
                                unfocusedContainerColor = CardElevated
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onRunAnalysis,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("problems_analyze_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
                            ) {
                                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Analiz Et", color = TextPrimary)
                            }
                            OutlinedButton(
                                onClick = { logLauncher.launch(arrayOf("text/*", "*/*")) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("problems_pick_log_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, CardBorder)
                            ) {
                                Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Log Seç (SAF)", color = TextPrimary)
                            }
                        }
                        Text(
                            text = "Güvenlik kuralı: MiGoat bilinmeyen dosyaları otomatik silmez, sistem bölümüne dokunmaz ve OTA'yı zorla başlatmaz.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }

                    SectionHeader(title = "Tanılama Bulguları")
                    uiState.diagnosticFindings.forEach { finding ->
                        val (color, bg) = when (finding.status) {
                            VerificationStatus.VERIFIED -> StatusGreen to StatusGreenBg
                            VerificationStatus.PROBABLE -> StatusAmber to StatusAmberBg
                            VerificationStatus.UNKNOWN -> StatusSlate to StatusSlateBg
                        }
                        ServiceCard(borderColor = color.copy(alpha = 0.4f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(finding.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f))
                                Spacer(modifier = Modifier.width(8.dp))
                                StatusPill(finding.status.labelTr, color, bg)
                            }
                            Text(
                                text = finding.detail,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = TextSecondary
                            )
                            Text(
                                text = "Önerilen sonraki adım: ${finding.nextStep}",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusAmber
                            )
                        }
                    }

                    SectionHeader(title = "Güncelleme Öncesi Güvenli Kontrol Listesi")
                    ServiceCard {
                        Text(
                            text = "1. Kritik verilerinizi yedekleyin.\n" +
                                "2. Cihazın tam codename ve bölgesini (TR/EEA/Global/CN) doğrulayın.\n" +
                                "3. Bootloader kilit durumunu Fastboot'tan sorgulayın.\n" +
                                "4. 'Wofmixim.c10' gibi bilinmeyen ifadeler için ekran görüntüsü ve tam dosya yolunu doğrulamadan işlem yapmayın.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}
