package com.auravox.lyrics.theme.backdrop

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Jump to light speed, with two crossed energy blades in the corner. */
internal object Hyperspace : Backdrop {
    private const val BLUE = 0xFF6FB7FF.toInt()
    private const val RED = 0xFFFF3B3B.toInt()
    private const val STARS = 130
    private const val BLADE_ANGLE = 0.42f
    private val GLOW = listOf(5.5f to 16, 3.4f to 34, 1.9f to 90)

    override fun draw(canvas: Canvas, width: Float, height: Float) {
        val unit = min(width, height) / 100f
        streaks(canvas, width, height, unit)
        val x = width - unit * 20
        val y = height - unit * 6
        blade(canvas, x - unit * 11, y, BLADE_ANGLE, BLUE, unit)
        blade(canvas, x + unit * 11, y, -BLADE_ANGLE, RED, unit)
    }

    /** Streaks get longer and brighter away from the vanishing point. */
    private fun streaks(canvas: Canvas, width: Float, height: Float, unit: Float) {
        val random = Random(77)
        val centerX = width * 0.62f
        val centerY = height * 0.42f
        val reach = hypot(width, height) * 0.6f
        repeat(STARS) {
            val angle = random.nextFloat() * 2 * PI.toFloat()
            val distance = 0.12f + random.nextFloat() * 0.88f
            val start = reach * distance
            val end = start + reach * 0.16f * distance * distance
            val color = if (random.nextInt(3) == 0) BLUE else Color.WHITE
            val paint = fill(color, (30 + 70 * distance).toInt()).apply {
                strokeWidth = unit * (0.15f + 0.35f * distance)
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(
                centerX + start * cos(angle),
                centerY + start * sin(angle),
                centerX + end * cos(angle),
                centerY + end * sin(angle),
                paint
            )
        }
    }

    private fun blade(canvas: Canvas, x: Float, y: Float, angle: Float, color: Int, unit: Float) {
        fun line(from: Float, to: Float, paint: Paint) = canvas.drawLine(
            x + from * unit * sin(angle),
            y - from * unit * cos(angle),
            x + to * unit * sin(angle),
            y - to * unit * cos(angle),
            paint
        )

        fun stroke(color: Int, alpha: Int, width: Float) = fill(color, alpha).apply {
            strokeWidth = width * unit
            strokeCap = Paint.Cap.ROUND
        }
        for ((width, alpha) in GLOW) line(10f, 46f, stroke(color, alpha, width))
        line(10f, 46f, stroke(Color.WHITE, 130, 0.8f))
        line(0f, 8f, stroke(0xFF5A5F6B.toInt(), 255, 2.2f))
    }
}
