package com.auravox.lyrics.theme.backdrop

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import kotlin.math.min
import kotlin.random.Random

/** Columns of falling glyphs, brighter at the head of each one and towards the right. */
internal object CodeRain : Backdrop {
    private const val GREEN = 0xFF00FF66.toInt()
    private const val GLYPHS = "アイウエオカキクケコサシスセソタチツテトナニヌネノ0123456789"

    override fun draw(canvas: Canvas, width: Float, height: Float) {
        val unit = min(width, height) / 100f
        val cell = unit * 4.2f
        val random = Random(1999)
        val rows = (height / cell).toInt() + 1
        val paint = fill(GREEN).apply {
            textSize = cell * 0.95f
            typeface = Typeface.MONOSPACE
        }
        var x = 0f
        while (x < width) {
            // Fainter on the left, where the lyrics are.
            val strength = 0.25f + 0.75f * (x / width)
            val length = 6 + random.nextInt(rows)
            val head = random.nextInt(rows + length / 2)
            for (step in 0 until length) {
                val glyph = GLYPHS[random.nextInt(GLYPHS.length)].toString()
                val row = head - step
                if (row !in 0..rows) continue
                val fade = 1f - step.toFloat() / length
                paint.color = if (step == 0) Color.WHITE else GREEN
                paint.alpha = ((if (step == 0) 130 else 95) * fade * strength).toInt()
                if (step == 0) canvas.drawHalo(x + cell / 2, (row + 0.65f) * cell, cell * 1.6f, GREEN, (60 * strength).toInt())
                canvas.drawText(glyph, x, (row + 1) * cell, paint)
            }
            x += cell * 1.5f
        }
    }
}
