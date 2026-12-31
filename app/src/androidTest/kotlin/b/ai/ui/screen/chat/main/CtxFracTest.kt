/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24 15:12:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
/**
 * Fill ratio shared by the big ring and the gauge bar: clamped to a full track past the budget and
 * safe when no budget is configured.
 */
package b.ai.ui.screen.chat.main
import org.junit.Assert.assertEquals
import org.junit.Test
import b.ai.ui.screen.chat.main.input.ctxFracOf
class CtxFracTest {
    @Test
    fun ratioFollowsTokensOverBudget() {
        assertEquals(0.25f, ctxFracOf(250, 1000), 0.0001f)
        assertEquals(1f, ctxFracOf(1000, 1000), 0.0001f)
    }
    // Overspending fills the whole bar instead of overflowing it
    @Test
    fun overspendClampsToFullTrack() {
        assertEquals(1f, ctxFracOf(3500, 1000), 0.0001f)
    }
    // A missing budget draws an empty track, never a NaN or a crash
    @Test
    fun missingBudgetDrawsEmptyTrack() {
        assertEquals(0f, ctxFracOf(500, 0), 0.0001f)
        assertEquals(0f, ctxFracOf(0, 0), 0.0001f)
    }
}