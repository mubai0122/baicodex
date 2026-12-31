/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 05:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the ask sheet page transition.
 *
 * The slide direction is the whole point of the animation: moving forward must enter from
 * the right, going back must enter from the left. Getting it backwards makes the sheet feel
 * broken even though it still renders, so the rule is pinned here rather than eyeballed.
 */

package b.ai.ui.dialog

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.dialog.sheet.AskPager

@RunWith(AndroidJUnit4::class)
class AskPagerTest {

    @Test
    fun movingToANextPageIsForward() {
        assertTrue("0 → 1 enters from the right", AskPager.forward(0, 1))
        assertTrue("1 → 2 enters from the right", AskPager.forward(1, 2))
        assertTrue("page dots can jump far ahead", AskPager.forward(0, 4))
    }

    @Test
    fun movingBackIsNotForward() {
        assertFalse("1 → 0 enters from the left", AskPager.forward(1, 0))
        assertFalse("3 → 1 enters from the left", AskPager.forward(3, 1))
    }

    @Test
    fun samePageCountsAsForwardSoNoReverseFlash() {
        // Redraws of the same page must not animate as a reverse hop, otherwise a warning
        // banner appearing would slide the whole question backwards
        assertTrue("same page is forward", AskPager.forward(2, 2))
    }

    @Test
    fun mandatoryJumpUsesTheSameRule() {
        // A blocked submit jumps to the first blank question; that hop is forward whenever
        // the target is ahead, which is what makes the jump read as "go answer this one"
        assertFalse("jumping back to an earlier blank question", AskPager.forward(2, 0))
        assertTrue("jumping ahead to a later blank question", AskPager.forward(0, 2))
    }
}