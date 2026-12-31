package com.auravox.lyrics.spotify

import com.auravox.lyrics.TestData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackSyncTest {
    private val shown = TestData.playing(positionMs = 10_000, atMs = 0)
    private val sync = PlaybackSync().apply { onReported(shown) }

    private fun polled(positionMs: Long, atMs: Long = 5_000) = TestData.playing(positionMs = positionMs, atMs = atMs)

    @Test
    fun smallDifferencesAreIgnored() {
        assertNull(sync.correction(shown, polled(15_000 + PlaybackSync.TOLERANCE_MS), 5_000))
        assertNull(sync.correction(shown, polled(15_001 - PlaybackSync.TOLERANCE_MS), 5_000))
    }

    @Test
    fun driftIsCorrected() {
        val late = polled(14_200)
        assertEquals(late, sync.correction(shown, late, 5_000))
    }

    @Test
    fun missedPauseAndSongChangeAreAdopted() {
        val paused = polled(15_000).copy(paused = true)
        assertEquals(paused, sync.correction(shown, paused, 5_000))
        val other = TestData.playing(TestData.otherTrack, positionMs = 15_000, atMs = 5_000)
        assertEquals(other, sync.correction(shown, other, 5_000))
    }

    @Test
    fun oldSnapshotsNeverPullTheLyricsBack() {
        repeat(3) { assertNull(sync.correction(shown, polled(10_000), 5_000)) }
    }
}
