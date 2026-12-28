/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-27 23:00:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the idle scroll rule behind an expanded think block
package b.ai.ui.screen.chat.main

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Pins the gating predicate and the idle window of the think auto scroll. */
@RunWith(AndroidJUnit4::class)
class ThinkIdleScrollTest {

    // An expanded think block with a still viewport asks for the scroll
    @Test
    fun openThinkWithIdleViewportWantsScroll() {
        assertTrue(thinkIdleScrollWanted(thinkOpen = true, scrolling = false))
    }

    // With every block collapsed the chat must never move on its own
    @Test
    fun collapsedThinkNeverScrolls() {
        assertFalse(thinkIdleScrollWanted(thinkOpen = false, scrolling = false))
    }

    // A finger on the screen always wins over the idle scroll
    @Test
    fun draggingBlocksTheIdleScroll() {
        assertFalse(thinkIdleScrollWanted(thinkOpen = true, scrolling = true))
    }

    // The idle window stays at two seconds
    @Test
    fun idleWindowIsTwoSeconds() {
        assertEquals(2_000L, ThinkIdleMs)
    }
}