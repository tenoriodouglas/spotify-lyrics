package com.auravox.lyrics.theme

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import androidx.core.graphics.ColorUtils
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Still scenery behind the text; kept dim so it neither lights the cabin nor competes with the lyrics. */
fun interface Backdrop {
    fun draw(canvas: Canvas, width: Float, height: Float)

    companion object {
        val None = Backdrop { _, _, _ -> }
    }
}

private fun fill(color: Int, alpha: Int = 255) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    this.color = ColorUtils.setAlphaComponent(color, alpha)
}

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
        canvas.drawLine(0f, horizon, width, horizon, fill(PINK, 170).apply { strokeWidth = unit * 0.5f })
        for (row in 1..ROWS) {
            val depth = row.toFloat() / ROWS
            val y = horizon + (height - horizon) * depth * depth
            canvas.drawLine(0f, y, width, y, line)
        }
        val center = width / 2
        for (ray in -RAYS..RAYS) {
            canvas.drawLine(center + ray * width / (RAYS * 1.6f), horizon, center + ray * width / 3.2f, height, line)
        }
    }
}

/** Starry sky over a blocky skyline, all snapped to large pixels. */
internal object PixelCity : Backdrop {
    private val WINDOWS = intArrayOf(0xFFFFD23F.toInt(), 0xFF3BCEAC.toInt(), 0xFFEE4266.toInt())
    private const val STARS = 60

    /** Pixels along the shorter side. */
    private const val RESOLUTION = 90

    override fun draw(canvas: Canvas, width: Float, height: Float) {
        // No smoothing: hard edges are the point.
        val paint = Paint()
        val pixel = min(width, height) / RESOLUTION
        val columns = (width / pixel).toInt() + 1
        val rows = (height / pixel).toInt() + 1
        val random = Random(16)

        fun block(column: Int, row: Int, wide: Int, tall: Int, color: Int, alpha: Int) {
            paint.color = ColorUtils.setAlphaComponent(color, alpha)
            canvas.drawRect(column * pixel, row * pixel, (column + wide) * pixel, (row + tall) * pixel, paint)
        }

        repeat(STARS) { block(random.nextInt(columns), random.nextInt(rows * 3 / 4), 1, 1, Color.WHITE, 25 + random.nextInt(60)) }
        moon(columns - 14, 12, ::block)
        var column = 0
        while (column < columns) {
            val wide = 7 + random.nextInt(8)
            val tall = 6 + random.nextInt(10)
            block(column, rows - tall, wide, tall, 0xFF131B34.toInt(), 255)
            for (x in column + 1 until column + wide - 1 step 2) {
                for (y in rows - tall + 2 until rows step 3) {
                    if (random.nextInt(3) == 0) block(x, y, 1, 1, WINDOWS[random.nextInt(WINDOWS.size)], 100)
                }
            }
            column += wide + random.nextInt(2)
        }
    }

    private fun moon(column: Int, row: Int, block: (Int, Int, Int, Int, Int, Int) -> Unit) {
        val halfWidths = intArrayOf(2, 4, 5, 5, 6, 6, 5, 5, 4, 2)
        halfWidths.forEachIndexed { index, half -> block(column - half, row + index, half * 2, 1, 0xFFFFE9A8.toInt(), 75) }
    }
}
