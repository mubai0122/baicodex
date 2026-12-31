/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the violet top tier of the Codex style effort slider.
 *
 * The reference prompt bar turns its top effort violet, takes the hue from the active palette and
 * never hard codes one. The label ink and the knob fill both switch on the last step and drop back
 * on any lower step, so these anchors are asserted for every palette.
 */

package b.ai.ui.input

import androidx.compose.ui.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.ui.theme.ChargeAuroraInk
import b.ai.ui.theme.ChargeInk
import b.ai.ui.theme.ChargeSunsetInk
import b.ai.ui.theme.OnAccent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChargeTopTierTest {

    // The top step is only reached once the rounded index hits the last level
    @Test
    fun topStepIsReachedOnTheLastLevel() {
        assertTrue(chargeAtTop(1f, 4))
        // Rounding means anything past the last midpoint counts as the top level
        assertTrue(chargeAtTop(0.9f, 4))
        assertFalse(chargeAtTop(0.6f, 4))
        assertFalse(chargeAtTop(0f, 4))
    }

    // A two level ladder still has a top level and a calm bottom
    @Test
    fun shortLadderStillHasATopStep() {
        assertTrue(chargeAtTop(1f, 2))
        assertFalse(chargeAtTop(0f, 2))
    }

    // The label turns violet on the top step and keeps the passed ink below it
    @Test
    fun labelTurnsVioletOnTheTopStep() {
        val palette = DefaultChargePalette
        assertEquals(ChargeInk, chargeTopInk(true, chargeInkAt(1f, palette), palette))
        assertEquals(chargeInkAt(0.5f, palette), chargeTopInk(false, chargeInkAt(0.5f, palette), palette))
    }

    // The violet follows whichever palette the user picked, never a fixed literal
    @Test
    fun topInkFollowsTheActivePalette() {
        assertEquals(ChargeInk, chargeTopInk(true, Color.Black, chargePaletteOf("default")))
        assertEquals(
            ChargeAuroraInk,
            chargeTopInk(true, Color.Black, chargePaletteOf("aurora")),
        )
        assertEquals(
            ChargeSunsetInk,
            chargeTopInk(true, Color.Black, chargePaletteOf("sunset")),
        )
    }

    // The knob fill switches to the palette ink on top and stays white below it
    @Test
    fun knobFillSwitchesToThePaletteInk() {
        assertEquals(OnAccent, chargeKnobFill(false, DefaultChargePalette))
        assertEquals(ChargeInk, chargeKnobFill(true, DefaultChargePalette))
        assertEquals(ChargeAuroraInk, chargeKnobFill(true, chargePaletteOf("aurora")))
    }

    // The top tier ink is never the plain white knob fill, so the last step stands apart
    @Test
    fun topKnobIsNeverPlainWhite() {
        listOf("default", "aurora", "sunset").forEach { name ->
            val fill = chargeKnobFill(true, chargePaletteOf(name))
            assertTrue("$name must not keep the white knob", fill != OnAccent)
        }
    }
}