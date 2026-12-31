package com.auravox.lyrics.car

import android.content.Intent
import androidx.car.app.CarAppService
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.SessionInfo
import androidx.car.app.validation.HostValidator
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.auravox.lyrics.AppContainer
import com.auravox.lyrics.BuildConfig
import com.auravox.lyrics.LyricsApplication

/** Entry point Android Auto binds to. */
class LyricsCarAppService : CarAppService() {
    // Debug builds also accept the desktop head unit and test hosts.
    override fun createHostValidator(): HostValidator = if (BuildConfig.DEBUG) {
        HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
    } else {
        HostValidator.Builder(applicationContext).addAllowedHosts(androidx.car.app.R.array.hosts_allowlist_sample).build()
    }

    override fun onCreateSession(sessionInfo: SessionInfo): Session = LyricsSession((application as LyricsApplication).container)
}

/** Holds the Spotify connection for as long as the app is open in the car. */
class LyricsSession(private val container: AppContainer) : Session() {
    init {
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onCreate(owner: LifecycleOwner) = container.spotify.retain()

            override fun onDestroy(owner: LifecycleOwner) = container.spotify.release()
        })
    }

    override fun onCreateScreen(intent: Intent): Screen = LyricsScreen(
        carContext,
        container.controller.carFrames,
        container.spotify,
        container.settings
    )
}
