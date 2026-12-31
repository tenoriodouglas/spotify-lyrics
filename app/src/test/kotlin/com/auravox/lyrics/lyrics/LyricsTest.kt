package com.auravox.lyrics.lyrics

import com.auravox.lyrics.TestData
import org.junit.Assert.assertEquals
import org.junit.Test

class LyricsTest {
    @Test
    fun findsTheLineBeingSung() {
        val expected = mapOf(0L to -1, 9_999L to -1, 10_000L to 0, 19_999L to 0, 20_000L to 1, 99_000L to 3)
        assertEquals(expected, expected.mapValues { TestData.synced.indexAt(it.key) })
    }

    @Test
    fun lastOfSimultaneousLinesWins() {
        val lyrics = Lyrics.Synced(listOf(SyncedLine(0, "a"), SyncedLine(5, "b"), SyncedLine(5, "c"), SyncedLine(9, "d")))
        assertEquals(2, lyrics.indexAt(5))
        assertEquals(2, lyrics.indexAt(6))
    }
}
