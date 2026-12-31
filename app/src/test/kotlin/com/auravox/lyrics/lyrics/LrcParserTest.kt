package com.auravox.lyrics.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LrcParserTest {
    private fun parse(text: String) = LrcParser.parse(text)?.lines?.map { it.startMs to it.text }

    @Test
    fun readsTimesOfAnyPrecision() {
        assertEquals(
            listOf(1_000L to "a", 62_500L to "b", 63_250L to "c", 64_123L to "d"),
            parse("[00:01] a\n[01:02.5] b\r\n[01:03.25] c\n[01:04.123]d")
        )
    }

    @Test
    fun repeatedTimestampsAreExpandedInOrder() {
        assertEquals(
            listOf(1_000L to "chorus", 5_000L to "verse", 9_000L to "chorus"),
            parse("[00:01.00][00:09.00] chorus\n[00:05.00] verse")
        )
    }

    @Test
    fun positiveOffsetShowsLinesSooner() {
        assertEquals(listOf(0L to "a", 4_500L to "b"), parse("[offset:+500]\n[00:00.10] a\n[00:05.00] b"))
    }

    @Test
    fun tagsAndWordTimesAreDropped() {
        assertEquals(listOf(2_000L to "two words"), parse("[ar:Someone]\n[00:02.00] <00:02.00> two <00:02.50>words"))
    }

    @Test
    fun blankLinesAreKeptAsPauses() {
        assertEquals(listOf(1_000L to "a", 2_000L to ""), parse("[00:01.00] a\n[00:02.00]"))
    }

    @Test
    fun textWithoutTimesIsNotSynced() {
        assertNull(LrcParser.parse("just text\n[chorus] more"))
        assertNull(LrcParser.parse("[00:01.00]\n[00:02.00]"))
        assertNull(LrcParser.parse(""))
    }
}
