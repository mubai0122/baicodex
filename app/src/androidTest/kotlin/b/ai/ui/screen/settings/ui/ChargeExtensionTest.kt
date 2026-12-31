/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the ownership of the two extensions of the new slider style.
 *
 * The typing halo and the slider config entry are both children of the new slider switch. Turning
 * the parent off has to fold both of them away, and the halo must never stay alive on top of the
 * old slider.
 */

package b.ai.ui.screen.settings.ui

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.ui.input.glowEnabled
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.screen.settings.ui.sec.chargeCfgRowVisible

@RunWith(AndroidJUnit4::class)
class ChargeExtensionTest {

    // The halo lives only while the parent slider switch is on
    @Test
    fun haloFollowsTheParentSwitch() {
        assertTrue(glowEnabled(newCharge = true, glowPref = true))
        assertFalse("a parent off must kill the halo", glowEnabled(newCharge = false, glowPref = true))
    }

    // Turning the halo off keeps it off no matter what the parent says
    @Test
    fun haloKeepsItsOwnSwitch() {
        assertFalse(glowEnabled(newCharge = true, glowPref = false))
        assertFalse(glowEnabled(newCharge = false, glowPref = false))
    }

    // The config entry and the halo share the same rule, so both fold with the parent
    @Test
    fun bothExtensionsUseTheSameRule() {
        listOf(true, false).forEach { parent ->
            assertEquals(
                glowEnabled(parent, true),
                chargeCfgRowVisible(parent),
            )
        }
    }
}