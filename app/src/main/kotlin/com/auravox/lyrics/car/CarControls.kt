package com.auravox.lyrics.car

import androidx.annotation.DrawableRes
import com.auravox.lyrics.R

/** Buttons of the car screen. [persistent] ones stay when the host hides the bar. */
enum class CarButton(@param:DrawableRes val icon: Int, val persistent: Boolean = true) {
    PLAY(R.drawable.ic_play, persistent = false),
    PAUSE(R.drawable.ic_pause, persistent = false),
    NEXT_SONG(R.drawable.ic_next, persistent = false),
    RETRY(R.drawable.ic_refresh),
    THEMES(R.drawable.ic_palette),
    TIMING(R.drawable.ic_timer),
    PREVIOUS_THEME(R.drawable.ic_chevron_left),
    NEXT_THEME(R.drawable.ic_chevron_right),
    LATER(R.drawable.ic_remove),
    EARLIER(R.drawable.ic_add),
    DONE(R.drawable.ic_check)
}

/** What the bar is for at the moment. The lyrics stay on screen in every mode. */
enum class CarMode { LYRICS, THEME, TIMING }

/** State of the button bar; the host accepts at most four buttons. */
data class CarControls(
    val mode: CarMode = CarMode.LYRICS,
    val connected: Boolean = false,
    val paused: Boolean = true,
    val canSkip: Boolean = false
) {
    val buttons: List<CarButton>
        get() = when (mode) {
            CarMode.LYRICS -> buildList {
                if (connected) {
                    add(if (paused) CarButton.PLAY else CarButton.PAUSE)
                    if (canSkip) add(CarButton.NEXT_SONG)
                } else {
                    add(CarButton.RETRY)
                }
                add(CarButton.THEMES)
                add(CarButton.TIMING)
            }

            CarMode.THEME -> listOf(CarButton.PREVIOUS_THEME, CarButton.NEXT_THEME, CarButton.DONE)

            CarMode.TIMING -> listOf(CarButton.LATER, CarButton.EARLIER, CarButton.DONE)
        }
}
