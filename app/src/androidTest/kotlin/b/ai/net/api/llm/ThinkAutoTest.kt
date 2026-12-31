/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22 12:50:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the model family auto detection that replaced the hardcoded rule list.
 *
 * Every vendor in the field matrix must resolve to its request field from the model name alone,
 * and an unknown model must stay untouched so the protocol fallback keeps owning it.
 */

package b.ai.net.api.llm

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.net.api.llm.think.ThinkAuto
import b.ai.net.api.llm.think.ThinkRules

@RunWith(AndroidJUnit4::class)
class ThinkAutoTest {

    private var before = ""

    @Before
    fun setUp() {
        before = Cfg.thinkRules
        Cfg.thinkRules = ""
    }

    @After
    fun tearDown() {
        Cfg.thinkRules = before
    }

    @Test
    fun familyFieldsAreDetectedFromModelName() {
        assertEquals("thinking.type", ThinkAuto.fieldOf("deepseek-chat"))
        assertEquals("thinking.type", ThinkAuto.fieldOf("deepseek/deepseek-v4.1-flash"))
        assertEquals("enable_thinking", ThinkAuto.fieldOf("qwen3-32b"))
        assertEquals("thinking.type", ThinkAuto.fieldOf("kimi-k2"))
        assertEquals("thinking.type", ThinkAuto.fieldOf("glm-4.6"))
        assertEquals("reasoning_effort", ThinkAuto.fieldOf("mimo-v2"))
        assertEquals("reasoning_effort", ThinkAuto.fieldOf("gpt-5"))
        assertEquals("reasoning_effort", ThinkAuto.fieldOf("o3-mini"))
        assertEquals("reasoning_effort", ThinkAuto.fieldOf("gemini-2.5-pro"))
        assertEquals("reasoning_effort", ThinkAuto.fieldOf("grok-4"))
        assertEquals("thinking.type", ThinkAuto.fieldOf("claude-sonnet-4-5"))
        assertEquals("enable_thinking", ThinkAuto.fieldOf("ernie-4.5-turbo"))
    }

    @Test
    fun unknownModelHasNoAutoField() {
        assertNull(ThinkAuto.fieldOf("totally-unknown-model"))
        assertNull(ThinkAuto.idOf(""))
    }

    @Test
    fun autoRulesCoverEveryNamedFamily() {
        val ids = ThinkAuto.rules().map { it.id }.toSet()
        listOf(
            "auto-deepseek", "auto-mimo", "auto-kimi", "auto-qwen", "auto-glm",
            "auto-o-series", "auto-gpt-6", "auto-gpt-5.6", "auto-gpt-5.5", "auto-gpt-5.1",
            "auto-gpt-5", "auto-claude", "auto-gemini", "auto-grok"
        ).forEach { assertTrue(it, ids.contains(it)) }
    }

    // The GPT-5 line narrows by version, the narrowest name has to win the lookup
    @Test
    fun gptFiveLineLaddersAreSplitByVersion() {
        assertEquals(6, ThinkAuto.rule("gpt-6")?.levelList()?.size)
        assertEquals(6, ThinkAuto.rule("gpt-5.6")?.levelList()?.size)
        assertEquals(5, ThinkAuto.rule("gpt-5.5")?.levelList()?.size)
        assertEquals(5, ThinkAuto.rule("gpt-5.4")?.levelList()?.size)
        assertEquals(5, ThinkAuto.rule("gpt-5.2-codex")?.levelList()?.size)
        assertEquals(4, ThinkAuto.rule("gpt-5.1")?.levelList()?.size)
        assertEquals(3, ThinkAuto.rule("gpt-5")?.levelList()?.size)
    }

    // DeepSeek takes the picked tier on reasoning_effort while the toggle stays on thinking.type
    @Test
    fun deepSeekPickedTierWritesReasoningEffort() {
        assertEquals(5, ThinkAuto.rule("deepseek-chat")?.levelList()?.size)

        val body = JSONObject()
        assertTrue(ThinkRules.apply(body, "deepseek-chat", true, 3))
        assertEquals("high", body.optString("reasoning_effort"))
        assertNull(body.optJSONObject("thinking"))

        val top = JSONObject()
        assertTrue(ThinkRules.apply(top, "deepseek-chat", true, 5))
        assertEquals("max", top.optString("reasoning_effort"))

        val off = JSONObject()
        assertTrue(ThinkRules.apply(off, "deepseek-chat", false, 2))
        assertEquals("disabled", off.optJSONObject("thinking")?.optString("type"))
        assertFalse(off.has("reasoning_effort"))
    }

    // Claude exposes five tiers and a picked tier lands on reasoning_effort
    @Test
    fun claudePickedTierWritesReasoningEffort() {
        val rule = ThinkAuto.rule("claude-opus-5-5")!!
        assertEquals(5, rule.levelList().size)

        val body = JSONObject()
        assertTrue(ThinkRules.apply(body, "claude-opus-5-5", true, 5))
        assertEquals("max", body.optString("reasoning_effort"))
        assertNull(body.optJSONObject("thinking"))

        // Claude 4.5 stops one tier below max
        assertEquals(3, ThinkAuto.rule("claude-sonnet-4-5")?.levelList()?.size)
    }

    // The closed state of the GPT-5 line follows the lowest tier the version still accepts
    @Test
    fun gptFiveLineCloseValueFollowsTheVersion() {
        val six = JSONObject()
        assertTrue(ThinkRules.apply(six, "gpt-5.6", false, 0))
        assertEquals("none", six.optString("reasoning_effort"))

        val four = JSONObject()
        assertTrue(ThinkRules.apply(four, "gpt-5.1", false, 0))
        assertEquals("none", four.optString("reasoning_effort"))
    }

    @Test
    fun autoDetectionDrivesTheRuleEngine() {
        val deepseek = JSONObject()
        assertTrue(ThinkRules.apply(deepseek, "deepseek-chat", false, 0))
        assertEquals("disabled", deepseek.optJSONObject("thinking")?.optString("type"))

        val qwen = JSONObject()
        assertTrue(ThinkRules.apply(qwen, "qwen3-32b", true, 0))
        assertTrue(qwen.optBoolean("enable_thinking"))

        val kimi = JSONObject()
        assertTrue(ThinkRules.apply(kimi, "kimi-k2", true, 0))
        assertEquals("enabled", kimi.optJSONObject("thinking")?.optString("type"))

        val mimo = JSONObject()
        assertTrue(ThinkRules.apply(mimo, "mimo-v2", false, 0))
        assertEquals("low", mimo.optString("reasoning_effort"))

        val gpt = JSONObject()
        assertTrue(ThinkRules.apply(gpt, "gpt-5", false, 0))
        assertEquals("minimal", gpt.optString("reasoning_effort"))

        val gemini = JSONObject()
        assertTrue(ThinkRules.apply(gemini, "gemini-2.5-pro", false, 0))
        assertEquals("low", gemini.optString("reasoning_effort"))

        val grok = JSONObject()
        assertTrue(ThinkRules.apply(grok, "grok-4", false, 0))
        assertEquals("low", grok.optString("reasoning_effort"))
    }

    @Test
    fun unknownModelLeavesTheBodyUntouched() {
        val body = JSONObject()
        assertFalse(ThinkRules.apply(body, "totally-unknown-model", false, 0))
        assertNull(body.optJSONObject("thinking"))
        assertFalse(body.has("reasoning_effort"))
    }

    @Test
    fun autoRuleKeepsGrokTwoLevelShape() {
        val rule = ThinkAuto.rule("grok-4")
        assertEquals(2, rule?.levelList()?.size)
    }
}