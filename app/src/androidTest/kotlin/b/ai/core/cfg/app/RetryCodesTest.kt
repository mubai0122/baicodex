/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-12
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the retry status code configuration: the widened preset list, the custom
 * code list with its range clamp and size cap, and the effective union the agent actually reads.
 * Every test snapshots and restores the two stored sets so the user configuration is untouched.
 */

package b.ai.core.cfg.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RetryCodesTest {

    private lateinit var codesBefore: Set<Int>
    private lateinit var customBefore: Set<Int>

    @Before
    fun setUp() {
        // The config must be initialised before any property read works
        Cfg.init(InstrumentationRegistry.getInstrumentation().targetContext)
        codesBefore = Cfg.retryCodes
        customBefore = Cfg.retryCustom
        Cfg.retryCustom = emptySet()
    }

    @After
    fun tearDown() {
        Cfg.retryCodes = codesBefore
        Cfg.retryCustom = customBefore
    }

    // 402 was already treated as a dead key by the agent but could never be ticked; it must exist now
    @Test
    fun paymentRequiredIsInThePreset() {
        assertTrue("402 missing from the preset list", Cfg.RETRY_ALL.contains(402))
    }

    // The preset must be the full 4xx / 5xx band the agent can plausibly recover from
    @Test
    fun presetCoversClientAndServerErrors() {
        listOf(402, 408, 409, 425, 429, 500, 502, 503, 504, 529, 530).forEach {
            assertTrue("$it missing from the preset list", Cfg.RETRY_ALL.contains(it))
        }
        assertTrue("network pseudo code missing", Cfg.RETRY_ALL.contains(Cfg.RETRY_NET))
    }

    // Widening the preset must not have dropped anything the old list offered
    @Test
    fun presetKeepsEveryLegacyCode() {
        Cfg.RETRY_LEGACY.forEach { code ->
            assertTrue("$code lost while widening the preset", Cfg.RETRY_ALL.contains(code))
        }
        assertTrue("preset must be wider than the legacy list", Cfg.RETRY_ALL.size > Cfg.RETRY_LEGACY.size)
    }

    // A code the preset misses can be added by hand and is then part of the effective set
    @Test
    fun customCodeJoinsTheEffectiveSet() {
        // 419 is not in the preset, so only the custom list can make it effective
        assertFalse("419 must stay out of the preset", Cfg.RETRY_ALL.contains(419))
        assertTrue(Cfg.addRetryCustom(419))
        assertTrue("custom code must reach the agent set", Cfg.retryAll.contains(419))
        assertEquals(setOf(419), Cfg.retryCustom)
    }

    // Out of range values are refused instead of being clamped into something the user never asked for
    @Test
    fun outOfRangeCodeIsRefused() {
        assertFalse("99 is below the http range", Cfg.addRetryCustom(99))
        assertFalse("600 is above the http range", Cfg.addRetryCustom(600))
        assertFalse("0 is the reserved network pseudo code", Cfg.addRetryCustom(0))
        assertTrue("nothing may be stored after a refusal", Cfg.retryCustom.isEmpty())
    }

    // Adding the same code twice keeps one copy and reports success both times
    @Test
    fun duplicateCodeIsIdempotent() {
        assertTrue(Cfg.addRetryCustom(599))
        assertTrue(Cfg.addRetryCustom(599))
        assertEquals(1, Cfg.retryCustom.size)
    }

    // A preset code typed by hand counts once in the effective set, not twice
    @Test
    fun customCodeOverlappingPresetIsDeduped() {
        Cfg.retryCodes = emptySet()
        assertTrue(Cfg.addRetryCustom(429))
        assertEquals("429 lives in both lists but is one code", setOf(429), Cfg.retryAll)
    }

    // Removing a custom code takes it out of the effective set without touching the presets
    @Test
    fun removeDropsOnlyTheCustomCode() {
        // 419 is deliberately outside the preset list, so only the custom list can hold it
        Cfg.addRetryCustom(419)
        assertTrue(Cfg.removeRetryCustom(419))
        assertFalse("removed code must leave the effective set", Cfg.retryAll.contains(419))
        assertTrue("presets must survive a custom removal", Cfg.retryAll.contains(500))
        assertFalse("removing twice reports failure", Cfg.removeRetryCustom(419))
    }

    // An empty custom list must never widen the effective set on its own
    @Test
    fun emptyCustomKeepsEffectiveSetEqualToPreset() {
        Cfg.retryCodes = setOf(500, 502)
        assertEquals(setOf(500, 502), Cfg.retryAll)
    }

    // The size cap holds: the 33rd code is refused while the first 32 are accepted
    @Test
    fun customListIsCapped() {
        val codes = (200 until 200 + Cfg.RETRY_CUSTOM_MAX)
        codes.forEach { assertTrue("$it should be accepted", Cfg.addRetryCustom(it)) }
        assertEquals(Cfg.RETRY_CUSTOM_MAX, Cfg.retryCustom.size)
        assertFalse("33rd code must be refused", Cfg.addRetryCustom(590))
        assertEquals(Cfg.RETRY_CUSTOM_MAX, Cfg.retryCustom.size)
    }

    // Junk that somehow reached the prefs file is filtered on read, not trusted
    @Test
    fun storedJunkIsSanitized() {
        // Writing the setter with junk in it must keep only the codes inside the http range
        Cfg.retryCustom = setOf(42, 200, 999)
        assertEquals(setOf(200), Cfg.retryCustom)
    }
}