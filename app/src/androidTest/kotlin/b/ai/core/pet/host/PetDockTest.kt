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
 * PetDockTest.kt — guards the four edge docking rules of the whale pet window.
 *
 * A released window clamps inside the screen first, then snaps to whichever of the four edges is
 * closest; the left flag follows the docked center and drives the mirror flip.
 */

package b.ai.core.pet.host

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PetDockTest {

    @Test
    fun nearLeftEdgeSnapsLeft() {
        val d = petDock(20, 800, 120, 130, 1080, 2400)
        assertEquals(0, d.x)
        assertEquals(800, d.y)
        assertTrue(d.left)
    }

    @Test
    fun nearRightEdgeSnapsRight() {
        val d = petDock(900, 800, 120, 130, 1080, 2400)
        assertEquals(960, d.x)
        assertEquals(800, d.y)
        assertFalse(d.left)
    }

    @Test
    fun nearTopEdgeSnapsTop() {
        val d = petDock(500, 30, 120, 130, 1080, 2400)
        assertEquals(500, d.x)
        assertEquals(0, d.y)
    }

    @Test
    fun nearBottomEdgeSnapsBottom() {
        val d = petDock(500, 2220, 120, 130, 1080, 2400)
        assertEquals(500, d.x)
        assertEquals(2270, d.y)
    }

    @Test
    fun outOfScreenPositionIsClampedFirst() {
        val d = petDock(-300, -400, 120, 130, 1080, 2400)
        assertEquals(0, d.x)
        assertEquals(0, d.y)
        val e = petDock(5000, 9000, 120, 130, 1080, 2400)
        assertEquals(960, e.x)
        assertEquals(2270, e.y)
    }

    @Test
    fun windowWiderThanScreenStaysAtZero() {
        val d = petDock(10, 10, 2000, 2000, 1080, 2400)
        assertEquals(0, d.x)
        assertEquals(10, d.y)
    }

    @Test
    fun leftFlagFollowsTheDockedCenter() {
        assertTrue(petDockedLeft(0, 120, 1080))
        assertFalse(petDockedLeft(960, 120, 1080))
        assertFalse(petDockedLeft(500, 120, 1080))
        assertTrue(petDockedLeft(400, 120, 1080))
    }

    @Test
    fun cornerDropPrefersTheSideEdge() {
        // Equal distance to the left and top edges keeps the window on the side, not under the bar
        val d = petDock(0, 0, 120, 130, 1080, 2400)
        assertEquals(0, d.x)
        assertEquals(0, d.y)
        // A drop close to the right edge and the top picks the right edge
        val e = petDock(950, 50, 120, 130, 1080, 2400)
        assertEquals(960, e.x)
        assertEquals(50, e.y)
    }
}