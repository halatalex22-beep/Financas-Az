package com.financas.convx.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object ConvxColors {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF111216)
    val SurfaceElevated = Color(0xFF181A20)
    val GlassFill = Color(0x18FFFFFF)
    val GlassBorder = Color(0x28FFFFFF)
    val GlassBorderSubtle = Color(0x14FFFFFF)

    val TextPrimary = Color(0xFFF5F5F7)
    val TextSecondary = Color(0xFFA0A4B0)
    val TextMuted = Color(0xFF6B7080)

    val AccentBlue = Color(0xFF0A84FF)
    val AccentEmerald = Color(0xFF10B981)
    val AccentCoral = Color(0xFFFB7185)
    val AccentAmber = Color(0xFFF59E0B)
    val AccentIndigo = Color(0xFF818CF8)
}

private val ConvxDarkColorScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    secondary = ConvxColors.AccentBlue,
    background = ConvxColors.Background,
    surface = ConvxColors.Surface,
    onBackground = ConvxColors.TextPrimary,
    onSurface = ConvxColors.TextPrimary,
)

@Composable
fun FinancasConvxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ConvxDarkColorScheme,
        content = content
    )
}
