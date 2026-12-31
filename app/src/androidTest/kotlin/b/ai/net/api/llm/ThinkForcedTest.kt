/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-18
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for mandatory-thinking endpoints.
 *
 * A model like GLM-5.3 keeps reasoning no matter what the request says. The wire cannot
 * switch that off, so the contract is: notice it from the reply, remember it, ask for the
 * lowest effort tier instead of a meaningless "none", and never report success blindly.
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
import b.ai.net.api.llm.think.ThinkWire

@RunWith(AndroidJUnit4::class)
class ThinkForcedTest {

    private var before = ""
    private val base = "https://relay.example/v1"
    private val model = "glm-5.3-flash-uncensored"

    @Before
    fun setUp() {
        before = Cfg.thinkRules
        Cfg.thinkRules = ""
        ThinkWire.reset()
    }

    @After
    fun tearDown() {
        Cfg.thinkRules = before
        ThinkWire.reset()
    }

    @Test
    fun aReplyThatStillReasonsWithTheSwitchOffMarksTheEndpointForced() {
        assertFalse(ThinkWire.forced(base, model))
        val reply = JSONObject().put("content", "hi").put("reasoning_content", "let me think")
        ThinkWire.observe(base, model, false, reply)
        assertTrue(ThinkWire.forced(base, model))
    }

    @Test
    fun aReplyWithoutReasoningClearsTheForcedFlag() {
        ThinkWire.observe(base, model, false, JSONObject().put("reasoning_content", "trace"))
        assertTrue(ThinkWire.forced(base, model))
        ThinkWire.observe(base, model, false, JSONObject().put("content", "hi"))
        assertFalse(ThinkWire.forced(base, model))
    }

    @Test
    fun anOpenSwitchNeverMarksTheEndpoint() {
        val reply = JSONObject().put("reasoning_content", "trace")
        ThinkWire.observe(base, model, true, reply)
        assertFalse(ThinkWire.forced(base, model))
    }

    @Test
    fun aForcedEndpointAsksForTheLowestTierInsteadOfNone() {
        val body = JSONObject()
        ThinkWire.applyChat(body, "totally-unknown-model", false, 0, "medium", true, true, "low")
        assertEquals("low", body.optString("reasoning_effort"))
    }

    @Test
    fun aNormalEndpointStillSendsNoneWhenOff() {
        val body = JSONObject()
        ThinkWire.applyChat(body, "totally-unknown-model", false, 0, "medium", true, false, "low")
        assertEquals(ThinkWire.NONE, body.optString("reasoning_effort"))
    }

    @Test
    fun theResponsesPathHonoursForcedToo() {
        val body = JSONObject()
        ThinkWire.applyResponses(body, false, "medium", true, "low")
        assertEquals("low", body.optJSONObject("reasoning")?.optString("effort"))

        val normal = JSONObject()
        ThinkWire.applyResponses(normal, false, "medium")
        assertEquals(ThinkWire.NONE, normal.optJSONObject("reasoning")?.optString("effort"))
    }

    @Test
    fun resetClearsForcedState() {
        ThinkWire.observe(base, model, false, JSONObject().put("reasoning_content", "trace"))
        assertTrue(ThinkWire.forced(base, model))
        ThinkWire.reset()
        assertFalse(ThinkWire.forced(base, model))
        // No lingering key leaks into a plain body
        val body = JSONObject()
        ThinkWire.applyChat(body, model, false, 0, "medium", true, false, "low")
        assertEquals(ThinkWire.NONE, body.optString("reasoning_effort"))
    }
}