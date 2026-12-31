package com.auravox.lyrics.spotify

/** App-side view of Spotify, independent of the SDK types so the UI and tests never touch them. */
sealed interface SpotifyConnection {
    data object Disconnected : SpotifyConnection

    data object Connecting : SpotifyConnection

    data object Connected : SpotifyConnection

    /** [detail] is the raw reason given by Spotify, for troubleshooting. */
    data class Failed(val error: SpotifyError, val detail: String? = null) : SpotifyConnection
}

/** Why Spotify is not connected; [NO_RESPONSE] is a connection attempt that timed out. */
enum class SpotifyError { NOT_INSTALLED, NOT_LOGGED_IN, NOT_AUTHORIZED, OFFLINE, OUTDATED, NO_RESPONSE, FAILED }

data class SpotifyTrack(val uri: String, val title: String, val artist: String, val album: String, val durationMs: Long) {
    /** False for podcasts, ads and local files without a catalog entry. */
    val isSong: Boolean get() = uri.startsWith("spotify:track:")
}

/**
 * Player state as last reported by Spotify. Spotify only pushes changes, so the position is
 * extrapolated from [reportedAtMs] (a monotonic clock) while playing.
 */
data class SpotifyPlayback(
    val track: SpotifyTrack?,
    val paused: Boolean,
    val positionMs: Long,
    val reportedAtMs: Long,
    val speed: Float = 1f,
    val canSkipNext: Boolean = true
) {
    fun positionAt(nowMs: Long): Long {
        val duration = track?.durationMs ?: 0L
        val elapsed = if (paused) 0L else ((nowMs - reportedAtMs).coerceAtLeast(0L) * speed).toLong()
        val position = positionMs + elapsed
        return if (duration > 0) position.coerceIn(0L, duration) else position.coerceAtLeast(0L)
    }

    companion object {
        val NONE = SpotifyPlayback(track = null, paused = true, positionMs = 0, reportedAtMs = 0)
    }
}
