package com.auravox.lyrics.car

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import androidx.core.graphics.ColorUtils
import androidx.test.core.app.ApplicationProvider
import com.auravox.lyrics.TestData
import com.auravox.lyrics.session.LyricsFrame
import com.auravox.lyrics.theme.LyricsTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Renders real pixels; the images are kept in build/car-previews for a visual check. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LyricsPainterTest {
    private val palette = LyricsTheme.MIDNIGHT.palette
    private val lines = listOf(
        "The first placeholder line",
        "A line that has already been sung",
        "This is the line being sung right now, long enough to wrap",
        "Another one comes next",
        "",
        "And then the last one"
    )

    private fun render(
        name: String,
        width: Int,
        height: Int,
        frame: LyricsFrame,
        area: Rect = Rect(0, 0, width, height),
        theme: LyricsTheme = LyricsTheme.MIDNIGHT,
        caption: String? = null
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        LyricsPainter(ApplicationProvider.getApplicationContext()).draw(Canvas(bitmap), area, CarPicture(frame, theme, caption))
        val folder = File("build/car-previews").apply { mkdirs() }
        File(folder, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return bitmap
    }

    private fun Bitmap.pixels() = IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }

    @Test
    fun currentLineStandsOutOnEveryScreenShape() {
        val frame = LyricsFrame.Lines(TestData.track, lines, focus = 2, synced = true)
        for ((width, height) in listOf(800 to 480, 1280 to 720, 1920 to 720, 720 to 1280)) {
            val pixels = render("synced-${width}x$height", width, height, frame).pixels()
            for (color in with(palette) { listOf(current, upcoming, past, accent) }) {
                assertTrue("missing color on ${width}x$height", color in pixels)
            }
        }
    }

    /** The glow may spill faintly over the edge; letters may not. */
    @Test
    fun textStaysInsideTheUsableArea() {
        val area = Rect(300, 80, 1200, 680)
        val frame = LyricsFrame.Lines(TestData.track, lines, focus = 2, synced = true)
        val bitmap = render("inset", 1280, 720, frame, area)
        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                if (!area.contains(x, y)) assertTrue("pixel $x,$y", ColorUtils.calculateLuminance(bitmap.getPixel(x, y)) < MAX_SPILL)
            }
        }
    }

    @Test
    fun edgeCasesRender() {
        val text = palette.upcoming
        val notice = LyricsFrame.Notice(TestData.track, LyricsFrame.Notice.Reason.NOT_FOUND)
        assertTrue(text in render("not-found", 1280, 720, notice).pixels())
        assertTrue(text in render("intro", 1280, 720, LyricsFrame.Lines(TestData.track, lines, focus = -1, synced = true)).pixels())
        val plain = render("plain", 1280, 720, LyricsFrame.Lines(TestData.track, lines, focus = 1, synced = false))
        assertFalse("untimed lines must look alike", palette.past in plain.pixels())
        render("tiny", 40, 10, LyricsFrame.Connecting)
    }

    @Test
    fun captionNamesTheSettingBeingChanged() {
        val frame = LyricsFrame.Lines(TestData.track, lines, focus = 2, synced = true)
        val surface = LyricsTheme.CYBERPUNK.palette.surface
        val pixels = render("caption", 1280, 720, frame, theme = LyricsTheme.CYBERPUNK, caption = "Sincronia no carro: +0,2 s").pixels()
        assertTrue(pixels.count { it == surface } > 1_000)
    }

    @Test
    fun cachedSceneryFollowsThemeAndSize() {
        val cache = CachedBackdrop()

        fun scene(theme: LyricsTheme, width: Int): IntArray {
            val bitmap = Bitmap.createBitmap(width, 300, Bitmap.Config.ARGB_8888)
            cache.draw(Canvas(bitmap), theme)
            return bitmap.pixels()
        }
        val neon = scene(LyricsTheme.NEON, 500)
        assertTrue(neon.contentEquals(scene(LyricsTheme.NEON, 500)))
        assertFalse(neon.contentEquals(scene(LyricsTheme.MIAMI, 500)))
        assertEquals(600 * 300, scene(LyricsTheme.MIAMI, 600).size)
        assertTrue(neon.contentEquals(scene(LyricsTheme.NEON, 500)))
    }

    /** The screen must not light the cabin at night. */
    @Test
    fun everyThemeStaysDark() {
        val frame = LyricsFrame.Lines(TestData.track, lines, focus = 2, synced = true)
        val brightest = LyricsTheme.entries.associateWith { theme ->
            val pixels = render("theme-${theme.name.lowercase()}", 1280, 720, frame, theme = theme).pixels()
            pixels.sumOf { ColorUtils.calculateLuminance(it) } / pixels.size
        }.maxBy { it.value }
        assertTrue("too bright: $brightest", brightest.value < MAX_LUMINANCE)
    }

    @Test
    fun textIsReadableOnEveryTheme() {
        for (theme in LyricsTheme.entries) {
            val palette = theme.palette
            val minimums = listOf(palette.current to 8.0, (palette.currentEnd ?: palette.current) to 8.0, palette.upcoming to 7.0) +
                listOf(palette.accent to 4.5, palette.past to 3.0)
            for ((color, minimum) in minimums) {
                val contrast = ColorUtils.calculateContrast(color, palette.background)
                assertTrue("$theme ${Integer.toHexString(color)}: $contrast", contrast >= minimum)
            }
        }
    }

    private companion object {
        /** Average of the whole screen, text included; plain white would be 1. */
        const val MAX_LUMINANCE = 0.08

        /** Barely above the background; the dimmest text is ten times brighter. */
        const val MAX_SPILL = 0.01
    }
}
