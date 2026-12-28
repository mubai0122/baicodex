/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-27 23:05:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the scroll target shared by every jump to bottom path
package b.ai.ui.screen.chat.main

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The arrow key used to call animateScrollToItem(lastIndex) with a zero offset, which parks the
 * list on the top edge of the last item and looks like the middle of the chat. Every jump to
 * bottom must use a large offset so the list reaches its real end.
 */
@RunWith(AndroidJUnit4::class)
class ScrollBottomTargetTest {

    // The last item index is the target, never the count itself
    @Test
    fun lastIndexIsCountMinusOne() {
        assertEquals(9, scrollBottomIndex(10))
        assertEquals(0, scrollBottomIndex(1))
    }

    // An empty list has no target at all
    @Test
    fun emptyListHasNoTarget() {
        assertEquals(-1, scrollBottomIndex(0))
        assertEquals(-1, scrollBottomIndex(-3))
    }

    // The offset must be large enough to drive the last item past the viewport edge
    @Test
    fun offsetIsLargeEnoughToReachTheRealBottom() {
        assertTrue(ScrollBottomOffset > 1_000_000)
    }
}