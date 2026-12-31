package com.auravox.lyrics

import android.app.Application
import com.auravox.lyrics.data.SettingsRepository
import com.auravox.lyrics.lyrics.LrcLibClient
import com.auravox.lyrics.lyrics.LyricsCache
import com.auravox.lyrics.lyrics.LyricsRepository
import com.auravox.lyrics.lyrics.UrlHttpClient
import com.auravox.lyrics.session.LyricsController
import com.auravox.lyrics.spotify.SpotifyRemote
import com.auravox.lyrics.update.AppUpdater
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class LyricsApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Manual dependency graph; the app is small enough not to need a DI framework. */
class AppContainer(app: Application) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val settings = SettingsRepository(app)
    val spotify = SpotifyRemote(app)
    val updater = AppUpdater(app)
    private val lyrics = LyricsRepository(LrcLibClient(UrlHttpClient()), LyricsCache(File(app.cacheDir, "lyrics")))

    /** Single source of what is shown, shared by the phone and the car screens. */
    val controller = LyricsController(spotify.connection, spotify.playback, settings.syncOffsetMs, settings.carOffsetMs, lyrics, scope)
}
