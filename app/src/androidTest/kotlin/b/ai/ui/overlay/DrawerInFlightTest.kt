/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2027-01-02
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Contract of the drawer in flight window.
 *
 * The glass gate may only drop its sampling passes while the panel sits strictly between the two
 * anchors. Both settled ends keep the normal glass, so the drawer never flashes a flat slab once
 * it reaches either side.
 */

package b.ai.ui.overlay

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.ui.overlay.drawer.drawerInFlight
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DrawerInFlightTest {

    // Both settled anchors keep the normal glass
    @Test
    fun settledAnchorsAreNotInFlight() {
        assertFalse(drawerInFlight(0f, 717f))
        assertFalse(drawerInFlight(717f, 717f))
    }

    // Any offset between the anchors counts as in flight
    @Test
    fun offsetsBetweenTheAnchorsAreInFlight() {
        assertTrue(drawerInFlight(1f, 717f))
        assertTrue(drawerInFlight(360f, 717f))
        assertTrue(drawerInFlight(716f, 717f))
    }

    // The tolerance band around each anchor keeps a spring jitter from flipping the gate per frame
    @Test
    fun toleranceBandAroundTheAnchorsStaysSettled() {
        assertFalse(drawerInFlight(0.4f, 717f))
        assertFalse(drawerInFlight(716.6f, 717f))
    }

    // Bad inputs must never turn the gate on and leave the glass off forever
    @Test
    fun invalidInputsAreNotInFlight() {
        assertFalse(drawerInFlight(Float.NaN, 717f))
        assertFalse(drawerInFlight(100f, Float.NaN))
        assertFalse(drawerInFlight(100f, 0f))
        assertFalse(drawerInFlight(100f, -1f))
    }
}