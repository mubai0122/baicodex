/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23 03:05:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Ring percent number: counts up past a full budget instead of clamping, safe against a
 * missing budget, and scales its font with the ring diameter.
 */

package b.ai.ui.screen.chat.main

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test
import b.ai.ui.screen.chat.main.input.ctxOverBudget
import b.ai.ui.screen.chat.main.input.ctxPctOf
import b.ai.ui.screen.chat.main.input.ringPctFontOf

class CtxPctTest {

    @Test
    fun roundsDownToWholePercent() {
        assertEquals(43, ctxPctOf(430, 1000))
        assertEquals(100, ctxPctOf(1000, 1000))
    }

    // Overspending keeps counting up instead of clamping at 100
    @Test
    fun keepsCountingPastFullBudget() {
        assertEquals(250, ctxPctOf(2500, 1000))
        assertEquals(101, ctxPctOf(1010, 1000))
    }

    // Exactly a full budget is not over yet; one token past it is
    @Test
    fun overBudgetOnlyPastFullBudget() {
        assertEquals(false, ctxOverBudget(1000, 1000))
        assertEquals(true, ctxOverBudget(1001, 1000))
        assertEquals(false, ctxOverBudget(500, 0))
    }

    // No budget configured means no percentage rather than a division by zero
    @Test
    fun zeroBudgetReadsZero() {
        assertEquals(0, ctxPctOf(500, 0))
        assertEquals(0, ctxPctOf(0, 0))
    }

    // Huge token counts must not overflow the Int multiplication
    @Test
    fun largeCountsDoNotOverflow() {
        assertEquals(50, ctxPctOf(1_000_000_000, 2_000_000_000))
    }

    // The number inside the ring scales with the diameter and keeps a legible floor
    @Test
    fun ringNumberScalesWithDiameter() {
        assertEquals(7.6f, ringPctFontOf(20.dp).value, 0.01f)
        assertEquals(6.5f, ringPctFontOf(14.dp).value, 0.01f)
    }
} //budget percent tests