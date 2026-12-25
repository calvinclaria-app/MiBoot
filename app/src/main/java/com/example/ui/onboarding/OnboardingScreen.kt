package com.example.ui.onboarding

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.components.ServiceCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardElevated
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.GraphiteBg
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.TextMuted
import com.example.bootloader.OnboardingQuotes
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Calendar

private data class OnboardingPageData(
    val stepLabel: String,
    val titleRes: Int,
    val bodyRes: Int,
    val imageRes: Int,
    val imageDescRes: Int,
    val quoteText: String,
    val highlightTitle: String,
    val highlightBody: String,
    val highlightIsWarning: Boolean
)

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    var currentStep by remember { mutableIntStateOf(0) }
    val dayOfYear = remember { Calendar.getInstance().get(Calendar.DAY_OF_YEAR) }
    val pages = remember(dayOfYear) {
        listOf(
            OnboardingPageData(
                stepLabel = "ADIM 1 / 3",
                titleRes = R.string.onboarding_title_1,
                bodyRes = R.string.onboarding_body_1,
                imageRes = R.drawable.img_goat_hero,
                imageDescRes = R.string.cd_goat_hero,
                quoteText = OnboardingQuotes.quoteForDay(dayOfYear),
                highlightTitle = "Güvenlik ve Veri Uyarısı",
                highlightBody = "Cihaza yazma yapan tüm işlemlerde 23 güvenlik kapısı ve kullanıcı onayı zorunludur. Bootloader kilidini açmak tüm kullanıcı verilerini siler.",
                highlightIsWarning = true
            ),
            OnboardingPageData(
                stepLabel = "ADIM 2 / 3",
                titleRes = R.string.onboarding_title_2,
                bodyRes = R.string.onboarding_body_2,
                imageRes = R.drawable.img_service_bench,
                imageDescRes = R.string.cd_service_bench,
                quoteText = OnboardingQuotes.quoteForDay(dayOfYear + 2),
                highlightTitle = "Resmî Olmayan Yetki Taklidi Yok",
                highlightBody = "MiGoat kilitli bootloader güvenliğini atlatmaz, özel sunucu API'si çağırmaz ve Xiaomi hesap parolanızı veya token bilginizi asla istemez.",
                highlightIsWarning = false
            ),
            OnboardingPageData(
                stepLabel = "ADIM 3 / 3",
                titleRes = R.string.onboarding_title_3,
                bodyRes = R.string.onboarding_body_3,
                imageRes = R.drawable.img_otg_diagram,
                imageDescRes = R.string.cd_otg_diagram,
                quoteText = OnboardingQuotes.quoteForDay(dayOfYear + 4),
                highlightTitle = "Fastboot ≠ ADB • Yedekleme Şart",
                highlightBody = "Fastboot modunda USB hata ayıklama gerekmez. İzinler yalnızca ihtiyaç anında istenir; ROM veya bootloader işlemi öncesinde verilerinizi yedekleyin.",
                highlightIsWarning = true
            )
        )
    }

    val page = pages[currentStep]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GraphiteBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    label = page.stepLabel,
                    color = CrimsonBright,
                    backgroundColor = CrimsonContainer
                )
                TextButton(
                    onClick = onFinish,
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text(stringResource(R.string.action_skip), color = TextSecondary)
                }
            }

            Crossfade(
                targetState = page,
                animationSpec = tween(durationMillis = 180),
                label = "onboarding_page"
            ) { item ->
                val context = LocalContext.current
                val imageRequest = remember(item.imageRes) {
                    ImageRequest.Builder(context)
                        .data(item.imageRes)
                        .allowHardware(false)
                        .crossfade(false)
                        .build()
                }
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    val previewPainter = if (LocalInspectionMode.current) {
                        painterResource(item.imageRes)
                    } else null

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = CardElevated,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AsyncImage(
                            model = imageRequest,
                            contentDescription = stringResource(item.imageDescRes),
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        )
                    }

                    Text(
                        text = stringResource(item.titleRes),
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary
                    )

                    Text(
                        text = stringResource(item.bodyRes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CardElevated,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_quote_card")
                    ) {
                        Text(
                            text = "“${item.quoteText}”",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }

                    ServiceCard(
                        containerColor = if (item.highlightIsWarning) StatusAmberBg else StatusGreenBg,
                        borderColor = (if (item.highlightIsWarning) StatusAmber else StatusGreen).copy(alpha = 0.4f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (item.highlightIsWarning) Icons.Default.Security else Icons.Default.Usb,
                                contentDescription = null,
                                tint = if (item.highlightIsWarning) StatusAmber else StatusGreen
                            )
                            Text(
                                text = item.highlightTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (item.highlightIsWarning) StatusAmber else StatusGreen
                            )
                        }
                        Text(
                            text = item.highlightBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(pages.size) { index ->
                    val active = index == currentStep
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(6.dp)
                            .width(if (active) 28.dp else 8.dp)
                            .clip(CircleShape)
                            .background(if (active) CrimsonAccent else TextMuted.copy(alpha = 0.45f))
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (currentStep > 0) {
                    OutlinedButton(
                        onClick = { currentStep-- },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("onboarding_back_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Text(stringResource(R.string.action_back), color = TextPrimary)
                    }
                }

                Button(
                    onClick = {
                        if (currentStep < pages.lastIndex) {
                            currentStep++
                        } else {
                            onFinish()
                        }
                    },
                    modifier = Modifier
                        .weight(if (currentStep > 0) 1.5f else 1f)
                        .height(52.dp)
                        .testTag("onboarding_next_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
                ) {
                    Text(
                        text = if (currentStep < pages.lastIndex) {
                            stringResource(R.string.action_next)
                        } else {
                            stringResource(R.string.action_start)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}
