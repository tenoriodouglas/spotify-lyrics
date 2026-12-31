package com.auravox.lyrics.session

import android.os.SystemClock
import com.auravox.lyrics.lyrics.LyricsSource
import com.auravox.lyrics.spotify.SpotifyConnection
import com.auravox.lyrics.spotify.SpotifyPlayback
import com.auravox.lyrics.spotify.SpotifyTrack
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest

/**
 * Turns what Spotify is playing into the frame to show, shared by every screen. Work happens only
 * while someone collects, and it wakes up exactly when the next line starts instead of polling.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LyricsController(
    private val connection: Flow<SpotifyConnection>,
    private val playback: Flow<SpotifyPlayback>,
    syncOffsetMs: Flow<Long>,
    carOffsetMs: Flow<Long>,
    private val lyrics: LyricsSource,
    private val scope: CoroutineScope,
    private val clock: () -> Long = SystemClock::elapsedRealtime
) {
    /** The lookup is tagged with its track, so a new song never shows the previous lyrics. */
    private val status: SharedFlow<Pair<SpotifyTrack?, LyricsStatus>> = playback
        .map { it.track }
        .distinctUntilChanged()
        .transformLatest { track ->
            emit(track to LyricsStatus.Loading)
            if (track != null && track.isSong) lookup(track).collect { emit(track to it) }
        }
        .shareIn(scope, SharingStarted.WhileSubscribed(LINGER_MS, replayExpirationMillis = 0), replay = 1)

    /** For the phone. */
    val frames: StateFlow<LyricsFrame> = framesAt(syncOffsetMs)

    /** For the car: same song and lookup, with its own extra advance. */
    val carFrames: StateFlow<LyricsFrame> = framesAt(syncOffsetMs.combine(carOffsetMs, Long::plus))

    private fun framesAt(offsetMs: Flow<Long>): StateFlow<LyricsFrame> = combine(connection, playback, offsetMs, status) {
            link,
            player,
            offset,
            (track, found)
        ->
        Inputs(link, player, offset, if (track == player.track) found else LyricsStatus.Loading)
    }.transformLatest { inputs ->
        while (true) {
            val timed = LyricsFrames.at(inputs.connection, inputs.playback, inputs.status, inputs.offsetMs, clock())
            emit(timed.frame)
            delay(timed.nextInMs ?: break)
        }
    }.stateIn(scope, SharingStarted.WhileSubscribed(LINGER_MS, replayExpirationMillis = 0), LyricsFrame.Connecting)

    /** Coverage drops on the road, so network failures keep retrying while the song plays. */
    private fun lookup(track: SpotifyTrack): Flow<LyricsStatus> = flow {
        var retryMs = RETRY_MIN_MS
        while (true) {
            val result = try {
                lyrics.find(track)?.let(LyricsStatus::Ready) ?: LyricsStatus.NotFound
            } catch (_: IOException) {
                LyricsStatus.Offline
            }
            emit(result)
            if (result != LyricsStatus.Offline) return@flow
            delay(retryMs)
            retryMs = (retryMs * 2).coerceAtMost(RETRY_MAX_MS)
        }
    }

    private data class Inputs(
        val connection: SpotifyConnection,
        val playback: SpotifyPlayback,
        val offsetMs: Long,
        val status: LyricsStatus
    )

    private companion object {
        // Survives a rotation or a quick switch between phone and car.
        const val LINGER_MS = 5_000L
        const val RETRY_MIN_MS = 4_000L
        const val RETRY_MAX_MS = 30_000L
    }
}
