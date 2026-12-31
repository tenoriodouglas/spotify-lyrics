package com.auravox.lyrics.session

import com.auravox.lyrics.lyrics.Lyrics
import com.auravox.lyrics.spotify.SpotifyConnection
import com.auravox.lyrics.spotify.SpotifyError
import com.auravox.lyrics.spotify.SpotifyPlayback
import com.auravox.lyrics.spotify.SpotifyTrack

/** Outcome of looking up the lyrics of the current song. */
sealed interface LyricsStatus {
    data object Loading : LyricsStatus

    data class Ready(val lyrics: Lyrics) : LyricsStatus

    data object NotFound : LyricsStatus

    /** No network; retried automatically. */
    data object Offline : LyricsStatus
}

/** What a screen shows at one instant, on the phone or in the car. */
sealed interface LyricsFrame {
    data object Connecting : LyricsFrame

    data class Problem(val error: SpotifyError, val detail: String? = null) : LyricsFrame

    data object NothingPlaying : LyricsFrame

    /** A song without lines to show, and why. */
    data class Notice(val track: SpotifyTrack, val reason: Reason) : LyricsFrame {
        enum class Reason { LOADING, NOT_FOUND, OFFLINE, INSTRUMENTAL, NOT_A_SONG }
    }

    /** [focus] is the line to keep in view (-1 before the first); [synced] tells whether it is really being sung. */
    data class Lines(val track: SpotifyTrack, val lines: List<String>, val focus: Int, val synced: Boolean) : LyricsFrame
}

/** A frame and how long it stays valid while the song plays; null when only a new state can change it. */
data class TimedFrame(val frame: LyricsFrame, val nextInMs: Long?)

/** Pure mapping from state and time to what is on screen. */
object LyricsFrames {
    fun at(connection: SpotifyConnection, playback: SpotifyPlayback, status: LyricsStatus, offsetMs: Long, nowMs: Long): TimedFrame {
        val still = when (connection) {
            SpotifyConnection.Connected -> null
            is SpotifyConnection.Failed -> LyricsFrame.Problem(connection.error, connection.detail)
            SpotifyConnection.Connecting, SpotifyConnection.Disconnected -> LyricsFrame.Connecting
        }
        if (still != null) return TimedFrame(still, null)
        val track = playback.track ?: return TimedFrame(LyricsFrame.NothingPlaying, null)
        if (!track.isSong) return notice(track, LyricsFrame.Notice.Reason.NOT_A_SONG)
        return when (status) {
            LyricsStatus.Loading -> notice(track, LyricsFrame.Notice.Reason.LOADING)

            LyricsStatus.NotFound -> notice(track, LyricsFrame.Notice.Reason.NOT_FOUND)

            LyricsStatus.Offline -> notice(track, LyricsFrame.Notice.Reason.OFFLINE)

            is LyricsStatus.Ready -> when (val lyrics = status.lyrics) {
                Lyrics.Instrumental -> notice(track, LyricsFrame.Notice.Reason.INSTRUMENTAL)
                is Lyrics.Synced -> synced(track, lyrics, playback, offsetMs, nowMs)
                is Lyrics.Plain -> plain(track, lyrics, playback, nowMs)
            }
        }
    }

    private fun notice(track: SpotifyTrack, reason: LyricsFrame.Notice.Reason) = TimedFrame(LyricsFrame.Notice(track, reason), null)

    private fun synced(track: SpotifyTrack, lyrics: Lyrics.Synced, playback: SpotifyPlayback, offsetMs: Long, nowMs: Long): TimedFrame {
        val position = playback.positionAt(nowMs) + offsetMs
        val index = lyrics.indexAt(position)
        val next = lyrics.lines.getOrNull(index + 1)?.startMs
        return TimedFrame(
            LyricsFrame.Lines(track, lyrics.lines.map { it.text }, index, synced = true),
            next?.let { playback.delayFor(it - position) }
        )
    }

    /** Without timing, the text follows the progress of the song. */
    private fun plain(track: SpotifyTrack, lyrics: Lyrics.Plain, playback: SpotifyPlayback, nowMs: Long): TimedFrame {
        val position = playback.positionAt(nowMs)
        val count = lyrics.lines.size
        val duration = track.durationMs.coerceAtLeast(1L)
        val index = (position * count / duration).toInt().coerceIn(0, count - 1)
        val next = if (index < count - 1) ceilDiv((index + 1) * duration, count.toLong()) else null
        return TimedFrame(LyricsFrame.Lines(track, lyrics.lines, index, synced = false), next?.let { playback.delayFor(it - position) })
    }

    private fun SpotifyPlayback.delayFor(songMs: Long): Long? =
        if (paused) null else kotlin.math.ceil(songMs / speed.toDouble()).toLong().coerceAtLeast(MIN_DELAY_MS)

    private fun ceilDiv(a: Long, b: Long) = (a + b - 1) / b

    private const val MIN_DELAY_MS = 20L
}
