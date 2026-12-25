/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22 12:52:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the shared horizontal drag gate that keeps slider drags from waking
 * the drawer host.
 */

package b.ai.ui.gesture

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HorizontalDragGateTest {

    @Test
    fun claimBlocksUntilSameTagReleases() {
        val a = Any()
        val b = Any()
        HorizontalDragGate.release(a)
        assertFalse(HorizontalDragGate.blocked)

        HorizontalDragGate.claim(a)
        assertTrue(HorizontalDragGate.blocked)

        // A different tag must not release a gate owned by someone else
        HorizontalDragGate.release(b)
        assertTrue(HorizontalDragGate.blocked)

        HorizontalDragGate.release(a)
        assertFalse(HorizontalDragGate.blocked)
    }

    @Test
    fun secondClaimTakesOverTheGate() {
        val a = Any()
        val b = Any()
        HorizontalDragGate.claim(a)
        HorizontalDragGate.claim(b)
        HorizontalDragGate.release(a)
        assertTrue(HorizontalDragGate.blocked)
        HorizontalDragGate.release(b)
        assertFalse(HorizontalDragGate.blocked)
    }
}