package com.auravox.lyrics.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdateManifestTest {
    private val url = "https://github.com/tenoriodouglas/spotify-lyrics/releases/download/apk-latest/spotify-lyrics-latest-debug.apk"

    @Test
    fun newerBuildIsOffered() {
        val m = parseNewerManifest("""{"versionCode":12,"versionName":"0.1.0","apkUrl":"$url","notes":"x","extra":true}""", 11)
        assertEquals(12, m?.versionCode)
        assertEquals("x", m?.notes)
    }

    @Test
    fun sameOrOlderBuildIsIgnored() {
        assertNull(parseNewerManifest("""{"versionCode":11,"apkUrl":"$url"}""", 11))
        assertNull(parseNewerManifest("""{"versionCode":3,"apkUrl":"$url"}""", 11))
    }

    @Test
    fun insecureOrMalformedManifestIsIgnored() {
        assertNull(parseNewerManifest("""{"versionCode":99,"apkUrl":"http://example.com/a.apk"}""", 1))
        assertNull(parseNewerManifest("""{"versionName":"1"}""", 1))
        assertNull(parseNewerManifest("<html>", 1))
    }
}
