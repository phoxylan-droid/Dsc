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

private val DscLightColorScheme = lightColorScheme(
    primary = DscObsidian,
    onPrimary = Color.White,
    primaryContainer = DscGoldSoft,
    onPrimaryContainer = DscObsidian,
    secondary = DscGold,
    onSecondary = DscObsidian,
    secondaryContainer = Color(0xFFF2E6C9),
    onSecondaryContainer = DscObsidian,
    tertiary = DscGoldDeep,
    onTertiary = Color.White,
    tertiaryContainer = DscEmeraldSoft,
    onTertiaryContainer = DscEmerald,
    background = DscIvory,
    onBackground = DscInkPrimary,
    surface = DscPaper,
    onSurface = DscInkPrimary,
    surfaceVariant = DscWarmSurface,
    onSurfaceVariant = DscInkSecondary,
    outline = DscOutline,
    outlineVariant = Color(0xFFEBE8E0),
    error = DscCrimson,
    onError = Color.White,
    errorContainer = DscCrimsonSoft,
    onErrorContainer = DscCrimson
)

private val DscDarkColorScheme = darkColorScheme(
    primary = DscGoldBright,
    onPrimary = DscObsidian,
    primaryContainer = DscGoldMuted,
    onPrimaryContainer = DscGoldBright,
    secondary = DscGold,
    onSecondary = DscObsidian,
    secondaryContainer = DscSlateDark,
    onSecondaryContainer = DscGoldSoft,
    tertiary = DscEmeraldSoft,
    onTertiary = DscObsidian,
    background = DscObsidian,
    onBackground = Color(0xFFF5F4F0),
    surface = DscCharcoal,
    onSurface = Color(0xFFF5F4F0),
    surfaceVariant = DscSlateDark,
    onSurfaceVariant = Color(0xFFB5B9C4),
    outline = DscOutlineDark,
    outlineVariant = Color(0xFF282D38),
    error = Color(0xFFFF6B6B),
    onError = DscObsidian,
    errorContainer = Color(0xFF421515),
    onErrorContainer = Color(0xFFFFB4B4)
)

val DscShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DscCoachingTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DscDarkColorScheme else DscLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = DscTypography,
        shapes = DscShapes,
        content = content
    )
}
