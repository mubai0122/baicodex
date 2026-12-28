/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-27
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Guards the 2x usage fast mode of the charge slider.
 *
 * Turning the yellow lightning chip on has to make the star sweep faster and give the stars a
 * darker ink than the plain white they use at normal speed.
 */

package b.ai.ui.input

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.ui.theme.OnAccent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChargeFastModeTest {

    @Test
    fun theClockRunsTwiceAsFastWhenTheTierIsOn() {
        assertEquals(2f, chargeClockBoost(true), 1e-4f)
        assertEquals(1f, chargeClockBoost(false), 1e-4f)
        assertEquals(FastChargeBoost, chargeClockBoost(true), 1e-4f)
    }

    @Test
    fun fastModeKeepsThePlainWhiteInkOff() {
        val plain = chargeStarColor(false, DefaultChargePalette)
        assertEquals(OnAccent.red, plain.red, 1e-4f)
        assertEquals(OnAccent.green, plain.green, 1e-4f)
        assertEquals(OnAccent.blue, plain.blue, 1e-4f)
    }

    @Test
    fun fastModeDarkensTheStarInk() {
        val plain = chargeStarColor(false, DefaultChargePalette)
        val fast = chargeStarColor(true, DefaultChargePalette)
        assertTrue("fast stars have to be darker", fast.red < plain.red)
        assertTrue("fast stars have to be darker", fast.green < plain.green)
        assertTrue("fast stars have to be darker", fast.blue < plain.blue)
    }

    @Test
    fun theDarkenedInkStillCarriesThePaletteHue() {
        val palette = chargePaletteOf("sunset")
        val fast = chargeStarColor(true, palette)
        assertTrue("ink stays warm for the sunset palette", fast.red > fast.blue)
    }
}
