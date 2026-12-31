/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-28
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Guards the widened model spec table.
 *
 * Every current vendor line has to resolve to its own effort ladder while the older names keep the
 * ladder they always had, and the version split specs have to answer as their coarse family.
 */

package b.ai.net.api.llm

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.net.api.llm.think.ThinkAuto
import b.ai.net.api.llm.think.ThinkRules

@RunWith(AndroidJUnit4::class)
class ThinkSpecsTest {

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

    // Claude 4.6 drops xhigh, the newer lines keep all five tiers
    @Test
    fun claudeFourSixLosesTheXhighTier() {
        val labels = ThinkAuto.rule("claude-opus-4-6")?.levelList()?.map { it.label }
        assertEquals(listOf("low", "medium", "high", "max"), labels)
        assertEquals(5, ThinkAuto.rule("claude-opus-5-5")?.levelList()?.size)
        assertEquals("claude", ThinkAuto.familyOf("claude-opus-4-6"))
    }

    // Gemini 3 adds the minimal tier its predecessors never had
    @Test
    fun geminiThreeStartsWithMinimal() {
        val labels = ThinkAuto.rule("gemini-3-flash")?.levelList()?.map { it.label }
        assertEquals(listOf("minimal", "low", "medium", "high"), labels)
        // Gemini 2.5 keeps the three tier ladder
        assertEquals(3, ThinkAuto.rule("gemini-2.5-pro")?.levelList()?.size)
    }

    // Gemini 3.1 Pro and the 3.7 / 3.8 Flash line drop minimal, so they start on low
    @Test
    fun geminiLaterReleasesDropMinimal() {
        assertEquals(
            listOf("low", "medium", "high"),
            ThinkAuto.rule("gemini-3.1-pro")?.levelList()?.map { it.label },
        )
        assertEquals(3, ThinkAuto.rule("gemini-3.7-flash")?.levelList()?.size)
        assertEquals(3, ThinkAuto.rule("gemini-3.8-flash")?.levelList()?.size)
        assertEquals("gemini", ThinkAuto.familyOf("gemini-3.1-pro"))
    }

    // Grok splits by version: 4.6 reaches xhigh, 4.3 can still turn thinking off
    @Test
    fun grokVersionLaddersFollowTheRelease() {
        assertEquals(4, ThinkAuto.rule("grok-4.6")?.levelList()?.size)
        assertEquals(4, ThinkAuto.rule("grok-4.7")?.levelList()?.size)
        assertEquals(3, ThinkAuto.rule("grok-4.5")?.levelList()?.size)
        assertEquals(3, ThinkAuto.rule("grok-4.3")?.levelList()?.size)
        assertEquals(2, ThinkAuto.rule("grok-4")?.levelList()?.size)
        assertEquals("grok", ThinkAuto.familyOf("grok-4.6"))
    }

    // GPT-6.1 and newer refuse none, so closing writes the lowest real tier instead
    @Test
    fun gptSixVersionsThatRefuseNoneCloseOnLow() {
        val closed = JSONObject()
        assertTrue(ThinkRules.apply(closed, "gpt-6.3-astra", false, 0))
        assertEquals("low", closed.optString("reasoning_effort"))
        assertEquals(5, ThinkAuto.rule("gpt-6.3-astra")?.levelList()?.size)
        assertEquals("gpt-6", ThinkAuto.familyOf("gpt-6.3-astra"))
        assertTrue(ThinkAuto.persistent("gpt-6.3-astra"))

        // The original GPT-6 still accepts none
        val legacy = JSONObject()
        assertTrue(ThinkRules.apply(legacy, "gpt-6-sol", false, 0))
        assertEquals("none", legacy.optString("reasoning_effort"))
    }

    // GPT-6.1 Terra is the one 6.1 sibling that still accepts none, so closing writes none
    @Test
    fun gptSixOneTerraStillAcceptsNone() {
        val closed = JSONObject()
        assertTrue(ThinkRules.apply(closed, "gpt-6.1-terra", false, 0))
        assertEquals("none", closed.optString("reasoning_effort"))
        assertEquals(6, ThinkAuto.rule("gpt-6.1-terra")?.levelList()?.size)
        assertEquals("gpt-6", ThinkAuto.familyOf("gpt-6.1-terra"))
        assertTrue(ThinkAuto.persistent("gpt-6.1-terra"))

        // GPT-6.1 Sol still refuses none and falls back to the lowest real tier
        val sol = JSONObject()
        assertTrue(ThinkRules.apply(sol, "gpt-6.1-sol", false, 0))
        assertEquals("low", sol.optString("reasoning_effort"))
    }

    // Kimi K3 replaced the toggle with an effort field and can no longer stop thinking
    @Test
    fun kimiKThreeTakesAnEffortLadder() {
        val rule = ThinkAuto.rule("kimi-k3")
        assertEquals("reasoning_effort", rule?.path)
        assertEquals(3, rule?.levelList()?.size)
        assertEquals("kimi", ThinkAuto.familyOf("kimi-k3"))

        // K2 keeps the plain toggle
        assertEquals("thinking.type", ThinkAuto.rule("kimi-k2")?.path)
        assertEquals(5, ThinkAuto.rule("kimi-k3.2-flash")?.levelList()?.size)
    }

    // Doubao takes the depth on reasoning_effort while the toggle stays on thinking.type
    @Test
    fun doubaoPublishesItsSeedLadder() {
        val rule = ThinkAuto.rule("doubao-seed-2-1-pro")
        assertEquals("thinking.type", rule?.path)
        assertEquals(4, rule?.levelList()?.size)
        assertEquals(4, rule?.levelList()?.count { it.path == "reasoning_effort" })

        // Seed 2.1 stops at high, so the top rung is high and not ultra
        val body = JSONObject()
        assertTrue(ThinkRules.apply(body, "doubao-seed-2-1-pro", true, 4))
        assertEquals("high", body.optString("reasoning_effort"))
        assertEquals("doubao", ThinkAuto.familyOf("doubao-seed-2-1-pro"))
    }

    // Doubao splits by release: 2.0 spells its closed state as minimal, 2.2 publishes none
    @Test
    fun doubaoSplitsBySeedRelease() {
        val old = ThinkAuto.rule("doubao-seed-2-0-lite")!!
        assertEquals(3, old.levelList().size)

        val closed = JSONObject()
        assertTrue(ThinkRules.apply(closed, "doubao-seed-2-0-lite", false, 0))
        assertEquals("minimal", closed.optString("reasoning_effort"))

        val newer = ThinkAuto.rule("doubao-seed-2-2-turbo")!!
        assertEquals(
            listOf("none", "low", "high", "max"),
            newer.levelList().map { it.label },
        )
    }

    // DeepSeek and MiMo publish the five tier ladder every current vendor ships
    @Test
    fun deepSeekAndMimoPublishFiveTiers() {
        assertEquals(
            listOf("low", "medium", "high", "xhigh", "max"),
            ThinkAuto.rule("deepseek-chat")?.levelList()?.map { it.label },
        )
        assertEquals(5, ThinkAuto.rule("deepseek-v4.1-flash")?.levelList()?.size)
        assertEquals(5, ThinkAuto.rule("mimo-v2.6-pro")?.levelList()?.size)

        val body = JSONObject()
        assertTrue(ThinkRules.apply(body, "mimo-v2.6-pro", true, 5))
        assertEquals("max", body.optString("reasoning_effort"))
    }

    // Qwen 3.8 layers an effort tier on top of the boolean toggle
    @Test
    fun qwenThreeEightCarriesAnEffortTier() {
        val body = JSONObject()
        assertTrue(ThinkRules.apply(body, "qwen3.8-max", true, 3))
        assertEquals("xhigh", body.optString("reasoning_effort"))
        // A picked tier lands on the effort field only, the toggle path is skipped for it
        assertFalse(body.has("enable_thinking"))
        assertEquals("qwen", ThinkAuto.familyOf("qwen3.8-max"))

        // Older Qwen keeps the boolean only
        val plain = JSONObject()
        assertTrue(ThinkRules.apply(plain, "qwen3-32b", true, 2))
        assertEquals(false, plain.has("reasoning_effort"))
    }

    // GLM 5.2 can still be turned off, 5.3 and newer always think
    @Test
    fun glmVersionsSplitOnTheOffState() {
        val closed = JSONObject()
        assertTrue(ThinkRules.apply(closed, "glm-5.2", false, 0))
        assertEquals("disabled", closed.optJSONObject("thinking")?.optString("type"))

        val newer = JSONObject()
        assertTrue(ThinkRules.apply(newer, "glm-5.3", false, 0))
        assertEquals("low", newer.optString("reasoning_effort"))
        assertEquals(3, ThinkAuto.rule("glm-5.4")?.levelList()?.size)
    }

    // MiniMax M4 and Mistral round out the table with their own ladders
    @Test
    fun minimaxAndMistralHaveTheirOwnLadders() {
        assertEquals(5, ThinkAuto.rule("minimax-m4")?.levelList()?.size)
        assertEquals(5, ThinkAuto.rule("minimax-m3.1-flash")?.levelList()?.size)
        assertEquals("minimax", ThinkAuto.familyOf("minimax-m4"))
        assertEquals("thinking.type", ThinkAuto.rule("minimax-m3")?.path)

        assertEquals(3, ThinkAuto.rule("mistral-large-4")?.levelList()?.size)
        assertEquals(2, ThinkAuto.rule("mistral-medium-3-5")?.levelList()?.size)
    }
}