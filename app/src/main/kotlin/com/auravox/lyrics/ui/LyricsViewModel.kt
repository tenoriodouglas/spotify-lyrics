package com.auravox.lyrics.ui

import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.auravox.lyrics.AppContainer
import com.auravox.lyrics.data.SettingsRepository
import com.auravox.lyrics.session.LyricsController
import com.auravox.lyrics.spotify.SpotifyRemote
import com.auravox.lyrics.theme.LyricsTheme

/** State and actions of the phone screen. */
class LyricsViewModel(controller: LyricsController, private val spotify: SpotifyRemote, private val settings: SettingsRepository) :
    ViewModel() {
    val frame = controller.frames
    val syncOffsetMs = settings.syncOffsetMs

    val theme = settings.theme

    fun setTheme(value: LyricsTheme) = settings.setTheme(value)

    fun setSyncOffset(valueMs: Long) = settings.setSyncOffset(valueMs)

    fun connect() = spotify.connect()

    fun onSpotifyAuthorization(error: String?) = spotify.onAuthorization(error)

    companion object {
        fun provide(activity: ComponentActivity, container: AppContainer): LyricsViewModel = ViewModelProvider(
            activity,
            viewModelFactory { initializer { LyricsViewModel(container.controller, container.spotify, container.settings) } }
        )[LyricsViewModel::class.java]
    }
}
