/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-12
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the tool preference card: the retention picker logic that decides
 * whether the custom day slot is active, its prefilled text, and the accepted day range.
 * The card itself is Compose UI, which is not covered here because the project ships no
 * compose-ui-test dependency; only the pure helpers behind it are asserted.
 */

package b.ai.ui.screen.settings.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.ui.screen.settings.agent.sec.KEEP_CUSTOM
import b.ai.ui.screen.settings.agent.sec.KEEP_PRESETS
import b.ai.ui.screen.settings.agent.sec.keepClamp
import b.ai.ui.screen.settings.agent.sec.keepCustomSeed
import b.ai.ui.screen.settings.agent.sec.keepIsCustom

class BackupSecsTest {

    // Every entry of the preset table must be treated as a preset, never as custom.
    @Test
    fun presetDaysAreNotCustom() {
        listOf(0, 3, 5, 7, 10, 30).forEach { days ->
            assertFalse("preset $days must not be custom", keepIsCustom(days))
        }
    }

    // The sentinel itself never appears as a stored value, but any value outside the table is custom.
    @Test
    fun offTableDaysAreCustom() {
        listOf(1, 2, 15, 365, 3650).forEach { days ->
            assertTrue("$days must be custom", keepIsCustom(days))
        }
    }

    // A positive custom value seeds the input box, everything else leaves it empty.
    @Test
    fun customSeedOnlyPrefillsPositiveValues() {
        assertEquals("15", keepCustomSeed(15))
        assertEquals("", keepCustomSeed(0))
        assertEquals("", keepCustomSeed(7))
        assertEquals("", keepCustomSeed(-1))
    }

    // The free-form input is clamped into the accepted range instead of being trusted blindly.
    @Test
    fun clampKeepsDaysInsideRange() {
        assertEquals(0, keepClamp(-5))
        assertEquals(0, keepClamp(0))
        assertEquals(120, keepClamp(120))
        assertEquals(3650, keepClamp(3650))
        assertEquals(3650, keepClamp(99999))
    }

    // The custom sentinel is the last preset entry, which both pickers rely on.
    @Test
    fun customSentinelIsLastPreset() {
        assertEquals(KEEP_CUSTOM, KEEP_PRESETS.last())
        assertEquals(7, KEEP_PRESETS.size)
    }
}
