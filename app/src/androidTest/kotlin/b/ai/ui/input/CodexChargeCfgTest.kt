/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Guards the "use the new thinking-effort slider" switch.
 *
 * The switch ships on by default so the Codex style slider is what users see first, and it must
 * flip back to the old segmented charge bar when turned off. Both directions are asserted here.
 */

package b.ai.ui.input

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CodexChargeCfgTest {

    private var saved = true
    private var savedMotion = ""
    private var savedTicks = ""
    private var savedShape = ""
    private var savedPalette = ""
    private var savedMeteor = false
    private var savedDepth = false
    private var savedTwinkle = false
    private var savedBurst = false

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        saved = Cfg.seNewCharge
        savedMotion = Cfg.chargeMotion
        savedTicks = Cfg.chargeTicks
        savedShape = Cfg.chargeShape
        savedPalette = Cfg.chargePalette
        savedMeteor = Cfg.chargeMeteor
        savedDepth = Cfg.chargeDepth
        savedTwinkle = Cfg.chargeTwinkle
        savedBurst = Cfg.chargeBurst
    }

    // Restore the user settings so the run leaves the app untouched
    @After
    fun tearDown() {
        Cfg.seNewCharge = saved
        Cfg.chargeMotion = savedMotion
        Cfg.chargeTicks = savedTicks
        Cfg.chargeShape = savedShape
        Cfg.chargePalette = savedPalette
        Cfg.chargeMeteor = savedMeteor
        Cfg.chargeDepth = savedDepth
        Cfg.chargeTwinkle = savedTwinkle
        Cfg.chargeBurst = savedBurst
    }

    @Test
    fun theConfigPageDefaultsMatchTheReferencePlugin() {
        // Assert the declared defaults, not the live values: a user who already changed a setting
        // in the config page would otherwise turn this test red on every later run
        // Feel defaults to full (continuous with momentum), ticks stay hidden, dots on blue-violet
        assertEquals("full", Cfg.ChargeDefaults.Motion)
        assertEquals("hidden", Cfg.ChargeDefaults.Ticks)
        assertEquals("dot", Cfg.ChargeDefaults.Shape)
        assertEquals("default", Cfg.ChargeDefaults.Palette)
        // Only the top level burst is on, the other effects are opt-in
        assertTrue(Cfg.ChargeDefaults.Burst)
        assertFalse(Cfg.ChargeDefaults.Meteor)
        assertFalse(Cfg.ChargeDefaults.Depth)
        assertFalse(Cfg.ChargeDefaults.Twinkle)
    }

    @Test
    fun everySliderSettingIsPersisted() {
        Cfg.chargeMotion = "fast"
        Cfg.chargeTicks = "highlight"
        Cfg.chargeShape = "spark"
        Cfg.chargePalette = "aurora"
        Cfg.chargeMeteor = true
        Cfg.chargeDepth = true
        Cfg.chargeTwinkle = true
        Cfg.chargeBurst = false
        assertEquals("fast", Cfg.chargeMotion)
        assertEquals("highlight", Cfg.chargeTicks)
        assertEquals("spark", Cfg.chargeShape)
        assertEquals("aurora", Cfg.chargePalette)
        assertTrue(Cfg.chargeMeteor)
        assertTrue(Cfg.chargeDepth)
        assertTrue(Cfg.chargeTwinkle)
        assertFalse(Cfg.chargeBurst)
    }

    @Test
    fun theNewSliderShipsOnByDefault() {
        assertTrue("the new effort slider must default to on", Cfg.ChargeDefaults.NewSlider)
    }

    @Test
    fun theSwitchFlipsBackToTheOldSlider() {
        Cfg.seNewCharge = false
        assertFalse("turning the switch off selects the old slider", Cfg.seNewCharge)
        Cfg.seNewCharge = true
        assertTrue("the switch can be turned back on", Cfg.seNewCharge)
    }
}