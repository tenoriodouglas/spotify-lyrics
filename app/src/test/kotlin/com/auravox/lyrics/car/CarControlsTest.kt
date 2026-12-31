package com.auravox.lyrics.car

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CarControlsTest {
    private val states = CarMode.entries.flatMap { mode ->
        listOf(true, false).flatMap { connected -> listOf(true, false).map { CarControls(mode, connected, paused = false, canSkip = it) } }
    }

    @Test
    fun hostLimitOfFourButtonsIsRespected() {
        states.forEach { assertTrue("$it", it.buttons.size in 1..4) }
    }

    @Test
    fun themesAndTimingAreAlwaysReachable() {
        states.filter { it.mode == CarMode.LYRICS }.forEach {
            assertEquals(listOf(CarButton.THEMES, CarButton.TIMING), it.buttons.takeLast(2))
        }
    }

    @Test
    fun adjustmentsCanBeClosed() {
        states.filter { it.mode != CarMode.LYRICS }.forEach { assertEquals(CarButton.DONE, it.buttons.last()) }
    }
}
