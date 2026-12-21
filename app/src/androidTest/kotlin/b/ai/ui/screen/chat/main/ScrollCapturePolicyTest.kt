/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22 02:05:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the scroll capture policy helpers used by the chat long screenshot path.
package b.ai.ui.screen.chat.main

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Pins the paging gate and the continuous gradient phase used during system scroll capture. */
@RunWith(AndroidJUnit4::class)
class ScrollCapturePolicyTest {

    // Reaching the top normally pages in the next batch of rounds
    @Test
    fun autoPageAllowedAtTopWhenNotCapturing() {
        assertTrue(captureAutoPage(index = 0, offset = 0, head = 10, capturing = false))
    }

    // While capturing, reaching the top must not page in more content or the capture never ends
    @Test
    fun autoPageBlockedWhileCapturing() {
        assertFalse(captureAutoPage(index = 0, offset = 0, head = 10, capturing = true))
    }

    // Paging only fires at the very top with rounds still hidden
    @Test
    fun autoPageRequiresTopAndHead() {
        assertFalse(captureAutoPage(index = 1, offset = 0, head = 10, capturing = false))
        assertFalse(captureAutoPage(index = 0, offset = 8, head = 10, capturing = false))
        assertFalse(captureAutoPage(index = 0, offset = 0, head = 0, capturing = false))
    }

    // The scroll phase is continuous across an item boundary: end of item i equals start of i + 1
    @Test
    fun scrollPhaseIsContinuousAtItemBoundary() {
        val endOfItem = capturePhaseOf(index = 3, offset = 100, size = 100)
        val startOfNext = capturePhaseOf(index = 4, offset = 0, size = 100)
        assertEquals(4f, endOfItem, 0.0001f)
        assertEquals(endOfItem, startOfNext, 0.0001f)
    }

    // Zero or missing sizes must not divide by zero, and the fraction stays clamped
    @Test
    fun scrollPhaseToleratesDegenerateSizes() {
        assertEquals(2f, capturePhaseOf(index = 2, offset = 40, size = 0), 0.0001f)
        assertEquals(2f, capturePhaseOf(index = 2, offset = 40, size = -5), 0.0001f)
        assertEquals(2f, capturePhaseOf(index = 2, offset = 999, size = 100), 0.0001f)
    }

    // The gradient shift grows with the phase and stays continuous for a small scroll delta
    @Test
    fun gradientShiftIsContinuous() {
        val h = 2400f
        val a = captureGradientShift(capturePhaseOf(index = 5, offset = 49, size = 100), h)
        val b = captureGradientShift(capturePhaseOf(index = 5, offset = 51, size = 100), h)
        assertTrue(b > a)
        assertEquals(2f * h / 3f / 100f, b - a, 0.01f)
    }
}
