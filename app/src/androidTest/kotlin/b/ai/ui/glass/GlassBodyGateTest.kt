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
 * Contract of the glass body gate.
 *
 * Normal mode keeps the old rule: a dialog or a sliding drawer drops the glass body entirely.
 * Extreme performance mode only drops the glass sampling passes, so the blur body has to stay
 * alive while the drawer animates, otherwise the panels would flash a flat slab mid animation.
 */

package b.ai.ui.glass

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.ui.glass.fx.glassBodyOn
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GlassBodyGateTest {

    // The normal mode keeps every rule it had before extreme performance existed
    @Test
    fun normalModeDropsTheBodyForDialogAndDrawer() {
        assertTrue(glassBodyOn(device = true, dialog = false, drawer = false, flat = false))
        assertFalse(glassBodyOn(device = true, dialog = true, drawer = false, flat = false))
        assertFalse(glassBodyOn(device = true, dialog = false, drawer = true, flat = false))
    }

    // Extreme performance mode keeps the blur body while the drawer animates
    @Test
    fun flatModeKeepsTheBlurBodyDuringTheDrawerAnimation() {
        assertTrue(glassBodyOn(device = true, dialog = false, drawer = true, flat = true))
        assertTrue(glassBodyOn(device = true, dialog = false, drawer = false, flat = true))
    }

    // A modal still parks the body in flat mode, it would blur the dialog behind itself
    @Test
    fun flatModeStillDropsTheBodyForADialog() {
        assertFalse(glassBodyOn(device = true, dialog = true, drawer = false, flat = true))
        assertFalse(glassBodyOn(device = true, dialog = true, drawer = true, flat = true))
    }

    // A device without runtime shaders never gets a glass body, whatever the switches say
    @Test
    fun oldDevicesNeverGetABody() {
        assertFalse(glassBodyOn(device = false, dialog = false, drawer = false, flat = false))
        assertFalse(glassBodyOn(device = false, dialog = false, drawer = false, flat = true))
    }
}
