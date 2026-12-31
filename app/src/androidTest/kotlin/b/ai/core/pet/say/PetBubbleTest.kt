/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * PetBubbleTest.kt — guards the speech bubble placement rules.
 *
 * The bubble centers on the whale, prefers the space above it, flips below when the top is
 * blocked, and always stays inside the screen bounds.
 */

package b.ai.core.pet.say

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.core.pet.say.seq.bubbleSpot

@RunWith(AndroidJUnit4::class)
class PetBubbleTest {

    @Test
    fun centersAboveTheWhaleWhenThereIsRoom() {
        val s = bubbleSpot(500, 120, 1000, 1120, 200, 80, 1080, 2400, 12)
        assertEquals(460, s.x)
        assertEquals(908, s.y)
        assertFalse(s.below)
    }

    @Test
    fun flipsBelowWhenTheTopIsBlocked() {
        val s = bubbleSpot(500, 120, 40, 160, 200, 80, 1080, 2400, 12)
        assertEquals(460, s.x)
        assertEquals(172, s.y)
        assertTrue(s.below)
    }

    @Test
    fun belowSpotClampsToTheScreenBottom() {
        val s = bubbleSpot(500, 120, 40, 2380, 200, 80, 1080, 2400, 12)
        assertEquals(2320, s.y)
        assertTrue(s.below)
    }

    @Test
    fun horizontalCenterClampsAtBothEdges() {
        val l = bubbleSpot(0, 120, 1000, 1120, 200, 80, 1080, 2400, 12)
        assertEquals(0, l.x)
        val r = bubbleSpot(980, 120, 1000, 1120, 200, 80, 1080, 2400, 12)
        assertEquals(880, r.x)
    }

    @Test
    fun bubbleWiderThanScreenStaysAtZero() {
        val s = bubbleSpot(300, 120, 1000, 1120, 2000, 80, 1080, 2400, 12)
        assertEquals(0, s.x)
        val t = bubbleSpot(300, 120, 1000, 1120, 2000, 4000, 1080, 2400, 12)
        assertEquals(0, t.y)
        assertTrue(t.below)
    }

    @Test
    fun exactFitAboveStillCountsAsAbove() {
        // above == 0 means the bubble touches the top edge, no flip needed
        val s = bubbleSpot(500, 120, 92, 212, 200, 80, 1080, 2400, 12)
        assertEquals(0, s.y)
        assertFalse(s.below)
    }
}
