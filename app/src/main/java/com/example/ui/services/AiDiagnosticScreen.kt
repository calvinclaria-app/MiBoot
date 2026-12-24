package com.example.ui.services

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.diagnostics.AiDiagnosticResult
import com.example.diagnostics.DiagnosticSymptom
import com.example.diagnostics.LocalDiagnosticAssistant
import com.example.services.ServiceTestResult
import com.example.ui.components.KeyValueRow
import com.example.ui.components.ServiceCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonAccent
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
fun AiDiagnosticContent(
    serviceResults: List<ServiceTestResult>,
    modifier: Modifier = Modifier
) {
    val assistant = remember { LocalDiagnosticAssistant() }
    var selectedSymptom by remember { mutableStateOf(DiagnosticSymptom.TOUCH_DEAD_ZONES) }
    var logNote by remember { mutableStateOf("") }
    var latestResult by remember { mutableStateOf<AiDiagnosticResult?>(null) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ServiceCard(borderColor = StatusAmber.copy(alpha = 0.45f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Psychology, contentDescription = null, tint = StatusAmber)
                Text("AI Destekli Teşhis / Kalibrasyon", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            }
            StatusPill(
                label = assistant.statusBannerTr,
                color = StatusAmber,
                backgroundColor = StatusAmberBg
            )
            Text(
                text = "Not: AI çıktısı güvenlik kapılarını değiştiremez veya donanım kalibrasyonu yazamaz. Uzak LLM API anahtarı gömülmemiştir.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        ServiceCard {
            Text("1. Belirti Seçin (${DiagnosticSymptom.entries.size} kategori)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DiagnosticSymptom.entries.forEach { symptom ->
                    FilterChip(
                        selected = selectedSymptom == symptom,
                        onClick = { selectedSymptom = symptom },
                        label = { Text(symptom.titleTr, maxLines = 1) },
                        modifier = Modifier.testTag("ai_symptom_${symptom.name.lowercase()}")
                    )
                }
            }
            OutlinedTextField(
                value = logNote,
                onValueChange = { logNote = it },
                label = { Text("İsteğe bağlı gözlem / redakte edilecek log satırı") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )
            Button(
                onClick = {
                    latestResult = assistant.analyzeSymptom(selectedSymptom, serviceResults, logNote)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ai_diagnostic_run_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
            ) {
                Text("Yerel Teşhis Analizini Çalıştır", color = TextPrimary)
            }
        }

        latestResult?.let { res ->
            AiDiagnosticResultCard(res)
        }
    }
}

@Composable
fun AiDiagnosticResultCard(result: AiDiagnosticResult) {
    ServiceCard(
        borderColor = if (result.serviceRecommended) StatusRed.copy(alpha = 0.45f) else StatusAmber.copy(alpha = 0.45f)
    ) {
        Text(result.symptomTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusPill(
                label = "Güven: ${result.confidence.labelTr}",
                color = StatusAmber,
                backgroundColor = StatusAmberBg
            )
            StatusPill(
                label = if (result.serviceRecommended) "Servis önerilir" else "Önce kontrol",
                color = if (result.serviceRecommended) StatusRed else StatusGreen,
                backgroundColor = if (result.serviceRecommended) StatusRedBg else StatusGreenBg
            )
        }
        Text("Kaynak: ${result.sourceLabel}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
        KeyValueRow("Kanıt / Ölçüm", result.evidenceSummary)

        Text("Olası Nedenler", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        result.possibleCauses.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = TextSecondary) }

        Text("Güvenli Kullanıcı Kontrolleri", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        result.safeUserChecks.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = TextSecondary) }

        Text("Teknisyen Kontrolleri", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        result.safeTechnicianChecks.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = TextSecondary) }

        Text("Neden Servis Gerekebilir?", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        Text(result.serviceReason, style = MaterialTheme.typography.bodySmall, color = TextSecondary)

        Text("Yapılmaması Gereken Riskli İşlemler", style = MaterialTheme.typography.labelLarge, color = StatusRed)
        result.riskyActionsToAvoid.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = StatusRed) }

        result.calibrationNotice?.let { notice ->
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = StatusAmber)
                Text(notice, style = MaterialTheme.typography.bodySmall, color = StatusAmber)
            }
        }
    }
}
