/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2027-01-02
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/** Contract of the extreme performance glass gate and the flat blur body defaults */

package b.ai.ui.glass

import androidx.test.core.app.ApplicationProvider
import b.ai.core.cfg.app.Cfg
import b.ai.ui.glass.panel.FlatGlassBlur
import b.ai.ui.glass.panel.glassFlatOn
import androidx.compose.ui.unit.dp
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GlassFlatTest {

    private var saved = false

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        saved = Cfg.seNewPerf
    }

    @After
    fun tearDown() {
        Cfg.seNewPerf = saved
    }

    @Test
    fun gateFollowsTheSwitch() {
        assertFalse(glassFlatOn(false))
        assertTrue(glassFlatOn(true))
    }

    @Test
    fun flatBodyKeepsAPositiveBlurRadius() {
        assertEquals(20.dp, FlatGlassBlur)
    }

    @Test
    fun switchDrivesTheGate() {
        Cfg.seNewPerf = false
        assertFalse(glassFlatOn(Cfg.seNewPerf))
        Cfg.seNewPerf = true
        assertTrue(glassFlatOn(Cfg.seNewPerf))
    }
}