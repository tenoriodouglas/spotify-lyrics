package com.auravox.lyrics.theme.backdrop

import android.graphics.Canvas
import kotlin.math.min
import kotlin.random.Random

/** Megacity in the rain: towers, neon signs and a few glitch bars. */
internal object CyberCity : Backdrop {
    private const val YELLOW = 0xFFFCEE0A.toInt()
    private const val CYAN = 0xFF00F0FF.toInt()
    private const val RED = 0xFFFF003C.toInt()
    private val SIGNS = intArrayOf(YELLOW, CYAN, RED)
    private const val DROPS = 90
    private const val GLITCHES = 7

    override fun draw(canvas: Canvas, width: Float, height: Float) {
        val unit = min(width, height) / 100f
        val random = Random(2077)
        towers(canvas, width, height, unit, random, base = 34f, color = 0xFF0D0F1C.toInt(), signs = false)
        towers(canvas, width, height, unit, random, base = 18f, color = 0xFF151828.toInt(), signs = true)
        rain(canvas, width, height, unit, random)
        glitches(canvas, width, height, unit, random)
    }

    private fun towers(canvas: Canvas, width: Float, height: Float, unit: Float, random: Random, base: Float, color: Int, signs: Boolean) {
        var x = -random.nextFloat() * 6 * unit
        while (x < width) {
            val wide = unit * (7 + random.nextFloat() * 9)
            val top = height - unit * (base * (0.5f + random.nextFloat()))
            canvas.drawRect(x, top, x + wide, height, fill(color))
            // Antenna
            canvas.drawRect(x + wide * 0.45f, top - unit * 4, x + wide * 0.52f, top, fill(color))
            // Dimmer on the left, behind the lyrics.
            if (signs) sign(canvas, x, top, wide, unit, random, strength = 0.3f + 0.7f * (x / width).coerceIn(0f, 1f))
            x += wide + unit * random.nextFloat() * 2
        }
    }

    private fun sign(canvas: Canvas, x: Float, top: Float, wide: Float, unit: Float, random: Random, strength: Float) {
        val color = SIGNS[random.nextInt(SIGNS.size)]
        val left = x + wide * 0.2f
        repeat(2 + random.nextInt(3)) { row ->
            val y = top + unit * (2.5f + row * 2.2f)
            canvas.drawRect(
                left,
                y,
                left + wide * (0.2f + random.nextFloat() * 0.4f),
                y + unit * 0.8f,
                fill(color, (150 * strength).toInt())
            )
        }
        canvas.drawGlowLine(x, top, x + wide, top, color, unit * 0.5f, unit * 5, strength)
    }

    private fun rain(canvas: Canvas, width: Float, height: Float, unit: Float, random: Random) = repeat(DROPS) {
        val x = random.nextFloat() * width
        val y = random.nextFloat() * height
        val length = unit * (2 + random.nextFloat() * 5)
        canvas.drawLine(x, y, x - length * 0.2f, y + length, fill(CYAN, 38).apply { strokeWidth = unit * 0.2f })
    }

    private fun glitches(canvas: Canvas, width: Float, height: Float, unit: Float, random: Random) = repeat(GLITCHES) {
        val y = random.nextFloat() * height * 0.6f
        val long = unit * (4 + random.nextFloat() * 14)
        val thick = unit * (0.4f + random.nextFloat() * 0.8f)
        canvas.drawGlowLine(width - long, y, width, y, if (it % 2 == 0) YELLOW else RED, thick, thick * 6, strength = 0.7f)
    }
}
