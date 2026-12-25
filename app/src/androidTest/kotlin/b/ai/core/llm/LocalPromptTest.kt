/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22 16:30:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * LocalPromptTest.kt — guards the prompt builder used by the local GGUF backend.
 *
 * Two regressions are pinned here: the system prompt must survive whole (it used to be cut to a
 * third of the budget, which silently dropped persona and tool rules), and history is what gets
 * trimmed when the context budget runs out.
 */

package b.ai.core.llm

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalPromptTest {

    private fun msgs(vararg pairs: Pair<String, String>): JSONArray = JSONArray().apply {
        pairs.forEach { (r, t) -> put(JSONObject().put("role", r).put("content", t)) }
    }

    @Test
    fun systemPromptSurvivesWhole() {
        val sys = "S".repeat(400)
        val out = LocalEngine.buildPrompt(
            msgs("system" to sys, "user" to "hi", "assistant" to "yo", "user" to "again")
        )
        assertEquals("system", out.first().first)
        assertEquals(sys, out.first().second)
        assertEquals(4, out.size)
    }

    @Test
    fun historyIsDroppedFirstWhenOverBudget() {
        val sys = "S".repeat(200)
        // Long filler turns must fall off the front while the newest one stays
        val out = LocalEngine.buildPrompt(
            msgs(
                "system" to sys,
                "user" to "old1".repeat(200),
                "assistant" to "old2".repeat(200),
                "user" to "new"
            )
        )
        assertEquals(sys, out.first().second)
        assertEquals("user" to "new", out.last())
        assertTrue(out.none { it.second.startsWith("old1") })
    }

    @Test
    fun theNewestTurnSurvivesAlone() {
        val out = LocalEngine.buildPrompt(
            msgs("user" to "x".repeat(Cfg.llmCtx * 4))
        )
        assertEquals(1, out.size)
        assertEquals("user", out.first().first)
        assertTrue(out.first().second.isNotEmpty())
    }

    @Test
    fun oversizedSystemPromptKeepsHeadAndTail() {
        val head = "H".repeat(300)
        val tail = "T".repeat(300)
        val out = LocalEngine.buildPrompt(
            msgs("system" to head + "M".repeat(6000) + tail, "user" to "hi")
        )
        val sys = out.first().second
        assertTrue(sys.startsWith("H"))
        assertTrue(sys.endsWith("T"))
        assertTrue(sys.contains("\n…\n"))
    }
}