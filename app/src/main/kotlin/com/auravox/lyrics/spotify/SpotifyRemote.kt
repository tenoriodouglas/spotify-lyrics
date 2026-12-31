package com.auravox.lyrics.spotify

import android.content.Context
import android.os.SystemClock
import android.util.Log
import com.auravox.lyrics.BuildConfig
import com.spotify.android.appremote.api.ConnectionParams
import com.spotify.android.appremote.api.Connector
import com.spotify.android.appremote.api.SpotifyAppRemote
import com.spotify.android.appremote.api.error.AuthenticationFailedException
import com.spotify.android.appremote.api.error.CouldNotFindSpotifyApp
import com.spotify.android.appremote.api.error.NotLoggedInException
import com.spotify.android.appremote.api.error.OfflineModeException
import com.spotify.android.appremote.api.error.UnsupportedFeatureVersionException
import com.spotify.android.appremote.api.error.UserNotAuthorizedException
import com.spotify.protocol.client.CallResult
import com.spotify.protocol.client.Subscription
import com.spotify.protocol.types.PlayerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Remote control of the Spotify app through the App Remote SDK. Spotify plays the audio itself;
 * this only issues commands and mirrors its state. The connection is shared: every user calls
 * [retain] / [release] and it stays open while anyone needs it. Main thread only.
 */
class SpotifyRemote(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var remote: SpotifyAppRemote? = null
    private var playerSubscription: Subscription<PlayerState>? = null
    private val sync = PlaybackSync()
    private var syncJob: Job? = null
    private var retryJob: Job? = null
    private var retryDelayMs = RETRY_MIN_MS
    private var users = 0
    private var idleJob: Job? = null
    private var timeoutJob: Job? = null

    // Bumped on every connect/disconnect so late callbacks of an abandoned attempt are ignored.
    private var attempt = 0

    private val _connection = MutableStateFlow<SpotifyConnection>(SpotifyConnection.Disconnected)
    val connection: StateFlow<SpotifyConnection> = _connection.asStateFlow()

    private val _playback = MutableStateFlow(SpotifyPlayback.NONE)
    val playback: StateFlow<SpotifyPlayback> = _playback.asStateFlow()

    fun retain() {
        idleJob?.cancel()
        users++
        connect()
    }

    /** Disconnects shortly after the last user leaves, so a screen rotation does not reconnect. */
    fun release() {
        users = (users - 1).coerceAtLeast(0)
        if (users == 0) {
            idleJob?.cancel()
            idleJob = scope.launch {
                delay(IDLE_DISCONNECT_MS)
                if (users == 0) disconnect()
            }
        }
    }

    /** Connects now (e.g. after the user installed or logged into Spotify). */
    fun connect() {
        val state = _connection.value
        if (state == SpotifyConnection.Connected || state == SpotifyConnection.Connecting) return
        retryJob?.cancel()
        val id = ++attempt
        _connection.value = SpotifyConnection.Connecting
        val params = ConnectionParams.Builder(BuildConfig.SPOTIFY_CLIENT_ID)
            .setRedirectUri(BuildConfig.SPOTIFY_REDIRECT_URI)
            .showAuthView(false) // consent comes from SpotifyAuth; Spotify's own screen can hang
            .build()
        SpotifyAppRemote.connect(
            context,
            params,
            object : Connector.ConnectionListener {
                override fun onConnected(appRemote: SpotifyAppRemote) {
                    if (id == attempt) onRemoteConnected(appRemote) else SpotifyAppRemote.disconnect(appRemote)
                }

                // Also called when an open connection drops later.
                override fun onFailure(error: Throwable) {
                    if (id == attempt) onRemoteFailed(error)
                }
            }
        )
        timeoutJob?.cancel()
        timeoutJob = scope.launch {
            delay(CONNECT_TIMEOUT_MS)
            if (id == attempt && _connection.value == SpotifyConnection.Connecting) {
                attempt++
                fail(SpotifyError.NO_RESPONSE)
            }
        }
    }

    /** Result of [SpotifyAuth]: connect on success, otherwise report the refusal. */
    fun onAuthorization(error: String?) {
        if (error == null) {
            if (_connection.value is SpotifyConnection.Failed) _connection.value = SpotifyConnection.Disconnected
            connect()
        } else {
            Log.w(TAG, "authorization failed: $error")
            _connection.value = SpotifyConnection.Failed(SpotifyError.NOT_AUTHORIZED, "login: ${error.ifEmpty { "cancelled" }}")
        }
    }

    private fun onRemoteConnected(appRemote: SpotifyAppRemote) {
        timeoutJob?.cancel()
        remote = appRemote
        if (users == 0) return disconnect()
        retryDelayMs = RETRY_MIN_MS
        _connection.value = SpotifyConnection.Connected
        playerSubscription = appRemote.playerApi.subscribeToPlayerState().setEventCallback(::onPlayerState).also {
            it.setErrorCallback { e -> Log.w(TAG, "player state subscription failed", e) }
        }
    }

    private fun onRemoteFailed(error: Throwable) {
        Log.w(TAG, "connection failed", error)
        timeoutJob?.cancel()
        clearRemote()
        fail(errorOf(error), "${error.javaClass.simpleName}: ${error.message}")
    }

    /** Transient problems retry by themselves, hands-free; the others need the user (install, log in, allow). */
    private fun fail(reason: SpotifyError, detail: String? = null) {
        _connection.value = SpotifyConnection.Failed(reason, detail)
        if (users == 0 || reason !in TRANSIENT) return
        retryJob = scope.launch {
            delay(retryDelayMs)
            retryDelayMs = (retryDelayMs * 2).coerceAtMost(RETRY_MAX_MS)
            connect()
        }
    }

    private fun disconnect() {
        attempt++
        retryJob?.cancel()
        timeoutJob?.cancel()
        remote?.let(SpotifyAppRemote::disconnect)
        clearRemote()
        _connection.value = SpotifyConnection.Disconnected
    }

    private fun clearRemote() {
        playerSubscription?.cancel()
        playerSubscription = null
        syncJob?.cancel()
        remote = null
        _playback.value = SpotifyPlayback.NONE
    }

    private fun onPlayerState(state: PlayerState) {
        val playback = state.toPlayback(SystemClock.elapsedRealtime())
        sync.onReported(playback)
        _playback.value = playback
        watchSync()
    }

    /** Keeps checking the position with Spotify: soon after a change, when it is least reliable, then regularly. */
    private fun watchSync() {
        syncJob?.cancel()
        syncJob = scope.launch {
            delay(SYNC_FIRST_MS)
            while (true) {
                checkSync()
                delay(if (_playback.value.paused) SYNC_PAUSED_MS else SYNC_INTERVAL_MS)
            }
        }
    }

    private fun checkSync() {
        val r = remote ?: return
        val shown = _playback.value
        val askedMs = SystemClock.elapsedRealtime()
        r.playerApi.playerState
            .setResultCallback { state ->
                // Something newer arrived while waiting for the answer.
                if (r !== remote || shown !== _playback.value) return@setResultCallback
                val nowMs = SystemClock.elapsedRealtime()
                // Spotify read the position about halfway through the round trip.
                sync.correction(shown, state.toPlayback((askedMs + nowMs) / 2), nowMs)?.let { _playback.value = it }
            }
            .setErrorCallback { e -> Log.w(TAG, "sync check failed", e) }
    }

    // ---- commands (ignored while disconnected) ----

    fun togglePause() = command { if (_playback.value.paused) playerApi.resume() else playerApi.pause() }

    fun next() = command { playerApi.skipNext() }

    private inline fun command(block: SpotifyAppRemote.() -> CallResult<*>) {
        val r = remote ?: return
        r.block().setErrorCallback { e -> Log.w(TAG, "command failed", e) }
    }

    private companion object {
        const val TAG = "SpotifyRemote"
        val TRANSIENT = setOf(SpotifyError.FAILED, SpotifyError.OFFLINE, SpotifyError.NO_RESPONSE)
        const val SYNC_FIRST_MS = 1_000L
        const val SYNC_INTERVAL_MS = 5_000L
        const val SYNC_PAUSED_MS = 15_000L
        const val RETRY_MIN_MS = 3_000L
        const val RETRY_MAX_MS = 30_000L
        const val IDLE_DISCONNECT_MS = 5_000L
        const val CONNECT_TIMEOUT_MS = 15_000L

        fun errorOf(e: Throwable): SpotifyError = when (e) {
            is CouldNotFindSpotifyApp -> SpotifyError.NOT_INSTALLED
            is NotLoggedInException -> SpotifyError.NOT_LOGGED_IN
            is UserNotAuthorizedException, is AuthenticationFailedException -> SpotifyError.NOT_AUTHORIZED
            is OfflineModeException -> SpotifyError.OFFLINE
            is UnsupportedFeatureVersionException -> SpotifyError.OUTDATED
            else -> SpotifyError.FAILED
        }

        fun PlayerState.toPlayback(nowMs: Long) = SpotifyPlayback(
            track = track?.let {
                SpotifyTrack(
                    uri = it.uri.orEmpty(),
                    title = it.name.orEmpty(),
                    artist = it.artist?.name.orEmpty(),
                    album = it.album?.name.orEmpty(),
                    durationMs = it.duration
                )
            },
            paused = isPaused,
            positionMs = playbackPosition,
            reportedAtMs = nowMs,
            speed = playbackSpeed.takeIf { it > 0f } ?: 1f,
            canSkipNext = playbackRestrictions?.canSkipNext ?: true
        )
    }
}
