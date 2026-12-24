package com.example.ui.services

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.adb.AdbDeviceSnapshot
import com.example.adb.AdbInstalledPackage
import com.example.core.security.VaultEntryMeta
import com.example.services.HardwareDiagnosticsHelper
import com.example.services.ServiceCategoryId
import com.example.services.ServiceStatusMapper
import com.example.services.ServiceTestResult
import com.example.services.ServiceTestStatus
import com.example.ui.components.AdaptiveContentContainer
import com.example.ui.components.CheckStatusBadge
import com.example.ui.components.KeyValueRow
import com.example.ui.components.MiGoatTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.ServiceCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardElevated
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.GraphiteBg
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.StatusSlate
import com.example.ui.theme.StatusSlateBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ServicesHubScreen(
    adbSnapshot: AdbDeviceSnapshot,
    adbPackages: List<AdbInstalledPackage>,
    isAdbBusy: Boolean,
    serviceResults: List<ServiceTestResult>,
    isRunningSuite: Boolean,
    vaultEntries: List<VaultEntryMeta>,
    vaultHasKey: Boolean,
    lastVaultMessage: String?,
    onBack: () -> Unit,
    onRunAllTests: () -> Unit,
    onRunSingleTest: (ServiceCategoryId) -> Unit,
    onConnectAdb: () -> Unit,
    onLoadAdbPackages: () -> Unit,
    onUninstallPackage: (String) -> Unit,
    onDisablePackage: (String) -> Unit,
    onSaveVaultReport: () -> Unit,
    onReadVaultReport: (String) -> Unit,
    onClearVault: () -> Unit
) {
    val context = LocalContext.current
    val helper = remember { HardwareDiagnosticsHelper(context) }
    var selectedCategory by remember { mutableStateOf<ServiceCategoryId?>(null) }

    BackHandler(enabled = selectedCategory != null) {
        selectedCategory = null
    }

    val summary = remember(serviceResults) { ServiceStatusMapper.summarize(serviceResults) }

    Scaffold(
        containerColor = GraphiteBg,
        topBar = {
            MiGoatTopBar(
                title = selectedCategory?.title ?: "Servisler",
                subtitle = if (selectedCategory != null) {
                    "MiGoat Service Suite · v${BuildConfig.VERSION_NAME}"
                } else {
                    "Tamir Teknisyeni Teşhis ve ADB Merkezi"
                },
                onBack = {
                    if (selectedCategory != null) selectedCategory = null else onBack()
                }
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
                    val active = selectedCategory
                    if (active == null) {
                        ServiceCard(borderColor = CrimsonAccent.copy(alpha = 0.45f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Teknisyen Akışı — Test & Run", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                StatusPill("DONANIMDA DOĞRULANMADI", StatusAmber, StatusAmberBg)
                            }
                            KeyValueRow("ADB Durumu", adbSnapshot.state.labelTr)
                            KeyValueRow(
                                "Hedef Model",
                                if (adbSnapshot.model != "UNKNOWN") adbSnapshot.model else "Host cihaz / ADB bekleniyor"
                            )
                            Button(
                                onClick = onRunAllTests,
                                enabled = !isRunningSuite,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("services_test_and_run_btn"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
                            ) {
                                if (isRunningSuite) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = TextPrimary, strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                } else {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text("Test & Run (Salt-Okunur Paket)", color = TextPrimary)
                            }
                            if (serviceResults.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StatusPill("OK ${summary.passCount}", StatusGreen, StatusGreenBg, Modifier.weight(1f))
                                    StatusPill("Uyr ${summary.warningCount}", StatusAmber, StatusAmberBg, Modifier.weight(1f))
                                    StatusPill("Hata ${summary.failCount}", StatusRed, StatusRedBg, Modifier.weight(1f))
                                    StatusPill("? ${summary.unknownCount}", StatusSlate, StatusSlateBg, Modifier.weight(1f))
                                }
                            }
                        }

                        SectionHeader(
                            title = "Servis Kategorileri (${ServiceCategoryId.entries.size})",
                            subtitle = "Her kart gerçek API / yerel analiz ekranına bağlanır"
                        )

                        ServiceCategoryId.entries.forEach { cat ->
                            val result = serviceResults.firstOrNull { it.category == cat }
                            ServiceCard(
                                containerColor = CardElevated,
                                onClick = { selectedCategory = cat },
                                modifier = Modifier.testTag("service_cat_${cat.routeSlug}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cat.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(cat.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (result != null) {
                                            CheckStatusBadge(result.status.toCheckStatus())
                                        }
                                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted)
                                    }
                                }
                                if (result != null) {
                                    Text(result.summary, style = MaterialTheme.typography.bodySmall, color = TextMuted, maxLines = 2)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${result.evidenceSource} • ${result.durationMs} ms",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                        IconButton(onClick = { onRunSingleTest(cat) }) {
                                            Icon(
                                                Icons.Default.Refresh,
                                                contentDescription = "Run again",
                                                tint = TextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Detail screen per selected category
                        val latest = serviceResults.firstOrNull { it.category == active }
                        if (latest != null) {
                            ServiceCard(borderColor = when (latest.status) {
                                ServiceTestStatus.PASS -> StatusGreen.copy(alpha = 0.45f)
                                ServiceTestStatus.FAIL -> StatusRed.copy(alpha = 0.45f)
                                ServiceTestStatus.WARNING -> StatusAmber.copy(alpha = 0.45f)
                                ServiceTestStatus.UNKNOWN -> CardBorder
                            }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CheckStatusBadge(latest.status.toCheckStatus())
                                    OutlinedButton(
                                        onClick = { onRunSingleTest(active) },
                                        modifier = Modifier.height(48.dp),
                                        border = BorderStroke(1.dp, CardBorder)
                                    ) {
                                        Text("Run again", color = TextPrimary)
                                    }
                                }
                                Text(latest.summary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Text("Öneri: ${latest.recommendedAction}", style = MaterialTheme.typography.bodySmall, color = StatusAmber)
                            }
                        }

                        when (active) {
                            ServiceCategoryId.IDENTITY_IMEI -> DeviceIdentityContent(helper, adbSnapshot)
                            ServiceCategoryId.SIM_NETWORK -> SimNetworkContent(helper)
                            ServiceCategoryId.DISPLAY_TOUCH -> DisplayTouchTestContent(helper)
                            ServiceCategoryId.BRIGHTNESS_LED_TORCH -> TorchBrightnessTestContent(helper)
                            ServiceCategoryId.SENSORS -> SensorsLiveTestContent()
                            ServiceCategoryId.FINGERPRINT -> FingerprintTestContent(helper)
                            ServiceCategoryId.AUDIO_MIC_SPEAKER -> AudioMicSpeakerTestContent()
                            ServiceCategoryId.CAMERA_VIBRATION_KEYS -> CameraVibrationKeysTestContent(helper)
                            ServiceCategoryId.PLAY_SERVICES -> PlayServicesContent(helper)
                            ServiceCategoryId.ADB_APP_MANAGER -> AdbAppManagerContent(
                                adbSnapshot = adbSnapshot,
                                adbPackages = adbPackages,
                                isBusy = isAdbBusy,
                                onConnectAdb = onConnectAdb,
                                onLoadPackages = onLoadAdbPackages,
                                onUninstallPackage = onUninstallPackage,
                                onDisablePackage = onDisablePackage
                            )
                            ServiceCategoryId.WIFI_ADB -> WifiAdbContent()
                            ServiceCategoryId.OFFLINE_REPORT -> OfflineVaultContent(
                                serviceResults = serviceResults,
                                vaultEntries = vaultEntries,
                                vaultHasKey = vaultHasKey,
                                lastVaultMessage = lastVaultMessage,
                                onSaveReport = onSaveVaultReport,
                                onReadReport = onReadVaultReport,
                                onClearVault = onClearVault
                            )
                            ServiceCategoryId.AI_DIAGNOSTIC -> AiDiagnosticContent(serviceResults = serviceResults)
                        }
                    }
                }
            }
        }
    }
}
