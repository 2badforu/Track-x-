package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = Color.White,
    primaryContainer = EmeraldMist,
    onPrimaryContainer = EmeraldForest,
    secondary = EmeraldVibrant,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F7EE),
    onSecondaryContainer = EmeraldForest,
    tertiary = AmberWarning,
    onTertiary = Color.White,
    tertiaryContainer = AmberWarningLight,
    onTertiaryContainer = Color(0xFF78350F),
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonErrorLight,
    onErrorContainer = Color(0xFF7F1D1D),
    background = AlabasterBg,
    onBackground = SlateInk,
    surface = SurfaceWhite,
    onSurface = SlateInk,
    surfaceVariant = SurfaceAlt,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFBFD),
    surfaceContainer = SurfaceWhite,
    surfaceContainerHigh = Color(0xFFF0F3F6),
    surfaceContainerHighest = Color(0xFFE6EBF0),
    outline = Color(0xFFCBD5E1),
    outlineVariant = SlateLine
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldBright,
    onPrimary = EmeraldForest,
    primaryContainer = EmeraldPine,
    onPrimaryContainer = EmeraldMist,
    secondary = EmeraldVibrant,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF0E3A2F),
    onSecondaryContainer = EmeraldMist,
    tertiary = AmberWarningBright,
    onTertiary = Color(0xFF422006),
    tertiaryContainer = AmberWarningDarkContainer,
    onTertiaryContainer = AmberWarningLight,
    error = CrimsonErrorBright,
    onError = Color(0xFF450A0A),
    errorContainer = CrimsonErrorDarkContainer,
    onErrorContainer = CrimsonErrorLight,
    background = CarbonBg,
    onBackground = Color(0xFFF1F5F9),
    surface = VaultSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = VaultSurfaceHigh,
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = Color(0xFF090E12),
    surfaceContainerLow = Color(0xFF10181D),
    surfaceContainer = VaultSurface,
    surfaceContainerHigh = VaultSurfaceHigh,
    surfaceContainerHighest = Color(0xFF23323C),
    outline = Color(0xFF475569),
    outlineVariant = SlateLineDark
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AssetPulseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
