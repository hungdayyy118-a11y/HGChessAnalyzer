package com.hg.chessanalyzer.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class HGPalette(
    val name: String,
    val bg: Color, val surface: Color, val surface2: Color,
    val primary: Color, val secondary: Color,
    val text: Color, val muted: Color,
)

val Palettes = listOf(
    HGPalette("Midnight", Color(0xFF0B1220), Color(0xFF121B2E), Color(0xFF1B2640),
        Color(0xFF8B5CF6), Color(0xFF22D3EE), Color(0xFFE6EDF7), Color(0xFF8A97B2)),
    HGPalette("Ocean", Color(0xFF06151B), Color(0xFF0D2530), Color(0xFF15364A),
        Color(0xFF22D3EE), Color(0xFF8B5CF6), Color(0xFFE3F4F8), Color(0xFF86A4B0)),
    HGPalette("AMOLED", Color(0xFF000000), Color(0xFF0A0E19), Color(0xFF141A2A),
        Color(0xFF8B5CF6), Color(0xFF22D3EE), Color(0xFFF0F3FA), Color(0xFF8590A8)),
)

data class BoardTheme(val name: String, val light: Color, val dark: Color)

val BoardThemes = listOf(
    BoardTheme("Emerald", Color(0xFFEEEED2), Color(0xFF769656)),
    BoardTheme("Ocean", Color(0xFFDEE3E6), Color(0xFF8CA2AD)),
    BoardTheme("Violet", Color(0xFFE9E1F7), Color(0xFF8B6FC7)),
    BoardTheme("Walnut", Color(0xFFF0D9B5), Color(0xFFB58863)),
)

val LocalPalette = staticCompositionLocalOf { Palettes[0] }

@Composable
fun HGTheme(index: Int, content: @Composable () -> Unit) {
    val p = Palettes[index.coerceIn(0, Palettes.lastIndex)]
    val scheme = darkColorScheme(
        primary = p.primary, onPrimary = Color.White,
        secondary = p.secondary, tertiary = p.secondary,
        background = p.bg, onBackground = p.text,
        surface = p.surface, onSurface = p.text,
        surfaceVariant = p.surface2, onSurfaceVariant = p.muted,
        outline = p.muted.copy(alpha = 0.4f),
        error = Color(0xFFFF6B6B),
    )
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme) {
            Surface(color = p.bg, contentColor = p.text, content = content)
        }
    }
}
