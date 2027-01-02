/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2027-01-03
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the shipped defaults of every new style switch.
 *
 * The 4.6.1 baseline turns the new settings UI, its buttons and prefixes, the new drawer, the new
 * effort slider with its typing light, and the full height thinking block on for a fresh install.
 * The render style, the rewrite diff and the extreme performance mode stay opt-in.
 */

package b.ai.core.cfg.app

import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SeDefaultsTest {

    private var saved = emptyList<Pair<String, Boolean>>()

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        saved =
            listOf(
                "ui" to Cfg.seNewUi,
                "render" to Cfg.seNewRender,
                "btn" to Cfg.seNewBtn,
                "prefix" to Cfg.seNewPrefix,
                "charge" to Cfg.seNewCharge,
                "glow" to Cfg.seNewGlow,
                "diff" to Cfg.seNewDiff,
                "drawer" to Cfg.seNewDrawer,
                "perf" to Cfg.seNewPerf,
                "thinkFull" to Cfg.thinkFull,
            )
    }

    // Restore the user settings so the run leaves the app untouched
    @After
    fun tearDown() {
        saved.forEach { (key, value) ->
            when (key) {
                "ui" -> Cfg.seNewUi = value
                "render" -> Cfg.seNewRender = value
                "btn" -> Cfg.seNewBtn = value
                "prefix" -> Cfg.seNewPrefix = value
                "charge" -> Cfg.seNewCharge = value
                "glow" -> Cfg.seNewGlow = value
                "diff" -> Cfg.seNewDiff = value
                "drawer" -> Cfg.seNewDrawer = value
                "perf" -> Cfg.seNewPerf = value
                "thinkFull" -> Cfg.thinkFull = value
            }
        }
    }

    // The new settings UI, its buttons and prefixes, the drawer, the slider, the light and the full
    // height thinking block ship on for a fresh install
    @Test
    fun theNewStyleSwitchesShipOn() {
        assertTrue("se_new_ui must default to on", Cfg.seNewUi)
        assertTrue("se_new_btn must default to on", Cfg.seNewBtn)
        assertTrue("se_new_prefix must default to on", Cfg.seNewPrefix)
        assertTrue("se_new_charge must default to on", Cfg.seNewCharge)
        assertTrue("se_new_glow must default to on", Cfg.seNewGlow)
        assertTrue("se_new_drawer must default to on", Cfg.seNewDrawer)
        assertTrue("think_full must default to on", Cfg.thinkFull)
    }

    // The render style, the rewrite diff and the extreme performance mode stay opt-in
    @Test
    fun theHeavyVisualSwitchesStayOff() {
        assertFalse("se_new_render must default to off", Cfg.seNewRender)
        assertFalse("se_new_diff must default to off", Cfg.seNewDiff)
        assertFalse("se_new_perf must default to off", Cfg.seNewPerf)
    }

    // The shipped constants behind the switches match the declared defaults
    @Test
    fun theShippedConstantsMatchTheSwitches() {
        assertFalse(Cfg.SeDefaults.NewRender)
        assertFalse(Cfg.SeDefaults.NewDiff)
        assertFalse(Cfg.SeDefaults.NewPerf)
        assertTrue(Cfg.SeDefaults.NewDrawer)
        assertTrue(Cfg.SeDefaults.ThinkFull)
        assertTrue(Cfg.ChargeDefaults.NewSlider)
        assertTrue(Cfg.ChargeDefaults.Glow)
    }
}