/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Contract of the session lock: the relock policies offered, the hash format and the
 * verify rules of [LockHash], including the "no recovery" shape of a stored hash.
 */

package b.ai.ui.screen.chat.main

import b.ai.core.data.db.LockHash
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.ui.screen.chat.main.menu.LockPolicies

// Session lock contract: policy list, salted hash shape and password verification
class MenuLockTest {

    @Test
    fun policiesOfferExitAndFourDurations() {
        assertEquals(listOf(0, 1, 3, 5, 24), LockPolicies)
    }

    @Test
    fun policyZeroMeansRelockOnExit() {
        assertEquals(0, LockPolicies.first())
    }

    @Test
    fun hashIsThreePartsAndNeverCarriesThePassword() {
        val h = LockHash.make("hunter2")
        val parts = h.split(':')
        assertEquals(3, parts.size)
        assertTrue(parts[0].toInt() > 0)
        assertTrue(parts[1].isNotEmpty())
        assertTrue(parts[2].isNotEmpty())
        assertFalse(h.contains("hunter2"))
    }

    @Test
    fun samePasswordTwiceGivesDifferentHashes() {
        assertNotEquals(LockHash.make("hunter2"), LockHash.make("hunter2"))
    }

    @Test
    fun verifyAcceptsTheRightPasswordAndRejectsOthers() {
        val h = LockHash.make("hunter2")
        assertTrue(LockHash.verify("hunter2", h))
        assertFalse(LockHash.verify("hunter3", h))
        assertFalse(LockHash.verify("", h))
    }

    @Test
    fun verifyRejectsMissingOrBrokenHashes() {
        assertFalse(LockHash.verify("hunter2", null))
        assertFalse(LockHash.verify("hunter2", ""))
        assertFalse(LockHash.verify("hunter2", "not-a-hash"))
        assertFalse(LockHash.verify("hunter2", "0:AAAA:BBBB"))
    }
}