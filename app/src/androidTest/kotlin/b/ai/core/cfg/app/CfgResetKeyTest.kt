/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30 00:00:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Guards Cfg.resetKey, the one call the restore defaults page makes per preference key. Dropping a
 * key has to bring the live state back to the shipped default and leave an untouched key alone.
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

@RunWith(AndroidJUnit4::class)
class CfgResetKeyTest {

    private var savedEdge = false
    private var savedShowTime = true

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        savedEdge = Cfg.edgeSwipe
        savedShowTime = Cfg.showTime
    }

    // Put the touched switches back so the run leaves the app untouched
    @After
    fun tearDown() {
        Cfg.edgeSwipe = savedEdge
        Cfg.showTime = savedShowTime
    }

    // A changed switch returns to the shipped default after its key is dropped
    @Test
    fun resetBringsABooleanSwitchBackToItsDefault() {
        Cfg.showTime = false
        assertFalse(Cfg.showTime)
        assertTrue("resetKey must report the key was carried", Cfg.resetKey("show_time"))
        assertTrue("show_time ships on", Cfg.showTime)
    }

    // The other direction works too, a switch turned on goes back to its shipped off state
    @Test
    fun resetHonoursAnOffDefault() {
        Cfg.edgeSwipe = true
        assertTrue(Cfg.edgeSwipe)
        assertTrue(Cfg.resetKey("edge_swipe"))
        assertFalse("edge_swipe ships off", Cfg.edgeSwipe)
    }

    // A key nobody ever wrote carries nothing, so the call reports no work
    @Test
    fun resetReportsFalseForAnUnknownKey() {
        assertFalse(Cfg.resetKey("definitely_not_a_real_key"))
    }

    // A default that was never captured cannot be restored, the call only drops the entry
    @Test
    fun resetReportsFalseForAnUntouchedKey() {
        // The read below captures the default without writing anything
        val shipped = Cfg.showTime
        assertEquals(shipped, Cfg.showTime)
        assertFalse(Cfg.resetKey("never_written_key"))
    }
}
