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
 * Guards the step table of the first run flow after it gained the appearance step.
 */

package b.ai.ui.screen.misc

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ObFlowTest {

    // Every step owns exactly one index, the finish screen closes the list
    @Test
    fun stepsAreConsecutiveAndClosed() {
        assertEquals(0, ObFlow.LANG)
        assertEquals(1, ObFlow.LOOK)
        assertEquals(2, ObFlow.MODE)
        assertEquals(3, ObFlow.PERM)
        assertEquals(4, ObFlow.GRANT)
        assertEquals(5, ObFlow.FLOW)
        assertEquals(6, ObFlow.ENV)
        assertEquals(7, ObFlow.MODEL)
        assertEquals(8, ObFlow.TOS)
        assertEquals(9, ObFlow.DONE)
        assertEquals(ObFlow.DONE, ObFlow.STEPS)
    }

    // Progress saved by an older build cannot point past the table
    @Test
    fun clampKeepsSavedProgressInRange() {
        assertEquals(0, ObFlow.clamp(-3))
        assertEquals(4, ObFlow.clamp(4))
        assertEquals(ObFlow.DONE, ObFlow.clamp(99))
    }

    // Only the steps in the bar count, the finish screen hides the bar
    @Test
    fun finishScreenSitsOutsideTheBar() {
        assertTrue(ObFlow.inFlow(ObFlow.LANG))
        assertTrue(ObFlow.inFlow(ObFlow.TOS))
        assertFalse(ObFlow.inFlow(ObFlow.DONE))
        assertFalse(ObFlow.inFlow(ObFlow.DONE + 3))
    }

    // Progress grows one segment per step and lands on one at the last step
    @Test
    fun percentFillsOneSegmentPerStep() {
        assertEquals(1f / 9f, ObFlow.percent(ObFlow.LANG), 0.001f)
        assertEquals(9f / 9f, ObFlow.percent(ObFlow.TOS), 0.001f)
        assertEquals(5f / 9f, ObFlow.percent(ObFlow.GRANT), 0.001f)
        assertEquals(1f, ObFlow.percent(ObFlow.DONE), 0.001f)
    }

    // Every step from the appearance step on carries its own header
    @Test
    fun everyStepHasATitle() {
        val titles = (0..ObFlow.TOS).map { ObFlow.titleRes(it) }
        assertEquals(ObFlow.STEPS, titles.size)
        assertEquals(titles.size, titles.distinct().size)
    }

    // The model step is skippable, so the next arrow never blocks on a working model
    @Test
    fun nextNeverBlocksOnAMissingModel() {
        assertTrue(ObFlow.canNext(ObFlow.LOOK, ready = false))
        assertTrue(ObFlow.canNext(ObFlow.ENV, ready = false))
        assertTrue(ObFlow.canNext(ObFlow.MODEL, ready = false))
        assertTrue(ObFlow.canNext(ObFlow.MODEL, ready = true))
    }

    // Only the model step can report a pending model, the flag drives the soft hint
    @Test
    fun pendingModelOnlyCountsAtTheModelStep() {
        assertTrue(ObFlow.modelPending(ObFlow.MODEL, ready = false))
        assertFalse(ObFlow.modelPending(ObFlow.MODEL, ready = true))
        assertFalse(ObFlow.modelPending(ObFlow.ENV, ready = false))
    }

    // The preference wizard only interrupts once the model step was filled in
    @Test
    fun prefWizardOpensOnlyAtTheModelStep() {
        assertTrue(ObFlow.opensPref(ObFlow.MODEL, true, prefDone = false, prefNever = false))
        assertFalse(ObFlow.opensPref(ObFlow.MODEL, false, prefDone = false, prefNever = false))
        assertFalse(ObFlow.opensPref(ObFlow.MODEL, true, prefDone = true, prefNever = false))
        assertFalse(ObFlow.opensPref(ObFlow.MODEL, true, prefDone = false, prefNever = true))
        assertFalse(ObFlow.opensPref(ObFlow.LOOK, true, prefDone = false, prefNever = false))
    }
}