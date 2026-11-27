package com.limelight

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The second-screen menu must always land on a display that is not rendering the stream, otherwise
 * opening it would hide the game the feature exists to keep visible.
 */
class MenuDisplayResolverTest {

    private fun candidate(
        id: Int,
        valid: Boolean = true,
        privateDisplay: Boolean = false,
        off: Boolean = false
    ) = MenuDisplayResolver.Candidate(id, valid, privateDisplay, off)

    @Test
    fun singleDisplayDeviceKeepsTheMenuOnTheActivityDisplay() {
        assertNull(MenuDisplayResolver.choose(listOf(candidate(0)), streamDisplayId = 0))
    }

    @Test
    fun menuMovesToTheSecondPanelWhileTheStreamStaysOnTheBuiltInDisplay() {
        val chosen = MenuDisplayResolver.choose(listOf(candidate(0), candidate(1)), streamDisplayId = 0)

        assertEquals(1, chosen ?: -1)
    }

    @Test
    fun menuReturnsToTheBuiltInDisplayWhenTheStreamWasSentToTheSecondPanel() {
        val chosen = MenuDisplayResolver.choose(listOf(candidate(1), candidate(0)), streamDisplayId = 1)

        assertEquals(0, chosen ?: -1)
    }

    @Test
    fun privateDisplaysAreNeverUsed() {
        val chosen = MenuDisplayResolver.choose(
            listOf(candidate(0), candidate(2, privateDisplay = true)),
            streamDisplayId = 0
        )

        assertNull(chosen)
    }

    @Test
    fun poweredOffDisplaysAreNeverUsed() {
        val chosen = MenuDisplayResolver.choose(
            listOf(candidate(0), candidate(1, off = true)),
            streamDisplayId = 0
        )

        assertNull(chosen)
    }

    @Test
    fun invalidDisplaysAreNeverUsed() {
        val chosen = MenuDisplayResolver.choose(
            listOf(candidate(0), candidate(1, valid = false)),
            streamDisplayId = 0
        )

        assertNull(chosen)
    }

    @Test
    fun callerOrderingDecidesBetweenTwoSecondaryDisplays() {
        val chosen = MenuDisplayResolver.choose(
            listOf(candidate(0), candidate(3), candidate(1)),
            streamDisplayId = 0
        )

        assertEquals(3, chosen ?: -1)
    }
}
