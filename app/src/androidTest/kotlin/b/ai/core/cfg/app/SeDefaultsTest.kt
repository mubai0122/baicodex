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
 * Pins the shipped defaults of every new style switch.
 *
 * All the opt-in new style switches now ship off, so a fresh install keeps the classic look until
 * the user opts in. The four constants in Cfg.SeDefaults back the switches whose stored key is read
 * through them, so a regression in either side shows up here first.
 */

package b.ai.core.cfg.app

import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertFalse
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
                "thinkFull" -> Cfg.thinkFull = value
            }
        }
    }

    // No new style switch is on for a fresh install
    @Test
    fun everyNewStyleSwitchShipsOff() {
        assertFalse("se_new_ui must default to off", Cfg.seNewUi)
        assertFalse("se_new_render must default to off", Cfg.seNewRender)
        assertFalse("se_new_btn must default to off", Cfg.seNewBtn)
        assertFalse("se_new_prefix must default to off", Cfg.seNewPrefix)
        assertFalse("se_new_charge must default to off", Cfg.seNewCharge)
        assertFalse("se_new_glow must default to off", Cfg.seNewGlow)
        assertFalse("se_new_diff must default to off", Cfg.seNewDiff)
        assertFalse("se_new_drawer must default to off", Cfg.seNewDrawer)
        assertFalse("think_full must default to off", Cfg.thinkFull)
    }

    // The shipped constants behind the switches stay off as well
    @Test
    fun theShippedConstantsStayOff() {
        assertFalse(Cfg.SeDefaults.NewRender)
        assertFalse(Cfg.SeDefaults.NewDiff)
        assertFalse(Cfg.SeDefaults.NewDrawer)
        assertFalse(Cfg.SeDefaults.ThinkFull)
        assertFalse(Cfg.ChargeDefaults.NewSlider)
        assertFalse(Cfg.ChargeDefaults.Glow)
    }
}
