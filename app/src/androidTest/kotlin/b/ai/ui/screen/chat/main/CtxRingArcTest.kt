/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23 03:45:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Progress arc ink of the context ring: pale green while the budget still holds, danger red
 * once the context has overspent it.
 */

package b.ai.ui.screen.chat.main

import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.OkGreenSoft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.ui.screen.chat.main.input.lumOf
import b.ai.ui.screen.chat.main.input.ringArcOf

class CtxRingArcTest {

    // Inside the budget the arc is drawn in the pale green, not the danger ink
    @Test
    fun insideBudgetDrawsPaleGreen() {
        assertEquals(OkGreenSoft, ringArcOf(false))
    }

    // Past the full budget the same arc flips to the danger red
    @Test
    fun overspentDrawsDangerRed() {
        assertEquals(DangerRed, ringArcOf(true))
    }

    // The two states must never share an ink, otherwise the overspend cue is lost
    @Test
    fun theTwoStatesUseDifferentInks() {
        assertNotEquals(ringArcOf(false), ringArcOf(true))
    }

    // Pale green stays lighter than the solid ok green so the ring reads as soft
    @Test
    fun paleGreenIsLighterThanSolidGreen() {
        assertTrue(lumOf(OkGreenSoft) > lumOf(OkGreen))
    }
} //ring arc ink tests
