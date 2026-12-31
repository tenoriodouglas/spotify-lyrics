package com.auravox.lyrics.theme

import androidx.annotation.FontRes
import androidx.annotation.StringRes
import com.auravox.lyrics.R

/** ARGB colors of a theme. [currentEnd] turns the current line into a horizontal gradient. */
data class Palette(
    val background: Int,
    val surface: Int,
    val accent: Int,
    val current: Int,
    val upcoming: Int,
    val past: Int,
    val currentEnd: Int? = null
)

/** Glow or hard shadow behind the current line and the title; sizes are fractions of the text size. */
data class TextEffect(val color: Int, val blur: Float, val offset: Float = 0f)

/** Looks for the phone and the car. All are nearly black, so the display stays dim at night. */
enum class LyricsTheme(
    @param:StringRes val label: Int,
    val palette: Palette,
    val backdrop: Backdrop,
    @param:FontRes val font: Int? = null,
    val effect: TextEffect? = null,
    /** Evens out fonts that are wider or narrower than the system one. */
    val textScale: Float = 1f
) {
    MIDNIGHT(
        label = R.string.theme_midnight,
        palette = Palette(
            background = 0xFF0E0D14.toInt(),
            surface = 0xFF1A1825.toInt(),
            accent = 0xFF8F74FF.toInt(),
            current = 0xFFECEAF4.toInt(),
            upcoming = 0xFF9A96AD.toInt(),
            past = 0xFF5E5A70.toInt()
        ),
        backdrop = Backdrop.None
    ),
    NEON(
        label = R.string.theme_neon,
        palette = Palette(
            background = 0xFF050508.toInt(),
            surface = 0xFF10101A.toInt(),
            accent = 0xFFFF3DCB.toInt(),
            current = 0xFFE6FDFF.toInt(),
            upcoming = 0xFF5FA9B8.toInt(),
            past = 0xFF3A5A66.toInt()
        ),
        backdrop = NeonTubes,
        effect = TextEffect(0xFF00E5FF.toInt(), blur = 0.35f)
    ),
    DISCO(
        label = R.string.theme_disco,
        palette = Palette(
            background = 0xFF08050C.toInt(),
            surface = 0xFF1A1020.toInt(),
            accent = 0xFFFF6EC7.toInt(),
            current = 0xFFFFD54F.toInt(),
            upcoming = 0xFFB59AC4.toInt(),
            past = 0xFF66547A.toInt()
        ),
        backdrop = MirrorBall,
        font = R.font.righteous,
        effect = TextEffect(0x99FF8F00.toInt(), blur = 0.25f)
    ),
    EIGHTIES(
        label = R.string.theme_eighties,
        palette = Palette(
            background = 0xFF07040F.toInt(),
            surface = 0xFF160D28.toInt(),
            accent = 0xFF2DE2E6.toInt(),
            current = 0xFFFF4FA3.toInt(),
            upcoming = 0xFF9C8AD0.toInt(),
            past = 0xFF5A4C85.toInt(),
            currentEnd = 0xFFFFB347.toInt()
        ),
        backdrop = SunsetGrid,
        font = R.font.audiowide,
        effect = TextEffect(0x99FF2E88.toInt(), blur = 0.2f),
        textScale = 0.84f
    ),
    SIXTEEN_BIT(
        label = R.string.theme_16bit,
        palette = Palette(
            background = 0xFF05060A.toInt(),
            surface = 0xFF10131F.toInt(),
            accent = 0xFFFFD23F.toInt(),
            current = 0xFF7CFF6B.toInt(),
            upcoming = 0xFF7F9BD1.toInt(),
            past = 0xFF4A5A80.toInt()
        ),
        backdrop = PixelCity,
        font = R.font.pixelify_sans,
        effect = TextEffect(0xFF14521A.toInt(), blur = 0f, offset = 0.07f)
    );

    fun next(): LyricsTheme = entries[(ordinal + 1) % entries.size]

    companion object {
        val DEFAULT = NEON

        /** Falls back to the default when the stored name is missing or no longer exists. */
        fun byName(name: String?): LyricsTheme = entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}
