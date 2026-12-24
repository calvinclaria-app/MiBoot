package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MiGoatDarkColorScheme = darkColorScheme(
    primary = CrimsonAccent,
    onPrimary = TextPrimary,
    primaryContainer = CrimsonContainer,
    onPrimaryContainer = CrimsonBright,
    secondary = StatusSlate,
    onSecondary = GraphiteBg,
    secondaryContainer = StatusSlateBg,
    onSecondaryContainer = TextPrimary,
    tertiary = StatusGreen,
    onTertiary = GraphiteBg,
    background = GraphiteBg,
    onBackground = TextPrimary,
    surface = AnthraciteSurface,
    onSurface = TextPrimary,
    surfaceVariant = CardElevated,
    onSurfaceVariant = TextSecondary,
    outline = CardBorder,
    outlineVariant = CardBorderSubtle,
    error = StatusRed,
    onError = TextPrimary,
    errorContainer = StatusRedBg,
    onErrorContainer = StatusRed
)

val MiGoatShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun MiGoatTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MiGoatDarkColorScheme,
        typography = MiGoatTypography,
        shapes = MiGoatShapes,
        content = content
    )
}
