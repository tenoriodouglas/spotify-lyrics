package com.auravox.lyrics.spotify

import android.app.Activity
import android.content.Intent
import com.auravox.lyrics.BuildConfig
import com.spotify.sdk.android.auth.AuthorizationClient
import com.spotify.sdk.android.auth.AuthorizationRequest
import com.spotify.sdk.android.auth.AuthorizationResponse

/**
 * One-time consent for App Remote, through the Spotify app (or the browser if it is missing).
 * App Remote's own consent screen is started from Spotify's background service and Android
 * may block it, leaving the connection hanging; granting the scope here first avoids that.
 */
object SpotifyAuth {
    private const val SCOPE_APP_REMOTE = "app-remote-control"

    fun intent(activity: Activity): Intent {
        val request = AuthorizationRequest.Builder(
            BuildConfig.SPOTIFY_CLIENT_ID,
            AuthorizationResponse.Type.TOKEN,
            BuildConfig.SPOTIFY_REDIRECT_URI
        ).setScopes(arrayOf(SCOPE_APP_REMOTE)).build()
        return AuthorizationClient.createLoginActivityIntent(activity, request)
    }

    /** Null when the user granted access, otherwise Spotify's error text (empty if cancelled). */
    fun error(resultCode: Int, data: Intent?): String? {
        val response = AuthorizationClient.getResponse(resultCode, data)
        return when (response.type) {
            AuthorizationResponse.Type.TOKEN, AuthorizationResponse.Type.CODE -> null
            else -> response.error.orEmpty()
        }
    }
}
