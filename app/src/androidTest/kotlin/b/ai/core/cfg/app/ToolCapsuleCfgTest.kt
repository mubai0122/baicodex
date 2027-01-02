/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2027-01-01
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.cfg.app

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The floating capsule preference ships on so an existing user keeps the behaviour they had, and
 * it lives on the appearance page next to the other look switches.
 *
 * Both facts are asserted against the generated catalogue rather than the raw key list, because the
 * catalogue is what the settings page and the app_setting tool actually read.
 */
@RunWith(AndroidJUnit4::class)
class ToolCapsuleCfgTest {

    private var saved = true

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        saved = Cfg.toolCapsule
    }

    // Put the switch back so the run leaves the app untouched
    @After
    fun tearDown() {
        Cfg.toolCapsule = saved
    }

    // The switch ships on, otherwise upgrading users would silently lose the capsule
    @Test
    fun switchDefaultsToOn() {
        Cfg.resetKey("tool_capsule")
        assertTrue("tool_capsule must ship on", Cfg.toolCapsule)
    }

    // Writing the switch reads back the same value
    @Test
    fun switchRoundTrips() {
        Cfg.toolCapsule = false
        assertFalse(Cfg.toolCapsule)
        Cfg.toolCapsule = true
        assertTrue(Cfg.toolCapsule)
    }

    // The entry must be published on the appearance page so the page and the tool both see it
    @Test
    fun entrySitsOnTheAppearancePage() {
        val entry = CfgEntries.firstOrNull { it.key == "tool_capsule" }
        assertTrue("tool_capsule entry missing", entry != null)
        assertEquals("appearance page", "ui_look", entry!!.page)
        assertEquals("toolCapsule", entry.prop)
        assertEquals(CfgKind.BOOL, entry.kind)
        assertEquals("shipped default must read as true", "true", entry.defText)
    }

    // The generated reader and writer must be wired to the same property the page switches
    @Test
    fun entryReadsAndWritesTheProperty() {
        val entry = CfgEntries.first { it.key == "tool_capsule" }
        assertTrue("writing false must be accepted", entry.write("false"))
        assertFalse("the property must follow the write", Cfg.toolCapsule)
        assertEquals("false", entry.read())
        assertTrue(entry.write("true"))
        assertTrue(Cfg.toolCapsule)
        assertEquals("true", entry.read())
    }
}