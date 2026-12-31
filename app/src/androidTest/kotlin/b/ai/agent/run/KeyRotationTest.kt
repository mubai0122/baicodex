/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-20
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * File: KeyRotationTest.kt
 * Purpose: Pins the API key freeze policy. The regression: freezing used to live inside the
 * retry branch, so with the retry switch off no status code ever froze a key.
 */

package b.ai.agent.run

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.agent.run.aux.keyShouldFreeze
import b.ai.agent.run.aux.nextLiveIdx

@RunWith(AndroidJUnit4::class)
class KeyRotationTest {

    // Rate limit and no balance both freeze the key
    @Test
    fun quotaCodesFreeze() {
        assertTrue(keyShouldFreeze(429))
        assertTrue(keyShouldFreeze(402))
    }

    // Auth and forbidden failures freeze the key as well
    @Test
    fun authCodesFreeze() {
        assertTrue(keyShouldFreeze(400))
        assertTrue(keyShouldFreeze(401))
        assertTrue(keyShouldFreeze(403))
    }

    // Upstream 5xx still freezes: the user asked for every status code to freeze
    @Test
    fun serverErrorsFreeze() {
        assertTrue(keyShouldFreeze(500))
        assertTrue(keyShouldFreeze(502))
        assertTrue(keyShouldFreeze(503))
    }

    // No status code (network error / timeout) freezes the key too
    @Test
    fun networkFailureFreezes() {
        assertTrue(keyShouldFreeze(0))
    }

    // A live slot is preferred over a frozen one at the same cursor
    @Test
    fun liveSlotWins() {
        assertEquals(1, nextLiveIdx(listOf(true, false, false), 0))
    }

    // Scanning wraps around the end of the pool
    @Test
    fun scanWrapsAround() {
        assertEquals(0, nextLiveIdx(listOf(false, true, true), 1))
    }

    // All slots frozen: the cursor slot is used instead of giving up
    @Test
    fun allFrozenFallsBackToCursor() {
        assertEquals(2, nextLiveIdx(listOf(true, true, true), 5))
    }

    // Negative cursors never produce a negative index
    @Test
    fun negativeCursorIsNormalised() {
        assertEquals(1, nextLiveIdx(listOf(false, false), -1))
    }
} //Key 冻结策略测试