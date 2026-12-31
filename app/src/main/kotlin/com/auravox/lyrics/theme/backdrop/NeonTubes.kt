package com.auravox.lyrics.theme.backdrop

import android.graphics.Canvas
import android.graphics.Path
import kotlin.math.min

/** Bent neon tubes hugging two corners, each with a thinner companion, lighting the wall behind them. */
internal object NeonTubes : Backdrop {
    private const val CYAN = 0xFF00E5FF.toInt()
    private const val MAGENTA = 0xFFFF2BD6.toInt()
    private const val VIOLET = 0xFF7A3CFF.toInt()

    override fun draw(canvas: Canvas, width: Float, height: Float) {
        val unit = min(width, height) / 100f
        canvas.drawHalo(width, 0f, unit * 70, MAGENTA, 26)
        canvas.drawHalo(0f, height, unit * 70, CYAN, 20)
        canvas.drawGlowPath(top(width, height, unit * 2.5f, unit * 9), MAGENTA, unit * 0.9f, unit * 9)
        canvas.drawGlowPath(top(width, height, unit * 4.3f, unit * 8.4f), VIOLET, unit * 0.4f, unit * 4, strength = 0.7f)
        canvas.drawGlowPath(bottom(width, height, unit * 2.5f, unit * 9), CYAN, unit * 0.9f, unit * 9)
        canvas.drawGlowPath(bottom(width, height, unit * 4.3f, unit * 8.4f), VIOLET, unit * 0.4f, unit * 4, strength = 0.7f)
    }

    private fun top(width: Float, height: Float, inset: Float, bend: Float) = Path().apply {
        moveTo(width * 0.55f + inset * 2, inset)
        lineTo(width - inset - bend, inset)
        lineTo(width - inset, inset + bend)
        lineTo(width - inset, height * 0.6f - inset * 2)
    }

    private fun bottom(width: Float, height: Float, inset: Float, bend: Float) = Path().apply {
        moveTo(inset, height * 0.62f + inset * 2)
        lineTo(inset, height - inset - bend)
        lineTo(inset + bend, height - inset)
        lineTo(width * 0.45f - inset * 2, height - inset)
    }
}
