package com.auravox.lyrics.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.auravox.lyrics.theme.LyricsTheme

val LyricsTheme.titleFamily: FontFamily get() = family(titleFont)
val LyricsTheme.lyricFamily: FontFamily get() = family(lyricFont)

/** The single file also answers for bold, otherwise it would be artificially thickened. */
private fun family(font: Int?): FontFamily =
    font?.let { FontFamily(Font(it, FontWeight.Normal), Font(it, FontWeight.Bold)) } ?: FontFamily.Default

/** Applies [theme] to Material components; titles take its font, small text stays plain. */
@Composable
fun AuravoxLyricsTheme(theme: LyricsTheme, content: @Composable () -> Unit) {
    val palette = theme.palette
    val scheme = darkColorScheme(
        primary = Color(palette.accent),
        onPrimary = Color(palette.background),
        secondary = Color(palette.accent),
        secondaryContainer = Color(palette.accent).copy(alpha = 0.2f),
        onSecondaryContainer = Color(palette.accent),
        background = Color(palette.background),
        surface = Color(palette.surface),
        surfaceVariant = Color(palette.surface),
        surfaceContainer = Color(palette.surface),
        surfaceContainerHigh = Color(palette.surface),
        surfaceContainerHighest = Color(palette.surface),
        onBackground = Color(0xFFECEAF4),
        onSurface = Color(0xFFECEAF4),
        onSurfaceVariant = Color(palette.upcoming)
    )
    val family = theme.titleFamily
    val base = Typography()
    val typography = Typography(
        titleLarge = base.titleLarge.copy(fontFamily = family),
        titleSmall = base.titleSmall.copy(fontFamily = family)
    )
    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
}
