/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-28
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Guards the theme driven visuals of the inline fast tier bolt.
 *
 * The bolt has to borrow the charge palette colors instead of a fixed yellow, stay gray while
 * the tier is off, and keep its glyph inside the box it is drawn into.
 */

package b.ai.ui.input

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.ui.theme.ChargeAuroraInk
import b.ai.ui.theme.ChargeAuroraMid
import b.ai.ui.theme.ChargeAuroraStart
import b.ai.ui.theme.ChargeInk
import b.ai.ui.theme.ChargeMid
import b.ai.ui.theme.ChargeStart
import b.ai.ui.theme.TextSecondary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FastBoltThemeTest {

    @Test
    fun theOffBoltStaysPlainGray() {
        val colors = fastBoltGradient(false, DefaultChargePalette)
        assertEquals(3, colors.size)
        colors.forEach { c ->
            assertEquals(TextSecondary.red, c.red, 1e-4f)
            assertEquals(TextSecondary.green, c.green, 1e-4f)
            assertEquals(TextSecondary.blue, c.blue, 1e-4f)
        }
    }

    @Test
    fun theOnBoltFollowsTheDefaultChargePalette() {
        val colors = fastBoltGradient(true, DefaultChargePalette)
        assertEquals(ChargeStart, colors[0])
        assertEquals(ChargeMid, colors[1])
        assertEquals(ChargeInk, colors[2])
    }

    @Test
    fun theOnBoltFollowsTheAuroraChargePalette() {
        val colors = fastBoltGradient(true, chargePaletteOf("aurora"))
        assertEquals(ChargeAuroraStart, colors[0])
        assertEquals(ChargeAuroraMid, colors[1])
        assertEquals(ChargeAuroraInk, colors[2])
    }

    @Test
    fun thePillIsInvisibleWhileOffAndTintedWhileOn() {
        assertEquals(0f, fastBoltPill(false, DefaultChargePalette).alpha, 1e-4f)
        val pill = fastBoltPill(true, DefaultChargePalette)
        assertTrue("the on pill needs a visible tint", pill.alpha > 0f)
        assertEquals(ChargeInk.red, pill.red, 1e-4f)
        assertEquals(ChargeInk.blue, pill.blue, 1e-4f)
    }

    @Test
    fun theUsageHintUsesTheSameInkAsTheBolt() {
        val off = fastBoltHintColor(false, DefaultChargePalette)
        assertEquals(TextSecondary, off)
        val on = fastBoltHintColor(true, DefaultChargePalette)
        assertEquals(ChargeInk, on)
    }

    @Test
    fun theBoltGlyphFitsInsideItsBox() {
        val w = 11f
        val h = 15f
        val bounds = fastBoltPath(w, h).getBounds()
        assertTrue("path left edge out of the box", bounds.left >= 0f)
        assertTrue("path top edge out of the box", bounds.top >= 0f)
        assertTrue("path right edge out of the box", bounds.right <= w + 0.001f)
        assertTrue("path bottom edge out of the box", bounds.bottom <= h + 0.001f)
        // A bolt has to be taller than wide to read as a lightning glyph
        assertTrue("bolt should be tall", bounds.height > bounds.width)
    }

    @Test
    fun theUsageFlashIsShortButReadable() {
        assertEquals(900L, FastBoltFlashMs)
    }
}
