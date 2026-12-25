/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23 02:45:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the in-memory quick permission mirror of Cfg. It is only a mirror of the session
 * row now, so it has to accept the four known keys and fold anything else back to follow.
 */

package b.ai.core.cfg

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CfgPermQuickMirrorTest {

    // Keep the shared object clean for other tests
    @After
    fun restore() {
        Cfg.permQuick = "follow"
    }

    // Every supported key round trips through the mirror
    @Test
    fun knownKeysRoundTrip() {
        listOf("follow", "ask_all", "open", "deny").forEach { key ->
            Cfg.permQuick = key
            assertEquals(key, Cfg.permQuick)
        }
    }

    // An unknown key must not leak into the tool gate
    @Test
    fun unknownKeyFallsBackToFollow() {
        Cfg.permQuick = "whatever"
        assertEquals("follow", Cfg.permQuick)
        Cfg.permQuick = ""
        assertEquals("follow", Cfg.permQuick)
    }
} //cfg quick permission mirror tests