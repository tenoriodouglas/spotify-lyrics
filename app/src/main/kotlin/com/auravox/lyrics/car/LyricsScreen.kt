package com.auravox.lyrics.car

import androidx.annotation.DrawableRes
import androidx.car.app.AppManager
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarIcon
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.auravox.lyrics.R
import com.auravox.lyrics.data.SettingsRepository
import com.auravox.lyrics.session.LyricsFrame
import com.auravox.lyrics.spotify.SpotifyConnection
import com.auravox.lyrics.spotify.SpotifyRemote
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Only screen of the car app. The navigation template is the one that leaves the whole display to
 * the app's own drawing; it never starts a navigation session, so Maps or Waze keep guiding.
 */
class LyricsScreen(
    carContext: CarContext,
    frames: Flow<LyricsFrame>,
    private val spotify: SpotifyRemote,
    private val settings: SettingsRepository
) : Screen(carContext) {
    private val surface = LyricsSurface(LyricsPainter(carContext))
    private var controls = Controls()

    init {
        carContext.getCarService(AppManager::class.java).setSurfaceCallback(surface)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { frames.combine(settings.theme, ::Pair).collect { (frame, theme) -> surface.show(frame, theme) } }
                launch {
                    combine(spotify.connection, spotify.playback) { connection, playback ->
                        Controls(connection == SpotifyConnection.Connected, playback.paused, playback.canSkipNext)
                    }.distinctUntilChanged().collect {
                        controls = it
                        invalidate()
                    }
                }
            }
        }
    }

    override fun onGetTemplate(): Template {
        val strip = ActionStrip.Builder()
        if (controls.connected) {
            strip.addAction(action(if (controls.paused) R.drawable.ic_play else R.drawable.ic_pause, spotify::togglePause))
            if (controls.canSkip) strip.addAction(action(R.drawable.ic_next, spotify::next))
        } else {
            strip.addAction(action(R.drawable.ic_refresh, spotify::connect))
        }
        strip.addAction(action(R.drawable.ic_palette) { settings.setTheme(settings.theme.value.next()) })
        return NavigationTemplate.Builder().setActionStrip(strip.build()).build()
    }

    private fun action(@DrawableRes icon: Int, onClick: () -> Unit) = Action.Builder()
        .setIcon(CarIcon.Builder(IconCompat.createWithResource(carContext, icon)).build())
        .setOnClickListener(onClick)
        .build()

    private data class Controls(val connected: Boolean = false, val paused: Boolean = true, val canSkip: Boolean = false)
}
