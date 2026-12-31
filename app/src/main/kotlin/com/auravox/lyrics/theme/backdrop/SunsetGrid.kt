package com.auravox.lyrics.theme.backdrop

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.core.graphics.ColorUtils
import kotlin.math.min

/** Striped sun setting over a perspective grid. */
internal object SunsetGrid : Backdrop {
    private const val PINK = 0xFFFF2E88.toInt()
    private const val ORANGE = 0xFFFFA23A.toInt()
    private const val VIOLET = 0xFF8A3CFF.toInt()
    private const val STRIPES = 5
    private const val ROWS = 7
    private const val RAYS = 12

    override fun draw(canvas: Canvas, width: Float, height: Float) {
        val unit = min(width, height) / 100f
        val horizon = height * 0.74f
        canvas.drawHalo(width - unit * 34, horizon, unit * 62, PINK, 60)
        sun(canvas, width - unit * 34, horizon, unit * 27)
        // The floor hides the lower half of the sun.
        canvas.drawRect(0f, horizon, width, height, fill(0xFF07040F.toInt()))
        grid(canvas, width, height, horizon, unit)
    }

    private fun sun(canvas: Canvas, x: Float, horizon: Float, radius: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                horizon - radius,
                0f,
                horizon,
                ColorUtils.setAlphaComponent(ORANGE, 90),
                ColorUtils.setAlphaComponent(PINK, 75),
                Shader.TileMode.CLAMP
            )
        }
        canvas.save()
        // Gaps grow towards the horizon.
        repeat(STRIPES) { index ->
            val bottom = horizon - radius * (0.02f + index * 0.15f)
            canvas.clipOutRect(x - radius, bottom - radius * (0.07f - index * 0.011f), x + radius, bottom)
        }
        canvas.drawCircle(x, horizon, radius, paint)
        canvas.restore()
    }

    private fun grid(canvas: Canvas, width: Float, height: Float, horizon: Float, unit: Float) {
        val line = fill(VIOLET, 105).apply { strokeWidth = unit * 0.35f }
        for (row in 1..ROWS) {
            val depth = row.toFloat() / ROWS
            val y = horizon + (height - horizon) * depth * depth
            canvas.drawLine(0f, y, width, y, line)
        }
        val center = width / 2
        for (ray in -RAYS..RAYS) {
            canvas.drawLine(center + ray * width / (RAYS * 1.6f), horizon, center + ray * width / 3.2f, height, line)
        }
        canvas.drawGlowLine(0f, horizon, width, horizon, PINK, unit * 0.6f, unit * 7)
    }
}
