package com.auravox.lyrics.theme.backdrop

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import androidx.core.graphics.ColorUtils
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Dusk over the ocean, with palm trees against a pink and orange sky. */
internal object PalmBeach : Backdrop {
    private const val PINK = 0xFFFF4F9A.toInt()
    private const val ORANGE = 0xFFFF9A3D.toInt()
    private const val PURPLE = 0xFF5B2A9A.toInt()
    private const val SHADOW = 0xFF05030A.toInt()
    private const val WAVES = 8
    private val LEAVES = floatArrayOf(-3.25f, -2.75f, -2.2f, -1.57f, -0.95f, -0.4f, 0.1f)

    override fun draw(canvas: Canvas, width: Float, height: Float) {
        val unit = min(width, height) / 100f
        val horizon = height * 0.8f
        sky(canvas, width, horizon)
        val sunX = width - unit * 42
        canvas.drawHalo(sunX, horizon - unit * 3, unit * 46, ORANGE, 70)
        canvas.save()
        canvas.clipRect(0f, 0f, width, horizon)
        canvas.drawCircle(sunX, horizon - unit * 3, unit * 15, fill(ORANGE, 95))
        canvas.restore()
        canvas.drawRect(0f, horizon, width, height, fill(0xFF0A0616.toInt()))
        canvas.drawGlowLine(0f, horizon, width, horizon, PINK, unit * 0.35f, unit * 5, strength = 0.8f)
        repeat(WAVES) { row ->
            val y = horizon + unit * (1.2f + row * 2.1f)
            val half = unit * (15 - row * 1.4f)
            canvas.drawLine(sunX - half, y, sunX + half, y, fill(PINK, 90 - row * 8).apply { strokeWidth = unit * 0.5f })
        }
        palm(canvas, width - unit * 10, height, unit * 62, lean = -0.12f, unit)
        palm(canvas, width - unit * 24, height, unit * 44, lean = 0.10f, unit)
    }

    /** Color only near the horizon, so the text above stays on black. */
    private fun sky(canvas: Canvas, width: Float, horizon: Float) {
        val colors = intArrayOf(0, ColorUtils.setAlphaComponent(PURPLE, 60), ColorUtils.setAlphaComponent(PINK, 80))
        val paint = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, horizon, colors, floatArrayOf(0.35f, 0.7f, 1f), Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, width, horizon, paint)
    }

    private fun palm(canvas: Canvas, x: Float, ground: Float, tall: Float, lean: Float, unit: Float) {
        val topX = x + tall * lean
        val topY = ground - tall
        val trunk = Path().apply {
            moveTo(x - unit * 1.2f, ground)
            quadTo(x - unit * 0.6f + tall * lean * 0.2f, ground - tall * 0.6f, topX - unit * 0.5f, topY)
            lineTo(topX + unit * 0.5f, topY)
            quadTo(x + unit * 0.8f + tall * lean * 0.2f, ground - tall * 0.6f, x + unit * 1.2f, ground)
            close()
        }
        val paint = fill(SHADOW)
        val edge = fill(PINK, 120).apply {
            style = Paint.Style.STROKE
            strokeWidth = unit * 0.25f
        }
        canvas.drawPath(trunk, paint)
        canvas.drawPath(trunk, edge)
        canvas.drawHalo(topX, topY, tall * 0.35f, PINK, 34)
        for (angle in LEAVES) {
            val leaf = leaf(topX, topY, angle, tall * 0.34f)
            canvas.drawPath(leaf, paint)
            canvas.drawPath(leaf, edge)
        }
    }

    /** Arched leaf that droops at the tip. */
    private fun leaf(x: Float, y: Float, angle: Float, length: Float) = Path().apply {
        val tipX = x + length * cos(angle)
        val tipY = y + length * (sin(angle) * 0.6f + 0.35f)
        val midX = x + length * 0.55f * cos(angle)
        val midY = y + length * (sin(angle) * 0.6f - 0.12f)
        moveTo(x, y)
        quadTo(midX, midY - length * 0.12f, tipX, tipY)
        quadTo(midX, midY + length * 0.12f, x, y)
        close()
    }
}
