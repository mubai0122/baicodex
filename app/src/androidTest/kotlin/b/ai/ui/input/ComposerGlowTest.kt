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
 * Pins the pure rules of the composer typing light.
 *
 * The light is the fluted glass of the reference prompt bar: one keystroke pushes a fixed slice of
 * charge, the charge bleeds away exponentially, the visible light eases after the charge and the
 * ambient clock speeds up with it. Every constant of that loop is asserted here so a refactor can
 * never drift away from the reference shader again.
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
class ComposerGlowTest {

    private var savedGlow = true

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        savedGlow = Cfg.seNewGlow
    }

    // Restore the user setting so the run leaves the app untouched
    @After
    fun tearDown() {
        Cfg.seNewGlow = savedGlow
    }

    // One keystroke adds the reference slice of charge
    @Test
    fun keystrokeAddsTheReferenceSlice() {
        assertEquals(GlowChargePerKey, glowAfterKey(0f), 1e-6f)
        assertEquals(0.38f, GlowChargePerKey, 1e-6f)
    }

    // Charge never climbs past the ceiling even after a burst of keystrokes
    @Test
    fun chargeIsCappedAtOne() {
        var c = 0f
        repeat(20) { c = glowAfterKey(c) }
        assertEquals(GlowMaxCharge, c, 1e-6f)
    }

    // The reference light responds to typing harder at the maximum effort level
    @Test
    fun boostScalesTheAddedCharge() {
        assertEquals(0f, glowAfterKey(0f, boost = 0f), 1e-6f)
        assertEquals(GlowChargePerKey * 2f, glowAfterKey(0f, boost = 2f), 1e-6f)
    }

    // The charge decays on the exponential curve of the reference bar
    @Test
    fun chargeDecaysExponentially() {
        val after = glowDecay(1f, 0.25f)
        assertEquals(kotlin.math.exp(-GlowDecayRate * 0.25f), after, 1e-4f)
        assertTrue(glowDecay(1f, 0.5f) < after)
    }

    // A zero step leaves the charge untouched and a huge step parks the light completely
    @Test
    fun decayHandlesZeroAndHugeSteps() {
        assertEquals(0.6f, glowDecay(0.6f, 0f), 1e-6f)
        assertEquals(0f, glowDecay(0.6f, 10f), 1e-6f)
    }

    // Out of range charge is clamped before it is decayed
    @Test
    fun decayClampsOutOfRangeCharge() {
        assertEquals(0f, glowDecay(0f, 0.1f), 1e-6f)
        assertTrue(glowDecay(3f, 0.01f) <= GlowMaxCharge)
    }

    // The visible light eases after the charge with the reference constant of twelve
    @Test
    fun lightRelaxesAfterTheCharge() {
        val dt = 0.016f
        val k = 1f - kotlin.math.exp(-GlowEase * dt)
        assertEquals(GlowEase, 12f, 1e-6f)
        assertEquals(0f + (1f - 0f) * k, glowRelax(1f, 0f, dt), 1e-6f)
        // A zero step leaves the light exactly where it was
        assertEquals(0.4f, glowRelax(1f, 0.4f, 0f), 1e-6f)
        // The light never overshoots its target and never leaves the unit interval
        val risen = glowRelax(1f, 0.9f, dt)
        assertTrue("the light must not climb past the charge, got $risen", risen <= 1f)
        assertTrue(risen >= 0.9f)
    }

    // The ambient clock runs slow while calm and fast while the light is charged
    @Test
    fun clockSpeedsUpWithTheLight() {
        assertEquals(GlowClockBase, glowClockScale(0f), 1e-6f)
        assertEquals(GlowClockBase + GlowClockGain, glowClockScale(1f), 1e-6f)
        assertTrue(glowClockScale(0.5f) > glowClockScale(0.2f))
    }

    // One frame advances the clock by the scaled step, a zero step leaves it untouched
    @Test
    fun clockStepFollowsTheLight() {
        assertEquals(0.4f, glowClockStep(0.4f, 0f, 1f), 1e-6f)
        assertEquals(0.4f + 0.5f * GlowClockBase, glowClockStep(0.4f, 0.5f, 0f), 1e-5f)
        assertTrue(glowClockStep(0f, 1f, 1f) > glowClockStep(0f, 1f, 0f))
    }

    // The shader reads the clock three quarters slower than the frame clock, like the reference
    @Test
    fun shaderTimeScalesTheClock() {
        assertEquals(0.75f, GlowTimeScale, 1e-6f)
        assertEquals(0.75f, glowTimeOf(1f), 1e-6f)
        assertEquals(0f, glowTimeOf(0f), 1e-6f)
    }

    // A fresh state is cold and the first keystroke charges it without lighting it yet
    @Test
    fun stateStartsColdAndWakesOnAKeystroke() {
        val state = ComposerGlowState()
        assertEquals(0f, state.charge, 1e-6f)
        assertEquals(0f, state.energy, 1e-6f)
        assertEquals(0f, state.clock, 1e-6f)
        state.bump()
        assertEquals(GlowChargePerKey, state.charge, 1e-6f)
        // The visible light needs a frame to ease up to the charge
        assertEquals(0f, state.energy, 1e-6f)
        state.frame(0.016f)
        assertTrue("the light must ease up after a frame", state.energy > 0f)
        assertTrue("the light must stay under the charge", state.energy < state.charge)
        assertTrue("the clock must start moving", state.clock > 0f)
    }

    // A frame chain bleeds the charge all the way back to a calm card
    @Test
    fun chargeBleedsBackToCalm() {
        val state = ComposerGlowState()
        state.bump(boost = 3f)
        repeat(200) { state.frame(0.016f) }
        assertTrue("the charge must be spent, got ${state.charge}", state.charge < GlowFloor)
        assertTrue("the light must fade out, got ${state.energy}", state.energy < 0.01f)
    }

    // A stalled frame never jumps the loop, the reference clamps its delta to fifty milliseconds
    @Test
    fun stalledFrameStepIsClamped() {
        assertEquals(0.05f, GlowMaxStep, 1e-6f)
        val fast = ComposerGlowState().apply { bump() }
        val stalled = ComposerGlowState().apply { bump() }
        fast.frame(GlowMaxStep)
        // A ten second stall must land exactly where one clamped step lands
        stalled.frame(10f)
        assertEquals(fast.charge, stalled.charge, 1e-6f)
        assertEquals(fast.energy, stalled.energy, 1e-6f)
        assertEquals(fast.clock, stalled.clock, 1e-6f)
    }

    // The reset of the switch parks every part of the light
    @Test
    fun resetParksTheWholeLight() {
        val state = ComposerGlowState()
        state.bump(boost = 2f)
        state.frame(0.05f)
        state.reset()
        assertEquals(0f, state.charge, 1e-6f)
        assertEquals(0f, state.energy, 1e-6f)
        assertEquals(0f, state.clock, 1e-6f)
    }

    // The light is armed only while the parent slider switch and its own switch are both on
    @Test
    fun theLightNeedsBothSwitches() {
        assertTrue(glowEnabled(newCharge = true, glowPref = true))
        assertFalse("the parent switch must own the light", glowEnabled(false, true))
        assertFalse("the child switch must keep its veto", glowEnabled(true, false))
        assertFalse(glowEnabled(false, false))
    }

    // The light only wakes on the top effort tier of the slider
    @Test
    fun theLightOnlyWakesAtTheTopEffort() {
        val labels = listOf("low", "medium", "high", "max")
        assertTrue(glowEffortAtMax(think = true, labels = labels, effort = "max"))
        // The comparison ignores the case and the blanks of the stored value
        assertTrue(glowEffortAtMax(true, labels, " MAX "))
        // Any tier below the top keeps the composer calm
        assertFalse(glowEffortAtMax(true, labels, "high"))
        assertFalse(glowEffortAtMax(true, labels, "low"))
    }

    // A disabled think switch or a single tier slider never arms the light
    @Test
    fun theTopEffortNeedsThinkAndTwoTiers() {
        assertFalse("think off must park the light", glowEffortAtMax(false, listOf("low", "max"), "max"))
        assertFalse("a single tier has no top", glowEffortAtMax(true, listOf("max"), "max"))
        assertFalse("an empty table has no top", glowEffortAtMax(true, emptyList(), "max"))
        assertFalse("an unknown effort is not the top", glowEffortAtMax(true, listOf("low", "max"), "xhigh"))
    }

    // The full gate of the light is both switches plus the top effort tier
    @Test
    fun theArmedGateNeedsTheSwitchesAndTheTopTier() {
        assertTrue(glowArmed(newCharge = true, glowPref = true, atMax = true))
        assertFalse(glowArmed(true, true, false))
        assertFalse(glowArmed(false, true, true))
        assertFalse(glowArmed(true, false, true))
        assertFalse(glowArmed(false, false, false))
    }

    // The permanent glow drops the tier check but still follows the think switch
    @Test
    fun thePermanentGlowSkipsTheTierAndFollowsThink() {
        // Below the top tier the light stays on while think runs
        assertTrue(glowArmed(true, true, atMax = false, always = true, think = true))
        assertTrue("the top tier still lights it up", glowArmed(true, true, true, true, true))
        assertFalse("think off parks the light again", glowArmed(true, true, false, true, false))
        assertFalse("the permanent glow never bypasses the switches", glowArmed(false, true, true, true, true))
        assertFalse(glowArmed(true, false, false, true, true))
        assertFalse(glowArmed(true, true, false, false, true))
    }

    // The permanent glow ships off so the top tier gate stays the default behaviour
    @Test
    fun thePermanentGlowShipsOff() {
        assertFalse("the permanent glow must default to off", Cfg.ChargeDefaults.GlowAlways)
        assertFalse(Cfg.seGlowAlways)
        Cfg.seGlowAlways = true
        assertTrue("turning the switch on must persist", Cfg.seGlowAlways)
        Cfg.seGlowAlways = false
        assertFalse("the switch can be turned back off", Cfg.seGlowAlways)
    }

    // The light ships off and can be turned on by hand
    @Test
    fun theGlowSwitchShipsOffByDefault() {
        assertFalse("the typing light must default to off", Cfg.ChargeDefaults.Glow)
        assertFalse(Cfg.seNewGlow)
        Cfg.seNewGlow = false
        assertFalse("turning the switch off must persist", Cfg.seNewGlow)
        Cfg.seNewGlow = true
        assertTrue("the switch can be turned back on", Cfg.seNewGlow)
    }
}