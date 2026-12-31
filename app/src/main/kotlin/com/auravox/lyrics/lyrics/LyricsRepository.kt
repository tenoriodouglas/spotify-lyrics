package com.auravox.lyrics.lyrics

import com.auravox.lyrics.spotify.SpotifyTrack

/** Cached lyrics first, then the network. */
class LyricsRepository(private val source: LyricsSource, private val cache: LyricsCache) : LyricsSource {
    override suspend fun find(track: SpotifyTrack): Lyrics? {
        cache.get(track.uri)?.let { return it }
        // Untimed lyrics are not cached: a synced version may be published later.
        return source.find(track)?.also { if (it !is Lyrics.Plain) cache.put(track.uri, it) }
    }
}
