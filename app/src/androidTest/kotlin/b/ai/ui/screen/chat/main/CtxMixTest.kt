/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24 01:35:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
/**
 * Arc split of the budget visual: cached input, fresh input, cache write and output each get a
 * slice that sums back to the filled ratio and never exceeds the drawn arc.
 */
package b.ai.ui.screen.chat.main
import org.junit.Assert.assertEquals
import org.junit.Test
import b.ai.ui.screen.chat.main.input.ctxMixOf
import b.ai.ui.screen.chat.main.input.ctxPctLabel
class CtxMixTest {
    // 40 cached + 20 written + 40 fresh input against 100 output over a half filled arc
    @Test
    fun slicesSplitTheFilledArc() {
        val m = ctxMixOf(prompt = 100, cached = 40, completion = 100, cacheWrite = 20, frac = 0.5f)
        assertEquals(0.10f, m.cache, 0.0001f)
        assertEquals(0.05f, m.write, 0.0001f)
        assertEquals(0.10f, m.input, 0.0001f)
        assertEquals(0.25f, m.output, 0.0001f)
    }
    // The four slices must add up to exactly the filled part of the arc
    @Test
    fun slicesSumToTheFilledRatio() {
        val m = ctxMixOf(prompt = 700, cached = 200, completion = 300, cacheWrite = 100, frac = 0.8f)
        assertEquals(0.8f, m.cache + m.input + m.write + m.output, 0.0001f)
    }
    // A cached value above prompt is clamped so the fresh slice never goes negative
    @Test
    fun cachedIsClampedToPrompt() {
        val m = ctxMixOf(prompt = 50, cached = 900, completion = 50, cacheWrite = 0, frac = 1f)
        assertEquals(0.5f, m.cache, 0.0001f)
        assertEquals(0f, m.write, 0.0001f)
        assertEquals(0f, m.input, 0.0001f)
        assertEquals(0.5f, m.output, 0.0001f)
    }
    // Writes are clipped into what is left of the prompt budget after the cached read part
    @Test
    fun cacheWriteIsClampedToThePromptRemainder() {
        val m = ctxMixOf(prompt = 100, cached = 60, completion = 100, cacheWrite = 400, frac = 1f)
        assertEquals(0.3f, m.cache, 0.0001f)
        assertEquals(0.2f, m.write, 0.0001f)
        assertEquals(0f, m.input, 0.0001f)
        assertEquals(0.5f, m.output, 0.0001f)
    }
    // No recorded usage yet paints the whole arc as fresh input
    @Test
    fun emptyUsagePaintsFreshInput() {
        val m = ctxMixOf(prompt = 0, cached = 0, completion = 0, cacheWrite = 0, frac = 0.3f)
        assertEquals(0f, m.cache, 0.0001f)
        assertEquals(0f, m.write, 0.0001f)
        assertEquals(0.3f, m.input, 0.0001f)
        assertEquals(0f, m.output, 0.0001f)
    }
    // An empty budget leaves every slice empty instead of dividing by zero
    @Test
    fun emptyBudgetHasNoSlices() {
        val m = ctxMixOf(prompt = 100, cached = 20, completion = 30, cacheWrite = 10, frac = 0f)
        assertEquals(0f, m.cache, 0.0001f)
        assertEquals(0f, m.write, 0.0001f)
        assertEquals(0f, m.input, 0.0001f)
        assertEquals(0f, m.output, 0.0001f)
    }
    // The percent label always carries the sign so the ratio reads unambiguously
    @Test
    fun percentLabelCarriesTheSign() {
        assertEquals("25%", ctxPctLabel(250, 1000))
        assertEquals("0%", ctxPctLabel(0, 0))
    }
}