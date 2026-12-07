package dev.timonso.graphix.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class GraphixColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceHover: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val accentSoft: Color,
    val error: Color,
    val canvas: Color,
    val gridMinor: Color,
    val gridMajor: Color,
    val axis: Color,
    val axisLabel: Color,
    val tooltipBackground: Color,
    val tooltipText: Color,
    val graphs: List<Color>,
)

val GraphPalette = listOf(
    Color(0xFF4F7CFF),
    Color(0xFFFF5C5C),
    Color(0xFF22C55E),
    Color(0xFFF59E0B),
    Color(0xFFA855F7),
    Color(0xFF06B6D4),
    Color(0xFFEC4899),
    Color(0xFF84CC16),
)

val LightColors = GraphixColors(
    isDark = false,
    background = Color(0xFFF6F7F9),
    surface = Color(0xFFFFFFFF),
    surfaceHover = Color(0xFFF0F2F5),
    border = Color(0xFFE4E7EC),
    textPrimary = Color(0xFF111827),
    textSecondary = Color(0xFF6B7280),
    accent = Color(0xFF4F7CFF),
    accentSoft = Color(0xFFE8EEFF),
    error = Color(0xFFE5484D),
    canvas = Color(0xFFFFFFFF),
    gridMinor = Color(0xFFF3F4F6),
    gridMajor = Color(0xFFE5E7EB),
    axis = Color(0xFF374151),
    axisLabel = Color(0xFF6B7280),
    tooltipBackground = Color(0xF2111827),
    tooltipText = Color(0xFFFFFFFF),
    graphs = GraphPalette,
)

val DarkColors = GraphixColors(
    isDark = true,
    background = Color(0xFF14161B),
    surface = Color(0xFF1C1F26),
    surfaceHover = Color(0xFF252A34),
    border = Color(0xFF2C313C),
    textPrimary = Color(0xFFE6E8EE),
    textSecondary = Color(0xFF9AA3B2),
    accent = Color(0xFF6E8EFF),
    accentSoft = Color(0xFF263256),
    error = Color(0xFFFF6B6B),
    canvas = Color(0xFF0F1115),
    gridMinor = Color(0xFF161920),
    gridMajor = Color(0xFF232733),
    axis = Color(0xFF9AA3B2),
    axisLabel = Color(0xFF8A93A3),
    tooltipBackground = Color(0xF2E6E8EE),
    tooltipText = Color(0xFF111827),
    graphs = GraphPalette,
)

val LocalGraphixColors = staticCompositionLocalOf { LightColors }

object GraphixTheme {
    val colors: GraphixColors
        @Composable get() = LocalGraphixColors.current
}

@Composable
fun GraphixTheme(dark: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalGraphixColors provides if (dark) DarkColors else LightColors) {
        content()
    }
}
