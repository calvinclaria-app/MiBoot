package com.example.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import com.example.core.model.CheckStatus
import com.example.core.model.LogEntry
import com.example.ui.components.AdaptiveContentContainer
import com.example.ui.components.MiGoatTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.ServiceCard
import com.example.ui.components.StatusIcon
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardElevated
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.GraphiteBg
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class LogFilter(val label: String) {
    ALL("Tümü"),
    PASS("Doğrulandı"),
    WARNING("Uyarı"),
    FAIL("Hata")
}

@Composable
fun HistoryScreen(
    logs: List<LogEntry>,
    lastOperation: String,
    onBack: () -> Unit,
    onClearLogs: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf(LogFilter.ALL) }
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    val filteredLogs = remember(logs, selectedFilter) {
        when (selectedFilter) {
            LogFilter.ALL -> logs
            LogFilter.PASS -> logs.filter { it.status == CheckStatus.PASS }
            LogFilter.WARNING -> logs.filter { it.status == CheckStatus.WARNING }
            LogFilter.FAIL -> logs.filter { it.status == CheckStatus.FAIL }
        }
    }

    Scaffold(
        containerColor = GraphiteBg,
        topBar = {
            MiGoatTopBar(
                title = "İşlem Geçmişi",
                subtitle = "Oturum Kayıtları ve Son İşlemler",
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
                    ServiceCard(containerColor = CardElevated) {
                        Text("Son İşlem", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        Text(
                            text = lastOperation,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LogFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                label = { Text(filter.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CrimsonContainer,
                                    selectedLabelColor = TextPrimary
                                ),
                                modifier = Modifier.testTag("history_filter_${filter.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(title = "Kayıtlar (${filteredLogs.size})")
                        OutlinedButton(
                            onClick = onClearLogs,
                            enabled = logs.isNotEmpty(),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("history_clear_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Text("Temizle", color = if (logs.isNotEmpty()) TextPrimary else TextMuted)
                        }
                    }
                }
            }

            if (filteredLogs.isEmpty()) {
                item {
                    AdaptiveContentContainer {
                        ServiceCard {
                            Text(
                                text = "Bu filtre için görüntülenecek işlem kaydı bulunmuyor.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            } else {
                items(filteredLogs, key = { it.id }) { entry ->
                    AdaptiveContentContainer {
                        ServiceCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusIcon(entry.status, modifier = Modifier.padding(top = 2.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "[${entry.tag}]",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = timeFormatter.format(Date(entry.timestampMillis)),
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = TextMuted
                                        )
                                    }
                                    Text(
                                        text = entry.message,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
