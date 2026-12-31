package com.auravox.lyrics.lyrics

import com.auravox.lyrics.spotify.SpotifyTrack
import java.io.IOException
import java.net.URLEncoder
import kotlin.math.abs
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Where lyrics come from. Null means the song has none; network trouble throws IOException. */
fun interface LyricsSource {
    suspend fun find(track: SpotifyTrack): Lyrics?
}

/** lrclib.net: free community database of synced lyrics, no key needed. */
class LrcLibClient(private val http: HttpClient) : LyricsSource {
    /** Exact match first; if it is missing or not synced, a search may still find a timed version. */
    override suspend fun find(track: SpotifyTrack): Lyrics? {
        val exact = exact(track)?.toLyrics()
        if (exact != null && exact !is Lyrics.Plain) return exact
        val found = search(track)
        return if (found is Lyrics.Synced) found else exact ?: found
    }

    private suspend fun exact(track: SpotifyTrack): LrcLibRecord? {
        val body = request(
            "get",
            "track_name" to track.title,
            "artist_name" to track.artist,
            "album_name" to track.album,
            "duration" to (track.durationMs / 1000).toString()
        ) ?: return null
        return decode(body)
    }

    private suspend fun search(track: SpotifyTrack): Lyrics? {
        val body = request("search", "track_name" to TrackTitle.clean(track.title), "artist_name" to track.artist) ?: return null
        return decode<List<LrcLibRecord>>(body)
            // Another duration is another recording, so its timing would not fit.
            .filter { abs(it.duration * 1000 - track.durationMs) <= DURATION_TOLERANCE_MS }
            .sortedBy { abs(it.duration * 1000 - track.durationMs) }
            .mapNotNull { it.toLyrics() }
            .let { matches -> matches.firstOrNull { it is Lyrics.Synced } ?: matches.firstOrNull() }
    }

    /** Null on 404. */
    private suspend fun request(path: String, vararg params: Pair<String, String>): String? {
        val query = params.joinToString("&") { (key, value) -> "$key=${URLEncoder.encode(value, "UTF-8")}" }
        val response = http.get("$BASE_URL/$path?$query")
        return when (response.code) {
            200 -> response.body
            404 -> null
            else -> throw IOException("lrclib answered ${response.code}")
        }
    }

    private inline fun <reified T> decode(body: String): T = try {
        json.decodeFromString<T>(body)
    } catch (e: SerializationException) {
        throw IOException("unexpected lrclib response", e)
    }

    private companion object {
        const val BASE_URL = "https://lrclib.net/api"
        const val DURATION_TOLERANCE_MS = 3_000.0
        val json = Json { ignoreUnknownKeys = true }
    }
}

@Serializable
internal data class LrcLibRecord(
    val duration: Double = 0.0,
    val instrumental: Boolean = false,
    val plainLyrics: String? = null,
    val syncedLyrics: String? = null
) {
    fun toLyrics(): Lyrics? {
        if (instrumental) return Lyrics.Instrumental
        syncedLyrics?.let(LrcParser::parse)?.let { return it }
        return plainLyrics?.takeIf { it.isNotBlank() }?.let { Lyrics.Plain(it.trim().lines().map(String::trim)) }
    }
}

/** Spotify titles carry edition notes that lyrics databases usually omit. */
internal object TrackTitle {
    private const val EDITION = "remaster|version|edit|mono|stereo|mix|live|ao vivo|acoustic|ac[uú]stico|bonus|deluxe|from|feat|ft\\.|with"
    private val DASH_NOTE = Regex("""\s+-\s+[^-]*\b(?:$EDITION).*$""", RegexOption.IGNORE_CASE)
    private val BRACKET_NOTE = Regex("""\s*[(\[][^)\]]*\b(?:$EDITION)[^)\]]*[)\]]""", RegexOption.IGNORE_CASE)

    fun clean(title: String): String = title.replace(BRACKET_NOTE, "").replace(DASH_NOTE, "").trim().ifEmpty { title }
}
