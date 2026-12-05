package com.mr.drive.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object MrColors {
    val Obsidian = Color(0xFF090C12)
    val BgTop = Color(0xFF0F1626)
    val Surface = Color(0xFF131924)
    val Surface2 = Color(0xFF1A2232)
    val Hairline = Color(0xFF232E42)
    val Cyan = Color(0xFF00E5FF)
    val Emerald = Color(0xFF00E676)
    val Amber = Color(0xFFFFB300)
    val Violet = Color(0xFF7C5CFF)
    val Danger = Color(0xFFFF5252)
    val TextHi = Color(0xFFF8FAFC)
    val TextLo = Color(0xFF94A3B8)
}

private val scheme = darkColorScheme(
    primary = MrColors.Cyan, onPrimary = MrColors.Obsidian,
    secondary = MrColors.Emerald, onSecondary = MrColors.Obsidian,
    tertiary = MrColors.Amber,
    background = MrColors.Obsidian, onBackground = MrColors.TextHi,
    surface = MrColors.Surface, onSurface = MrColors.TextHi,
    surfaceVariant = MrColors.Surface, onSurfaceVariant = MrColors.TextLo,
    outline = MrColors.Hairline, error = MrColors.Danger
)

@Composable
fun MrDriveTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = scheme, content = content)
