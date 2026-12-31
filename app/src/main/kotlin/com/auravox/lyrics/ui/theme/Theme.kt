package com.auravox.lyrics.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Always dark: comfortable at night and consistent with the car screen. */
object LyricsColors {
    val Accent = Color(0xFF7C5CFF)
    val Ok = Color(0xFF3DDC97)
    val Warn = Color(0xFFFFB020)
    val Background = Color(0xFF0E0D14)
    val Surface = Color(0xFF1A1825)
    val SurfaceHigh = Color(0xFF252233)
    val OnSurface = Color(0xFFECEAF4)
    val Muted = Color(0xFF9A96AD)
    val Faded = Color(0xFF5E5A70)
}

private val scheme = darkColorScheme(
    primary = LyricsColors.Accent,
    onPrimary = Color.White,
    secondary = LyricsColors.Ok,
    error = LyricsColors.Warn,
    background = LyricsColors.Background,
    surface = LyricsColors.Surface,
    surfaceVariant = LyricsColors.SurfaceHigh,
    surfaceContainer = LyricsColors.Surface,
    surfaceContainerHigh = LyricsColors.SurfaceHigh,
    onBackground = LyricsColors.OnSurface,
    onSurface = LyricsColors.OnSurface,
    onSurfaceVariant = LyricsColors.Muted
)

@Composable
fun AuravoxLyricsTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = scheme, content = content)
