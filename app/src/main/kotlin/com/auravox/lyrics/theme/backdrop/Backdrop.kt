package com.auravox.lyrics.theme.backdrop

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.core.graphics.ColorUtils

/** Still scenery behind the text; kept dim so it neither lights the cabin nor competes with the lyrics. */
fun interface Backdrop {
    fun draw(canvas: Canvas, width: Float, height: Float)

    companion object {
        val None = Backdrop { _, _, _ -> }
    }
}

internal fun fill(color: Int, alpha: Int = 255) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    this.color = ColorUtils.setAlphaComponent(color, alpha)
}

private const val GLOW_STEPS = 9

/**
 * Lit tube: many faint strokes narrowing towards a bright core, whose center is almost white. It
 * looks blurred without a blur filter, which hardware canvases only support on recent versions.
 */
internal fun Canvas.drawGlowPath(path: Path, color: Int, core: Float, glow: Float, strength: Float = 1f) {
    val paint = fill(color).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    for (step in 0 until GLOW_STEPS) {
        val inward = step.toFloat() / GLOW_STEPS
        paint.strokeWidth = core + (glow - core) * (1 - inward) * (1 - inward)
        paint.alpha = ((6 + 26 * inward) * strength).toInt()
        drawPath(path, paint)
    }
    paint.strokeWidth = core
    paint.alpha = (190 * strength).toInt()
    drawPath(path, paint)
    paint.color = ColorUtils.setAlphaComponent(ColorUtils.blendARGB(color, Color.WHITE, 0.75f), (200 * strength).toInt())
    paint.strokeWidth = core * 0.4f
    drawPath(path, paint)
}

internal fun Canvas.drawGlowLine(x1: Float, y1: Float, x2: Float, y2: Float, color: Int, core: Float, glow: Float, strength: Float = 1f) {
    val line = Path().apply {
        moveTo(x1, y1)
        lineTo(x2, y2)
    }
    drawGlowPath(line, color, core, glow, strength)
}

/** Soft round light. */
internal fun Canvas.drawHalo(x: Float, y: Float, radius: Float, color: Int, alpha: Int) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            x,
            y,
            radius,
            ColorUtils.setAlphaComponent(color, alpha),
            ColorUtils.setAlphaComponent(color, 0),
            Shader.TileMode.CLAMP
        )
    }
    drawCircle(x, y, radius, paint)
}
