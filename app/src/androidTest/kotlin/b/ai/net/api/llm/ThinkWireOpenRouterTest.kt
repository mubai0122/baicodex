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
 * Pins the OpenRouter thinking shape on both protocols.
 *
 * The rules under test: one top level `reasoning` object, never a disable value on a mandatory
 * model, tiers clamped to the catalog, and the generic strip-retry path recognizes the
 * mandatory-reasoning 400.
 */

package b.ai.net.api.llm

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.net.api.llm.think.ThinkCaps
import b.ai.net.api.llm.think.ThinkWire

@RunWith(AndroidJUnit4::class)
class ThinkWireOpenRouterTest {

    @After
    fun tearDown() = ThinkWire.reset()

    private fun caps(mandatory: Boolean, efforts: List<String>) =
        ThinkCaps.Caps(efforts, mandatory, "high", true, true)

    @Test
    fun closedSwitchOmitsReasoningInsteadOfSendingNone() {
        val body = JSONObject()
        ThinkWire.applyChat(
            body, "anthropic/claude-sonnet-5.5", think = false, level = 1,
            effort = "medium", allowDefault = true, openRouter = true, caps = caps(false, listOf("low", "medium", "high"))
        )
        assertFalse(body.has("reasoning"))
        assertFalse(body.has("reasoning_effort"))
    }

    @Test
    fun openSwitchWritesUnifiedReasoningObjectWithClampedTier() {
        val body = JSONObject()
        ThinkWire.applyChat(
            body, "anthropic/claude-sonnet-5.5", think = true, level = 1,
            effort = "xhigh", allowDefault = true, openRouter = true,
            caps = caps(false, listOf("low", "medium", "high", "max"))
        )
        assertFalse(body.has("reasoning_effort"))
        assertEquals("max", body.getJSONObject("reasoning").optString("effort"))
    }

    @Test
    fun mandatoryModelUsesLowestTierWhenSwitchIsOff() {
        val body = JSONObject()
        ThinkWire.applyResponses(
            body, think = false, effort = "high", openRouter = true,
            caps = caps(true, listOf("low", "medium", "high"))
        )
        assertEquals("low", body.getJSONObject("reasoning").optString("effort"))
    }

    @Test
    fun openRouterSkipsVendorNameRules() {
        // "deepseek/" would hit the built-in deepseek rule and write thinking.type on a plain relay
        val body = JSONObject()
        ThinkWire.applyChat(
            body, "deepseek/deepseek-r1", think = true, level = 1,
            effort = "high", allowDefault = true, openRouter = true,
            caps = caps(false, listOf("high"))
        )
        assertFalse(body.has("thinking"))
        assertEquals("high", body.getJSONObject("reasoning").optString("effort"))
    }

    @Test
    fun mandatoryReasoning400TriggersTheStripRetry() {
        val body = JSONObject().put("reasoning", JSONObject().put("effort", "none"))
        val msg = "HTTP 400: {\"error\":{\"message\":\"Reasoning is mandatory for this endpoint and cannot be disabled.\"}}"
        assertTrue(ThinkWire.rejectedBy(msg, body))
    }

    @Test
    fun mandatoryReasoning400IgnoredWhenBodyHasNoThinkingField() {
        val body = JSONObject().put("model", "x")
        val msg = "HTTP 400: Reasoning is mandatory for this endpoint and cannot be disabled."
        assertFalse(ThinkWire.rejectedBy(msg, body))
    }
}