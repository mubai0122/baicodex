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

package b.ai.device.sys.done

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.app.CfgEntries
import b.ai.core.cfg.app.CfgKind
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The finish notification ships on so the reminder exists without any setup, and it lives on the
 * automation page next to the other task notification switches.
 *
 * Both facts are asserted against the generated catalogue, because the catalogue is what the
 * settings page and the app_setting tool actually read.
 */
@RunWith(AndroidJUnit4::class)
class DoneNoteCfgTest {

    private var saved = true

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        saved = Cfg.doneNotify
    }

    // Put the switch back so the run leaves the app untouched
    @After
    fun tearDown() {
        Cfg.doneNotify = saved
    }

    // The switch ships on, otherwise the feature would be invisible after an update
    @Test
    fun switchDefaultsToOn() {
        Cfg.resetKey("done_notify")
        assertTrue("done_notify must ship on", Cfg.doneNotify)
    }

    // Writing the switch reads back the same value
    @Test
    fun switchRoundTrips() {
        Cfg.doneNotify = false
        assertFalse(Cfg.doneNotify)
        Cfg.doneNotify = true
        assertTrue(Cfg.doneNotify)
    }

    // The entry must sit on the automation page next to the island notification switches
    @Test
    fun entrySitsOnTheAutomationPage() {
        val entry = CfgEntries.firstOrNull { it.key == "done_notify" }
        assertTrue("done_notify entry missing", entry != null)
        assertEquals("automation page", "ext_auto", entry!!.page)
        assertEquals("doneNotify", entry.prop)
        assertEquals(CfgKind.BOOL, entry.kind)
        assertEquals("shipped default must read as true", "true", entry.defText)
    }

    // The generated reader and writer must be wired to the property the page switches
    @Test
    fun entryReadsAndWritesTheProperty() {
        val entry = CfgEntries.first { it.key == "done_notify" }
        assertTrue("writing false must be accepted", entry.write("false"))
        assertFalse("the property must follow the write", Cfg.doneNotify)
        assertEquals("false", entry.read())
        assertTrue(entry.write("true"))
        assertTrue(Cfg.doneNotify)
        assertEquals("true", entry.read())
    }
}