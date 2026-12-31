/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-19
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the adaptive keyboard follow rule.
 *
 * Two input method families must both stay smooth: one streams the inset per animation frame and
 * must be followed directly, the other reports the final height in one jump and must be eased
 * locally. Getting this wrong is visible either way, so the per sample decision is pinned here.
 */

package b.ai.ui.overlay

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.overlay.ime.ImeFollow

@RunWith(AndroidJUnit4::class)
class ImeFollowTest {

    private val ref = 2400

    @Test
    fun streamedInsetIsFollowedDirectly() {
        // Baidu mi style: a small slice per frame, following directly is what keeps up
        val f = ImeFollow()
        assertTrue("first small step must snap", f.snap(px = 60, fallbackPx = 0, refHeightPx = ref))
        assertTrue("next frame must snap", f.snap(px = 120, fallbackPx = 0, refHeightPx = ref))
        assertTrue("steady frames keep snapping", f.snap(px = 180, fallbackPx = 0, refHeightPx = ref))
    }

    @Test
    fun singleJumpInsetIsEasedLocally() {
        // Breeno style: the whole keyboard arrives in one sample, snapping would pop with no motion
        val f = ImeFollow()
        assertFalse("a full height jump must tween", f.snap(px = 860, fallbackPx = 0, refHeightPx = ref))
    }

    @Test
    fun fallbackEstimateAlwaysEases() {
        // The visible frame delta is a coarse jump on every rom, never follow it directly
        val f = ImeFollow()
        assertFalse("fallback must tween", f.snap(px = 40, fallbackPx = 860, refHeightPx = ref))
    }

    @Test
    fun closingAlsoStaysSmooth() {
        // Collapse is sampled the same way: many small steps snap, one big drop eases back
        val stream = ImeFollow()
        stream.snap(px = 800, fallbackPx = 0, refHeightPx = ref)
        assertTrue("small closing steps snap", stream.snap(px = 740, fallbackPx = 0, refHeightPx = ref))
        val jump = ImeFollow()
        jump.snap(px = 800, fallbackPx = 0, refHeightPx = ref)
        assertFalse("one shot collapse must tween", jump.snap(px = 0, fallbackPx = 0, refHeightPx = ref))
    }

    @Test
    fun thresholdScalesWithScreenAndStaysBounded() {
        // Small screens hit the floor, tall screens hit the ceiling, never unbounded
        val small = ImeFollow()
        assertFalse("200px on a 900px screen is a jump", small.snap(px = 200, fallbackPx = 0, refHeightPx = 900))
        val tall = ImeFollow()
        assertTrue("200px on a 4000px screen is still one frame", tall.snap(px = 200, fallbackPx = 0, refHeightPx = 4000))
        val tiny = ImeFollow()
        assertTrue("a tiny step never counts as a jump", tiny.snap(px = 8, fallbackPx = 0, refHeightPx = 900))
    }

    @Test
    fun repeatedSameValueKeepsFollowing() {
        // A duplicate sample has zero delta, it must not flip the branch
        val f = ImeFollow()
        f.snap(px = 300, fallbackPx = 0, refHeightPx = ref)
        assertTrue("no change is not a jump", f.snap(px = 300, fallbackPx = 0, refHeightPx = ref))
    }
}