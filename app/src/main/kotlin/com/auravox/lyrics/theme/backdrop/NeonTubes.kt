package com.auravox.lyrics.theme.backdrop

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.min

/** Two bent neon tubes hugging the corners. */
internal object NeonTubes : Backdrop {
    private const val CYAN = 0xFF00E5FF.toInt()
    private const val MAGENTA = 0xFFFF2BD6.toInt()

    // Wide faint strokes under a thin bright one read as glow, without a blur filter.
    private val LAYERS = listOf(9f to 10, 5f to 18, 2.4f to 40, 0.8f to 150)

    override fun draw(canvas: Canvas, width: Float, height: Float) {
        val unit = min(width, height) / 100f
        val inset = unit * 2.5f
        val bend = unit * 9
        val top = Path().apply {
            moveTo(width * 0.55f, inset)
            lineTo(width - inset - bend, inset)
            lineTo(width - inset, inset + bend)
            lineTo(width - inset, height * 0.6f)
        }
        val bottom = Path().apply {
            moveTo(inset, height * 0.55f)
            lineTo(inset, height - inset - bend)
            lineTo(inset + bend, height - inset)
            lineTo(width * 0.45f, height - inset)
        }
        tube(canvas, top, MAGENTA, unit)
        tube(canvas, bottom, CYAN, unit)
    }

    private fun tube(canvas: Canvas, path: Path, color: Int, unit: Float) {
        for ((strokeWidth, alpha) in LAYERS) {
            val paint = fill(color, alpha).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                this.strokeWidth = strokeWidth * unit
            }
            canvas.drawPath(path, paint)
        }
    }
}
