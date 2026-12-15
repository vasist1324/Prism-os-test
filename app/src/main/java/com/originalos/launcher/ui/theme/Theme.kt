package com.originalos.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class PrismColors(
    val isDark: Boolean,
    val canvasTop: Color,
    val canvasBottom: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val chipSelectedBg: Color,
    val chipSelectedText: Color,
    val scrim: Color
)

// Main Prism Identity: Deep Black + Charcoal + Electric Blue & Cyan
val PrismDarkColors = PrismColors(
    isDark = true,
    canvasTop = Color(0xFF06080C),       // Pure Obsidian Black
    canvasBottom = Color(0xFF0E131C),    // Deep Charcoal
    surface = Color(0xDB111621),         // Translucent Charcoal Glass
    surfaceElevated = Color(0xFA131924), // Crisp Elevated Panel Slate
    border = Color(0xFF232E42),          // Subtle Steel Hairline
    accentPrimary = Color(0xFF3B82F6),   // Electric Blue
    accentSecondary = Color(0xFF22D3EE), // Luminous Cyan
    textPrimary = Color(0xFFF8FAFC),     // Crisp Ice White
    textSecondary = Color(0xFF94A3B8),   // Cool Slate
    chipSelectedBg = Color(0xFF3B82F6),
    chipSelectedText = Color(0xFFFFFFFF),
    scrim = Color(0x6604060A)
)

// Secondary Light Theme: Frosted Ice Slate + Cobalt Blue
val PrismLightColors = PrismColors(
    isDark = false,
    canvasTop = Color(0xFFF3F6FB),       // Cool Alabaster
    canvasBottom = Color(0xFFE3EBF6),    // Soft Ice Blue
    surface = Color(0xE6FFFFFF),         // Frosted White Glass
    surfaceElevated = Color(0xFAFFFFFF),
    border = Color(0xFFCFD9E8),
    accentPrimary = Color(0xFF2563EB),   // Cobalt Blue
    accentSecondary = Color(0xFF0891B2), // Deep Cyan
    textPrimary = Color(0xFF0F172A),     // Deep Ink
    textSecondary = Color(0xFF475569),   // Slate Gray
    chipSelectedBg = Color(0xFF2563EB),
    chipSelectedText = Color(0xFFFFFFFF),
    scrim = Color(0x33FFFFFF)
)

enum class PrismThemePreset(
    val id: String,
    val title: String,
    val colors: PrismColors
) {
    OBSIDIAN("obsidian", "Obsidian", PrismDarkColors),
    ICE("ice", "Ice", PrismLightColors),
    VIOLET(
        "violet",
        "Violet",
        PrismDarkColors.copy(
            accentPrimary = Color(0xFF9B7BFF),
            accentSecondary = Color(0xFFD0BCFF),
            chipSelectedBg = Color(0xFF9B7BFF)
        )
    ),
    EMERALD(
        "emerald",
        "Emerald",
        PrismDarkColors.copy(
            accentPrimary = Color(0xFF10B981),
            accentSecondary = Color(0xFF6EE7B7),
            chipSelectedBg = Color(0xFF10B981)
        )
    ),
    SUNSET(
        "sunset",
        "Sunset",
        PrismDarkColors.copy(
            accentPrimary = Color(0xFFF97316),
            accentSecondary = Color(0xFFFBBF24),
            chipSelectedBg = Color(0xFFF97316)
        )
    );

    companion object {
        fun fromId(id: String?): PrismThemePreset =
            entries.firstOrNull { it.id == id } ?: OBSIDIAN

        fun nextId(currentId: String): String {
            val presets = entries
            val currentIndex = presets.indexOf(fromId(currentId))
            return presets[(currentIndex + 1) % presets.size].id
        }
    }
}

val LocalPrismColors = staticCompositionLocalOf { PrismDarkColors }

private val PrismTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        letterSpacing = (-0.2).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.5.sp
    )
)

@Composable
fun PrismLauncherTheme(
    darkTheme: Boolean = true,
    themeId: String? = null,
    content: @Composable () -> Unit
) {
    val prismColors = themeId?.let { PrismThemePreset.fromId(it).colors }
        ?: if (darkTheme) PrismDarkColors else PrismLightColors
    val useDarkScheme = prismColors.isDark
    val m3Scheme = if (useDarkScheme) {
        darkColorScheme(
            primary = prismColors.accentPrimary,
            secondary = prismColors.accentSecondary,
            background = prismColors.canvasTop,
            surface = prismColors.surface,
            onPrimary = prismColors.chipSelectedText,
            onBackground = prismColors.textPrimary,
            onSurface = prismColors.textPrimary
        )
    } else {
        lightColorScheme(
            primary = prismColors.accentPrimary,
            secondary = prismColors.accentSecondary,
            background = prismColors.canvasTop,
            surface = prismColors.surface,
            onPrimary = Color.White,
            onBackground = prismColors.textPrimary,
            onSurface = prismColors.textPrimary
        )
    }

    CompositionLocalProvider(LocalPrismColors provides prismColors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = PrismTypography,
            content = content
        )
    }
}
