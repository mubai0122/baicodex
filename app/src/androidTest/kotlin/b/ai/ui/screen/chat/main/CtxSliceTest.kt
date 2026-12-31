/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24 05:50:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
/**
 * Slice hit testing of the budget visual: a tap on the ring arc or on the gauge bar resolves the
 * token kind under the finger, keeps the per kind token counts right and never lands off the fill.
 */
package b.ai.ui.screen.chat.main
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.ui.screen.chat.main.input.CtxMix
class CtxSliceTest {
    // Half of the ring is filled: the cached slice on top, the fresh input slice after it
    private val half = CtxMix(cache = 0.25f, input = 0.25f, write = 0.0f, output = 0.0f)
    // A 300px box, the tap sits on the ring band, the angle runs clockwise from the top
    @Test
    fun ringTapResolvesTheSliceUnderTheFinger() {
        assertEquals(0, ctxRingTap(240f, 60f, 300f, half))
        assertEquals(1, ctxRingTap(240f, 240f, 300f, half))
    }
    // A tap inside the percent hole or outside the outer edge reports nothing
    @Test
    fun ringTapMissesOutsideTheBand() {
        assertEquals(-1, ctxRingTap(150f, 150f, 300f, half))
        assertEquals(-1, ctxRingTap(2f, 2f, 300f, half))
    }
    // The gap left after the filled arc reports nothing instead of a neighbouring slice
    @Test
    fun ringTapMissesTheEmptyPartOfTheArc() {
        assertEquals(-1, ctxRingTap(150f, 270f, 300f, half))
    }
    // The gauge bar maps a horizontal fraction straight to the slice order
    @Test
    fun barHitFollowsTheSliceOrder() {
        val mix = CtxMix(cache = 0.4f, input = 0.3f, write = 0.2f, output = 0.1f)
        assertEquals(0, ctxBarHit(0.1f, mix))
        assertEquals(1, ctxBarHit(0.5f, mix))
        assertEquals(2, ctxBarHit(0.8f, mix))
        assertEquals(3, ctxBarHit(0.98f, mix))
        assertEquals(-1, ctxBarHit(1.5f, mix))
    }
    // Token counts per slice come out of the same clamping the drawing uses
    @Test
    fun sliceTokensMatchTheClampedWeights() {
        assertEquals(400, ctxSliceTokens(0, 1000, 400, 100, 200))
        assertEquals(500, ctxSliceTokens(1, 1000, 400, 100, 200))
        assertEquals(100, ctxSliceTokens(2, 1000, 400, 100, 200))
        assertEquals(200, ctxSliceTokens(3, 1000, 400, 100, 200))
    }
    // Cache writes larger than the prompt remainder are clamped instead of going negative
    @Test
    fun sliceTokensClampAnOversizedCacheWrite() {
        assertEquals(0, ctxSliceTokens(1, 100, 80, 500, 0))
        assertEquals(20, ctxSliceTokens(2, 100, 80, 500, 0))
    }
    // Cache rate stays a bounded whole percent and never divides by a missing prompt
    @Test
    fun cacheRateStaysBounded() {
        assertEquals(50, ctxCacheRate(1000, 500))
        assertEquals(0, ctxCacheRate(0, 500))
        assertEquals(100, ctxCacheRate(100, 999))
        assertTrue(ctxSlicePct(300, 1000, 200) == 25)
    }
}