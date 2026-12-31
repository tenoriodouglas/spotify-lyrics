package com.auravox.lyrics

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auravox.lyrics.spotify.SpotifyAuth
import com.auravox.lyrics.ui.LyricsHomeScreen
import com.auravox.lyrics.ui.LyricsViewModel
import com.auravox.lyrics.ui.theme.AuravoxLyricsTheme
import com.auravox.lyrics.update.UpdateGate
import com.auravox.lyrics.update.UpdateViewModel

class MainActivity : ComponentActivity() {
    private val container get() = (application as LyricsApplication).container
    private lateinit var viewModel: LyricsViewModel

    private val spotifyConsent = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        viewModel.onSpotifyAuthorization(SpotifyAuth.error(result.resultCode, result.data))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Every theme is dark, so the system icons are always light.
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        viewModel = LyricsViewModel.provide(this, container)
        setContent {
            val theme by viewModel.theme.collectAsStateWithLifecycle()
            AuravoxLyricsTheme(theme) {
                val frame by viewModel.frame.collectAsStateWithLifecycle()
                val syncOffsetMs by viewModel.syncOffsetMs.collectAsStateWithLifecycle()
                LyricsHomeScreen(
                    theme = theme,
                    frame = frame,
                    syncOffsetMs = syncOffsetMs,
                    onTheme = viewModel::setTheme,
                    onSyncOffset = viewModel::setSyncOffset,
                    onConnect = viewModel::connect,
                    onAuthorize = { spotifyConsent.launch(SpotifyAuth.intent(this)) }
                )
                UpdateGate(UpdateViewModel.provide(this, container.updater))
            }
        }
    }

    // Spotify stays connected while a screen is visible, here or in the car.
    override fun onStart() {
        super.onStart()
        container.spotify.retain()
    }

    override fun onStop() {
        container.spotify.release()
        super.onStop()
    }
}
