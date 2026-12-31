package com.auravox.lyrics

import com.auravox.lyrics.lyrics.Lyrics
import com.auravox.lyrics.lyrics.SyncedLine
import com.auravox.lyrics.spotify.SpotifyPlayback
import com.auravox.lyrics.spotify.SpotifyTrack

/** Shared fixtures; the lines are placeholders, not real lyrics. */
object TestData {
    val track = SpotifyTrack("spotify:track:one", "First song", "Some artist", "Some album", durationMs = 100_000)
    val otherTrack = track.copy(uri = "spotify:track:two", title = "Second song")
    val synced = Lyrics.Synced(
        listOf(SyncedLine(10_000, "line one"), SyncedLine(20_000, "line two"), SyncedLine(30_000, ""), SyncedLine(40_000, "line four"))
    )

    fun playing(track: SpotifyTrack = this.track, positionMs: Long = 0, atMs: Long = 0) =
        SpotifyPlayback(track, paused = false, positionMs = positionMs, reportedAtMs = atMs)
}
