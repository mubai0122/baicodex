/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 09:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the real "thinking off" contract of the rule engine.
 *
 * Three regressions are covered, all of which used to make a closed switch keep sending
 * reasoning parameters: a rule with alwaysOn forcing thinking back on, builtin rules whose
 * offValue was empty so nothing was written at all, and the level picker ignoring the switch.
 */

package b.ai.net.api.llm

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.net.api.llm.think.ThinkRules

@RunWith(AndroidJUnit4::class)
class ThinkCloseTest {

    private var before = ""

    @Before
    fun setUp() {
        // Every case drives the rule table directly, so start from the builtins
        before = Cfg.thinkRules
        Cfg.thinkRules = ""
    }

    @After
    fun tearDown() {
        Cfg.thinkRules = before
    }

    /** Walk a dotted path; returns null when the key is absent at any level. */
    private fun at(body: JSONObject, path: String): Any? {
        var cur: JSONObject? = body
        val seg = path.split('.')
        for (i in 0 until seg.size - 1) {
            cur = cur?.optJSONObject(seg[i]) ?: return null
        }
        return cur?.opt(seg.last())
    }

    @Test
    fun closingWritesAnExplicitDisabledValueForDeepSeek() {
        val body = JSONObject()
        val done = ThinkRules.apply(body, "deepseek-chat", false, 0)
        assertTrue(done)
        assertEquals("disabled", at(body, "thinking.type"))
    }

    @Test
    fun closingAnOSeriesModelStillWritesTheLowestEffort() {
        // o3 / o4-mini used to carry an empty offValue, so nothing was sent and the server
        // kept reasoning because that is its default.
        val body = JSONObject()
        assertTrue(ThinkRules.apply(body, "o3-mini", false, 0))
        assertEquals("low", body.optString("reasoning_effort"))
    }

    @Test
    fun closingGptFiveWritesMinimal() {
        val body = JSONObject()
        assertTrue(ThinkRules.apply(body, "gpt-5", false, 0))
        assertEquals("minimal", body.optString("reasoning_effort"))
    }

    @Test
    fun closingGeminiAndGrokWriteLow() {
        val gemini = JSONObject()
        ThinkRules.apply(gemini, "gemini-2.5-pro", false, 0)
        assertEquals("low", gemini.optString("reasoning_effort"))

        val grok = JSONObject()
        ThinkRules.apply(grok, "grok-4", false, 0)
        assertEquals("low", grok.optString("reasoning_effort"))
    }

    @Test
    fun alwaysOnCannotOverrideTheChatSwitch() {
        // A user rule that asks to always think must still lose against an explicit close. The
        // values stay quoted on purpose: that is the shape an older build saved to disk, so the
        // load path still has to unquote them before they reach the request body.
        val rules = JSONArray().put(
            JSONObject()
                .put("id", "force")
                .put("on", true)
                .put("match", "contains")
                .put("pattern", "force-model")
                .put("path", "thinking.type")
                .put("onValue", "\"enabled\"")
                .put("offValue", "\"disabled\"")
                .put("alwaysOn", true)
        )
        Cfg.thinkRules = rules.toString()
        val body = JSONObject()
        assertTrue(ThinkRules.apply(body, "force-model", false, 0))
        assertEquals("disabled", at(body, "thinking.type"))
    }

    @Test
    fun openingStillWritesTheOnValue() {
        val body = JSONObject()
        assertTrue(ThinkRules.apply(body, "deepseek-chat", true, 0))
        assertEquals("enabled", at(body, "thinking.type"))
    }

    @Test
    fun unknownModelLeavesTheBodyUntouched() {
        val body = JSONObject()
        assertFalse(ThinkRules.apply(body, "totally-unknown-model", false, 0))
        assertNull(at(body, "reasoning_effort"))
        assertNull(at(body, "thinking.type"))
    }

    @Test
    fun aggregatorNamespacedModelMatchesTheDeepSeekRule() {
        // Regression: an aggregator model such as "deepseek/deepseek-v4.1-flash-1017-free"
        // used to miss every builtin rule, so closing thinking sent no field at all and the
        // server kept reasoning because that is its own default.
        val body = JSONObject()
        assertTrue(ThinkRules.apply(body, "deepseek/deepseek-v4.1-flash-1017-free", false, 0))
        assertEquals("disabled", at(body, "thinking.type"))

        val open = JSONObject()
        assertTrue(ThinkRules.apply(open, "deepseek/deepseek-v4.1-flash-1017-free", true, 0))
        assertEquals("enabled", at(open, "thinking.type"))
    }
}