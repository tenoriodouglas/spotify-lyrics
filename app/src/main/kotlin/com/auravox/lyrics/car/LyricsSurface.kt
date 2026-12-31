package com.auravox.lyrics.car

import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Surface
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import com.auravox.lyrics.session.LyricsFrame
import com.auravox.lyrics.theme.LyricsTheme

/** Everything that decides how the car display looks. */
data class CarPicture(val frame: LyricsFrame, val theme: LyricsTheme, val caption: String? = null)

/**
 * Draws on the car display only when something visible changed. Every image is encoded and sent to
 * the head unit, so fewer images means less work for a slow one.
 */
class LyricsSurface(private val painter: LyricsPainter) : SurfaceCallback {
    private val handler = Handler(Looper.getMainLooper())
    private val drawing = Runnable(::draw)
    private var surface: Surface? = null
    private val stableArea = Rect()
    private val visibleArea = Rect()
    private var picture = CarPicture(LyricsFrame.Connecting, LyricsTheme.DEFAULT)

    fun show(picture: CarPicture) {
        if (picture == this.picture) return
        this.picture = picture
        requestDraw()
    }

    override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) {
        surface = surfaceContainer.surface
        requestDraw()
    }

    override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) {
        surface = null
        handler.removeCallbacks(drawing)
        painter.release()
    }

    override fun onVisibleAreaChanged(visibleArea: Rect) = update(this.visibleArea, visibleArea)

    override fun onStableAreaChanged(stableArea: Rect) = update(this.stableArea, stableArea)

    private fun update(area: Rect, value: Rect) {
        val before = Rect(usableArea())
        area.set(value)
        if (usableArea() != before) requestDraw()
    }

    /** The stable area ignores the buttons that come and go, so the text does not jump. Empty means all of it. */
    private fun usableArea(): Rect = if (stableArea.isEmpty) visibleArea else stableArea

    /** Joins the bursts of changes the host sends together, such as size and areas, into one image. */
    private fun requestDraw() {
        handler.removeCallbacks(drawing)
        handler.post(drawing)
    }

    private fun draw() {
        val target = surface?.takeIf { it.isValid } ?: return
        try {
            val canvas = target.lockHardwareCanvas()
            try {
                val area = usableArea().takeIf { !it.isEmpty } ?: Rect(0, 0, canvas.width, canvas.height)
                painter.draw(canvas, area, picture)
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
