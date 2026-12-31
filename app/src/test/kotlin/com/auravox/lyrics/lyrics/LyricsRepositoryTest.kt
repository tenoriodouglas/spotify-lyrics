package com.auravox.lyrics.lyrics

import com.auravox.lyrics.TestData
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LyricsRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private var calls = 0

    private fun repository(answer: Lyrics?) = LyricsRepository(
        {
            calls++
            answer
        },
        LyricsCache(folder.root)
    )

    @Test
    fun syncedLyricsAreFetchedOnce() = runTest {
        repeat(2) { assertEquals(TestData.synced, repository(TestData.synced).find(TestData.track)) }
        assertEquals(1, calls)
    }

    @Test
    fun plainAndMissingLyricsAreAskedAgain() = runTest {
        val plain = Lyrics.Plain(listOf("a"))
        repeat(2) { assertEquals(plain, repository(plain).find(TestData.track)) }
        repeat(2) { assertNull(repository(null).find(TestData.track)) }
        assertEquals(4, calls)
    }

    @Test
    fun damagedEntriesAreIgnored() = runTest {
        folder.newFile("spotify_track_one.json").writeText("{broken")
        assertEquals(TestData.synced, repository(TestData.synced).find(TestData.track))
    }

    @Test
    fun oldestEntriesAreDropped() = runTest {
        val cache = LyricsCache(folder.root, maxEntries = 2)
        listOf("a", "b", "c").forEachIndexed { index, id ->
            cache.put(id, Lyrics.Instrumental)
            folder.root.resolve("$id.json").setLastModified(1_000_000L * (index + 1))
        }
        cache.put("d", Lyrics.Instrumental)
        assertNull(cache.get("a"))
        assertEquals(Lyrics.Instrumental, cache.get("d"))
    }
}
