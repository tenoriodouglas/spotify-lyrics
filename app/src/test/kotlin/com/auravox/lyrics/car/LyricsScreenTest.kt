package com.auravox.lyrics.car

import android.content.Intent
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.car.app.testing.SessionController
import androidx.car.app.testing.TestCarContext
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import com.auravox.lyrics.LyricsApplication
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LyricsScreenTest {
    @Test
    fun disconnectedScreenOffersRetryAndThemes() {
        val app = ApplicationProvider.getApplicationContext<LyricsApplication>()
        val session = LyricsSession(app.container)
        val controller = SessionController(session, TestCarContext.createCarContext(app), Intent())
        controller.moveToState(Lifecycle.State.RESUMED)
        val template: Template = session.onCreateScreen(Intent()).onGetTemplate()
        assertEquals(2, (template as NavigationTemplate).actionStrip?.actions?.size)
        controller.moveToState(Lifecycle.State.DESTROYED)
    }
}
