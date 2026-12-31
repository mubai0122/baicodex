/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-27 22:50:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the drawer swipe settle threshold
package b.ai.ui.overlay

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.overlay.drawer.DrawerCloseSettleFraction
import b.ai.ui.overlay.drawer.DrawerOpenSettleDp
import b.ai.ui.overlay.drawer.drawerSettleThresholdPx

/**
 * Pins the new settle rule: the old threshold was half of the panel width, so a short left swipe
 * always snapped back. Opening now needs a fixed small distance, closing still needs a real drag.
 */
@RunWith(AndroidJUnit4::class)
class DrawerSettleTest {

    // A short left swipe past the touch slop must settle the drawer to Open
    @Test
    fun shortOpeningSwipeSettlesOpen() {
        val density = 3f
        val panel = 717f
        val threshold = drawerSettleThresholdPx(panel, offsetPx = 80f, density = density)
        assertEquals(DrawerOpenSettleDp * density, threshold, 0.01f)
        assertTrue("an 80px swipe must pass the threshold", 80f >= threshold)
        assertFalse("the old rule would have rejected it", 80f >= panel * 0.5f)
    }

    // A tiny offset right at the touch slop must not fling the panel open
    @Test
    fun touchSlopOffsetStaysClosed() {
        val threshold = drawerSettleThresholdPx(717f, offsetPx = 12f, density = 3f)
        assertFalse(12f >= threshold)
    }

    // A closing swipe from a fully open panel needs a deliberate drag across the pane
    @Test
    fun closingSwipeNeedsDeliberateDrag() {
        val panel = 717f
        val threshold = drawerSettleThresholdPx(panel, offsetPx = panel, density = 3f)
        assertEquals(panel * DrawerCloseSettleFraction, threshold, 0.01f)
        assertTrue("a closing swipe needs more than the opening threshold", threshold > 72f)
    }

    // A very narrow pane still gets a threshold that fits inside the pane itself
    @Test
    fun narrowPaneClampsThreshold() {
        val threshold = drawerSettleThresholdPx(60f, offsetPx = 5f, density = 3f)
        assertTrue(threshold <= 60f * 0.5f)
        assertEquals(60f * 0.5f, threshold, 0.01f)
    }

    // Bad inputs must never produce a NaN threshold that would freeze the settle animation
    @Test
    fun invalidInputsFallBackToZero() {
        assertEquals(0f, drawerSettleThresholdPx(Float.NaN, 0f, 3f), 0f)
        assertEquals(0f, drawerSettleThresholdPx(0f, 0f, 3f), 0f)
        assertEquals(0f, drawerSettleThresholdPx(717f, 0f, 0f), 0f)
        assertEquals(0f, drawerSettleThresholdPx(717f, 0f, Float.NaN), 0f)
    }
}