package com.auravox.lyrics.theme.backdrop

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Path
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Mirror ball with colored beams and light spots. */
internal object MirrorBall : Backdrop {
    private val LIGHTS = intArrayOf(0xFFFF4FA3.toInt(), 0xFFFFC107.toInt(), 0xFF7C4DFF.toInt(), 0xFF00D4FF.toInt())
    private const val BEAMS = 8
    private const val SPOTS = 34
    private const val ROWS = 9
    private const val COLUMNS = 11

    override fun draw(canvas: Canvas, width: Float, height: Float) {
        val unit = min(width, height) / 100f
        val centerX = width - unit * 22
        val centerY = unit * 34
        val radius = unit * 13
        beams(canvas, centerX, centerY, width + height)
        spots(canvas, width, height, unit)
        canvas.drawLine(centerX, 0f, centerX, centerY - radius, fill(Color.WHITE, 60).apply { strokeWidth = unit * 0.5f })
        canvas.drawHalo(centerX, centerY, radius * 2.6f, 0xFFFFD9F2.toInt(), 60)
        ball(canvas, centerX, centerY, radius)
    }

    private fun beams(canvas: Canvas, x: Float, y: Float, length: Float) {
        repeat(BEAMS) { index ->
            val angle = Math.toRadians(70.0 + index * 24).toFloat()
            val spread = 0.075f
            val path = Path().apply {
                moveTo(x, y)
                lineTo(x + length * cos(angle - spread), y + length * sin(angle - spread))
                lineTo(x + length * cos(angle + spread), y + length * sin(angle + spread))
                close()
            }
            canvas.drawPath(path, fill(LIGHTS[index % LIGHTS.size], 22))
        }
    }

    private fun spots(canvas: Canvas, width: Float, height: Float, unit: Float) {
        val random = Random(7)
        repeat(SPOTS) {
            val x = random.nextFloat() * width
            val y = random.nextFloat() * height
            val size = unit * (0.7f + random.nextFloat() * 1.2f)
            canvas.drawHalo(x, y, size * 3, LIGHTS[it % LIGHTS.size], 40)
            canvas.drawOval(x - size * 1.4f, y - size, x + size * 1.4f, y + size, fill(LIGHTS[it % LIGHTS.size], 55))
        }
    }

    /** Tiles shrink towards the edges, which makes the flat disc look round. */
    private fun ball(canvas: Canvas, x: Float, y: Float, radius: Float) {
        val random = Random(3)
        canvas.drawCircle(x, y, radius, fill(0xFF15101C.toInt()))
        for (row in 0 until ROWS) {
            val top = latitude(row)
            val bottom = latitude(row + 1)
            val rowRadius = radius * cos((top + bottom) / 2)
            for (column in 0 until COLUMNS) {
                val left = sin(latitude(column, COLUMNS))
                val right = sin(latitude(column + 1, COLUMNS))
                val tint = if (random.nextInt(4) == 0) LIGHTS[random.nextInt(LIGHTS.size)] else 0xFFB8B4D0.toInt()
                val gap = radius * 0.02f
                canvas.drawRect(
                    x + rowRadius * left + gap,
                    y + radius * sin(top) + gap,
                    x + rowRadius * right - gap,
                    y + radius * sin(bottom) - gap,
                    fill(tint, 30 + random.nextInt(120))
                )
            }
        }
    }

    private fun latitude(index: Int, count: Int = ROWS) = ((index.toFloat() / count - 0.5f) * Math.PI).toFloat()
}
