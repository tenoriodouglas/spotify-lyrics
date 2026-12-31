package com.auravox.lyrics.lyrics

import com.auravox.lyrics.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible

data class HttpResponse(val code: Int, val body: String)

/** Minimal HTTP seam so the lyrics client is testable offline. Throws IOException on network failure. */
fun interface HttpClient {
    suspend fun get(url: String): HttpResponse
}

class UrlHttpClient : HttpClient {
    override suspend fun get(url: String): HttpResponse = runInterruptible(Dispatchers.IO) {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.setRequestProperty("User-Agent", USER_AGENT)
            connection.setRequestProperty("Accept", "application/json")
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            HttpResponse(code, stream?.use { it.readBytes().decodeToString() }.orEmpty())
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 15_000
        const val USER_AGENT = "android-lyrics-client/${BuildConfig.VERSION_NAME}"
    }
}
