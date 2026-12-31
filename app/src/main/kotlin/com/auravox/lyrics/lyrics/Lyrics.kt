package com.auravox.lyrics.lyrics

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Lyrics of one song; serializable so they can be cached as they are. */
@Serializable
sealed interface Lyrics {
    /** Lines with start times, in ascending order. */
    @Serializable
    @SerialName("synced")
    data class Synced(val lines: List<SyncedLine>) : Lyrics {
        /** Index of the line being sung at [positionMs], or -1 before the first one. */
        fun indexAt(positionMs: Long): Int {
            val found = lines.binarySearchBy(positionMs) { it.startMs }
            if (found < 0) return -found - 2
            // Lines may share a timestamp; the last of them wins.
            var index = found
            while (index < lines.lastIndex && lines[index + 1].startMs == positionMs) index++
            return index
        }
    }

    @Serializable
    @SerialName("plain")
    data class Plain(val lines: List<String>) : Lyrics

    @Serializable
    @SerialName("instrumental")
    data object Instrumental : Lyrics
}

@Serializable
data class SyncedLine(val startMs: Long, val text: String)
