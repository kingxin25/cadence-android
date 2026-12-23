package com.cadence.subreminder.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.cadence.subreminder.data.UrgencyLevel

@Immutable
data class CadencePalette(
    val isDark: Boolean,
    val canvas: Color,
    val card: Color,
    val elevated: Color,
    val hairline: Color,
    val hairlineStrong: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkTertiary: Color,
    val accent: Color,
    val accentSoft: Color,
    val urgent: Color,
    val urgentBg: Color,
    val soon: Color,
    val soonBg: Color,
    val calm: Color,
    val calmBg: Color,
    val calmRing: Color,
    val navSurface: Color
) {
    fun urgencyColor(level: UrgencyLevel): Color = when (level) {
        UrgencyLevel.URGENT -> urgent
        UrgencyLevel.SOON -> soon
        UrgencyLevel.CALM -> calm
    }

    fun urgencyBg(level: UrgencyLevel): Color = when (level) {
        UrgencyLevel.URGENT -> urgentBg
        UrgencyLevel.SOON -> soonBg
        UrgencyLevel.CALM -> calmBg
    }
}

val WarmPaperLightPalette = CadencePalette(
    isDark = false,
    canvas = Color(0xFFF3EFE8),
    card = Color(0xFFFDFCF9),
    elevated = Color(0xFFFFFFFF),
    hairline = Color(0x16221C14),
    hairlineStrong = Color(0x24221C14),
    inkPrimary = Color(0xFF1C1A17),
    inkSecondary = Color(0xFF686258),
    inkTertiary = Color(0xFF9A9387),
    accent = Color(0xFF2A64F6),
    accentSoft = Color(0x1C2A64F6),
    urgent = Color(0xFFDC4B36),
    urgentBg = Color(0x1FDC4B36),
    soon = Color(0xFFC97D12),
    soonBg = Color(0x20C97D12),
    calm = Color(0xFF26845F),
    calmBg = Color(0x1C26845F),
    calmRing = Color(0x3826845F),
    navSurface = Color(0xF0FDFCF9)
)

val LiquidObsidianDarkPalette = CadencePalette(
    isDark = true,
    canvas = Color(0xFF111110),
    card = Color(0xFF1C1B19),
    elevated = Color(0xFF262421),
    hairline = Color(0x17FFFAF0),
    hairlineStrong = Color(0x26FFFAF0),
    inkPrimary = Color(0xFFF5F2EB),
    inkSecondary = Color(0xFFA69F94),
    inkTertiary = Color(0xFF736D63),
    accent = Color(0xFF538BFF),
    accentSoft = Color(0x29538BFF),
    urgent = Color(0xFFFF6B55),
    urgentBg = Color(0x2BFF6B55),
    soon = Color(0xFFF5AD3D),
    soonBg = Color(0x29F5AD3D),
    calm = Color(0xFF49BE8F),
    calmBg = Color(0x2949BE8F),
    calmRing = Color(0x4749BE8F),
    navSurface = Color(0xF01E1D1B)
)

val LocalCadencePalette = staticCompositionLocalOf { WarmPaperLightPalette }

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Composable
fun CadenceTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val palette = if (darkTheme) LiquidObsidianDarkPalette else WarmPaperLightPalette
    val materialScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.accent,
            background = palette.canvas,
            surface = palette.card,
            onPrimary = Color.White,
            onBackground = palette.inkPrimary,
            onSurface = palette.inkPrimary,
            error = palette.urgent
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            background = palette.canvas,
            surface = palette.card,
            onPrimary = Color.White,
            onBackground = palette.inkPrimary,
            onSurface = palette.inkPrimary,
            error = palette.urgent
        )
    }

    CompositionLocalProvider(LocalCadencePalette provides palette) {
        MaterialTheme(
            colorScheme = materialScheme,
            content = content
        )
    }
}
