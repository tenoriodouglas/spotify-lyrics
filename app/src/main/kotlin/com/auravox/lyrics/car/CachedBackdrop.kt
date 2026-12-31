package com.auravox.lyrics.car

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.core.graphics.createBitmap
import com.auravox.lyrics.theme.LyricsTheme
import com.auravox.lyrics.theme.backdrop.Backdrop

/** Scenery has hundreds of shapes and never moves, so it is drawn once and then reused as a picture. */
class CachedBackdrop {
    private var bitmap: Bitmap? = null
    private var drawn: LyricsTheme? = null

    fun draw(canvas: Canvas, theme: LyricsTheme) {
        if (theme.backdrop === Backdrop.None) {
            canvas.drawColor(theme.palette.background)
            return
        }
        canvas.drawBitmap(picture(theme, canvas.width, canvas.height), 0f, 0f, null)
    }

    private fun picture(theme: LyricsTheme, width: Int, height: Int): Bitmap {
        val current = bitmap?.takeIf { it.width == width && it.height == height }
        if (current != null && drawn == theme) return current
        // A new bitmap instead of repainting: the display may still be reading the old one.
        return createBitmap(width, height).also {
            val canvas = Canvas(it)
            canvas.drawColor(theme.palette.background)
            theme.backdrop.draw(canvas, width.toFloat(), height.toFloat())
            bitmap = it
            drawn = theme
        }
    }

    fun clear() {
        bitmap = null
        drawn = null
    }
}
