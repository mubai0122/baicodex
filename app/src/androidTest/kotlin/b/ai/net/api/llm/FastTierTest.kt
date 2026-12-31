/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-27
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Guards the 2x usage tier written on requests.
 *
 * Only the GPT 6 Astra lines list a fast service tier, so the field has to stay off every other
 * model, stay off while the toggle is off, and be dropped again once a venue refuses it.
 */

package b.ai.net.api.llm

import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.net.api.llm.call.FastTier
import b.ai.net.api.llm.call.fastTierRejected
import b.ai.net.api.llm.call.fastTierSend
import b.ai.net.api.llm.call.fastTierSupported

@RunWith(AndroidJUnit4::class)
class FastTierTest {

    @Before
    fun setUp() {
        FastTier.reset()
    }

    @After
    fun tearDown() {
        FastTier.reset()
    }

    @Test
    fun theAstraModelsSupportTheFastTier() {
        assertTrue(fastTierSupported("gpt-6.3-astra"))
        assertTrue(fastTierSupported("gpt-6-astra"))
    }

    // The fast matrix covers the whole GPT-6 line, the eight variants that publish the tier
    @Test
    fun theWholeGptSixLineSupportsIt() {
        listOf(
            "gpt-6.3-astra",
            "gpt-6.2-astra",
            "gpt-6.2-sol",
            "gpt-6.1-sol",
            "gpt-6.1-terra",
            "gpt-6-astra",
            "gpt-6-sol",
            "gpt-6-luna",
        ).forEach { assertTrue(it, fastTierSupported(it)) }
    }

    @Test
    fun modelsOutsideTheMatrixDoNotSupportIt() {
        assertFalse(fastTierSupported("gpt-6.1-astra"))
        assertFalse(fastTierSupported("gpt-5.6"))
        assertFalse(fastTierSupported("gpt-5.1"))
        assertFalse(fastTierSupported("claude-opus-4-6"))
        assertFalse(fastTierSupported(""))
    }

    @Test
    fun matchingIgnoresCaseAndProviderPrefix() {
        assertTrue(fastTierSupported("openai/GPT-6.3-Astra"))
    }

    @Test
    fun theFieldIsOnlyWrittenWhenEveryGuardPasses() {
        assertTrue(fastTierSend("gpt-6.3-astra", on = true, blocked = false))
        assertFalse("toggle off", fastTierSend("gpt-6.3-astra", on = false, blocked = false))
        assertFalse("venue refused", fastTierSend("gpt-6.3-astra", on = true, blocked = true))
        assertFalse("model unsupported", fastTierSend("gpt-5.1", on = true, blocked = false))
    }

    @Test
    fun rejectedBodiesAreDetectedOnTheServiceTierField() {
        val body = JSONObject().put("service_tier", FastTier.TIER)
        assertTrue(fastTierRejected("HTTP 400: unknown field service_tier", body))
        assertFalse("no field on the body", fastTierRejected("HTTP 400: service_tier", JSONObject()))
        assertFalse("server error is not a rejection", fastTierRejected("HTTP 500: service_tier", body))
        assertFalse("unrelated field", fastTierRejected("HTTP 400: bad temperature", body))
    }

    @Test
    fun aRejectedVenueStaysBlockedForLaterRequests() {
        val body = JSONObject().put("service_tier", FastTier.TIER)
        assertFalse(FastTier.blocked("gpt-6.3-astra"))
        assertTrue(FastTier.noteReject("HTTP 400: service_tier unsupported", body, "gpt-6.3-astra"))
        assertTrue(FastTier.blocked("gpt-6.3-astra"))
        assertEquals(FastTier.TIER, body.optString("service_tier"))
    }
}