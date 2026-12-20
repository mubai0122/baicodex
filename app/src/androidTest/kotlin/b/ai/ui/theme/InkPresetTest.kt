/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-17 16:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the AI body ink and weight settings: every accepted colour notation has
// to parse to the exact ARGB value, malformed input must fall back to null so the caller keeps the
// theme ink, and the three weight mapping helpers must never let emphasis collapse into the body.
package b.ai.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InkPresetTest {

    // Snapshot the user settings so a run never leaves the app with a different body style
    private val ink0 = Cfg.mdInk
    private val inkCustom0 = Cfg.mdInkCustom
    private val weight0 = Cfg.mdWeight

    @After
    fun restore() {
        Cfg.mdInk = ink0
        Cfg.mdInkCustom = inkCustom0
        Cfg.mdWeight = weight0
    }

    @Test
    fun sixDigitHexExpandsToOpaqueColour() {
        val c = parseInk("#1A1C1E")
        assertNotNull(c)
        assertEquals(Color(0xFF1A1C1E), c)
    }

    @Test
    fun threeDigitHexDoublesEveryNibble() {
        // #F0A must expand to #FF00AA, which is the CSS shorthand rule
        assertEquals(Color(0xFFFF00AA), parseInk("#F0A"))
    }

    @Test
    fun eightDigitHexKeepsAlpha() {
        // 0x80FF0000 is half transparent red, and the 0x prefix is accepted as well as #
        assertEquals(Color(0x80FF0000), parseInk("0x80FF0000"))
        assertEquals(Color(0x80FF0000), parseInk("#80FF0000"))
    }

    @Test
    fun bareHexAndUpperLowerAreEquivalent() {
        assertEquals(parseInk("#aabbcc"), parseInk("AABBCC"))
        assertEquals(parseInk("#aabbcc"), parseInk("0xAaBbCc"))
    }

    @Test
    fun decimalChannelsAcceptThreeOrFourParts() {
        assertEquals(Color(0xFFFF0000), parseInk("255, 0, 0"))
        assertEquals(Color(0x80FF0000), parseInk("255,0,0,128"))
    }

    @Test
    fun malformedInputReturnsNull() {
        // Returning null is the contract that keeps the body on the theme ink instead of
        // painting a fully transparent paragraph
        assertNull(parseInk(""))
        assertNull(parseInk("   "))
        assertNull(parseInk("#12"))
        assertNull(parseInk("#12345"))
        assertNull(parseInk("zzzzzz"))
        assertNull(parseInk("255,0"))
        assertNull(parseInk("256,0,0"))
        assertNull(parseInk("255,0,0,0,0"))
        assertNull(parseInk("#GGGGGG"))
    }

    @Test
    fun presetsAreEightAndThemeIndexFallsBack() {
        val swatches = inkPresetSwatches()
        assertEquals(MD_INK_PRESETS, swatches.size)
        assertEquals(8, MD_INK_PRESETS)
        // Index 1..8 resolve to the wheel in order, anything else falls back to the theme ink
        assertEquals(swatches[0], inkPreset(1))
        assertEquals(swatches[7], inkPreset(8))
        assertEquals(TextPrimary, inkPreset(0))
        assertEquals(TextPrimary, inkPreset(99))
    }

    @Test
    fun presetsAreMutuallyDistinct() {
        val swatches = inkPresetSwatches()
        for (i in swatches.indices) {
            for (j in i + 1 until swatches.size) {
                assertTrue("preset $i and $j collapse", swatches[i] != swatches[j])
            }
        }
    }

    @Test
    fun inkOfFollowsTheThemeSlot() {
        Cfg.mdInk = 0
        assertEquals(TextPrimary, inkOf())
        Cfg.mdInk = 2
        assertEquals(inkPreset(2), inkOf())
    }

    @Test
    fun inkOfCustomSlotUsesTheParsedStringAndFallsBackWhenBroken() {
        Cfg.mdInk = 9
        Cfg.mdInkCustom = "#123456"
        assertEquals(Color(0xFF123456), inkOf())
        // A broken string must not blank the text, the theme ink takes over
        Cfg.mdInkCustom = "not a colour"
        assertEquals(TextPrimary, inkOf())
    }

    @Test
    fun weightStepsMapOntoTheFourOptions() {
        Cfg.mdWeight = 0
        assertEquals(FontWeight.Normal, inkWeight())
        Cfg.mdWeight = 1
        assertEquals(FontWeight.Medium, inkWeight())
        Cfg.mdWeight = 2
        assertEquals(FontWeight.SemiBold, inkWeight())
        Cfg.mdWeight = 3
        assertEquals(FontWeight.Bold, inkWeight())
    }

    @Test
    fun strongWeightAlwaysSitsAboveTheBody() {
        // At bold there is no heavier step left, so emphasis saturates at bold instead of lighter
        for (w in 0..3) {
            Cfg.mdWeight = w
            val body = inkWeight()
            val strong = strongWeight()
            assertTrue("weight $w: strong is not heavier than body", strong.weight >= body.weight)
            if (w < 3) assertTrue("weight $w: strong collapsed into body", strong.weight > body.weight)
        }
    }

    @Test
    fun headingWeightIsAtLeastSemiBold() {
        for (w in 0..3) {
            Cfg.mdWeight = w
            assertTrue("weight $w: heading dropped below semi bold", headWeight().weight >= FontWeight.SemiBold.weight)
        }
        Cfg.mdWeight = 3
        assertEquals(FontWeight.Bold, headWeight())
    }

    @Test
    fun settingOutOfRangeValuesIsClamped() {
        // The setters coerce, so a stale persisted value can never index past the preset list
        Cfg.mdInk = 42
        assertTrue(Cfg.mdInk in 0..9)
        Cfg.mdWeight = -5
        assertTrue(Cfg.mdWeight in 0..3)
    }
} //ink preset tests