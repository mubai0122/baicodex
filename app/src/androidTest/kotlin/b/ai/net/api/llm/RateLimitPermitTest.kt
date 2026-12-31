/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the multi model behaviour of the rate limiter: one window per profile AND model,
 * and the token estimate reserved by await before the real usage is reported by settle.
 */

package b.ai.net.api.llm

import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.net.api.llm.call.RateLimit
import b.ai.net.api.llm.call.RateSpec

@RunWith(AndroidJUnit4::class)
class RateLimitPermitTest {

    @Before
    fun setUp() {
        RateLimit.clear()
    }

    // One profile can hold several models, they must not share a quota window
    @Test
    fun keyOfSeparatesModelsUnderOneProfile() {
        assertEquals("p1|gpt-4o", RateLimit.keyOf("p1", "gpt-4o"))
        assertNotEquals(RateLimit.keyOf("p1", "gpt-4o"), RateLimit.keyOf("p1", "gpt-4o-mini"))
        // Blank ids still produce stable and distinct buckets
        assertNotEquals(RateLimit.keyOf("", "m1"), RateLimit.keyOf("", "m2"))
        assertEquals(RateLimit.keyOf("", "m1"), RateLimit.keyOf("  ", "m1"))
    }

    // await reserves both the request slot and the estimated tokens up front
    @Test
    fun awaitReservesRequestAndTokens() = runBlocking {
        val key = RateLimit.keyOf("p1", "m1")
        val spec = RateSpec(on = true, rpm = 10, tpm = 100_000)
        val permit = RateLimit.await(key, spec, 500)
        assertFalse(permit.isNone)
        val (reqs, toks) = RateLimit.usage(key)
        assertEquals(1, reqs)
        assertEquals(500, toks)
    }

    // settle replaces the estimate instead of adding to it
    @Test
    fun settleReplacesEstimate() = runBlocking {
        val key = RateLimit.keyOf("p1", "m1")
        val spec = RateSpec(on = true, rpm = 10, tpm = 100_000)
        val permit = RateLimit.await(key, spec, 500)
        RateLimit.settle(permit, 800)
        assertEquals(800, RateLimit.usage(key).second)
        assertEquals(1, RateLimit.usage(key).first)
    }

    // A failed attempt releases its reservation so it does not burn TPM budget
    @Test
    fun settleZeroReleasesReservation() = runBlocking {
        val key = RateLimit.keyOf("p1", "m1")
        val spec = RateSpec(on = true, rpm = 10, tpm = 100_000)
        val permit = RateLimit.await(key, spec, 500)
        RateLimit.settle(permit, 0)
        assertEquals(0, RateLimit.usage(key).second)
    }

    // A NONE permit (limiter off) never touches any window
    @Test
    fun offSpecDoesNotTouchWindow() = runBlocking {
        val key = RateLimit.keyOf("p1", "m1")
        val permit = RateLimit.await(key, RateSpec.NONE, 500)
        assertTrue(permit.isNone)
        RateLimit.settle(permit, 500)
        assertEquals(0 to 0, RateLimit.usage(key))
    }

    // stopped() aborts the wait without reserving anything
    @Test
    fun stoppedReturnsNone() = runBlocking {
        val key = RateLimit.keyOf("p1", "m1")
        val spec = RateSpec(on = true, rpm = 10, tpm = 100_000)
        val permit = RateLimit.await(key, spec, 500) { true }
        assertTrue(permit.isNone)
        assertEquals(0 to 0, RateLimit.usage(key))
    }

    // Two models sent at the same time from one profile keep independent request windows
    @Test
    fun twoModelsKeepIndependentWindows() = runBlocking {
        val spec = RateSpec(on = true, rpm = 1, tpm = 0)
        val a = RateLimit.keyOf("p1", "m-a")
        val b = RateLimit.keyOf("p1", "m-b")
        val pa = RateLimit.await(a, spec, 0)
        val pb = RateLimit.await(b, spec, 0)
        assertFalse(pa.isNone)
        assertFalse(pb.isNone)
        assertEquals(1, RateLimit.usage(a).first)
        assertEquals(1, RateLimit.usage(b).first)
    }
} //rate limit permit tests
