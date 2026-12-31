/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the OpenRouter model catalog parsing and tier clamping.
 */

package b.ai.net.api.llm

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.net.api.llm.think.ThinkCaps

@RunWith(AndroidJUnit4::class)
class ThinkCapsTest {

    @After
    fun tearDown() = ThinkCaps.reset()

    private val catalog = """
        {"data":[
          {"id":"anthropic/claude-sonnet-5.5",
           "supported_parameters":["reasoning","include_reasoning","reasoning_effort"],
           "reasoning":{"mandatory":true,"default_effort":"high",
             "supported_efforts":["max","high","medium","low"]}},
          {"id":"openai/gpt-5.6-sol",
           "supported_parameters":["reasoning"],
           "reasoning":{"mandatory":false,"default_enabled":true,"default_effort":"medium",
             "supported_efforts":["max","xhigh","high","medium","low","none"]}},
          {"id":"plain/no-reasoning"}
        ]}
    """.trimIndent()

    @Test
    fun parseReadsMandatoryAndSupportedEfforts() {
        val map = ThinkCaps.parse(catalog)
        val claude = map["anthropic/claude-sonnet-5.5"]
        assertNotNull(claude)
        assertTrue(claude!!.mandatory)
        assertTrue(claude.hasReasoning)
        // Effort tiers come back in escalation order, not the catalog order
        assertEquals(listOf("low", "medium", "high", "max"), claude.efforts)
        val gpt = map["openai/gpt-5.6-sol"]!!
        assertFalse(gpt.mandatory)
        assertEquals("medium", gpt.defaultEffort)
        assertEquals(listOf("none", "low", "medium", "high", "xhigh", "max"), gpt.efforts)
        assertFalse(map["plain/no-reasoning"]!!.hasReasoning)
    }

    @Test
    fun clampMovesUnsupportedTiersToTheNearestAllowedOne() {
        val caps = ThinkCaps.parse(catalog)["anthropic/claude-sonnet-5.5"]
        assertEquals("high", ThinkCaps.clamp(caps, "high"))
        // Sonnet 5.5 does not accept xhigh: step up to the first tier above it
        assertEquals("max", ThinkCaps.clamp(caps, "xhigh"))
        // Below the lowest listed tier: "none" is not accepted, step up to "low"
        assertEquals("low", ThinkCaps.clamp(caps, "none"))
        // Unknown caps leave the requested value untouched
        assertEquals("medium", ThinkCaps.clamp(null, "medium"))
    }

    @Test
    fun lowestPicksTheModelMinimumAndFallsBack() {
        val caps = ThinkCaps.parse(catalog)["anthropic/claude-sonnet-5.5"]
        assertEquals("low", ThinkCaps.lowest(caps, "none"))
        assertEquals("none", ThinkCaps.lowest(null, "none"))
    }

    @Test
    fun cacheIsKeyedByBaseAndModelAndResetClearsIt() {
        val base = "https://openrouter.ai/api/v1"
        ThinkCaps.learn(base, ThinkCaps.parse(catalog))
        assertNotNull(ThinkCaps.get(base, "anthropic/claude-sonnet-5.5"))
        // Trailing slash and letter case do not matter
        assertNotNull(ThinkCaps.get("https://openrouter.ai/api/v1/", "ANTHROPIC/CLAUDE-SONNET-5.5"))
        ThinkCaps.reset()
        assertNull(ThinkCaps.get(base, "anthropic/claude-sonnet-5.5"))
    }

    @Test
    fun onlyOpenRouterHostsAreTreatedAsOpenRouter() {
        assertTrue(ThinkCaps.isOpenRouter("https://openrouter.ai/api/v1"))
        assertFalse(ThinkCaps.isOpenRouter("https://api.openai.com/v1"))
    }

    @Test
    fun fetchClaimIsRateLimitedPerBase() {
        val base = "https://openrouter.ai/api/v1"
        assertTrue(ThinkCaps.claimFetch(base, 1_000L))
        assertFalse(ThinkCaps.claimFetch(base, 2_000L))
        // After the refresh window another catalog fetch is allowed
        assertTrue(ThinkCaps.claimFetch(base, 1_000L + 6 * 60 * 1000L))
    }
}