package com.auravox.lyrics.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class LyricsThemeTest {
    @Test
    fun nextVisitsEveryThemeAndReturns() {
        val visited = generateSequence(LyricsTheme.DEFAULT) { it.next() }.take(LyricsTheme.entries.size + 1).toList()
        assertEquals(LyricsTheme.entries.toSet(), visited.toSet())
        assertEquals(LyricsTheme.DEFAULT, visited.last())
    }

    @Test
    fun unknownNamesFallBackToTheDefault() {
        assertEquals(LyricsTheme.DISCO, LyricsTheme.byName("DISCO"))
        assertEquals(LyricsTheme.DEFAULT, LyricsTheme.byName("REMOVED"))
        assertEquals(LyricsTheme.DEFAULT, LyricsTheme.byName(null))
    }
}
