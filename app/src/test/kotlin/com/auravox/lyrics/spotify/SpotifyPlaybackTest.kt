package com.auravox.lyrics.spotify

import org.junit.Assert.assertEquals
import org.junit.Test

class SpotifyPlaybackTest {
    private val track = SpotifyTrack("spotify:track:x", "Song", "Artist", "Album", durationMs = 10_000)

    @Test
    fun positionAdvancesOnlyWhilePlaying() {
        val playing = SpotifyPlayback(track, paused = false, positionMs = 1_000, reportedAtMs = 5_000)
        assertEquals(3_500, playing.positionAt(7_500))
        assertEquals(1_000, playing.copy(paused = true).positionAt(7_500))
    }

    @Test
    fun positionStaysWithinTheTrack() {
        val playing = SpotifyPlayback(track, paused = false, positionMs = 9_000, reportedAtMs = 0)
        assertEquals(10_000, playing.positionAt(60_000))
        assertEquals(9_000, playing.positionAt(-100))
    }
}
