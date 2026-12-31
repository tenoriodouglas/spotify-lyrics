package com.auravox.lyrics.theme.backdrop

import android.graphics.Canvas
import android.graphics.Paint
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
