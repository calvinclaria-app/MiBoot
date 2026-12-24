package com.example.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MiscellaneousServices
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.core.AppConstants
import com.example.core.model.CheckStatus
import com.example.core.model.ProtocolMode
import com.example.ui.MiGoatUiState
import com.example.ui.components.AdaptiveContentContainer
import com.example.ui.components.IconBadge
import com.example.ui.components.KeyValueRow
import com.example.ui.components.MiGoatTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.ServiceCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StructuredErrorCard
import com.example.ui.navigation.MiGoatRoute
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardElevated
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonContainer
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class MenuCategoryItem(
    val route: MiGoatRoute,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val accentBg: Color,
    val badge: String? = null,
    val testTag: String
)

@Composable
fun DashboardScreen(
    uiState: MiGoatUiState,
    lastOperation: String,
    onRefreshUsb: () -> Unit,
    onRequestPermission: (String) -> Unit,
    onQueryDevice: () -> Unit,
    onNavigate: (MiGoatRoute) -> Unit
) {
    val categories = listOf(
        MenuCategoryItem(
            route = MiGoatRoute.Dashboard,
            title = stringResource(R.string.cat_dashboard),
            subtitle = "Canlı USB durumu ve hızlı tarama",
            icon = Icons.Default.Dashboard,
            accent = CrimsonBright,
            accentBg = CrimsonContainer,
            badge = "Aktif",
            testTag = "cat_dashboard"
        ),
        MenuCategoryItem(
            route = MiGoatRoute.Root,
            title = stringResource(R.string.cat_root),
            subtitle = "boot/init_boot analiz • Magisk & APatch",
            icon = Icons.Default.Build,
            accent = StatusAmber,
            accentBg = StatusAmberBg,
            badge = "Salt-okunur",
            testTag = "cat_root"
        ),
        MenuCategoryItem(
            route = MiGoatRoute.MiFlash,
            title = stringResource(R.string.cat_miflash),
            subtitle = "ROM bulucu, 23 güvenlik kapısı ve canlı ekran",
            icon = Icons.Default.FlashOn,
            accent = CrimsonBright,
            accentBg = CrimsonContainer,
            badge = "Plan",
            testTag = "cat_miflash"
        ),
        MenuCategoryItem(
            route = MiGoatRoute.AppHealth,
            title = stringResource(R.string.cat_app_health),
            subtitle = "OTG, USB izni, pil ve depolama",
            icon = Icons.Default.HealthAndSafety,
            accent = StatusSlate,
            accentBg = StatusSlateBg,
            testTag = "cat_app_health"
        ),
        MenuCategoryItem(
            route = MiGoatRoute.RomHealth,
            title = stringResource(R.string.cat_rom_health),
            subtitle = "TGZ / klasör tarama ve SHA-256",
            icon = Icons.Default.Memory,
            accent = StatusGreen,
            accentBg = StatusGreenBg,
            testTag = "cat_rom_health"
        ),
        MenuCategoryItem(
            route = MiGoatRoute.Problems,
            title = stringResource(R.string.cat_problems),
            subtitle = "WOFMIXM.C10 ve log tanılama",
            icon = Icons.Default.BugReport,
            accent = StatusAmber,
            accentBg = StatusAmberBg,
            testTag = "cat_problems"
        ),
        MenuCategoryItem(
            route = MiGoatRoute.Bootloader,
            title = stringResource(R.string.cat_bootloader),
            subtitle = "Kilit durumu ve resmî Xiaomi yolu",
            icon = Icons.Default.LockOpen,
            accent = StatusSlate,
            accentBg = StatusSlateBg,
            testTag = "cat_bootloader"
        ),
        MenuCategoryItem(
            route = MiGoatRoute.Console,
            title = stringResource(R.string.cat_console),
            subtitle = "İzinli Fastboot komutları",
            icon = Icons.Default.Terminal,
            accent = CrimsonBright,
            accentBg = CrimsonContainer,
            testTag = "cat_console"
        ),
        MenuCategoryItem(
            route = MiGoatRoute.Services,
            title = stringResource(R.string.cat_services),
            subtitle = "13 modül: testler, AI teşhis, ADB",
            icon = Icons.Default.MiscellaneousServices,
            accent = StatusGreen,
            accentBg = StatusGreenBg,
            badge = "Yeni",
            testTag = "cat_services"
        ),
        MenuCategoryItem(
            route = MiGoatRoute.History,
            title = stringResource(R.string.cat_history),
            subtitle = "Filtrelenebilir oturum günlükleri",
            icon = Icons.Default.History,
            accent = StatusSlate,
            accentBg = StatusSlateBg,
            testTag = "cat_history"
        ),
        MenuCategoryItem(
            route = MiGoatRoute.Settings,
            title = stringResource(R.string.cat_settings),
            subtitle = "Açık kaynak depo, sürüm ve lisans",
            icon = Icons.Default.Settings,
            accent = TextSecondary,
            accentBg = CardElevated,
            testTag = "cat_settings"
        )
    )

    val primaryDevice = uiState.attachedDevices.firstOrNull()
    val passCount = uiState.healthChecks.count { it.status == CheckStatus.PASS }
    val warnCount = uiState.healthChecks.count { it.status == CheckStatus.WARNING }
    val failCount = uiState.healthChecks.count { it.status == CheckStatus.FAIL }

    Scaffold(
        containerColor = GraphiteBg,
        topBar = {
            MiGoatTopBar(
                title = "${AppConstants.APP_DISPLAY_NAME} · v${BuildConfig.VERSION_NAME}",
                subtitle = "OTG Xiaomi Servis, ADB & Fastboot Paneli",
                actions = {
                    IconButton(
                        onClick = onRefreshUsb,
                        modifier = Modifier.testTag("dashboard_refresh_usb")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh_usb),
                            tint = TextPrimary
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)
        ) {
            item {
                AdaptiveContentContainer {
                    // Honest build status strip
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = StatusAmberBg,
                        border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Usb, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Durum: Donanımda doğrulanmadı • Gerçek UsbManager aktif, simülasyon yok.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusAmber
                            )
                        }
                    }

                    // Reference target profile note (explicitly unverified)
                    ServiceCard(containerColor = CardElevated) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Başlangıç Hedef Profili",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                            StatusPill(
                                label = "Doğrulanmadı",
                                color = StatusAmber,
                                backgroundColor = StatusAmberBg
                            )
                        }
                        KeyValueRow("Model", uiState.referenceProfile.marketingName)
                        KeyValueRow(
                            "Codename / Bölge",
                            "${uiState.referenceProfile.reportedCodename} • ${uiState.referenceProfile.regionFamily}/${uiState.referenceProfile.reportedRegionCode}",
                            monospaceValue = true
                        )
                        KeyValueRow(
                            "Bildirilen Yazılım",
                            "${uiState.referenceProfile.reportedSoftwareExample} (Android ${uiState.referenceProfile.reportedAndroidVersion})",
                            monospaceValue = true
                        )
                        KeyValueRow("Root Durumu", "Root yok (normal durum)")
                    }

                    // Target device live USB card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF1F1618), CardSurface)
                                )
                            )
                    ) {
                        ServiceCard(
                            containerColor = Color.Transparent,
                            borderColor = if (primaryDevice != null) CrimsonAccent.copy(alpha = 0.5f) else CardBorder
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    IconBadge(
                                        icon = Icons.Default.Usb,
                                        tint = if (primaryDevice != null) StatusGreen else CrimsonBright,
                                        backgroundColor = if (primaryDevice != null) StatusGreenBg else CrimsonContainer
                                    )
                                    Column {
                                        Text(
                                            text = "Hedef Cihaz Bağlantısı",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = if (uiState.isUsbHostSupported) "Host USB OTG: Hazır" else "Host USB OTG: Desteklenmiyor",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (uiState.isUsbHostSupported) StatusGreen else StatusRed
                                        )
                                    }
                                }
                                StatusPill(
                                    label = when {
                                        primaryDevice == null -> "Bağlı değil"
                                        primaryDevice.detectedMode == ProtocolMode.FASTBOOT_BOOTLOADER -> "Fastboot"
                                        primaryDevice.detectedMode == ProtocolMode.ADB -> "ADB"
                                        else -> "USB"
                                    },
                                    color = when {
                                        primaryDevice == null -> TextMuted
                                        primaryDevice.detectedMode == ProtocolMode.FASTBOOT_BOOTLOADER -> StatusGreen
                                        else -> StatusAmber
                                    },
                                    backgroundColor = when {
                                        primaryDevice == null -> CardElevated
                                        primaryDevice.detectedMode == ProtocolMode.FASTBOOT_BOOTLOADER -> StatusGreenBg
                                        else -> StatusAmberBg
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.height(2.dp))
                            KeyValueRow("Bağlı USB sayısı", "${uiState.attachedDevices.size}")
                            KeyValueRow(
                                "Son USB Tarama",
                                uiState.lastUsbScanTimeMillis?.let {
                                    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(it))
                                } ?: "Henüz taranmadı",
                                monospaceValue = true
                            )
                            KeyValueRow(
                                "Son USB Hata Kodu",
                                uiState.lastUsbErrorCode ?: "Yok",
                                monospaceValue = true,
                                valueColor = if (uiState.lastUsbErrorCode != null) StatusRed else TextSecondary
                            )
                            KeyValueRow(
                                "Product / Codename",
                                uiState.targetDevice.product,
                                monospaceValue = true,
                                valueColor = if (uiState.targetDevice.product != "UNKNOWN") StatusGreen else TextSecondary
                            )
                            KeyValueRow(
                                "Bootloader (unlocked)",
                                uiState.targetDevice.unlocked,
                                monospaceValue = true
                            )
                            if (primaryDevice != null) {
                                val hasBulkIn = primaryDevice.interfaces.any { it.hasBulkIn }
                                val hasBulkOut = primaryDevice.interfaces.any { it.hasBulkOut }
                                val connDurationSec = primaryDevice.connectedSinceMillis?.let {
                                    ((System.currentTimeMillis() - it) / 1000L).coerceAtLeast(0L)
                                }
                                KeyValueRow("USB Üretici", primaryDevice.manufacturerName)
                                KeyValueRow(
                                    "VID : PID",
                                    "${primaryDevice.vendorHex}:${primaryDevice.productHex}",
                                    monospaceValue = true
                                )
                                KeyValueRow(
                                    "Arayüz / Bulk",
                                    "${primaryDevice.interfaces.size} • IN:${if (hasBulkIn) "Var" else "Yok"} OUT:${if (hasBulkOut) "Var" else "Yok"}",
                                    monospaceValue = true
                                )
                                KeyValueRow(
                                    "USB İzni",
                                    if (primaryDevice.hasPermission) "Onaylandı" else "İzin gerekli",
                                    valueColor = if (primaryDevice.hasPermission) StatusGreen else StatusAmber
                                )
                                KeyValueRow(
                                    "Bağlantı Süresi",
                                    connDurationSec?.let { "${it} sn" } ?: "Bilinmiyor",
                                    monospaceValue = true
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            KeyValueRow(
                                "Host Pil",
                                buildString {
                                    append(if (uiState.batteryPercent >= 0) "%${uiState.batteryPercent}" else "UNKNOWN")
                                    if (uiState.hostIsCharging) append(" (Şarjda)")
                                    uiState.hostBatteryTempC?.let { append(" • %.1f°C".format(it)) }
                                    uiState.hostBatteryVoltageMv?.let { append(" • ${it}mV") }
                                },
                                monospaceValue = true
                            )
                            KeyValueRow(
                                "Hedef Pil",
                                uiState.targetDevice.targetBatteryPercent?.let { "%$it" }
                                    ?: "Fastboot modunda ölçülemedi",
                                valueColor = StatusAmber
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (primaryDevice != null && !primaryDevice.hasPermission) {
                                    Button(
                                        onClick = { onRequestPermission(primaryDevice.deviceName) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("dashboard_request_usb_perm"),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
                                    ) {
                                        Text("USB İzni İste", color = TextPrimary)
                                    }
                                } else {
                                    Button(
                                        onClick = onQueryDevice,
                                        enabled = !uiState.isQueryingDevice,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("dashboard_query_fastboot"),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
                                    ) {
                                        if (uiState.isQueryingDevice) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = TextPrimary, strokeWidth = 2.dp)
                                            Spacer(modifier = Modifier.width(8.dp))
                                        }
                                        Text("Fastboot Sorgula", color = TextPrimary)
                                    }
                                }
                                OutlinedButton(
                                    onClick = onRefreshUsb,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("dashboard_scan_btn"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, CardBorder)
                                ) {
                                    Text("Tara", color = TextPrimary)
                                }
                            }
                        }
                    }

                    uiState.lastError?.let { StructuredErrorCard(it) }

                    // Summary strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryChip("Doğrulandı", "$passCount", StatusGreen, StatusGreenBg, Modifier.weight(1f))
                        SummaryChip("Uyarı", "$warnCount", StatusAmber, StatusAmberBg, Modifier.weight(1f))
                        SummaryChip("Hata", "$failCount", StatusRed, StatusRedBg, Modifier.weight(1f))
                    }

                    // Last operation shortcut
                    ServiceCard(
                        containerColor = CardElevated,
                        onClick = { onNavigate(MiGoatRoute.History) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Son İşlem & İşlem Geçmişi", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                Text(
                                    text = lastOperation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 2
                                )
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted)
                        }
                    }

                    SectionHeader(
                        title = "Servis Kategorileri",
                        subtitle = "11 modül • Önce teşhis, sonra onay, en son flash"
                    )

                    categories.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { cat ->
                                CategoryTile(
                                    item = cat,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onNavigate(cat.route) }
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryChip(
    label: String,
    value: String,
    color: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = color)
        }
    }
}

@Composable
private fun CategoryTile(
    item: MenuCategoryItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(140.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(item.testTag),
        shape = RoundedCornerShape(18.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                IconBadge(icon = item.icon, tint = item.accent, backgroundColor = item.accentBg, sizeDp = 38)
                if (item.badge != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = item.accentBg
                    ) {
                        Text(
                            text = item.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = item.accent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = item.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1)
                Text(text = item.subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted, maxLines = 2)
            }
        }
    }
}
