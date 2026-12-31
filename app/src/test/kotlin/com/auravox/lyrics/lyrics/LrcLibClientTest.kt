package com.auravox.lyrics.lyrics

import com.auravox.lyrics.TestData
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcLibClientTest {
    private val requests = mutableListOf<String>()

    private fun client(get: HttpResponse, search: HttpResponse = HttpResponse(200, "[]")) = LrcLibClient { url ->
        requests += url
        if ("/get?" in url) get else search
    }

    private val missing = HttpResponse(404, """{"statusCode":404}""")

    private fun synced(text: String, duration: Double = 100.0) =
        """{"duration":$duration,"syncedLyrics":"[00:01.00] $text","plainLyrics":"$text"}"""

    @Test
    fun exactSyncedMatchNeedsOneRequest() = runTest {
        val lyrics = client(HttpResponse(200, synced("hi"))).find(TestData.track.copy(title = "Pão & Vinho"))
        assertEquals(Lyrics.Synced(listOf(SyncedLine(1_000, "hi"))), lyrics)
        assertTrue(requests.single().endsWith("track_name=P%C3%A3o+%26+Vinho&artist_name=Some+artist&album_name=Some+album&duration=100"))
    }

    @Test
    fun searchUsesTheCleanTitleAndTheClosestRecording() = runTest {
        val results = "[${synced("other version", 180.0)},${synced("near", 102.0)},${synced("closest", 100.5)}]"
        val lyrics = client(missing, HttpResponse(200, results)).find(TestData.track.copy(title = "Song - Remastered 2011"))
        assertEquals("closest", (lyrics as Lyrics.Synced).lines.single().text)
        assertTrue("track_name=Song&" in requests.last())
    }

    @Test
    fun plainMatchIsKeptWhenNothingIsSynced() = runTest {
        val plain = HttpResponse(200, """{"duration":100,"plainLyrics":"a\nb\n","syncedLyrics":null}""")
        assertEquals(Lyrics.Plain(listOf("a", "b")), client(plain).find(TestData.track))
    }

    @Test
    fun instrumentalAndMissingSongs() = runTest {
        assertEquals(Lyrics.Instrumental, client(HttpResponse(200, """{"duration":100,"instrumental":true}""")).find(TestData.track))
        assertNull(client(missing).find(TestData.track))
    }

    @Test
    fun serverErrorsAndGarbageAreRetryable() {
        assertThrows(IOException::class.java) { runTest { client(HttpResponse(503, "")).find(TestData.track) } }
        assertThrows(IOException::class.java) { runTest { client(HttpResponse(200, "<html>")).find(TestData.track) } }
    }

    @Test
    fun editionNotesAreRemovedFromTitles() {
        assertEquals("Song", TrackTitle.clean("Song (feat. Someone) - Live at Somewhere"))
        assertEquals("Song", TrackTitle.clean("Song [2009 Remaster]"))
        assertEquals("Song - Part Two", TrackTitle.clean("Song - Part Two"))
        assertEquals("(Live)", TrackTitle.clean("(Live)"))
    }
}
