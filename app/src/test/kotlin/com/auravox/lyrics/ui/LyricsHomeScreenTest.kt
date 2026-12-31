package com.auravox.lyrics.ui

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.auravox.lyrics.TestData
import com.auravox.lyrics.session.LyricsFrame
import com.auravox.lyrics.spotify.SpotifyError
import com.auravox.lyrics.theme.LyricsTheme
import com.auravox.lyrics.ui.theme.AuravoxLyricsTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LyricsHomeScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var authorizations = 0
    private var theme by mutableStateOf(LyricsTheme.DEFAULT)

    private fun show(frame: LyricsFrame) = compose.setContent {
        AuravoxLyricsTheme(theme) {
            LyricsHomeScreen(
                theme,
                frame,
                300,
                onTheme = { theme = it },
                onSyncOffset = {},
                onConnect = {},
                onAuthorize = { authorizations++ }
            )
        }
    }

    private fun save(name: String) {
        val folder = File("build/phone-previews").apply { mkdirs() }
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(folder, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun showsTheSongAndItsLines() {
        show(LyricsFrame.Lines(TestData.track, List(12) { "Placeholder line ${it + 1}" }, focus = 3, synced = true))
        compose.onNodeWithText("First song").assertExists()
        compose.onNodeWithText("Placeholder line 4").assertExists()
        save("lines")
    }

    @Test
    fun missingConsentOffersAuthorization() {
        show(LyricsFrame.Problem(SpotifyError.NOT_AUTHORIZED, "UserNotAuthorizedException: example"))
        compose.onNodeWithText("Autorizar").performClick()
        assertEquals(1, authorizations)
        compose.onNodeWithText("UserNotAuthorizedException: example", substring = true).assertExists()
        save("authorize")
    }

    @Test
    fun themesAreSelectable() {
        show(LyricsFrame.Lines(TestData.track, List(12) { "Placeholder line ${it + 1}" }, focus = 3, synced = true))
        compose.onNodeWithText("Discoteca").performClick()
        assertEquals(LyricsTheme.DISCO, theme)
        for (option in LyricsTheme.entries) {
            theme = option
            compose.waitForIdle()
            save("theme-${option.name.lowercase()}")
        }
    }
}
