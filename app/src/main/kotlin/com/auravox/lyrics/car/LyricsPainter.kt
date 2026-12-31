package com.auravox.lyrics.car

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.withTranslation
import com.auravox.lyrics.session.LyricsFrame
import com.auravox.lyrics.session.message
import com.auravox.lyrics.session.track
import com.auravox.lyrics.spotify.SpotifyTrack
import com.auravox.lyrics.theme.LyricsTheme
import com.auravox.lyrics.theme.NEON_GLOW
import com.auravox.lyrics.theme.backdrop.drawGlowLine
import kotlin.math.min

/** Draws one frame: the song on top, the current line large and a few neighbours dimmed for a quick glance. */
class LyricsPainter(private val context: Context) {
    private var theme = LyricsTheme.DEFAULT
    private var styles = Styles(theme)

    fun draw(canvas: Canvas, area: Rect, frame: LyricsFrame, theme: LyricsTheme) {
        if (theme != this.theme) {
            this.theme = theme
            styles = Styles(theme)
        }
        canvas.drawColor(theme.palette.background)
        // Scenery fills the display; only the text has to avoid the host's controls.
        theme.backdrop.draw(canvas, canvas.width.toFloat(), canvas.height.toFloat())
        if (area.isEmpty) return
        // Sizes follow the display, from small screens to ultrawide ones.
        val unit = min(area.height() / 100f, area.width() / 160f)
        val margin = (unit * 5).toInt()
        val content = Rect(area.left + margin, area.top + margin, area.right - margin, area.bottom - margin)
        if (content.isEmpty) return
        frame.track?.let { content.top += drawHeader(canvas, content, it, unit) }
        when (frame) {
            is LyricsFrame.Lines -> drawLines(canvas, content, frame, unit)
            else -> frame.message?.let { drawMessage(canvas, content, context.getString(it), unit) }
        }
    }

    /** Returns the height taken. */
    private fun drawHeader(canvas: Canvas, area: Rect, track: SpotifyTrack, unit: Float): Int {
        val title = styles.title.sized(unit * HEADER_SIZE)
        val text = listOf(track.title, track.artist).filter { it.isNotBlank() }.joinToString(" · ")
        val layout = layout(text, title, area.width(), maxLines = 1)
        canvas.withTranslation(area.left.toFloat(), area.top.toFloat()) { layout.draw(this) }
        return layout.height + (unit * GAP).toInt()
    }

    private fun drawMessage(canvas: Canvas, area: Rect, text: String, unit: Float) {
        val message = styles.upcoming.sized(unit * MESSAGE_SIZE)
        val layout = layout(text, message, area.width(), Int.MAX_VALUE)
        val top = area.top + (area.height() - layout.height).coerceAtLeast(0) / 2f
        canvas.withTranslation(area.left.toFloat(), top) { layout.draw(this) }
    }

    private fun drawLines(canvas: Canvas, area: Rect, frame: LyricsFrame.Lines, unit: Float) {
        val gap = (unit * GAP).toInt()
        val upcoming = styles.upcoming.sized(unit * LINE_SIZE)
        val past = styles.past.sized(unit * LINE_SIZE)
        val current = styles.current.sized(unit * if (frame.synced) CURRENT_SIZE else LINE_SIZE)
        theme.palette.currentEnd?.let { end ->
            current.shader = LinearGradient(0f, 0f, area.width().toFloat(), 0f, theme.palette.current, end, Shader.TileMode.CLAMP)
        }
        canvas.save()
        // Horizontally open, so the glow is not cut at the margin.
        canvas.clipRect(0, area.top, canvas.width, area.bottom)
        // Room for one past line above the current one.
        val anchor = area.top + (unit * (LINE_SIZE * LINE_HEIGHT + GAP)).toInt()
        var y = anchor
        for (index in frame.focus.coerceAtLeast(0)..frame.lines.lastIndex) {
            // Untimed lyrics have no current line, so every one gets the same weight.
            val paint = if (index == frame.focus || !frame.synced) current else upcoming
            val layout = lineLayout(frame.lines[index], paint, area.width())
            if (y + layout.height > area.bottom && index > frame.focus) break
            canvas.withTranslation(area.left.toFloat(), y.toFloat()) {
                if (index == frame.focus && frame.synced) drawLit(this, layout, unit * CURRENT_SIZE, unit) else layout.draw(this)
            }
            y += layout.height + gap
        }
        if (frame.focus > 0) {
            val layout = layout(display(frame.lines[frame.focus - 1]), if (frame.synced) past else current, area.width(), maxLines = 1)
            canvas.withTranslation(area.left.toFloat(), (anchor - gap - layout.height).toFloat()) { layout.draw(this) }
        }
        canvas.restore()
    }

    private fun lineLayout(text: String, paint: TextPaint, width: Int) = layout(display(text), paint, width, maxLines = 3)

    /** Empty lines mark instrumental passages. */
    private fun display(text: String) = text.ifBlank { "♪" }

    private fun layout(text: String, paint: TextPaint, width: Int, maxLines: Int): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()

    /** The line being sung: halos first, then the sharp text, with a lit marker beside it. */
    private fun drawLit(canvas: Canvas, layout: StaticLayout, size: Float, unit: Float) {
        val glow = theme.palette.glow
        val x = -unit * MARKER_DISTANCE
        canvas.drawGlowLine(x, size * 0.15f, x, layout.height - size * 0.1f, glow, unit * MARKER_WIDTH, unit * MARKER_GLOW)
        val paint = layout.paint
        for (layer in NEON_GLOW) {
            paint.setShadowLayer(layer.radius * size, 0f, 0f, ColorUtils.setAlphaComponent(glow, (layer.alpha * 255).toInt()))
            layout.draw(canvas)
        }
        paint.clearShadowLayer()
        theme.shadow?.let { paint.setShadowLayer(MIN_BLUR, it.offset * size, it.offset * size, it.color) }
        layout.draw(canvas)
        paint.clearShadowLayer()
    }

    private fun TextPaint.sized(size: Float): TextPaint = apply { textSize = size * theme.textScale }

    private inner class Styles(theme: LyricsTheme) {
        // Themed fonts have a single weight; only the system one has a real bold.
        private val bold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        private val lyric = theme.lyricFont?.let { ResourcesCompat.getFont(context, it) }

        val current = paint(theme.palette.current, lyric ?: bold)
        val upcoming = paint(theme.palette.upcoming, lyric ?: Typeface.SANS_SERIF)
        val past = paint(theme.palette.past, lyric ?: Typeface.SANS_SERIF)
        val title = paint(theme.palette.accent, theme.titleFont?.let { ResourcesCompat.getFont(context, it) } ?: bold)

        private fun paint(color: Int, typeface: Typeface) = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.typeface = typeface
        }
    }

    /** Text sizes and spacing, in hundredths of the display height. */
    private companion object {
        const val HEADER_SIZE = 5f
        const val MESSAGE_SIZE = 8f
        const val LINE_SIZE = 8f
        const val CURRENT_SIZE = 12f
        const val LINE_HEIGHT = 1.2f
        const val GAP = 4f
        const val MARKER_DISTANCE = 2.6f
        const val MARKER_WIDTH = 0.7f
        const val MARKER_GLOW = 4.5f

        /** A zero radius would turn the shadow off. */
        const val MIN_BLUR = 0.01f
    }
}
