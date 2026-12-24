package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.model.CheckStatus
import com.example.core.model.StructuredError
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.GraphiteBg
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
fun ServiceCard(
    modifier: Modifier = Modifier,
    containerColor: Color = CardSurface,
    borderColor: Color = CardBorder,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .then(clickableModifier),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
fun CheckStatusBadge(status: CheckStatus, modifier: Modifier = Modifier) {
    val (label, color, bg, icon) = when (status) {
        CheckStatus.PASS -> Quad("Doğrulandı", StatusGreen, StatusGreenBg, Icons.Default.CheckCircle)
        CheckStatus.WARNING -> Quad("Uyarı", StatusAmber, StatusAmberBg, Icons.Default.Warning)
        CheckStatus.FAIL -> Quad("Hata", StatusRed, StatusRedBg, Icons.Default.Error)
        CheckStatus.UNKNOWN -> Quad("Bilinmiyor", StatusSlate, StatusSlateBg, Icons.Default.HelpOutline)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = color, modifier = Modifier.size(14.dp))
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = color)
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun StatusIcon(status: CheckStatus, modifier: Modifier = Modifier) {
    val (icon, tint, desc) = when (status) {
        CheckStatus.PASS -> Triple(Icons.Default.CheckCircle, StatusGreen, "Başarılı")
        CheckStatus.WARNING -> Triple(Icons.Default.Warning, StatusAmber, "Uyarı")
        CheckStatus.FAIL -> Triple(Icons.Default.Error, StatusRed, "Hata")
        CheckStatus.UNKNOWN -> Triple(Icons.Default.HelpOutline, StatusSlate, "Bilinmiyor")
    }
    Icon(imageVector = icon, contentDescription = desc, tint = tint, modifier = modifier.size(20.dp))
}

@Composable
fun SectionHeader(title: String, subtitle: String? = null, badge: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            if (subtitle != null) {
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }
        }
        if (badge != null) {
            StatusPill(
                label = badge,
                color = CrimsonBright,
                backgroundColor = CrimsonContainer
            )
        }
    }
}

@Composable
fun KeyValueRow(key: String, value: String, monospaceValue: Boolean = false, valueColor: Color = TextPrimary) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = key,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.weight(0.45f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = if (monospaceValue) {
                MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily)
            } else {
                MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
            },
            color = valueColor,
            modifier = Modifier.weight(0.55f)
        )
    }
}

@Composable
fun StructuredErrorCard(error: StructuredError) {
    ServiceCard(
        containerColor = StatusRedBg,
        borderColor = StatusRed.copy(alpha = 0.45f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Error, contentDescription = "Hata", tint = StatusRed, modifier = Modifier.size(20.dp))
            Text(text = "Hata Kodu: ${error.code}", style = MaterialTheme.typography.labelLarge, color = StatusRed)
        }
        Text(text = "Ne oldu? ${error.whatHappened}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        Text(text = "Neden olabilir? ${error.possibleCause}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(text = "Güvenli sonraki adım: ${error.safeNextStep}", style = MaterialTheme.typography.bodySmall, color = StatusAmber)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MiGoatTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = GraphiteBg,
            titleContentColor = TextPrimary
        ),
        navigationIcon = {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("top_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Geri dön",
                        tint = TextPrimary
                    )
                }
            }
        },
        title = {
            Column {
                Text(text = title, style = MaterialTheme.typography.titleLarge, color = TextPrimary, maxLines = 1)
                if (subtitle != null) {
                    Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted, maxLines = 1)
                }
            }
        },
        actions = { actions() }
    )
}

@Composable
fun AdaptiveContentContainer(content: @Composable ColumnScope.() -> Unit) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
fun IconBadge(
    icon: ImageVector,
    tint: Color,
    backgroundColor: Color,
    sizeDp: Int = 40
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size((sizeDp * 0.55f).dp)
        )
    }
}
