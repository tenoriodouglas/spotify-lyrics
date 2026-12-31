package com.auravox.lyrics.spotify

import kotlin.math.abs

/**
 * Compares the position the app extrapolates with the one Spotify reports when asked. Spotify only
 * pushes changes, so without this check a stall or a lost event would leave the lyrics off for the
 * rest of the song.
 */
class PlaybackSync {
    private var lastReportedMs = -1L

    /** Every state pushed by Spotify goes through here. */
    fun onReported(playback: SpotifyPlayback) {
        lastReportedMs = playback.positionMs
    }

    /** The state to adopt when [polled] disagrees with what is [shown], or null when they are in sync. */
    fun correction(shown: SpotifyPlayback, polled: SpotifyPlayback, nowMs: Long): SpotifyPlayback? {
        // A playing song never repeats a position: the answer is an old snapshot, not the current state.
        val stale = !polled.paused && polled.track == shown.track && polled.positionMs == lastReportedMs
        lastReportedMs = polled.positionMs
        if (stale) return null
        val sameState = polled.track == shown.track && polled.paused == shown.paused && polled.speed == shown.speed
        val drift = abs(polled.positionAt(nowMs) - shown.positionAt(nowMs))
        return polled.takeUnless { sameState && drift <= TOLERANCE_MS }
    }

    companion object {
        /** Below what is noticeable, and above the jitter of asking another app. */
        const val TOLERANCE_MS = 150L
    }
}
