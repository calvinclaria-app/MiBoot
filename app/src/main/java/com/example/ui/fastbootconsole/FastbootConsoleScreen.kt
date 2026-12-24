package com.example.ui.fastbootconsole

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.model.CommandImpact
import com.example.fastboot.FastbootCommandPolicy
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
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.TerminalBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun FastbootConsoleScreen(
    uiState: MiGoatUiState,
    favoriteCommands: Set<String>,
    commandHistory: List<String>,
    onBack: () -> Unit,
    onInputChanged: (String) -> Unit,
    onExecute: (String) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = GraphiteBg,
        topBar = {
            MiGoatTopBar(
                title = "Fastboot Komut Merkezi",
                subtitle = "Allowlist Korumalı Konsol",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = GraphiteBg,
                contentColor = TextPrimary,
                indicator = { positions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(positions[selectedTab]),
                        color = CrimsonAccent
                    )
                }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Fastboot") },
                    modifier = Modifier.testTag("console_tab_fastboot")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("ADB (Referans)") },
                    modifier = Modifier.testTag("console_tab_adb")
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 0.dp)
            ) {
                item {
                    AdaptiveContentContainer {
                        if (selectedTab == 0) {
                            ServiceCard {
                                Text(
                                    text = "Yalnızca izin listesi (allowlist) içindeki salt-okunur ve güvenli reboot komutları çalıştırılabilir. flash/erase/lock komutları serbest konsolda engellenir.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                OutlinedTextField(
                                    value = uiState.consoleInput,
                                    onValueChange = onInputChanged,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("console_command_input"),
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    label = { Text("Fastboot komutu") },
                                    placeholder = { Text("getvar product") },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = CrimsonAccent,
                                        unfocusedBorderColor = CardBorder,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary,
                                        focusedContainerColor = TerminalBg,
                                        unfocusedContainerColor = TerminalBg
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Button(
                                    onClick = { onExecute(uiState.consoleInput) },
                                    enabled = !uiState.isSendingConsoleCommand,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("console_execute_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
                                ) {
                                    if (uiState.isSendingConsoleCommand) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = TextPrimary, strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Komutu Çalıştır", color = TextPrimary)
                                }
                            }

                            if (favoriteCommands.isNotEmpty()) {
                                SectionHeader(title = "Favori Komutlar")
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    favoriteCommands.sorted().forEach { cmd ->
                                        FilterChip(
                                            selected = uiState.consoleInput == cmd,
                                            onClick = { onInputChanged(cmd) },
                                            label = { Text(cmd, fontFamily = JetBrainsMonoFamily) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = CardElevated,
                                                labelColor = TextPrimary
                                            )
                                        )
                                    }
                                }
                            }

                            SectionHeader(title = "Terminal Çıktısı")
                            ServiceCard(containerColor = TerminalBg, borderColor = CardBorder) {
                                if (uiState.consoleEntries.isEmpty()) {
                                    Text(
                                        text = "$ _  Henüz komut çalıştırılmadı. Fiziksel cihaz bağlı değilse gerçek hata mesajı döner (sahte çıktı üretilmez).",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = TextMuted
                                    )
                                } else {
                                    uiState.consoleEntries.forEach { entry ->
                                        Text(
                                            text = "> ${entry.command}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = if (entry.isError) StatusRed else StatusGreen
                                        )
                                        entry.responseLines.forEach { line ->
                                            Text(
                                                text = line,
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                                color = if (entry.isError) StatusAmber else TextSecondary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                }
                            }

                            SectionHeader(title = "Hazır İzinli Komutlar")
                            FastbootCommandPolicy.quickFastbootTemplates.forEach { tpl ->
                                val isFav = tpl.command in favoriteCommands
                                val (c, bg) = when (tpl.impact) {
                                    CommandImpact.READ_ONLY -> StatusGreen to StatusGreenBg
                                    CommandImpact.REBOOT -> StatusAmber to StatusAmberBg
                                    CommandImpact.DESTRUCTIVE -> StatusRed to StatusRedBg
                                }
                                ServiceCard(onClick = { onInputChanged(tpl.command) }) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(tpl.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                            Text(
                                                text = tpl.command,
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                                color = TextSecondary
                                            )
                                        }
                                        StatusPill(tpl.impact.labelTr, c, bg)
                                        IconButton(onClick = { onToggleFavorite(tpl.command) }) {
                                            Icon(
                                                imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                                contentDescription = "Favori",
                                                tint = if (isFav) StatusAmber else TextMuted
                                            )
                                        }
                                    }
                                    Text(tpl.description, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                }
                            }

                            if (commandHistory.isNotEmpty()) {
                                SectionHeader(title = "Komut Geçmişi")
                                ServiceCard {
                                    commandHistory.take(10).forEach { cmd ->
                                        Text(
                                            text = "• $cmd",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        } else {
                            // ADB tab — honest status!
                            ServiceCard(containerColor = StatusAmberBg, borderColor = StatusAmber.copy(alpha = 0.4f)) {
                                Text("ADB OTG İstemcisi: Henüz Desteklenmiyor", style = MaterialTheme.typography.titleSmall, color = StatusAmber)
                                Text(uiState.adbReport.message, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                Text(uiState.adbReport.note, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            SectionHeader(title = "Referans ADB Komutları")
                            FastbootCommandPolicy.quickAdbReferenceTemplates.forEach { tpl ->
                                ServiceCard {
                                    Text(tpl.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(
                                        text = tpl.command,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = StatusGreen
                                    )
                                    Text(tpl.description, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
