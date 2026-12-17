package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = AbBlack,
    onPrimary = AbGold,
    primaryContainer = AbGoldTintLight,
    onPrimaryContainer = AbBlack,
    secondary = AbGoldRich,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = AbGoldTintLight,
    onSecondaryContainer = AbGoldDeep,
    tertiary = AbGraphite,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = AbLightSurfaceVariant,
    onTertiaryContainer = AbBlack,
    background = AbLightBackground,
    onBackground = AbBlack,
    surface = AbLightSurface,
    onSurface = AbBlack,
    surfaceVariant = AbLightSurfaceVariant,
    onSurfaceVariant = AbSlateText,
    outline = AbLightOutline,
    error = AbErrorLight
)

private val DarkColorScheme = darkColorScheme(
    primary = AbGold,
    onPrimary = AbBlack,
    primaryContainer = AbGoldTintDark,
    onPrimaryContainer = AbGoldBright,
    secondary = AbGoldBright,
    onSecondary = AbBlack,
    secondaryContainer = AbDarkSurfaceVariant,
    onSecondaryContainer = AbGoldBright,
    tertiary = Color(0xFFD1D5DB),
    onTertiary = AbBlack,
    tertiaryContainer = AbDarkSurfaceVariant,
    onTertiaryContainer = AbDarkOnSurface,
    background = AbDarkBackground,
    onBackground = AbDarkOnSurface,
    surface = AbDarkSurface,
    onSurface = AbDarkOnSurface,
    surfaceVariant = AbDarkSurfaceVariant,
    onSurfaceVariant = AbDarkOnSurfaceVariant,
    outline = AbDarkOutline,
    error = AbErrorDark
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun SonSalesProTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val kpiPalette = if (darkTheme) DarkAbKpiPalette else LightAbKpiPalette

    CompositionLocalProvider(LocalAbKpiPalette provides kpiPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
