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
 * Instrumented tests for the pure rules of the Codex style effort slider.
 *
 * The visual grammar is transplanted from dsh-codex-effort-slider: energy only wakes up past one
 * third, the star speed hits one at two thirds and caps at two on the top level, and the fill
 * runs blue to violet to deep purple. Every anchor is asserted here so a refactor cannot drift
 * away from the reference behaviour.
 */

package b.ai.ui.input

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.ui.theme.ChargeEnd
import b.ai.ui.theme.ChargeMid
import b.ai.ui.theme.ChargeStart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CodexChargeTest {

    @Test
    fun energyStaysZeroUpToOneThird() {
        assertEquals(0f, chargeEnergy(0f), 1e-6f)
        assertEquals(0f, chargeEnergy(1f / 3f), 1e-6f)
    }

    @Test
    fun energyIsHalfAtTwoThirds() {
        assertEquals(0.5f, chargeEnergy(2f / 3f), 1e-4f)
    }

    @Test
    fun energyReachesOneAtTheRightEnd() {
        assertEquals(1f, chargeEnergy(1f), 1e-6f)
        // Out of range input is clamped, never extrapolated
        assertEquals(1f, chargeEnergy(1.4f), 1e-6f)
        assertEquals(0f, chargeEnergy(-0.2f), 1e-6f)
    }

    @Test
    fun speedHitsOneAtTheHighLevelAndTwoOnTop() {
        assertEquals(1f, chargeSpeed(2f / 3f), 1e-4f)
        assertEquals(2f, chargeSpeed(1f), 1e-4f)
        assertEquals(0.55f, chargeSpeed(0f), 1e-4f)
    }

    @Test
    fun starsAppearGraduallyAndFillTheTableOnTop() {
        assertEquals(0, chargeStarVisible(0f))
        assertEquals(0, chargeStarVisible(1f / 3f))
        assertEquals(ChargeStarCount / 2, chargeStarVisible(2f / 3f))
        assertEquals(ChargeStarCount, chargeStarVisible(1f))
    }

    @Test
    fun starHashIsDeterministicAndInsideRange() {
        for (i in 0 until ChargeStarCount) {
            val h = chargeStarHash01(i, 61)
            assertTrue("hash must be in [0,1), got $h", h >= 0f && h < 1f)
            assertEquals(h, chargeStarHash01(i, 61), 0f)
        }
    }

    @Test
    fun starBrightnessStaysBetweenHalfAndOne() {
        for (i in 0 until ChargeStarCount) {
            val b = chargeStarBrightness(i)
            assertTrue("brightness must be in [0.5,1], got $b", b >= 0.5f && b <= 1f)
        }
    }

    @Test
    fun starPhasesAreSpreadByTheGoldenRatio() {
        var previous = chargeStarPhase(0)
        assertTrue("phase must be in [0,1)", previous >= 0f && previous < 1f)
        for (i in 1 until ChargeStarCount) {
            val p = chargeStarPhase(i)
            assertTrue("phase $i must be in [0,1)", p >= 0f && p < 1f)
            // Neighbouring stars must not share the same phase
            assertTrue("star $i repeats the previous phase", kotlin.math.abs(p - previous) > 1e-4f)
            previous = p
        }
    }

    @Test
    fun fillStartsBlueAndEndsDeepPurple() {
        assertColor(ChargeStart, chargeColorAt(0f))
        assertColor(ChargeMid, chargeColorAt(2f / 3f))
        assertColor(ChargeEnd, chargeColorAt(1f))
    }

    @Test
    fun fillIsMonotonicBlueToViolet() {
        // Red channel must grow while the position moves from blue to violet
        val a = chargeColorAt(0.4f)
        val b = chargeColorAt(0.6f)
        assertTrue("expected the fill to get redder towards violet", b.red > a.red)
    }

    @Test
    fun knobStaysInsideTheTrackAtBothEnds() {
        val width = 300f
        val knob = 60f
        assertEquals(0f, chargeKnobLeft(0f, width, knob), 1e-4f)
        assertEquals(width - knob, chargeKnobLeft(1f, width, knob), 1e-4f)
        // Clamped for out of range positions
        assertEquals(width - knob, chargeKnobLeft(1.5f, width, knob), 1e-4f)
        assertEquals(0f, chargeKnobLeft(-1f, width, knob), 1e-4f)
    }

    @Test
    fun knobIsCenteredAtHalfway() {
        assertEquals(120f, chargeKnobLeft(0.5f, 300f, 60f), 1e-4f)
    }

    @Test
    fun palettePresetsResolveAndUnknownFallsBack() {
        assertColor(ChargeStart, chargePaletteOf("default").start)
        assertColor(b.ai.ui.theme.ChargeAuroraStart, chargePaletteOf("aurora").start)
        assertColor(b.ai.ui.theme.ChargeSunsetStart, chargePaletteOf("sunset").start)
        assertColor(ChargeStart, chargePaletteOf("nonsense").start)
    }

    @Test
    fun fillUsesTheChosenPalette() {
        val aurora = chargePaletteOf("aurora")
        assertColor(b.ai.ui.theme.ChargeAuroraStart, chargeColorAt(0f, aurora))
        assertColor(b.ai.ui.theme.ChargeAuroraEnd, chargeColorAt(1f, aurora))
    }

    @Test
    fun particleShapesResolveAndUnknownFallsBack() {
        assertEquals(ChargeShape.Diamond, chargeShapeOf("diamond"))
        assertEquals(ChargeShape.Spark, chargeShapeOf("spark"))
        assertEquals(ChargeShape.Dot, chargeShapeOf("dot"))
        assertEquals(ChargeShape.Dot, chargeShapeOf("nonsense"))
    }

    @Test
    fun steppedMotionSnapsToWholeLevels() {
        // Four levels means the steps sit at 0, 1/3, 2/3 and 1
        assertEquals(0f, chargeSnapRatio(0.1f, 4, ChargeMotionFast), 1e-6f)
        assertEquals(1f / 3f, chargeSnapRatio(0.2f, 4, ChargeMotionFast), 1e-6f)
        assertEquals(2f / 3f, chargeSnapRatio(0.6f, 4, ChargeMotionSmooth), 1e-6f)
        assertEquals(1f, chargeSnapRatio(0.9f, 4, ChargeMotionSmooth), 1e-6f)
    }

    @Test
    fun continuousMotionFollowsThePointer() {
        assertEquals(0.42f, chargeSnapRatio(0.42f, 4, ChargeMotionQuick), 1e-6f)
        assertEquals(0.42f, chargeSnapRatio(0.42f, 4, ChargeMotionFull), 1e-6f)
    }

    @Test
    fun snappingClampsOutOfRangeInput() {
        assertEquals(0f, chargeSnapRatio(-0.4f, 4, ChargeMotionFast), 1e-6f)
        assertEquals(1f, chargeSnapRatio(1.6f, 4, ChargeMotionFast), 1e-6f)
    }

    private fun assertColor(expected: androidx.compose.ui.graphics.Color, actual: androidx.compose.ui.graphics.Color) {
        assertEquals("red mismatch", expected.red, actual.red, 1e-3f)
        assertEquals("green mismatch", expected.green, actual.green, 1e-3f)
        assertEquals("blue mismatch", expected.blue, actual.blue, 1e-3f)
    }
}