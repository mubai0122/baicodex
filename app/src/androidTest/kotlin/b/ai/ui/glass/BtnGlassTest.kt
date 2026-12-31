/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29 17:05:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.glass

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.glass.panel.ChipBtnRadius
import b.ai.ui.glass.panel.GhostBtnRadius
import b.ai.ui.glass.panel.btnGlassOn

/**
 * Pins the decision rule behind the plain button glass: a widget only turns into glass when the
 * switch is on, a page handed a backdrop down, the runtime shader exists and the device passes
 * the perf gate. Any single miss keeps the previous flat fill.
 */
@RunWith(AndroidJUnit4::class)
class BtnGlassTest {

    // All four conditions met is the only case that paints glass
    @Test
    fun allConditionsTurnGlassOn() {
        assertTrue(btnGlassOn(switchOn = true, hasBackdrop = true, shaderOk = true, heavy = true))
    }

    // The switch alone decides whether a page can ever use the new button face
    @Test
    fun switchOffKeepsFlat() {
        assertFalse(btnGlassOn(switchOn = false, hasBackdrop = true, shaderOk = true, heavy = true))
    }

    // A page without its own miuix layer falls back instead of sampling a missing backdrop
    @Test
    fun missingBackdropKeepsFlat() {
        assertFalse(btnGlassOn(switchOn = true, hasBackdrop = false, shaderOk = true, heavy = true))
    }

    // Old devices and the dialog or drawer gate both deny glass
    @Test
    fun shaderAndPerfEachDenyGlass() {
        assertFalse(btnGlassOn(switchOn = true, hasBackdrop = true, shaderOk = false, heavy = true))
        assertFalse(btnGlassOn(switchOn = true, hasBackdrop = true, shaderOk = true, heavy = false))
    }

    // The button corner stays softer than the card corner while the chip stays the tighter one
    @Test
    fun radiiKeepButtonAndChipDistinct() {
        assertEquals(12f, GhostBtnRadius.value, 0f)
        assertEquals(8f, ChipBtnRadius.value, 0f)
        assertTrue(ChipBtnRadius.value < GhostBtnRadius.value)
    }
}
