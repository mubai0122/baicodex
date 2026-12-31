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

package b.ai.core.cfg

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pins the two-tier context window: a global default used while max mode is off and a
 * separate max window used while it is on, with a per-profile override winning over both.
 */
@RunWith(AndroidJUnit4::class)
class CtxWindowTest {

    private var savedTotal = 0
    private var savedMax = 0
    private var savedMaxMode = false
    private var savedPct = 70
    private var savedProf = 0

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext<Context>())
        savedTotal = Cfg.ctxTotal
        savedMax = Cfg.ctxMax
        savedMaxMode = Cfg.maxMode
        savedPct = Cfg.ctxPct
        savedProf = Cfg.profCtxTotal
    }

    // Restore every written field so the run leaves the user settings untouched
    @After
    fun tearDown() {
        Cfg.ctxTotal = savedTotal
        Cfg.ctxMax = savedMax
        Cfg.maxMode = savedMaxMode
        Cfg.ctxPct = savedPct
        Cfg.profCtxTotal = savedProf
    }

    // Max mode outranks the model window, the model window outranks the global default
    @Test
    fun maxModeOutranksTheModelWindow() {
        assertEquals(200_000, Cfg.ctxWinOf(32_000, true, 64_000, 200_000))
        assertEquals(200_000, Cfg.ctxWinOf(200_000, false, 64_000, 100_000))
        assertEquals(64_000, Cfg.ctxWinOf(0, false, 64_000, 100_000))
    }

    // Max mode swaps in the max window instead of the default
    @Test
    fun maxModeSwitchesToTheMaxWindow() {
        assertEquals(200_000, Cfg.ctxWinOf(0, true, 64_000, 200_000))
    }

    // With max mode off the default window is used
    @Test
    fun defaultWindowIsUsedWhileMaxModeIsOff() {
        assertEquals(64_000, Cfg.ctxWinOf(0, false, 64_000, 200_000))
    }

    // Toggling max mode never overwrites the stored default, so it comes back when turned off
    @Test
    fun togglingMaxModeKeepsTheDefaultWindow() {
        Cfg.ctxTotal = 64_000
        Cfg.ctxMax = 200_000
        Cfg.maxMode = false
        assertEquals(64_000, Cfg.ctxWin)
        Cfg.maxMode = true
        assertEquals(200_000, Cfg.ctxWin)
        Cfg.maxMode = false
        assertEquals(64_000, Cfg.ctxWin)
        assertEquals(64_000, Cfg.ctxTotal)
    }

    // Both windows round trip through the preference store
    @Test
    fun bothWindowsRoundTrip() {
        Cfg.ctxTotal = 128_000
        Cfg.ctxMax = 512_000
        assertEquals(128_000, Cfg.ctxTotal)
        assertEquals(512_000, Cfg.ctxMax)
    }

    // The token budget still derives from the effective window and the percent threshold
    @Test
    fun tokenBudgetFollowsTheEffectiveWindow() {
        Cfg.profCtxTotal = 0
        Cfg.ctxTotal = 100_000
        Cfg.ctxMax = 200_000
        Cfg.ctxPct = 50
        Cfg.maxMode = false
        assertEquals(50_000, Cfg.ctxTokenBudget)
        Cfg.maxMode = true
        assertEquals(100_000, Cfg.ctxTokenBudget)
    }

    // The shared label renders the compact k / M form used by both selects
    @Test
    fun windowLabelIsCompact() {
        assertEquals("64k", Cfg.ctxWinText(64_000))
        assertEquals("200k", Cfg.ctxWinText(200_000))
        assertEquals("1M", Cfg.ctxWinText(1_000_000))
    }
} //ctx window tests