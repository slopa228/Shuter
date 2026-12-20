package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PixelStrikeDarkScheme = darkColorScheme(
    primary = AmberGold,
    onPrimary = VoidBg,
    primaryContainer = AmberGoldDark,
    onPrimaryContainer = AmberGold,
    secondary = ElectricCyan,
    onSecondary = VoidBg,
    secondaryContainer = CyanDark,
    onSecondaryContainer = ElectricCyan,
    tertiary = EmeraldHp,
    onTertiary = VoidBg,
    tertiaryContainer = EmeraldDark,
    onTertiaryContainer = EmeraldHp,
    error = DangerCrimson,
    onError = TextPrimary,
    errorContainer = DangerDark,
    onErrorContainer = DangerCrimson,
    background = VoidBg,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateRaised,
    onSurfaceVariant = TextSecondary,
    outline = SlateBorder
)

val PixelShapes = Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp)
)

@Composable
fun PixelStrikeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PixelStrikeDarkScheme,
        typography = PixelTypography,
        shapes = PixelShapes,
        content = content
    )
}
