package com.auravox.lyrics.car

import androidx.car.app.AppManager
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarIcon
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.car.app.versioning.CarAppApiLevels
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.auravox.lyrics.R
import com.auravox.lyrics.data.SettingsRepository
import com.auravox.lyrics.session.LyricsFrame
import com.auravox.lyrics.spotify.SpotifyConnection
import com.auravox.lyrics.spotify.SpotifyRemote
import com.auravox.lyrics.theme.LyricsTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Only screen of the car app. The navigation template is the one that leaves the whole display to
 * the app's own drawing; it never starts a navigation session, so Maps or Waze keep guiding.
 * Themes and timing are changed with the lyrics in view, which shows the effect right away.
 */
class LyricsScreen(
    carContext: CarContext,
    frames: Flow<LyricsFrame>,
    private val spotify: SpotifyRemote,
    private val settings: SettingsRepository
) : Screen(carContext) {
    private val surface = LyricsSurface(LyricsPainter(carContext))
    private val mode = MutableStateFlow(CarMode.LYRICS)
    private var controls = CarControls()
    private var modeTimeout: Job? = null

    init {
        carContext.getCarService(AppManager::class.java).setSurfaceCallback(surface)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    combine(frames, settings.theme, captions(), ::CarPicture).distinctUntilChanged().collect(surface::show)
                }
                launch {
                    combine(mode, spotify.connection, spotify.playback) { mode, connection, playback ->
                        CarControls(mode, connection == SpotifyConnection.Connected, playback.paused, playback.canSkipNext)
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
        controls.buttons.forEach { strip.addAction(action(it)) }
        return NavigationTemplate.Builder().setActionStrip(strip.build()).build()
    }

    /** Names what the buttons are changing; null while just showing lyrics. */
    private fun captions(): Flow<String?> = combine(mode, settings.theme, settings.carOffsetMs, ::Triple).map { (mode, theme, offsetMs) ->
        when (mode) {
            CarMode.LYRICS -> null

            CarMode.THEME -> carContext.getString(
                R.string.car_theme,
                carContext.getString(theme.label),
                theme.ordinal + 1,
                LyricsTheme.entries.size
            )

            CarMode.TIMING -> carContext.getString(R.string.car_timing, offsetMs / 1000f)
        }
    }

    private fun onClick(button: CarButton) {
        when (button) {
            CarButton.PLAY, CarButton.PAUSE -> spotify.togglePause()
            CarButton.NEXT_SONG -> spotify.next()
            CarButton.RETRY -> spotify.connect()
            CarButton.THEMES -> mode.value = CarMode.THEME
            CarButton.TIMING -> mode.value = CarMode.TIMING
            CarButton.PREVIOUS_THEME -> settings.setTheme(settings.theme.value.previous())
            CarButton.NEXT_THEME -> settings.setTheme(settings.theme.value.next())
            CarButton.LATER -> settings.setCarOffset(settings.carOffsetMs.value - TIMING_STEP_MS)
            CarButton.EARLIER -> settings.setCarOffset(settings.carOffsetMs.value + TIMING_STEP_MS)
            CarButton.DONE -> mode.value = CarMode.LYRICS
        }
        // An abandoned adjustment closes by itself.
        modeTimeout?.cancel()
        if (mode.value != CarMode.LYRICS) {
            modeTimeout = lifecycleScope.launch {
                delay(MODE_TIMEOUT_MS)
                mode.value = CarMode.LYRICS
            }
        }
    }

    private fun action(button: CarButton): Action {
        val builder = Action.Builder()
            .setIcon(CarIcon.Builder(IconCompat.createWithResource(carContext, button.icon)).build())
            .setOnClickListener { onClick(button) }
        // Older hosts hide the whole bar until the display is touched.
        if (button.persistent && carContext.carAppApiLevel >= CarAppApiLevels.LEVEL_5) builder.setFlags(Action.FLAG_IS_PERSISTENT)
        return builder.build()
    }

    private companion object {
        const val TIMING_STEP_MS = 100L
        const val MODE_TIMEOUT_MS = 15_000L
    }
}
