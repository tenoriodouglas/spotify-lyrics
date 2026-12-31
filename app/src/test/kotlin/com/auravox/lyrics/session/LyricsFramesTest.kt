package com.auravox.lyrics.session

import com.auravox.lyrics.TestData
import com.auravox.lyrics.lyrics.Lyrics
import com.auravox.lyrics.spotify.SpotifyConnection
import com.auravox.lyrics.spotify.SpotifyError
import com.auravox.lyrics.spotify.SpotifyPlayback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LyricsFramesTest {
    private fun at(
        playback: SpotifyPlayback,
        lyrics: Lyrics = TestData.synced,
        offsetMs: Long = 0,
        nowMs: Long = 0,
        connection: SpotifyConnection = SpotifyConnection.Connected
    ) = LyricsFrames.at(connection, playback, LyricsStatus.Ready(lyrics), offsetMs, nowMs)

    private val TimedFrame.focus get() = (frame as LyricsFrame.Lines).focus

    @Test
    fun wakesUpWhenTheNextLineStarts() {
        val first = at(TestData.playing(positionMs = 12_000), nowMs = 3_000)
        assertEquals(0, first.focus)
        assertEquals(5_000L, first.nextInMs)
        assertNull(at(TestData.playing(positionMs = 50_000)).nextInMs)
    }

    @Test
    fun offsetAdvancesOrDelaysTheLines() {
        assertEquals(1, at(TestData.playing(positionMs = 19_000), offsetMs = 1_000).focus)
        assertEquals(-1, at(TestData.playing(positionMs = 10_500), offsetMs = -1_000).focus)
    }

    @Test
    fun pausedSongStaysStill() {
        val paused = at(TestData.playing(positionMs = 20_000).copy(paused = true), nowMs = 60_000)
        assertEquals(1, paused.focus)
        assertNull(paused.nextInMs)
    }

    @Test
    fun plainLyricsFollowTheProgress() {
        val lyrics = Lyrics.Plain(List(10) { "line $it" })
        val half = at(TestData.playing(positionMs = 50_000), lyrics)
        assertEquals(5, half.focus)
        assertEquals(10_000L, half.nextInMs)
        assertEquals(9, at(TestData.playing(positionMs = 100_000), lyrics).focus)
    }

    @Test
    fun situationsWithoutLines() {
        val failed = SpotifyConnection.Failed(SpotifyError.NOT_AUTHORIZED)
        assertEquals(LyricsFrame.Problem(SpotifyError.NOT_AUTHORIZED), at(SpotifyPlayback.NONE, connection = failed).frame)
        assertEquals(LyricsFrame.NothingPlaying, at(SpotifyPlayback.NONE).frame)
        val podcast = TestData.track.copy(uri = "spotify:episode:x")
        assertEquals(LyricsFrame.Notice(podcast, LyricsFrame.Notice.Reason.NOT_A_SONG), at(TestData.playing(podcast)).frame)
    }
}
