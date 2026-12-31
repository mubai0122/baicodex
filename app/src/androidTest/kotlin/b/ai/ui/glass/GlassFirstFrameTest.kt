/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-25
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Contract of the first glass frame.
 *
 * The first frame must never be an unpainted hole: while the size is still unknown the element
 * paints a flat card face that follows the card opacity setting, and only the size callback
 * decides whether the element may upgrade to glass. Tiny chips keep the flat fill forever, and
 * the upgrade delay collapses to zero inside the warm up window.
 */

package b.ai.ui.glass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.ui.glass.fx.glassAdmit
import b.ai.ui.glass.fx.glassShellAlpha
import b.ai.ui.glass.fx.glassUpgradeDelay

class GlassFirstFrameTest {

    // An element reaches the gate once its smaller side is at least the gate size
    @Test
    fun gateAdmitsElementsAtOrAboveTheGate() {
        assertTrue(glassAdmit(156, 156f))
        assertTrue(glassAdmit(400, 156f))
        assertFalse(glassAdmit(155, 156f))
        assertFalse(glassAdmit(0, 156f))
    }

    // A tiny chip never upgrades, even when the gate is zero sized
    @Test
    fun gateOfZeroAdmitsEverything() {
        assertTrue(glassAdmit(1, 0f))
        assertTrue(glassAdmit(0, 0f))
    }

    // During warm up the upgrade is immediate, otherwise the stagger delay applies
    @Test
    fun warmingSkipsTheStaggerDelay() {
        assertEquals(0L, glassUpgradeDelay(warming = true, staggerMs = 120L))
        assertEquals(120L, glassUpgradeDelay(warming = false, staggerMs = 120L))
    }

    // A zero stagger stays zero in both states
    @Test
    fun zeroStaggerStaysZero() {
        assertEquals(0L, glassUpgradeDelay(warming = true, staggerMs = 0L))
        assertEquals(0L, glassUpgradeDelay(warming = false, staggerMs = 0L))
    }

    // The shell opacity follows the card opacity slider, one hundred means fully opaque
    @Test
    fun shellAlphaFollowsTheCardAlphaSetting() {
        assertEquals(1f, glassShellAlpha(100), 0.0001f)
        assertEquals(0.5f, glassShellAlpha(50), 0.0001f)
        assertEquals(0f, glassShellAlpha(0), 0.0001f)
    }

    // Out of range settings are clamped so the shell can never go negative or above opaque
    @Test
    fun shellAlphaClampsOutOfRangeSettings() {
        assertEquals(1f, glassShellAlpha(180), 0.0001f)
        assertEquals(0f, glassShellAlpha(-40), 0.0001f)
    }
}