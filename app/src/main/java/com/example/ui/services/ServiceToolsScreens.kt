package com.example.ui.services

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.adb.AdbConnectionState
import com.example.adb.AdbDeviceSnapshot
import com.example.adb.AdbInstalledPackage
import com.example.adb.WifiAdbDiscovery
import com.example.adb.WifiAdbServiceEndpoint
import com.example.core.security.SensitiveDataRedactor
import com.example.core.security.VaultEntryMeta
import com.example.services.HardwareDiagnosticsHelper
import com.example.services.ServiceTestResult
import com.example.ui.components.KeyValueRow
import com.example.ui.components.ServiceCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardElevated
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.JetBrainsMonoFamily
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
fun DeviceIdentityContent(helper: HardwareDiagnosticsHelper, adbSnapshot: AdbDeviceSnapshot?) {
    val result = remember(adbSnapshot) { helper.checkDeviceIdentity(adbSnapshot) }
    ServiceCard {
        Text("Cihaz Kimliği ve IMEI Durumu", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        StatusPill("Raw IMEI saklanmaz / maskeli", StatusAmber, StatusAmberBg)
        Text(result.summary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(
            "Android 10+ gizlilik kısıtı nedeniyle normal uygulamalar ve çoğu ADB shell oturumu IMEI okuyamaz. IMEI yazma, değiştirme veya klonlama kesinlikle desteklenmez.",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted
        )
    }
}

@Composable
fun SimNetworkContent(helper: HardwareDiagnosticsHelper) {
    val result = remember { helper.checkSimAndNetwork() }
    ServiceCard {
        Text("SIM / Şebeke Teşhisi", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Text(result.summary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(
            "ICCID, IMSI ve telefon numarası okunmaz veya saklanmaz. Şebeke/SIM kilidi atlatma özelliği bulunmaz.",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted
        )
    }
}

@Composable
fun PlayServicesContent(helper: HardwareDiagnosticsHelper) {
    val packages = remember { helper.inspectPlayPackages() }
    val online = remember { helper.isNetworkConnected() }
    ServiceCard {
        Text("Play Store / Google Play Services", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        packages.forEach { pkg ->
            ServiceCard(containerColor = CardElevated) {
                KeyValueRow("Paket", pkg.label)
                KeyValueRow("Kimlik", pkg.packageName, monospaceValue = true)
                KeyValueRow("Durum", if (pkg.installed) "Kurulu" else "Bulunamadı", valueColor = if (pkg.installed) StatusGreen else StatusRed)
                KeyValueRow("Sürüm", "${pkg.versionName} (${pkg.versionCode ?: "-"})", monospaceValue = true)
                KeyValueRow("İmza SHA-256", pkg.signatureSha256Prefix, monospaceValue = true)
            }
        }
        StatusPill(
            label = if (online) "Sunucu token doğrulaması backend gerektirir" else "Çevrimdışı — sunucu doğrulaması yapılamadı",
            color = StatusAmber,
            backgroundColor = StatusAmberBg
        )
        Text(
            "Play Integrity verdict'i yerel ve çevrimdışı kesin doğrulanamaz. Integrity/CTS bypass veya sahte verdict üretimi desteklenmez.",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted
        )
    }
}

@Composable
fun AdbAppManagerContent(
    adbSnapshot: AdbDeviceSnapshot,
    adbPackages: List<AdbInstalledPackage>,
    isBusy: Boolean,
    onConnectAdb: () -> Unit,
    onLoadPackages: () -> Unit,
    onUninstallPackage: (String) -> Unit,
    onDisablePackage: (String) -> Unit
) {
    var pendingAction by remember { mutableStateOf<Pair<String, Boolean>?>(null) } // packageName to isUninstall

    ServiceCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("USB ADB Motoru", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            StatusPill(
                label = adbSnapshot.state.labelTr,
                color = when (adbSnapshot.state) {
                    AdbConnectionState.READY -> StatusAmber
                    AdbConnectionState.ERROR -> StatusRed
                    else -> StatusSlate
                },
                backgroundColor = when (adbSnapshot.state) {
                    AdbConnectionState.READY -> StatusAmberBg
                    AdbConnectionState.ERROR -> StatusRedBg
                    else -> StatusSlateBg
                }
            )
        }
        Text(
            "DONANIMDA DOĞRULANMADI • Hedef cihazda USB hata ayıklama açık olmalı ve RSA onay penceresi kullanıcı tarafından kabul edilmelidir.",
            style = MaterialTheme.typography.bodySmall,
            color = StatusAmber
        )
        adbSnapshot.errorMessage?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = StatusRed)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onConnectAdb,
                enabled = !isBusy,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("adb_connect_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
            ) {
                Text("USB ADB Bağlan", color = TextPrimary)
            }
            OutlinedButton(
                onClick = onLoadPackages,
                enabled = !isBusy && adbSnapshot.state == AdbConnectionState.READY,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("adb_list_packages_button"),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Text("Listele", color = TextPrimary)
            }
        }
    }

    ServiceCard {
        Text("Kurulu Paketler (${adbPackages.size})", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        if (adbPackages.isEmpty()) {
            Text("Henüz paket listesi alınmadı.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
        } else {
            adbPackages.take(40).forEach { pkg ->
                ServiceCard(containerColor = CardElevated) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pkg.packageName, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily), color = TextPrimary)
                            Text(
                                text = if (pkg.isSystemApp) "Sistem paketi" else "Kullanıcı uygulaması",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (pkg.policy.isCriticalSystem) StatusAmber else TextSecondary
                            )
                        }
                        if (!pkg.policy.allowed) {
                            StatusPill("Korumalı", StatusAmber, StatusAmberBg)
                        }
                    }
                    if (pkg.policy.allowed) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { pendingAction = pkg.packageName to true },
                                modifier = Modifier.weight(1f).height(48.dp),
                                border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.5f))
                            ) {
                                Text("Kaldır", color = StatusRed)
                            }
                            OutlinedButton(
                                onClick = { pendingAction = pkg.packageName to false },
                                modifier = Modifier.weight(1f).height(48.dp),
                                border = BorderStroke(1.dp, CardBorder)
                            ) {
                                Text("Devre Dışı", color = TextSecondary)
                            }
                        }
                    } else {
                        Text(pkg.policy.reason, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                }
            }
        }
    }

    pendingAction?.let { (pkgName, isUninstall) ->
        AlertDialog(
            onDismissRequest = { pendingAction = null },
            title = { Text(if (isUninstall) "Uygulamayı Kaldır?" else "Uygulamayı Devre Dışı Bırak?") },
            text = {
                Text(
                    "Paket: $pkgName\n\n" +
                        "Bu işlem hedef cihazda kullanıcı verilerini etkileyebilir. Geri yükleme her cihazda garanti edilemez. Onaylıyor musunuz?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingAction = null
                        if (isUninstall) onUninstallPackage(pkgName) else onDisablePackage(pkgName)
                    }
                ) {
                    Text("Onayla", color = StatusRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingAction = null }) {
                    Text("İptal")
                }
            }
        )
    }
}

@Composable
fun WifiAdbContent() {
    val context = LocalContext.current
    val discovery = remember { WifiAdbDiscovery(context) }
    val discovered = remember { mutableStateListOf<WifiAdbServiceEndpoint>() }
    var isScanning by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { discovery.stopDiscovery() }
    }

    ServiceCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Wifi, contentDescription = null, tint = StatusAmber)
            Text("Wi-Fi ADB (Android 11+ Wireless Debugging)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        }
        StatusPill("TLS pairing istemcisi: Henüz desteklenmiyor", StatusAmber, StatusAmberBg)
        Text(
            "mDNS keşfi yalnızca kullanıcı başlattığında çalışır; sabit 5555 portu varsayılmaz, port taraması yapılmaz ve sahte 'Bağlı' durumu gösterilmez.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Text(
            "1. Hedef telefonda Geliştirici Seçenekleri → Kablosuz hata ayıklama açın.\n" +
                "2. Host ve hedef cihazı aynı Wi-Fi ağına bağlayın (VPN / AP isolation mDNS'yi engelleyebilir).\n" +
                "3. Eşleştirme portu (_adb-tls-pairing._tcp) ve bağlantı portu (_adb-tls-connect._tcp) ayrıdır.",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted
        )
        Button(
            onClick = {
                if (isScanning) {
                    discovery.stopDiscovery()
                    isScanning = false
                } else {
                    discovered.clear()
                    errorText = null
                    isScanning = true
                    discovery.startDiscovery(
                        onEndpointFound = { ep ->
                            if (discovered.none { it.hostAddress == ep.hostAddress && it.port == ep.port && it.isPairingService == ep.isPairingService }) {
                                discovered.add(ep)
                            }
                        },
                        onError = { err ->
                            errorText = err
                            isScanning = false
                        }
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("wifi_adb_discover_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = if (isScanning) StatusAmber else CrimsonAccent)
        ) {
            Text(if (isScanning) "mDNS Keşfini Durdur" else "Yerel mDNS Keşfini Başlat", color = TextPrimary)
        }
        errorText?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = StatusRed) }
        if (discovered.isEmpty()) {
            Text("Keşfedilen servis yok.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
        } else {
            discovered.forEach { ep ->
                ServiceCard(containerColor = CardElevated) {
                    KeyValueRow("Tür", if (ep.isPairingService) "Pairing (Eşleştirme)" else "Connect (Bağlantı)")
                    KeyValueRow("Adres : Port", "${ep.hostAddress}:${ep.port}", monospaceValue = true)
                    KeyValueRow("Servis", ep.serviceName, monospaceValue = true)
                }
            }
        }
    }
}

@Composable
fun OfflineVaultContent(
    serviceResults: List<ServiceTestResult>,
    vaultEntries: List<VaultEntryMeta>,
    vaultHasKey: Boolean,
    lastVaultMessage: String?,
    onSaveReport: () -> Unit,
    onReadReport: (String) -> Unit,
    onClearVault: () -> Unit
) {
    val context = LocalContext.current
    var showWipeDialog by remember { mutableStateOf(false) }

    ServiceCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = StatusGreen)
            Text("Şifreli Çevrimdışı Kasa (AES-256-GCM)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        }
        KeyValueRow("Keystore Anahtarı", if (vaultHasKey) "Aktif" else "Henüz oluşturulmadı")
        KeyValueRow("Şifreli Kayıt Sayısı", vaultEntries.size.toString(), monospaceValue = true)
        Text(
            "Raporlar kaydedilmeden önce SensitiveDataRedactor filtresinden geçer; ham IMEI, IMSI, ICCID, seri no, telefon numarası ve özel anahtarlar saklanmaz.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        lastVaultMessage?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = StatusAmber)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onSaveReport,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("vault_save_report_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
            ) {
                Text("Şifreli Kaydet", color = TextPrimary)
            }
            OutlinedButton(
                onClick = {
                    val plainSummary = serviceResults.joinToString("\n") {
                        "[${it.status.labelTr}] ${it.title}: ${it.summary}"
                    }.ifBlank { "Henüz servis testi çalıştırılmadı." }
                    val redacted = SensitiveDataRedactor.redact(plainSummary)
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "MiGoat Service Suite — Redakte Edilmiş Rapor")
                        putExtra(Intent.EXTRA_TEXT, redacted)
                    }
                    runCatching { context.startActivity(Intent.createChooser(sendIntent, "Redakte Edilmiş Raporu Paylaş")) }
                },
                modifier = Modifier.height(48.dp),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Icon(Icons.Default.Share, contentDescription = "Dışa aktar", tint = TextPrimary)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Dışa Aktar", color = TextPrimary)
            }
        }
        OutlinedButton(
            onClick = { showWipeDialog = true },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.5f))
        ) {
            Icon(Icons.Default.DeleteForever, contentDescription = null, tint = StatusRed)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Şifreli Kayıtları ve Anahtarı Sil", color = StatusRed)
        }
    }

    ServiceCard {
        Text("Kayıtlı Şifreli Raporlar", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        if (vaultEntries.isEmpty()) {
            Text("Kasa boş.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
        } else {
            vaultEntries.forEach { entry ->
                OutlinedButton(
                    onClick = { onReadReport(entry.id) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Text("${entry.id} (${entry.sizeBytes} B)", color = TextPrimary, modifier = Modifier.weight(1f))
                    Text("Aç", color = StatusAmber)
                }
            }
        }
    }

    if (showWipeDialog) {
        AlertDialog(
            onDismissRequest = { showWipeDialog = false },
            title = { Text("Geri Alınamaz Silme") },
            text = {
                Text("Tüm şifreli yerel servis raporları ve Android Keystore AES-256-GCM anahtarı kalıcı olarak silinecektir. Bu işlem geri alınamaz!")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showWipeDialog = false
                        onClearVault()
                    }
                ) {
                    Text("Kalıcı Olarak Sil", color = StatusRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeDialog = false }) { Text("İptal") }
            }
        )
    }
}
