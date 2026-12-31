package com.auravox.lyrics.theme.backdrop

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.core.graphics.ColorUtils
import kotlin.math.min
import kotlin.random.Random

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
        canvas.drawHalo((columns - 14) * pixel, 17 * pixel, 18 * pixel, 0xFFFFE9A8.toInt(), 45)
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
