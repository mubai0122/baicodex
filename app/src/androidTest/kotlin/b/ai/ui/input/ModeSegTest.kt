/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-28
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Guards the six slot segment row of the minimal model panel: the fixed order, the thumb index
 * fallback and the single info glyph owned by the no injection slot.
 */

package b.ai.ui.input

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.AgentMode
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ModeSegTest {

    // The row shows every mode exactly once, standard first and no injection last
    @Test
    fun orderCoversAllModes() {
        assertEquals(6, ModeSeg.ORDER.size)
        assertEquals(AgentMode.entries.toSet(), ModeSeg.ORDER.toSet())
        assertEquals(AgentMode.STANDARD, ModeSeg.ORDER.first())
        assertEquals(AgentMode.NONE, ModeSeg.ORDER.last())
    }

    // Standard sits at slot zero so an unknown stored value lands on the first slot
    @Test
    fun indexFallbackIsTheFirstSlot() {
        assertEquals(0, ModeSeg.indexOf(AgentMode.STANDARD))
        assertEquals(ModeSeg.ORDER.indexOf(AgentMode.NONE), ModeSeg.indexOf(AgentMode.NONE))
    }

    // Only the no injection slot carries the info glyph that explains mode_none_tip
    @Test
    fun onlyNoInjectionOwnsTheInfoGlyph() {
        val withInfo = ModeSeg.ORDER.filter { ModeSeg.hasInfo(it) }
        assertEquals(listOf(AgentMode.NONE), withInfo)
        assertTrue(ModeSeg.hasInfo(AgentMode.NONE))
        assertFalse(ModeSeg.hasInfo(AgentMode.CODE))
    }

    // The tip stays folded until the glyph is tapped
    @Test
    fun tipStartsFolded() {
        assertFalse(ModeSeg.tipVisible(false))
        assertTrue(ModeSeg.tipVisible(true))
    }

    // Dragging across the track lands on the slot under the finger, ends clamped to both edges
    @Test
    fun dragMapsToTheSlotUnderTheFinger() {
        val w = 600
        assertEquals(0, ModeSeg.indexAt(0f, w))
        assertEquals(0, ModeSeg.indexAt(-40f, w))
        assertEquals(1, ModeSeg.indexAt(120f, w))
        assertEquals(3, ModeSeg.indexAt(330f, w))
        assertEquals(5, ModeSeg.indexAt(599f, w))
        assertEquals(5, ModeSeg.indexAt(900f, w))
    }

    // An unmeasured track never produces an out of range slot
    @Test
    fun unmeasuredTrackFallsBackToTheFirstSlot() {
        assertEquals(0, ModeSeg.indexAt(120f, 0))
        assertEquals(0f, ModeSeg.centerOf(3, 0), 0.01f)
    }

    // The thumb centre is the middle of its own slot
    @Test
    fun centerSitsInTheMiddleOfTheSlot() {
        assertEquals(50f, ModeSeg.centerOf(0, 600), 0.01f)
        assertEquals(550f, ModeSeg.centerOf(5, 600), 0.01f)
        assertEquals(600f, ModeSeg.centerOf(9, 600), 0.01f)
    }

    // The info glyph is scaled down to 60 percent of the original 10dp sizing
    @Test
    fun infoGlyphIsSixtyPercent() {
        assertEquals(0.6f, ModeSeg.INFO_SCALE, 0.001f)
        assertEquals(6f, ModeSeg.INFO_SIDE.value, 0.01f)
        assertEquals(0.78f, ModeSeg.INFO_STROKE.value, 0.01f)
        assertEquals(1f, ModeSeg.INFO_INSET.value, 0.01f)
    }

    // The hit box is exactly the glyph, no padding that could swallow a tap on the slot
    @Test
    fun hitBoxIsExactlyTheGlyph() {
        assertEquals(ModeSeg.INFO_SIDE.value, ModeSeg.INFO_HIT.value, 0.01f)
        assertTrue(ModeSeg.INFO_HIT < 12.dp)
    }
}