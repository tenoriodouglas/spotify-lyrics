package com.auravox.lyrics.car

import android.graphics.Rect
import android.util.Log
import android.view.Surface
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import com.auravox.lyrics.session.LyricsFrame
import com.auravox.lyrics.theme.LyricsTheme

/** Draws the latest frame on the car display whenever the frame, the theme or the usable area changes. */
class LyricsSurface(private val painter: LyricsPainter) : SurfaceCallback {
    private var surface: Surface? = null
    private val stableArea = Rect()
    private val visibleArea = Rect()
    private var frame: LyricsFrame = LyricsFrame.Connecting
    private var theme = LyricsTheme.DEFAULT

    fun show(frame: LyricsFrame, theme: LyricsTheme) {
        this.frame = frame
        this.theme = theme
        draw()
    }

    override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) {
        surface = surfaceContainer.surface
        draw()
    }

    override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) {
        surface = null
    }

    override fun onVisibleAreaChanged(visibleArea: Rect) {
        this.visibleArea.set(visibleArea)
        draw()
    }

    override fun onStableAreaChanged(stableArea: Rect) {
        this.stableArea.set(stableArea)
        draw()
    }

    private fun draw() {
        val target = surface?.takeIf { it.isValid } ?: return
        try {
            val canvas = target.lockHardwareCanvas()
            try {
                // The stable area ignores the buttons that come and go, so the text does not jump.
                val area = sequenceOf(stableArea, visibleArea).firstOrNull { !it.isEmpty } ?: Rect(0, 0, canvas.width, canvas.height)
                painter.draw(canvas, area, frame, theme)
            } finally {
                target.unlockCanvasAndPost(canvas)
            }
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "surface went away while drawing", e)
        } catch (e: IllegalStateException) {
            Log.w(TAG, "surface went away while drawing", e)
        }
    }

    private companion object {
        const val TAG = "LyricsSurface"
    }
}
