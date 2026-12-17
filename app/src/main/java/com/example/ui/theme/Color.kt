package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// AB InBev Brand Palette: Jet Black / Charcoal + Iconic AB InBev Gold
val AbGold = Color(0xFFF5B700)
val AbGoldBright = Color(0xFFFFC928)
val AbGoldRich = Color(0xFFB88000)
val AbGoldDeep = Color(0xFF8A5D00)
val AbGoldTintLight = Color(0xFFFFF6D6)
val AbGoldTintDark = Color(0xFF2D2308)

val AbBlack = Color(0xFF121316)
val AbCharcoal = Color(0xFF1C1E23)
val AbGraphite = Color(0xFF2B2F36)
val AbSlateText = Color(0xFF4B505B)

// Light Theme Surfaces
val AbLightBackground = Color(0xFFF3F1EA)
val AbLightSurface = Color(0xFFFFFFFF)
val AbLightSurfaceVariant = Color(0xFFEBE7DC)
val AbLightOutline = Color(0xFFD5CFC0)

// Dark Theme Surfaces
val AbDarkBackground = Color(0xFF0D0E11)
val AbDarkSurface = Color(0xFF17191E)
val AbDarkSurfaceVariant = Color(0xFF232730)
val AbDarkOnSurface = Color(0xFFF3F4F6)
val AbDarkOnSurfaceVariant = Color(0xFFAEB4C0)
val AbDarkOutline = Color(0xFF343946)

// Functional error only (validation & destructive confirm)
val AbErrorLight = Color(0xFFB91C1C)
val AbErrorDark = Color(0xFFF87171)

// SKU Brand Colors (Budweiser Red, Corona Gold, Michelob Ultra Blue)
val BudweiserRedLight = Color(0xFFD71920)
val BudweiserRedDark = Color(0xFFFF5258)
val CoronaGoldLight = Color(0xFFC78A00)
val CoronaGoldDark = Color(0xFFF5B700)
val MichelobBlueLight = Color(0xFF0057B8)
val MichelobBlueDark = Color(0xFF4DA3FF)

@Immutable
data class AbKpiPalette(
    val physicalCase: Color,
    val standardCase: Color,
    val disOnePlus: Color,
    val newPoc: Color,
    val goldAccent: Color,
    val goldTint: Color,
    val headerBg: Color,
    val headerTitle: Color,
    val headerSubtitle: Color,
    val skuBudweiser: Color,
    val skuCorona: Color,
    val skuUltra: Color,
    val positiveGreen: Color,
    val negativeRed: Color
)

val LightAbKpiPalette = AbKpiPalette(
    physicalCase = AbBlack,
    standardCase = AbGoldRich,
    disOnePlus = AbGraphite,
    newPoc = AbGoldDeep,
    goldAccent = AbGold,
    goldTint = AbGoldTintLight,
    headerBg = AbBlack,
    headerTitle = Color(0xFFFFFFFF),
    headerSubtitle = AbGold,
    skuBudweiser = BudweiserRedLight,
    skuCorona = CoronaGoldLight,
    skuUltra = MichelobBlueLight,
    positiveGreen = Color(0xFF15803D),
    negativeRed = Color(0xFFDC2626)
)

val DarkAbKpiPalette = AbKpiPalette(
    physicalCase = Color(0xFFF5F6F8),
    standardCase = AbGoldBright,
    disOnePlus = Color(0xFFD1D5DB),
    newPoc = AbGold,
    goldAccent = AbGold,
    goldTint = AbGoldTintDark,
    headerBg = AbBlack,
    headerTitle = Color(0xFFFFFFFF),
    headerSubtitle = AbGold,
    skuBudweiser = BudweiserRedDark,
    skuCorona = CoronaGoldDark,
    skuUltra = MichelobBlueDark,
    positiveGreen = Color(0xFF4ADE80),
    negativeRed = Color(0xFFF87171)
)

val LocalAbKpiPalette = staticCompositionLocalOf { LightAbKpiPalette }

object AbThemeColors {
    val kpi: AbKpiPalette
        @Composable
        get() = LocalAbKpiPalette.current
}
