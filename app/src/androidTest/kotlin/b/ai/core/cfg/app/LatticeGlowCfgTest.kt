/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Guards the default glow switch of the thinking lattice.
 *
 * The lattice lights a halo around its bright tiles out of the box, the switch only exists so a
 * user can flatten it. The stored value has to survive a write because the look page reads it
 * again on every recomposition.
 */

package b.ai.core.cfg.app

import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LatticeGlowCfgTest {

    private var saved = true

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        saved = Cfg.latticeGlow
    }

    // Restore the user setting so the run leaves the app untouched
    @After
    fun tearDown() {
        Cfg.latticeGlow = saved
    }

    // Fresh installs light the thinking lattice without asking
    @Test
    fun glowShipsOn() {
        assertTrue("lattice_glow must default to on", Cfg.latticeGlow)
    }

    // The switch persists so the look page and the loader never disagree
    @Test
    fun theSwitchSurvivesAWrite() {
        Cfg.latticeGlow = false
        assertFalse("turning the glow off must persist", Cfg.latticeGlow)
        Cfg.latticeGlow = true
        assertTrue("the glow can be turned back on", Cfg.latticeGlow)
    }
}