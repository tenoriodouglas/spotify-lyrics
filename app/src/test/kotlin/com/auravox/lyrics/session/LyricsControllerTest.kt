package com.auravox.lyrics.session

import com.auravox.lyrics.TestData
import com.auravox.lyrics.lyrics.Lyrics
import com.auravox.lyrics.lyrics.LyricsSource
import com.auravox.lyrics.spotify.SpotifyConnection
import com.auravox.lyrics.spotify.SpotifyPlayback
import com.auravox.lyrics.spotify.SpotifyTrack
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LyricsControllerTest {
    private val playback = MutableStateFlow(SpotifyPlayback.NONE)

    private fun TestScope.start(source: LyricsSource): LyricsController {
        val connected = MutableStateFlow<SpotifyConnection>(SpotifyConnection.Connected)
        val controller =
            LyricsController(connected, playback, MutableStateFlow(0L), MutableStateFlow(500L), source, backgroundScope) { currentTime }
        backgroundScope.launch { controller.frames.collect {} }
        backgroundScope.launch { controller.carFrames.collect {} }
        runCurrent()
        return controller
    }

    private val LyricsController.focus get() = (frames.value as LyricsFrame.Lines).focus

    private fun LyricsController.reason() = (frames.value as LyricsFrame.Notice).reason

    @Test
    fun linesAdvanceWithTheSong() = runTest {
        playback.value = TestData.playing()
        val controller = start { TestData.synced }
        assertEquals(-1, controller.focus)
        advanceTimeBy(10_001)
        assertEquals(0, controller.focus)
        advanceTimeBy(10_000)
        assertEquals(1, controller.focus)
    }

    @Test
    fun carIsAheadOfThePhoneAndSharesTheLookup() = runTest {
        var lookups = 0
        playback.value = TestData.playing()
        val controller = start {
            lookups++
            TestData.synced
        }
        advanceTimeBy(9_600)
        assertEquals(-1, controller.focus)
        assertEquals(0, (controller.carFrames.value as LyricsFrame.Lines).focus)
        assertEquals(1, lookups)
    }

    @Test
    fun seekingJumpsToTheRightLine() = runTest {
        playback.value = TestData.playing()
        val controller = start { TestData.synced }
        playback.value = TestData.playing(positionMs = 41_000, atMs = currentTime)
        runCurrent()
        assertEquals(3, controller.focus)
    }

    @Test
    fun newSongNeverShowsThePreviousLyrics() = runTest {
        val pending = CompletableDeferred<Lyrics>()
        playback.value = TestData.playing()
        val controller = start { track: SpotifyTrack -> if (track == TestData.track) TestData.synced else pending.await() }
        playback.value = TestData.playing(TestData.otherTrack)
        runCurrent()
        assertEquals(LyricsFrame.Notice(TestData.otherTrack, LyricsFrame.Notice.Reason.LOADING), controller.frames.value)
        pending.complete(Lyrics.Instrumental)
        runCurrent()
        assertEquals(LyricsFrame.Notice.Reason.INSTRUMENTAL, controller.reason())
    }

    @Test
    fun networkFailureIsRetried() = runTest {
        var failures = 2
        playback.value = TestData.playing()
        val controller = start { if (failures-- > 0) throw IOException("no signal") else TestData.synced }
        assertEquals(LyricsFrame.Notice.Reason.OFFLINE, controller.reason())
        advanceTimeBy(12_001)
        assertEquals(0, controller.focus)
    }
}
