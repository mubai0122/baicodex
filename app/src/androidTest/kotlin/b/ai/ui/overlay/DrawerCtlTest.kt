/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-21
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the drawer controller and its intent driver guard.
 *
 * Regression coverage for the "tapping the dots opens settings but the drawer stays open or
 * freezes half way" bug: every open()/close() must bump the request counter (so a repeated
 * close still restarts the driver), and the driver guard must look at the physical offset so a
 * cancelled animation that left the drawer between anchors is driven home again.
 */

package b.ai.ui.overlay

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.overlay.drawer.DrawerCtl
import b.ai.ui.overlay.drawer.drawerDriveNeeded
import b.ai.ui.overlay.drawer.drawerSelfHealNeeded

@RunWith(AndroidJUnit4::class)
class DrawerCtlTest {

    @Test
    fun controllerStartsClosed() {
        val ctl = DrawerCtl()
        assertFalse("a fresh drawer must start closed", ctl.wantOpen.value)
        assertEquals(0, ctl.req.intValue)
        assertEquals(0f, ctl.progress, 0.001f)
        assertFalse(ctl.active)
    }

    @Test
    fun openFlipsIntentAndBumpsRequest() {
        val ctl = DrawerCtl()
        ctl.open()
        assertTrue(ctl.wantOpen.value)
        assertEquals(1, ctl.req.intValue)
        // A second open() carries the same intent value but must still request a drive.
        ctl.open()
        assertEquals(2, ctl.req.intValue)
    }

    @Test
    fun closeBumpsRequestEvenWhenAlreadyClosed() {
        val ctl = DrawerCtl()
        ctl.close()
        assertEquals(1, ctl.req.intValue)
        // The same-value close is the case that used to leave a stranded drawer unresponsive.
        ctl.close()
        assertEquals(2, ctl.req.intValue)
        assertFalse(ctl.wantOpen.value)
    }

    @Test
    fun openThenCloseKeepsBothRequests() {
        val ctl = DrawerCtl()
        ctl.open()
        ctl.close()
        assertFalse(ctl.wantOpen.value)
        assertEquals(2, ctl.req.intValue)
    }

    @Test
    fun driverSkipsWhenDrawerSitsOnTheWantedAnchor() {
        assertFalse(drawerDriveNeeded(offset = 0f, targetPos = 0f, targetValueMatches = true))
        assertFalse(drawerDriveNeeded(offset = 400f, targetPos = 400f, targetValueMatches = true))
        // Sub pixel wobble still counts as settled.
        assertFalse(drawerDriveNeeded(offset = 399.8f, targetPos = 400f, targetValueMatches = true))
    }

    @Test
    fun driverRunsWhenStrandedBetweenAnchors() {
        // Cancelled animation: offset 120px, anchor 0, and targetValue already reads Closed.
        assertTrue(drawerDriveNeeded(offset = 120f, targetPos = 0f, targetValueMatches = true))
        assertTrue(drawerDriveNeeded(offset = 0f, targetPos = 400f, targetValueMatches = true))
    }

    @Test
    fun driverRunsWhenTargetValueDisagrees() {
        assertTrue(drawerDriveNeeded(offset = 0f, targetPos = 0f, targetValueMatches = false))
    }

    @Test
    fun driverRunsOnNonFiniteValues() {
        assertTrue(drawerDriveNeeded(offset = Float.NaN, targetPos = 0f, targetValueMatches = true))
        assertTrue(drawerDriveNeeded(offset = 0f, targetPos = Float.NaN, targetValueMatches = true))
    }

    @Test
    fun selfHealSkipsWhileDragging() {
        // The finger is still down, the pending settle must own the drawer.
        assertFalse(drawerSelfHealNeeded(dragging = true, animating = false, offset = 120f, wantPos = 0f, targetValueMatches = true))
    }

    @Test
    fun selfHealSkipsWhileAnimating() {
        assertFalse(drawerSelfHealNeeded(dragging = false, animating = true, offset = 120f, wantPos = 0f, targetValueMatches = true))
    }

    @Test
    fun selfHealSkipsWhenTargetValueDisagrees() {
        // A fling settle can point targetValue at the anchor while offset is still in flight.
        assertFalse(drawerSelfHealNeeded(dragging = false, animating = false, offset = 120f, wantPos = 0f, targetValueMatches = false))
    }

    @Test
    fun selfHealRunsOnNonFiniteValues() {
        assertTrue(drawerSelfHealNeeded(dragging = false, animating = false, offset = Float.NaN, wantPos = 0f, targetValueMatches = true))
        assertTrue(drawerSelfHealNeeded(dragging = false, animating = false, offset = 0f, wantPos = Float.NaN, targetValueMatches = true))
    }

    @Test
    fun selfHealRunsWhenStrandedFarFromAnchor() {
        assertTrue(drawerSelfHealNeeded(dragging = false, animating = false, offset = 120f, wantPos = 0f, targetValueMatches = true))
        assertTrue(drawerSelfHealNeeded(dragging = false, animating = false, offset = 0f, wantPos = 400f, targetValueMatches = true))
        // Exactly the 0.5px threshold counts as stranded.
        assertTrue(drawerSelfHealNeeded(dragging = false, animating = false, offset = 0.5f, wantPos = 0f, targetValueMatches = true))
    }

    @Test
    fun selfHealSkipsWhenSettledWithinThreshold() {
        assertFalse(drawerSelfHealNeeded(dragging = false, animating = false, offset = 0f, wantPos = 0f, targetValueMatches = true))
        assertFalse(drawerSelfHealNeeded(dragging = false, animating = false, offset = 399.8f, wantPos = 400f, targetValueMatches = true))
        assertFalse(drawerSelfHealNeeded(dragging = false, animating = false, offset = 0.4f, wantPos = 0f, targetValueMatches = true))
    }
}