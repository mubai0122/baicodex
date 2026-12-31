/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the output token cap policy for all three request shapes.
 *
 * The contract the user asked for: an unset value never reaches a chat or responses body, and
 * the anthropic body, where the field is mandatory, carries the model ceiling instead of a
 * small constant that truncates long answers.
 */

package b.ai.net.api.llm

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.net.api.llm.call.MaxTok

@RunWith(AndroidJUnit4::class)
class MaxTokTest {

    // Default config, no cap switched on, leaves the field out of chat and responses
    @Test
    fun unsetCapStaysOutOfTheBody() {
        assertEquals("an unset cap must stay 0", 0, MaxTok.effective(0, false))
    }

    // An explicit cap is forwarded as is
    @Test
    fun explicitCapIsForwarded() {
        assertEquals(2048, MaxTok.effective(2048, false))
    }

    // Max mode is sold as sending no cap at all, so it must clear an explicit one too
    @Test
    fun maxModeSendsNoCap() {
        assertEquals("max mode must leave the field out", 0, MaxTok.effective(0, true))
        assertEquals("max mode wins over an explicit cap", 0, MaxTok.effective(1024, true))
        assertEquals("max mode wins over a big cap", 0, MaxTok.effective(20000, true))
    }

    // A negative value is treated as unset, never written as a negative cap
    @Test
    fun negativeValueCountsAsUnset() {
        assertEquals(0, MaxTok.effective(-5, false))
        assertEquals(0, MaxTok.effective(-5, true))
    }

    // Anthropic ceilings follow the published model generations
    @Test
    fun anthropicCeilingFollowsTheModelFamily() {
        assertEquals(128_000, MaxTok.anthropicCeiling("claude-opus-4-6"))
        assertEquals(128_000, MaxTok.anthropicCeiling("claude-sonnet-4-6"))
        assertEquals(64_000, MaxTok.anthropicCeiling("claude-sonnet-4-5"))
        assertEquals(64_000, MaxTok.anthropicCeiling("claude-haiku-4-5-20251001"))
        assertEquals(128_000, MaxTok.anthropicCeiling("claude-4-6-sonnet"))
    }

    // An unknown name keeps the safe fallback instead of a guessed generation
    @Test
    fun unknownModelFallsBackToTheSafeCeiling() {
        assertEquals(MaxTok.FALLBACK, MaxTok.anthropicCeiling("claude-instant-1"))
        assertEquals(MaxTok.FALLBACK, MaxTok.anthropicCeiling("some-relay-alias"))
        assertEquals(MaxTok.FALLBACK, MaxTok.anthropicCeiling(""))
    }

    // The anthropic body always carries a value, an explicit cap wins over the ceiling
    @Test
    fun anthropicAlwaysWritesAValue() {
        assertEquals(128_000, MaxTok.anthropic(0, false, "claude-opus-4-6"))
        assertEquals(2048, MaxTok.anthropic(2048, false, "claude-opus-4-6"))
    }

    // Max mode falls back to the model ceiling, never to a small constant
    @Test
    fun anthropicMaxModeKeepsTheModelCeiling() {
        assertEquals(128_000, MaxTok.anthropic(0, true, "claude-opus-4-6"))
        assertEquals(128_000, MaxTok.anthropic(4096, true, "claude-opus-4-6"))
        assertEquals(
            MaxTok.FALLBACK,
            MaxTok.anthropic(0, true, "some-relay-alias"),
        )
    }

    // After a venue refused the guessed ceiling the safe value is used instead
    @Test
    fun refusedCeilingFallsBackToTheSafeOne() {
        assertEquals(
            MaxTok.SAFE,
            MaxTok.anthropic(0, false, "claude-opus-4-6", blocked = true),
        )
        assertEquals(
            "an explicit cap still wins after a rejection",
            2048,
            MaxTok.anthropic(2048, false, "claude-opus-4-6", blocked = true),
        )
    }

    // Only a 400 naming max_tokens counts as a ceiling rejection
    @Test
    fun rejectionNeedsBothStatusCodeAndFieldName() {
        assertTrue(MaxTok.anthropicRejected("HTTP 400: max_tokens: value too large"))
        assertTrue(MaxTok.anthropicRejected("http400 bad request: invalid max_tokens"))
        assertFalse(MaxTok.anthropicRejected("HTTP 400: invalid temperature"))
        assertFalse(MaxTok.anthropicRejected("HTTP 500: max_tokens overloaded"))
        assertFalse(MaxTok.anthropicRejected("网络错误: timeout"))
    }

    // The thinking budget must stay strictly below max_tokens or the api answers 400
    @Test
    fun thinkingBudgetStaysBelowTheCap() {
        val budget = MaxTok.budget(8192)
        assertTrue("budget must stay under the cap", budget < 8192)
        assertTrue("budget must clear the api minimum", budget >= MaxTok.BUDGET_MIN)
        val big = MaxTok.budget(128_000)
        assertTrue("a big ceiling keeps the budget modest", big <= 4096)
    }

    // A tiny cap never yields a budget at or above the cap, nor a negative number
    @Test
    fun tinyCapYieldsALegalBudget() {
        assertEquals(1, MaxTok.budget(2))
        assertTrue("the budget must stay under a small cap", MaxTok.budget(1024) < 1024)
    }
}