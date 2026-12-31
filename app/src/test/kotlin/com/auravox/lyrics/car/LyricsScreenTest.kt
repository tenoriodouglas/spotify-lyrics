package com.auravox.lyrics.car

import android.content.Intent
import android.os.Looper
import androidx.car.app.HandshakeInfo
import androidx.car.app.OnDoneCallback
import androidx.car.app.model.Action
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.car.app.testing.ScreenController
import androidx.car.app.testing.TestCarContext
import androidx.car.app.versioning.CarAppApiLevels
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import com.auravox.lyrics.LyricsApplication
import com.auravox.lyrics.theme.LyricsTheme
import java.time.Duration
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Without Spotify the bar is: retry, themes, timing. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LyricsScreenTest {
    private val container = ApplicationProvider.getApplicationContext<LyricsApplication>().container
    private lateinit var screen: LyricsScreen
    private lateinit var controller: ScreenController

    @Before
    fun open() {
        val carContext = TestCarContext.createCarContext(ApplicationProvider.getApplicationContext())
        carContext.updateHandshakeInfo(HandshakeInfo("host", CarAppApiLevels.LEVEL_5))
        screen = LyricsScreen(carContext, container.controller.carFrames, container.spotify, container.settings)
        controller = ScreenController(screen)
        controller.moveToState(Lifecycle.State.RESUMED)
        idle()
    }

    @After
    fun close() {
        controller.moveToState(Lifecycle.State.DESTROYED)
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun actions(): List<Action> = (screen.onGetTemplate() as NavigationTemplate).actionStrip!!.actions

    private fun tap(index: Int) {
        actions()[index].onClickDelegate!!.sendClick(object : OnDoneCallback {})
        idle()
    }

    @Test
    fun themesAndTimingStayVisible() {
        assertEquals(3, actions().size)
        actions().forEach { assertEquals(Action.FLAG_IS_PERSISTENT, it.flags and Action.FLAG_IS_PERSISTENT) }
    }

    @Test
    fun themeIsChangedFromTheCar() {
        container.settings.setTheme(LyricsTheme.NEON)
        tap(1)
        tap(1)
        assertEquals(LyricsTheme.NEON.next(), container.settings.theme.value)
        tap(0)
        tap(0)
        assertEquals(LyricsTheme.NEON.previous(), container.settings.theme.value)
    }

    @Test
    fun timingIsChangedOnlyForTheCar() {
        val phone = container.settings.syncOffsetMs.value
        container.settings.setCarOffset(0L)
        tap(2)
        repeat(3) { tap(1) }
        tap(0)
        assertEquals(200L, container.settings.carOffsetMs.value)
        assertEquals(phone, container.settings.syncOffsetMs.value)
    }

    @Test
    fun abandonedAdjustmentCloses() {
        val icons = actions().map { it.icon }
        tap(1)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(16))
        assertEquals(icons, actions().map { it.icon })
    }
}
