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
 * Pins the rate limiter's pure planning step and the RPM / TPM conversion.
 *
 * The sliding window arithmetic is easy to get off by one: a full window must wait for the
 * oldest entry to expire, and a single request bigger than the whole TPM budget must wait for
 * the window to drain. These tests cover both without touching the network or sleeping.
 */

package b.ai.net.api.llm

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.net.api.llm.call.RateSpec
import b.ai.net.api.llm.call.ratePlanWait

@RunWith(AndroidJUnit4::class)
class RateLimitTest {

    // Switch off means no quota is enforced no matter how big the numbers are
    @Test
    fun offSwitchNeverWaits() {
        val spec = RateSpec(on = false, rpm = 1, tpm = 1)
        val wait = ratePlanWait(
            reqStarts = listOf(1_000L),
            tokenUse = listOf(1_000L to 9_999L),
            now = 1_000L,
            spec = spec,
            estTokens = 9_999
        )
        assertEquals(0L, wait)
        assertFalse(spec.active)
    }

    // RPM: a full window waits exactly until the oldest request leaves the minute
    @Test
    fun rpmWaitsForOldestToExpire() {
        val spec = RateSpec(on = true, rpm = 2, tpm = 0)
        val now = 30_000L
        val wait = ratePlanWait(
            reqStarts = listOf(10_000L, 20_000L),
            tokenUse = emptyList(),
            now = now,
            spec = spec,
            estTokens = 0
        )
        assertEquals(40_000L, wait)
        assertTrue(spec.active)
    }

    // RPM: a window with room left does not wait
    @Test
    fun rpmWithRoomDoesNotWait() {
        val spec = RateSpec(on = true, rpm = 3, tpm = 0)
        val wait = ratePlanWait(
            reqStarts = listOf(10_000L, 20_000L),
            tokenUse = emptyList(),
            now = 30_000L,
            spec = spec,
            estTokens = 0
        )
        assertEquals(0L, wait)
    }

    // TPM: dropping the oldest entry is enough to make room for the new request
    @Test
    fun tpmDropsOldestToFit() {
        val spec = RateSpec(on = true, rpm = 0, tpm = 100)
        val wait = ratePlanWait(
            tokenUse = listOf(10_000L to 60L, 20_000L to 30L),
            reqStarts = emptyList(),
            now = 30_000L,
            spec = spec,
            estTokens = 20
        )
        // 90 used + 20 > 100, drop the 60 entry -> 30 + 20 fits, wait for 10_000 + 60_000
        assertEquals(40_000L, wait)
    }

    // TPM: a single request larger than the whole budget waits for the window to drain
    @Test
    fun tpmSingleRequestOverBudgetDrainsWindow() {
        val spec = RateSpec(on = true, rpm = 0, tpm = 100)
        val wait = ratePlanWait(
            tokenUse = listOf(10_000L to 10L),
            reqStarts = emptyList(),
            now = 30_000L,
            spec = spec,
            estTokens = 200
        )
        assertEquals(60_000L, wait)
    }

    // Conversions the limiter reports: minimum gap from RPM, tokens per second from TPM
    @Test
    fun convertsVendorQuota() {
        val spec = RateSpec(on = true, rpm = 60, tpm = 600)
        assertEquals(1_000L, spec.gapMs)
        assertEquals(10.0, spec.tps, 0.0001)
        assertEquals(RateSpec.NONE, RateSpec())
        assertFalse(RateSpec.NONE.active)
    }
} //rate limit tests
