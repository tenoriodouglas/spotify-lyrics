package com.auravox.lyrics.lyrics

import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** One JSON file per song, so lyrics already seen work without signal on the road. */
class LyricsCache(private val directory: File, private val maxEntries: Int = 500) {
    suspend fun get(trackUri: String): Lyrics? = withContext(Dispatchers.IO) {
        val file = fileOf(trackUri)
        if (!file.exists()) return@withContext null
        runCatching { Json.decodeFromString<Lyrics>(file.readText()) }
            .onSuccess { file.setLastModified(System.currentTimeMillis()) }
            .onFailure { file.delete() }
            .getOrNull()
    }

    /** Best effort: a full disk must not stop the lyrics from showing. */
    suspend fun put(trackUri: String, lyrics: Lyrics) = withContext(Dispatchers.IO) {
        try {
            directory.mkdirs()
            // Written aside and renamed, so an interrupted write never leaves a broken entry.
            val temp = File(directory, "${fileOf(trackUri).name}.tmp")
            temp.writeText(Json.encodeToString(Lyrics.serializer(), lyrics))
            temp.renameTo(fileOf(trackUri))
            trim()
        } catch (_: IOException) {
        }
    }

    private fun trim() {
        val files = directory.listFiles().orEmpty()
        if (files.size > maxEntries) files.sortedBy { it.lastModified() }.take(files.size - maxEntries).forEach { it.delete() }
    }

    private fun fileOf(trackUri: String) = File(directory, trackUri.replace(UNSAFE, "_") + ".json")

    private companion object {
        val UNSAFE = Regex("[^A-Za-z0-9]")
    }
}
