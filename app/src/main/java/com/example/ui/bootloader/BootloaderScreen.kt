package com.example.ui.bootloader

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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.ui.MiGoatUiState
import com.example.ui.components.AdaptiveContentContainer
import com.example.ui.components.KeyValueRow
import com.example.ui.components.MiGoatTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.ServiceCard
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.GraphiteBg
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun BootloaderScreen(
    uiState: MiGoatUiState,
    onBack: () -> Unit,
    onQueryDevice: () -> Unit
) {
    val context = LocalContext.current
    fun openUrl(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    Scaffold(
        containerColor = GraphiteBg,
        topBar = {
            MiGoatTopBar(
                title = "Bootloader",
                subtitle = "Yalnızca Resmî Xiaomi Başvuru Yolu",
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
                    ServiceCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = StatusAmber)
                            Text("Doğrulanmış Bootloader Durumu", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        KeyValueRow("Product", uiState.targetDevice.product, monospaceValue = true)
                        KeyValueRow("unlocked", uiState.targetDevice.unlocked, monospaceValue = true)
                        KeyValueRow("Anti-Rollback", uiState.targetDevice.antiRollbackVersion, monospaceValue = true)
                        Button(
                            onClick = onQueryDevice,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("bootloader_query_status"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
                        ) {
                            Text("Fastboot'tan Durumu Sorgula", color = TextPrimary)
                        }
                    }

                    ServiceCard(containerColor = StatusRedBg, borderColor = StatusRed.copy(alpha = 0.45f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = StatusRed)
                            Text("Veri Silme ve Yetki Uyarısı", style = MaterialTheme.typography.titleSmall, color = StatusRed)
                        }
                        Text(
                            text = "Bootloader kilidini açmak tüm kullanıcı verilerini siler. MiGoat Xiaomi hesap parolanızı veya doğrulama kodunuzu ASLA istemez; bekleme süresi, sunucu kontrolü veya izin sınırlarını aşmaz.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }

                    SectionHeader(title = "Resmî Başvuru Süreci (HyperOS)")
                    ServiceCard {
                        Text(
                            text = "HyperOS kullanan uygun Xiaomi / Redmi / POCO cihazlarda kilit açma başvurusu ve izni Xiaomi Community üzerinden yürütülür.\n\n" +
                                "Hesap eşleştirme, bekleme süresi ve uygunluk kuralları Xiaomi tarafından değiştirilebilir; güncel şartları doğrudan resmî bağlantılardan doğrulayın.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "Kaynak kontrol tarihi: 2026-12-24",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        OutlinedButton(
                            onClick = { openUrl("https://www.mi.com/tr/support/faq/details/KA-773778/") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Text("Xiaomi Türkiye Bootloader SSS (KA-773778)", color = TextPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextSecondary)
                        }
                        OutlinedButton(
                            onClick = { openUrl("https://www.mi.com/global/support/faq/details/KA-07238/") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Text("Xiaomi Global Bootloader SSS (KA-07238)", color = TextPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextSecondary)
                        }
                    }

                    ServiceCard(containerColor = StatusAmberBg, borderColor = StatusAmber.copy(alpha = 0.35f)) {
                        Text(
                            text = "Kilitleme Politikası: MiGoat içinde bootloader kilitleme (oem lock / flashing lock) komutu tamamen kaldırılmıştır ve desteklenmez.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusAmber
                        )
                    }
                }
            }
        }
    }
}
