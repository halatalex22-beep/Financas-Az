package com.financas.convx.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class AccentPreset(val label: String, val color: Color) {
    BLUE("Azul", Color(0xFF0A84FF)),
    EMERALD("Verde", Color(0xFF10B981)),
    INDIGO("Índigo", Color(0xFF6366F1)),
    CORAL("Coral", Color(0xFFF43F5E))
}

@Immutable
data class AzPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val glassFill: Color,
    val glassBorder: Color,
    val glassBorderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val activeBg: Color,
    val activeText: Color,
    val accent: Color = Color(0xFF0A84FF),
    val accentBlue: Color = Color(0xFF0A84FF),
    val accentEmerald: Color = Color(0xFF10B981),
    val accentCoral: Color = Color(0xFFFB7185),
    val accentAmber: Color = Color(0xFFF59E0B),
    val accentIndigo: Color = Color(0xFF818CF8)
)

val DarkAzPalette = AzPalette(
    isDark = true,
    background = Color(0xFF05060A),
    surface = Color(0xFF111216),
    surfaceElevated = Color(0xFF181A20),
    glassFill = Color(0x18FFFFFF),
    glassBorder = Color(0x28FFFFFF),
    glassBorderSubtle = Color(0x14FFFFFF),
    textPrimary = Color(0xFFF5F5F7),
    textSecondary = Color(0xFFA0A4B0),
    textMuted = Color(0xFF6B7080),
    activeBg = Color(0xFF0A84FF),
    activeText = Color(0xFFFFFFFF)
)

val LightAzPalette = AzPalette(
    isDark = false,
    background = Color(0xFFF3F4F8),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFE9EBF2),
    glassFill = Color(0xB8FFFFFF),
    glassBorder = Color(0x33000000),
    glassBorderSubtle = Color(0x14000000),
    textPrimary = Color(0xFF11131A),
    textSecondary = Color(0xFF4F5566),
    textMuted = Color(0xFF7D8496),
    activeBg = Color(0xFF11131A),
    activeText = Color(0xFFFFFFFF)
)

val LocalAzColors = staticCompositionLocalOf { DarkAzPalette }

object ConvxColors {
    val AccentBlue = Color(0xFF0A84FF)
    val AccentEmerald = Color(0xFF10B981)
    val AccentCoral = Color(0xFFFB7185)
    val AccentAmber = Color(0xFFF59E0B)
    val AccentIndigo = Color(0xFF818CF8)

    val Accent: Color @Composable get() = LocalAzColors.current.accent
    val Background: Color @Composable get() = LocalAzColors.current.background
    val Surface: Color @Composable get() = LocalAzColors.current.surface
    val SurfaceElevated: Color @Composable get() = LocalAzColors.current.surfaceElevated
    val GlassFill: Color @Composable get() = LocalAzColors.current.glassFill
    val GlassBorder: Color @Composable get() = LocalAzColors.current.glassBorder
    val GlassBorderSubtle: Color @Composable get() = LocalAzColors.current.glassBorderSubtle
    val TextPrimary: Color @Composable get() = LocalAzColors.current.textPrimary
    val TextSecondary: Color @Composable get() = LocalAzColors.current.textSecondary
    val TextMuted: Color @Composable get() = LocalAzColors.current.textMuted
    val ActiveBg: Color @Composable get() = LocalAzColors.current.activeBg
    val ActiveText: Color @Composable get() = LocalAzColors.current.activeText
    val IsDark: Boolean @Composable get() = LocalAzColors.current.isDark
}

@Composable
fun FinancasConvxTheme(
    isDark: Boolean = true,
    accentPreset: AccentPreset = AccentPreset.BLUE,
    content: @Composable () -> Unit
) {
    val base = if (isDark) DarkAzPalette else LightAzPalette
    val palette = base.copy(
        accent = accentPreset.color,
        activeBg = if (isDark) accentPreset.color else Color(0xFF11131A)
    )
    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = accentPreset.color,
            onPrimary = Color.White,
            secondary = accentPreset.color,
            background = palette.background,
            surface = palette.surface,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    } else {
        lightColorScheme(
            primary = accentPreset.color,
            onPrimary = Color.White,
            secondary = accentPreset.color,
            background = palette.background,
            surface = palette.surface,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    }

    CompositionLocalProvider(LocalAzColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
