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
 * ChargeTapTest.kt — guards tap-to-level on the Codex thinking effort slider.
 *
 * A tap on the track always picks the nearest whole level; the tap setting selects whether the
 * fill and knob slide there with the release spring (default) or snap instantly.
 */

package b.ai.ui.input

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChargeTapTest {

    private var savedTap = ""

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        savedTap = Cfg.chargeTap
    }

    // Restore the user setting so the run leaves the app untouched
    @After
    fun tearDown() {
        Cfg.chargeTap = savedTap
    }

    @Test
    fun tapPicksTheNearestWholeLevel() {
        // Four levels sit at 0, 1/3, 2/3 and 1
        assertEquals(0f, chargeTapRatio(0.1f, 4), 1e-6f)
        assertEquals(1f / 3f, chargeTapRatio(0.4f, 4), 1e-6f)
        assertEquals(2f / 3f, chargeTapRatio(0.6f, 4), 1e-6f)
        assertEquals(1f, chargeTapRatio(0.95f, 4), 1e-6f)
    }

    @Test
    fun tapRatioAlwaysLandsOnAnExactLevel() {
        for (i in 0..20) {
            val r = chargeTapRatio(i / 20f, 5)
            val steps = r * 4f
            assertEquals(steps, Math.round(steps).toFloat(), 1e-5f)
        }
    }

    @Test
    fun tapRatioClampsOutOfRangeInput() {
        assertEquals(0f, chargeTapRatio(-0.5f, 4), 1e-6f)
        assertEquals(1f, chargeTapRatio(1.5f, 4), 1e-6f)
    }

    @Test
    fun twoLevelsTapBetweenEnds() {
        assertEquals(0f, chargeTapRatio(0.2f, 2), 1e-6f)
        assertEquals(1f, chargeTapRatio(0.8f, 2), 1e-6f)
    }

    @Test
    fun tapShipsSmoothByDefault() {
        assertEquals("smooth", Cfg.ChargeDefaults.Tap)
        assertEquals(ChargeTapSmooth, Cfg.ChargeDefaults.Tap)
    }

    @Test
    fun tapSettingIsPersisted() {
        Cfg.chargeTap = ChargeTapInstant
        assertEquals(ChargeTapInstant, Cfg.chargeTap)
        Cfg.chargeTap = ChargeTapSmooth
        assertEquals(ChargeTapSmooth, Cfg.chargeTap)
    }

    @Test
    fun tapMoveStartsFromTheCurrentKnobNotTheTarget() {
        // Knob sits at the bottom level, the tap lands on the top level: the slide must start at 0
        val mv = chargeTapMove(0f, 0.95f, 4)
        assertEquals(0f, mv.from, 1e-6f)
        assertEquals(1f, mv.to, 1e-6f)
        assertEquals(3, mv.index)
        // A tap that stays on the same level has equal ends, so nothing animates
        val same = chargeTapMove(1f / 3f, 0.35f, 4)
        assertEquals(same.from, same.to, 1e-6f)
        assertEquals(1, same.index)
    }

    @Test
    fun tapMoveClampsTheStartRatio() {
        assertEquals(1f, chargeTapMove(2f, 0.9f, 4).from, 1e-6f)
        assertEquals(0f, chargeTapMove(-1f, 0.1f, 4).from, 1e-6f)
    }

    @Test
    fun tapMoveIndexMatchesTheTargetLevel() {
        for (i in 0..20) {
            val mv = chargeTapMove(0.5f, i / 20f, 5)
            assertEquals(Math.round(mv.to * 4f), mv.index)
        }
    }
}