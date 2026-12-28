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
 * Guards the shipped defaults of the three minimal appearance switches and the one time forced
 * enable that upgrades profiles created while the switches still defaulted to off.
 */

package b.ai.core.cfg.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MinimalDefaultsTest {

    // Fresh installs must come up with all three switches already on
    @Test
    fun allThreeSwitchesShipOn() {
        assertTrue(MinimalDefaults.BAR)
        assertTrue(MinimalDefaults.INPUT)
        assertTrue(MinimalDefaults.HOME)
    }

    // The stored keys stay the ones the settings page and the consumers already read
    @Test
    fun keysStayStable() {
        assertEquals("ui_minimal_bar", MinimalDefaults.KEY_BAR)
        assertEquals("ui_minimal_input", MinimalDefaults.KEY_INPUT)
        assertEquals("ui_minimal_home", MinimalDefaults.KEY_HOME)
        assertEquals("mig_minimal", MinimalDefaults.KEY_MARKER)
    }

    // An untouched marker still owes the pass, a written one never repeats it
    @Test
    fun markerAloneDrivesThePass() {
        assertTrue(MinimalDefaults.pending(false))
        assertFalse(MinimalDefaults.pending(true))
        assertTrue(MinimalDefaults.writes(false).isNotEmpty())
        assertTrue(MinimalDefaults.writes(true).isEmpty())
    }

    // The pass turns the three switches on and then burns the marker
    @Test
    fun writesCoverTheSwitchesAndTheMarker() {
        val writes = MinimalDefaults.writes(false)
        assertEquals(4, writes.size)
        assertEquals(MinimalDefaults.KEY_BAR to true, writes[0])
        assertEquals(MinimalDefaults.KEY_INPUT to true, writes[1])
        assertEquals(MinimalDefaults.KEY_HOME to true, writes[2])
        assertEquals(MinimalDefaults.KEY_MARKER to true, writes[3])
    }

    // Applying once writes every pair and reports work, a second call is a no op
    @Test
    fun applyOnceRunsExactlyOneTime() {
        val done = LinkedHashMap<String, Boolean>()
        assertTrue(MinimalDefaults.applyOnce(false) { k, v -> done[k] = v })
        assertEquals(4, done.size)
        MinimalDefaults.SWITCHES.forEach { (k, v) -> assertEquals(v, done[k]) }
        assertEquals(true, done[MinimalDefaults.KEY_MARKER])
        assertFalse(MinimalDefaults.applyOnce(true) { k, v -> done[k] = v })
        assertEquals(4, done.size)
    }
}