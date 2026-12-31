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
 * Instrumented tests for the protocol-level thinking wire contract.
 *
 * The contract these lock down: an unknown model name never means "send nothing". A closed
 * switch must carry the protocol's own disable value, and a relay that refuses the field must
 * be recognised so the client can retry without it and remember the endpoint.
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
class ThinkWireTest {

    private var before = ""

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
    fun unknownModelOffWritesStandardNoneInsteadOfNothing() {
        val body = JSONObject()
        assertTrue(ThinkWire.applyChat(body, "totally-unknown-model", false, 0, "medium", true))
        assertEquals("none", body.optString("reasoning_effort"))
        assertFalse(body.has("thinking"))
    }

    @Test
    fun unknownModelOnWritesThePickedEffort() {
        val body = JSONObject()
        assertTrue(ThinkWire.applyChat(body, "totally-unknown-model", true, 0, "high", true))
        assertEquals("high", body.optString("reasoning_effort"))
    }

    @Test
    fun aMatchedRuleStillWinsOverTheProtocolDefault() {
        val body = JSONObject()
        assertTrue(ThinkWire.applyChat(body, "deepseek-chat", false, 0, "medium", true))
        assertEquals("disabled", body.optJSONObject("thinking")?.optString("type"))
        assertFalse(body.has("reasoning_effort"))
    }

    @Test
    fun allowDefaultOffLeavesUnknownModelUntouched() {
        val body = JSONObject()
        assertFalse(ThinkWire.applyChat(body, "totally-unknown-model", false, 0, "medium", false))
        assertFalse(body.has("reasoning_effort"))
    }

    @Test
    fun responsesOffUsesTheNestedNoneEffort() {
        val body = JSONObject()
        ThinkWire.applyResponses(body, false, "medium")
        assertEquals("none", body.optJSONObject("reasoning")?.optString("effort"))
    }

    @Test
    fun responsesOnUsesThePickedEffort() {
        val body = JSONObject()
        ThinkWire.applyResponses(body, true, "high")
        assertEquals("high", body.optJSONObject("reasoning")?.optString("effort"))
    }

    @Test
    fun aRelayRejectingTheThinkingFieldIsRecognised() {
        val body = JSONObject().put("reasoning_effort", "none")
        val msg = "HTTP400: {\"error\":{\"message\":\"Unknown parameter: 'reasoning_effort'\",\"type\":\"invalid_request_error\"}}"
        assertTrue(ThinkWire.rejectedBy(msg, body))
    }

    @Test
    fun aGenericFailureIsNotTreatedAsAParameterRejection() {
        val body = JSONObject().put("reasoning_effort", "none")
        assertFalse(ThinkWire.rejectedBy("HTTP500: internal error", body))
        assertFalse(ThinkWire.rejectedBy("HTTP400: bad request", body))
        // Same error text but the request never carried a thinking field
        assertFalse(ThinkWire.rejectedBy("HTTP400: unknown parameter reasoning_effort", JSONObject()))
    }

    @Test
    fun aRejectedEndpointIsRememberedUntilReset() {
        val key = ThinkWire.key("https://relay.example/v1", "my-model")
        assertFalse(ThinkWire.skip(key))
        ThinkWire.reject(key)
        assertTrue(ThinkWire.skip(key))
        ThinkWire.reset()
        assertFalse(ThinkWire.skip(key))
    }
}