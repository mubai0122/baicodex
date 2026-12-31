/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-26
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
/**
 * Pins the persistent reason mode wire contract.
 *
 * The mode is not another tier on the ladder: the endpoint owns the budget, so the request body
 * must carry no thinking field at all. Every protocol path is checked for that omission, and the
 * capability bit is checked so the switch never shows up on a family that cannot use it.
 */
package b.ai.net.api.llm
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.io.Prefs
import b.ai.core.model.chat.opt.Thinking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.net.api.llm.think.ThinkAuto
import b.ai.net.api.llm.think.ThinkCaps
import b.ai.net.api.llm.think.ThinkWire
@RunWith(AndroidJUnit4::class)
class ThinkPersistentTest {
    private var persistentBefore = false
    private var effortBefore = "medium"
    private var levelBefore = 0
    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        persistentBefore = Cfg.thinkPersistent
        effortBefore = Cfg.thinkEffort
        levelBefore = Cfg.thinkLevel
        ThinkWire.reset()
    }
    @After
    fun tearDown() {
        Cfg.thinkPersistent = persistentBefore
        Cfg.thinkEffort = effortBefore
        Cfg.thinkLevel = levelBefore
        ThinkWire.reset()
    }
    // Chat protocol: no reasoning_effort, even though the ladder would normally write one
    @Test
    fun chatProtocolOmitsEveryThinkingField() {
        val body = JSONObject().put("reasoning_effort", "high").put("messages", org.json.JSONArray())
        assertTrue(
            ThinkWire.applyChat(
                body, "gpt-6.3-astra", think = true, level = 5, effort = "max",
                allowDefault = true, persistent = true,
            ),
        )
        assertFalse("persistent mode must not send a tier", body.has("reasoning_effort"))
        assertFalse(body.has("reasoning"))
        assertFalse(body.has("thinking"))
        assertFalse(body.has("thinking_budget"))
    }
    // Responses protocol: the whole reasoning object goes away, not just its effort
    @Test
    fun responsesProtocolDropsTheReasoningObject() {
        val body = JSONObject().put("reasoning", JSONObject().put("effort", "high"))
        ThinkWire.applyResponses(
            body, think = true, effort = "max", persistent = true,
        )
        assertFalse(body.has("reasoning"))
        assertFalse(body.has("reasoning_effort"))
    }
    // OpenRouter path is short circuited too, otherwise the unified object would come back
    @Test
    fun openRouterPathIsAlsoShortCircuited() {
        val body = JSONObject()
        val caps = ThinkCaps.Caps(listOf("low", "medium", "high"), false, "high", true, true)
        assertTrue(
            ThinkWire.applyChat(
                body, "openai/gpt-6.3-astra", think = true, level = 3, effort = "high",
                allowDefault = true, openRouter = true, caps = caps, persistent = true,
            ),
        )
        assertFalse(body.has("reasoning"))
        assertFalse(body.has("reasoning_effort"))
    }
    // The omit helper is the single place that knows the field list, so it must clear all six
    @Test
    fun omitClearsEveryKnownField() {
        val body = JSONObject()
        ThinkWire.FIELDS.forEach { body.put(it, "x") }
        ThinkWire.omit(body)
        ThinkWire.FIELDS.forEach { assertFalse("$it must be gone", body.has(it)) }
        // Reserved keys such as model stay untouched
        body.put("model", "gpt-6.3-astra")
        ThinkWire.omit(body)
        assertEquals("gpt-6.3-astra", body.optString("model"))
    }
    // Only the family that publishes the mode offers it
    @Test
    fun capabilityBitFollowsTheFamilyTable() {
        assertTrue(Thinking.persistent("gpt-6.3-astra"))
        assertTrue(Thinking.persistent("gpt-6"))
        assertFalse(Thinking.persistent("gpt-5.6"))
        assertFalse(Thinking.persistent("deepseek-chat"))
        assertFalse(Thinking.persistent(""))
        assertTrue(ThinkAuto.persistent("gpt-6.3-astra"))
        assertEquals("gpt-6", ThinkAuto.familyOf("gpt-6.3-astra"))
    }
    // The switch has to survive a restart, because a long run must not lose it mid flight
    @Test
    fun switchIsPersistedInPrefs() {
        Cfg.thinkPersistent = true
        val p = Prefs.get(ApplicationProvider.getApplicationContext())
        assertTrue("think_persistent must be written", p.getBoolean("think_persistent", false))
        Cfg.thinkPersistent = false
        assertFalse(p.getBoolean("think_persistent", true))
    }
}