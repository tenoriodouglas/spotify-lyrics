package com.auravox.lyrics.session

import androidx.annotation.StringRes
import com.auravox.lyrics.R
import com.auravox.lyrics.spotify.SpotifyError
import com.auravox.lyrics.spotify.SpotifyTrack

val LyricsFrame.track: SpotifyTrack?
    get() = when (this) {
        is LyricsFrame.Lines -> track
        is LyricsFrame.Notice -> track
        else -> null
    }

/** Text shown in place of the lyrics; null when there are lines. */
@get:StringRes
val LyricsFrame.message: Int?
    get() = when (this) {
        LyricsFrame.Connecting -> R.string.spotify_connecting

        LyricsFrame.NothingPlaying -> R.string.nothing_playing

        is LyricsFrame.Problem -> error.message

        is LyricsFrame.Notice -> when (reason) {
            LyricsFrame.Notice.Reason.LOADING -> R.string.lyrics_loading
            LyricsFrame.Notice.Reason.NOT_FOUND -> R.string.lyrics_not_found
            LyricsFrame.Notice.Reason.OFFLINE -> R.string.lyrics_offline
            LyricsFrame.Notice.Reason.INSTRUMENTAL -> R.string.lyrics_instrumental
            LyricsFrame.Notice.Reason.NOT_A_SONG -> R.string.lyrics_not_a_song
        }

        is LyricsFrame.Lines -> null
    }

@get:StringRes
private val SpotifyError.message: Int
    get() = when (this) {
        SpotifyError.NOT_INSTALLED -> R.string.spotify_not_installed
        SpotifyError.NOT_LOGGED_IN -> R.string.spotify_not_logged_in
        SpotifyError.NOT_AUTHORIZED -> R.string.spotify_not_authorized
        SpotifyError.OFFLINE -> R.string.spotify_offline
        SpotifyError.OUTDATED -> R.string.spotify_outdated
        SpotifyError.NO_RESPONSE -> R.string.spotify_no_response
        SpotifyError.FAILED -> R.string.spotify_failed
    }
