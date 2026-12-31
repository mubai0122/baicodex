/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23 08:12:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the privacy mode enum.
 *
 * The stored id is the single source of truth, so unknown and empty values must both fall back to
 * a normal chat, and the preference only picks between the two write-through targets.
 */

package b.ai.core.model.chat

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.core.model.chat.opt.PrivMode

@RunWith(AndroidJUnit4::class)
class PrivModeTest {

    // Every mode round trips through its stored id
    @Test
    fun idsRoundTrip() {
        PrivMode.entries.forEach { m ->
            assertEquals(m, PrivMode.of(m.id))
        }
    }

    // An empty or unknown id means a normal chat, never a surprise private one
    @Test
    fun unknownIdsFallBackToNormal() {
        assertEquals(PrivMode.NORMAL, PrivMode.of(""))
        assertEquals(PrivMode.NORMAL, PrivMode.of(null))
        assertEquals(PrivMode.NORMAL, PrivMode.of("bogus"))
    }

    // Only the normal mode is not private
    @Test
    fun onlyNormalIsNotPrivate() {
        assertFalse(PrivMode.NORMAL.isPrivate)
        assertTrue(PrivMode.TEMP.isPrivate)
        assertTrue(PrivMode.VAULT.isPrivate)
        assertTrue(PrivMode.MEM.isPrivate)
    }

    // Mode ids stay unique, an empty id is reserved for the normal chat
    @Test
    fun idsAreUnique() {
        val ids = PrivMode.entries.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals("", PrivMode.NORMAL.id)
    }

    // The preference picks the storage target of a fresh private chat
    @Test
    fun prefsPickStorageTarget() {
        assertEquals(PrivMode.TEMP, PrivMode.fromPrefs(save = true))
        assertEquals(PrivMode.MEM, PrivMode.fromPrefs(save = false))
    }

    // Each mode carries its own label resource so the picker can name it
    @Test
    fun labelsAreDistinct() {
        val labels = PrivMode.entries.map { it.labelRes }
        assertEquals(labels.size, labels.toSet().size)
        assertNotEquals(PrivMode.TEMP.labelRes, PrivMode.MEM.labelRes)
    }
} //privacy mode tests
