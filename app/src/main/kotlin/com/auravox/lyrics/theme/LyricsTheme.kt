package com.auravox.lyrics.theme

import androidx.annotation.FontRes
import androidx.annotation.StringRes
import com.auravox.lyrics.R
import com.auravox.lyrics.theme.backdrop.Backdrop
import com.auravox.lyrics.theme.backdrop.CodeRain
import com.auravox.lyrics.theme.backdrop.CyberCity
import com.auravox.lyrics.theme.backdrop.Hyperspace
import com.auravox.lyrics.theme.backdrop.MirrorBall
import com.auravox.lyrics.theme.backdrop.NeonTubes
import com.auravox.lyrics.theme.backdrop.PalmBeach
import com.auravox.lyrics.theme.backdrop.PixelCity
import com.auravox.lyrics.theme.backdrop.SunsetGrid

/** ARGB colors of a theme. [currentEnd] turns the current line into a horizontal gradient. */
data class Palette(
    val background: Int,
    val surface: Int,
    val accent: Int,
    val current: Int,
    val upcoming: Int,
    val past: Int,
    /** Light cast by the current line and its marker. */
    val glow: Int,
    val currentEnd: Int? = null
)

/** Solid shadow for the printed looks; [offset] is a fraction of the text size. */
data class HardShadow(val color: Int, val offset: Float)

/** One halo of light around the text; [radius] is a fraction of the text size. */
data class GlowLayer(val radius: Float, val alpha: Float)

/** A wide haze plus a tight halo read as a lit tube, while the text on top stays sharp. */
val NEON_GLOW = listOf(GlowLayer(radius = 0.6f, alpha = 0.42f), GlowLayer(radius = 0.2f, alpha = 0.7f))

/** Looks for the phone and the car. All are nearly black, so the display stays dim at night. */
enum class LyricsTheme(
    @param:StringRes val label: Int,
    val palette: Palette,
    val backdrop: Backdrop,
    /** Decorative; only for titles. Null is the system font. */
    @param:FontRes val titleFont: Int? = null,
    /** Chosen for reading at a glance. Null is the system font. */
    @param:FontRes val lyricFont: Int? = null,
    val shadow: HardShadow? = null,
    /** Evens out lyric fonts that are wider or narrower than the system one. */
    val textScale: Float = 1f
) {
    NEON(
        label = R.string.theme_neon,
        palette = Palette(
            background = 0xFF050508.toInt(),
            surface = 0xFF10101A.toInt(),
            accent = 0xFFFF3DCB.toInt(),
            current = 0xFFE6FDFF.toInt(),
            upcoming = 0xFF7FC4D2.toInt(),
            past = 0xFF4C7682.toInt(),
            glow = 0xFF00D5FF.toInt()
        ),
        backdrop = NeonTubes
    ),
    GALAXY(
        label = R.string.theme_galaxy,
        palette = Palette(
            background = 0xFF03040A.toInt(),
            surface = 0xFF0E1220.toInt(),
            accent = 0xFF6FB7FF.toInt(),
            current = 0xFFFFE81F.toInt(),
            upcoming = 0xFFA9B8D6.toInt(),
            past = 0xFF62708F.toInt(),
            glow = 0xFFFF9D00.toInt()
        ),
        backdrop = Hyperspace,
        titleFont = R.font.orbitron,
        lyricFont = R.font.barlow
    ),
    CYBERPUNK(
        label = R.string.theme_cyberpunk,
        palette = Palette(
            background = 0xFF06060C.toInt(),
            surface = 0xFF141622.toInt(),
            accent = 0xFFFF2E5B.toInt(),
            current = 0xFFFCEE0A.toInt(),
            upcoming = 0xFF66D9E3.toInt(),
            past = 0xFF3E7F88.toInt(),
            glow = 0xFFFF7A00.toInt()
        ),
        backdrop = CyberCity,
        titleFont = R.font.chakra_petch,
        lyricFont = R.font.rajdhani,
        shadow = HardShadow(0xCCFF003C.toInt(), offset = 0.045f),
        textScale = 1.02f
    ),
    MIAMI(
        label = R.string.theme_miami,
        palette = Palette(
            background = 0xFF07040D.toInt(),
            surface = 0xFF190F24.toInt(),
            accent = 0xFFFF6FB0.toInt(),
            current = 0xFFFFC078.toInt(),
            upcoming = 0xFFD3A6DC.toInt(),
            past = 0xFF80608F.toInt(),
            glow = 0xFFFF4F9A.toInt(),
            currentEnd = 0xFFFF7DB4.toInt()
        ),
        backdrop = PalmBeach,
        titleFont = R.font.pacifico,
        lyricFont = R.font.poppins,
        textScale = 0.92f
    ),
    EIGHTIES(
        label = R.string.theme_eighties,
        palette = Palette(
            background = 0xFF07040F.toInt(),
            surface = 0xFF160D28.toInt(),
            accent = 0xFF2DE2E6.toInt(),
            current = 0xFFFF85BE.toInt(),
            upcoming = 0xFFB3A4E0.toInt(),
            past = 0xFF6E5F9C.toInt(),
            glow = 0xFFFF2E88.toInt(),
            currentEnd = 0xFFFFC46B.toInt()
        ),
        backdrop = SunsetGrid,
        titleFont = R.font.audiowide,
        lyricFont = R.font.kanit,
        textScale = 0.96f
    ),
    DISCO(
        label = R.string.theme_disco,
        palette = Palette(
            background = 0xFF08050C.toInt(),
            surface = 0xFF1A1020.toInt(),
            accent = 0xFFFF6EC7.toInt(),
            current = 0xFFFFD54F.toInt(),
            upcoming = 0xFFC6AED3.toInt(),
            past = 0xFF7A6690.toInt(),
            glow = 0xFFFF8F00.toInt()
        ),
        backdrop = MirrorBall,
        titleFont = R.font.righteous,
        lyricFont = R.font.poppins,
        textScale = 0.92f
    ),
    SIXTEEN_BIT(
        label = R.string.theme_16bit,
        palette = Palette(
            background = 0xFF05060A.toInt(),
            surface = 0xFF10131F.toInt(),
            accent = 0xFFFFD23F.toInt(),
            current = 0xFF8CFF7D.toInt(),
            upcoming = 0xFF9DB4E3.toInt(),
            past = 0xFF5D70A0.toInt(),
            glow = 0xFF2BD94A.toInt()
        ),
        backdrop = PixelCity,
        titleFont = R.font.pixelify_sans,
        lyricFont = R.font.chakra_petch,
        shadow = HardShadow(0xFF14521A.toInt(), offset = 0.06f)
    ),
    CODE(
        label = R.string.theme_code,
        palette = Palette(
            background = 0xFF020604.toInt(),
            surface = 0xFF0B1610.toInt(),
            accent = 0xFF00E676.toInt(),
            current = 0xFFD2FFE0.toInt(),
            upcoming = 0xFF6CC98D.toInt(),
            past = 0xFF3E7A55.toInt(),
            glow = 0xFF00FF66.toInt()
        ),
        backdrop = CodeRain,
        titleFont = R.font.share_tech_mono,
        lyricFont = R.font.share_tech_mono
    ),
    MIDNIGHT(
        label = R.string.theme_midnight,
        palette = Palette(
            background = 0xFF0E0D14.toInt(),
            surface = 0xFF1A1825.toInt(),
            accent = 0xFF8F74FF.toInt(),
            current = 0xFFECEAF4.toInt(),
            upcoming = 0xFFABA7BD.toInt(),
            past = 0xFF6B677E.toInt(),
            glow = 0xFF7C5CFF.toInt()
        ),
        backdrop = Backdrop.None
    );

    fun next(): LyricsTheme = entries[(ordinal + 1) % entries.size]

    fun previous(): LyricsTheme = entries[(ordinal + entries.size - 1) % entries.size]

    companion object {
        val DEFAULT = NEON

        /** Falls back to the default when the stored name is missing or no longer exists. */
        fun byName(name: String?): LyricsTheme = entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}
