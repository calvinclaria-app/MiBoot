package com.example.ui.miflash

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.model.PackageType
import com.example.data.rom.RomFinderHelper
import com.example.data.rom.RomFinderRegion
import com.example.ui.components.KeyValueRow
import com.example.ui.components.ServiceCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun RomFinderCard(
    hardwareProduct: String,
    referenceCodename: String
) {
    val context = LocalContext.current
    var selectedRegion by remember { mutableStateOf(RomFinderRegion.GLOBAL) }
    var copiedFeedback by remember { mutableStateOf<String?>(null) }

    val lookup = remember(hardwareProduct, referenceCodename, selectedRegion) {
        RomFinderHelper.buildTargetLookup(
            targetProductFromHardware = hardwareProduct,
            fallbackCodename = referenceCodename,
            region = selectedRegion,
            requestedType = PackageType.FASTBOOT_ROM
        )
    }

    ServiceCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.TravelExplore, contentDescription = null, tint = StatusAmber)
            Text("ROM Bulucu (Manuel Kaynak Yönlendirme)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        }
        StatusPill(
            label = if (lookup.isFromVerifiedHardware) "Donanım codename okundu" else "Referans profil (doğrulanmadı)",
            color = if (lookup.isFromVerifiedHardware) StatusGreen else StatusAmber,
            backgroundColor = if (lookup.isFromVerifiedHardware) StatusGreenBg else StatusAmberBg
        )
        Text(
            text = "miuirom.org belgelenmiş bir JSON API değildir; MiGoat sahte katalog veya otomatik indirme yapmaz. Fastboot flash için yalnızca Fastboot ROM (.tgz) seçin — Recovery / OTA paketleri ayrı türlerdir.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RomFinderRegion.entries.forEach { region ->
                FilterChip(
                    selected = selectedRegion == region,
                    onClick = { selectedRegion = region },
                    label = { Text(region.labelTr) }
                )
            }
        }

        KeyValueRow("Hedef Model", lookup.displayModel)
        KeyValueRow("Codename", lookup.codename, monospaceValue = true)
        KeyValueRow("İstenen Tür", lookup.requestedType.labelTr)
        KeyValueRow("Kaynak Kontrol", lookup.sourceCheckDate)
        Text(lookup.redirectVerificationNote, style = MaterialTheme.typography.bodySmall, color = StatusAmber)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(lookup.pageUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }.onFailure {
                        copiedFeedback = "Tarayıcı açılamadı; bağlantıyı kopyalayın."
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("rom_finder_open_web"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
            ) {
                Text("Web Sayfasını Aç", color = TextPrimary)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            OutlinedButton(
                onClick = {
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cb?.setPrimaryClip(ClipData.newPlainText("ROM Kaynağı", lookup.pageUrl))
                    copiedFeedback = "Bağlantı panoya kopyalandı."
                },
                modifier = Modifier.height(48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Bağlantıyı kopyala", tint = TextPrimary)
            }
        }
        copiedFeedback?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = TextMuted) }
    }
}
