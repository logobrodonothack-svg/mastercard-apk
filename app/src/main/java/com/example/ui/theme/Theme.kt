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

private val DarkColorScheme = darkColorScheme(
    primary = MasterCardRed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4F0911),
    onPrimaryContainer = Color(0xFFFFDAD9),
    secondary = MasterCardAmber,
    onSecondary = InkBlack,
    secondaryContainer = Color(0xFF4B3004),
    onSecondaryContainer = Color(0xFFFFE0B2),
    tertiary = VerifiedAzure,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF0A3959),
    onTertiaryContainer = Color(0xFFD0EBFF),
    background = ObsidianBlack,
    onBackground = SnowWhite,
    surface = ObsidianSurface,
    onSurface = SnowWhite,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = SlateMutedDark,
    outline = ObsidianOutline,
    error = Color(0xFFFF6B6B),
    onError = InkBlack
)

private val LightColorScheme = lightColorScheme(
    primary = MasterCardRed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE5E8),
    onPrimaryContainer = Color(0xFF6B000C),
    secondary = MasterCardAmber,
    onSecondary = InkBlack,
    secondaryContainer = Color(0xFFFFF1D6),
    onSecondaryContainer = Color(0xFF523200),
    tertiary = VerifiedAzure,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE0F2FE),
    onTertiaryContainer = Color(0xFF07426B),
    background = AlabasterBg,
    onBackground = InkBlack,
    surface = CrispWhite,
    onSurface = InkBlack,
    surfaceVariant = SoftSlateSurface,
    onSurfaceVariant = SlateMutedLight,
    outline = LightOutline,
    error = Color(0xFFD32F2F),
    onError = Color.White
)

val MasterCardShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MasterCardTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MasterCardTypography,
        shapes = MasterCardShapes,
        content = content
    )
}
