package com.auravox.lyrics.car

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import androidx.compose.ui.graphics.toArgb
import androidx.test.core.app.ApplicationProvider
import com.auravox.lyrics.TestData
import com.auravox.lyrics.session.LyricsFrame
import com.auravox.lyrics.ui.theme.LyricsColors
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
    private val lines = listOf(
        "The first placeholder line",
        "A line that has already been sung",
        "This is the line being sung right now, long enough to wrap",
        "Another one comes next",
        "",
        "And then the last one"
    )

    private fun render(name: String, width: Int, height: Int, frame: LyricsFrame, area: Rect = Rect(0, 0, width, height)): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        LyricsPainter(ApplicationProvider.getApplicationContext()).draw(Canvas(bitmap), area, frame)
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
            for (color in listOf(LyricsColors.OnSurface, LyricsColors.Muted, LyricsColors.Faded, LyricsColors.Accent)) {
                assertTrue("missing color on ${width}x$height", color.toArgb() in pixels)
            }
        }
    }

    @Test
    fun nothingIsDrawnOutsideTheUsableArea() {
        val area = Rect(300, 80, 1200, 680)
        val frame = LyricsFrame.Lines(TestData.track, lines, focus = 2, synced = true)
        val bitmap = render("inset", 1280, 720, frame, area)
        val background = LyricsColors.Background.toArgb()
        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                if (!area.contains(x, y)) assertEquals("pixel $x,$y", background, bitmap.getPixel(x, y))
            }
        }
    }

    @Test
    fun edgeCasesRender() {
        val text = LyricsColors.Muted.toArgb()
        val notice = LyricsFrame.Notice(TestData.track, LyricsFrame.Notice.Reason.NOT_FOUND)
        assertTrue(text in render("not-found", 1280, 720, notice).pixels())
        assertTrue(text in render("intro", 1280, 720, LyricsFrame.Lines(TestData.track, lines, focus = -1, synced = true)).pixels())
        val plain = render("plain", 1280, 720, LyricsFrame.Lines(TestData.track, lines, focus = 1, synced = false))
        assertFalse("untimed lines must look alike", LyricsColors.Faded.toArgb() in plain.pixels())
        render("tiny", 40, 10, LyricsFrame.Connecting)
    }
}
