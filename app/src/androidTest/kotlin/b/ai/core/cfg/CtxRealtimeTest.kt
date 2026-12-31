/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29 13:05:18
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
import androidx.compose.runtime.snapshots.Snapshot
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pins the budget card reading: the window of the selected model is state backed so the
 * ring redraws the moment another model gets picked, and reading the budget inside a
 * snapshot subscription reports a change on that write.
 */
@RunWith(AndroidJUnit4::class)
class CtxRealtimeTest {

    private var savedProf = 0
    private var savedTotal = 0
    private var savedMax = 0
    private var savedMaxMode = false
    private var savedPct = 70

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext<Context>())
        savedProf = Cfg.profCtxTotal
        savedTotal = Cfg.ctxTotal
        savedMax = Cfg.ctxMax
        savedMaxMode = Cfg.maxMode
        savedPct = Cfg.ctxPct
    }

    // Restore every written field so the run leaves the user settings untouched
    @After
    fun tearDown() {
        Cfg.profCtxTotal = savedProf
        Cfg.ctxTotal = savedTotal
        Cfg.ctxMax = savedMax
        Cfg.maxMode = savedMaxMode
        Cfg.ctxPct = savedPct
    }

    // The model window is observable, reading the budget inside a snapshot registers a read
    @Test
    fun budgetReadIsTrackedByTheSnapshot() {
        Cfg.maxMode = false
        Cfg.ctxTotal = 64_000
        Cfg.ctxPct = 50
        Cfg.profCtxTotal = 32_000
        var reads = 0
        val value =
            Snapshot.observe(readObserver = { reads++ }, writeObserver = null) {
                Cfg.ctxTokenBudget
            }
        assertEquals(16_000, value)
        assertTrue(reads > 0)
        Cfg.profCtxTotal = 128_000
        assertEquals(64_000, Cfg.ctxTokenBudget)
    }

    // Switching models never needs a reload, the value is live right after the write
    @Test
    fun budgetFollowsTheModelWindowImmediately() {
        Cfg.maxMode = false
        Cfg.ctxTotal = 64_000
        Cfg.ctxPct = 70
        Cfg.profCtxTotal = 0
        assertEquals(44_800, Cfg.ctxTokenBudget)
        Cfg.profCtxTotal = 200_000
        assertEquals(140_000, Cfg.ctxTokenBudget)
        Cfg.profCtxTotal = 0
        assertEquals(44_800, Cfg.ctxTokenBudget)
    }

    // Max mode outranks the model window, so the ring shows the max budget while it is on
    @Test
    fun maxModeOverridesTheModelWindowInTheRing() {
        Cfg.ctxTotal = 64_000
        Cfg.ctxMax = 512_000
        Cfg.ctxPct = 50
        Cfg.profCtxTotal = 32_000
        Cfg.maxMode = false
        assertEquals(16_000, Cfg.ctxTokenBudget)
        Cfg.maxMode = true
        assertEquals(256_000, Cfg.ctxTokenBudget)
        Cfg.maxMode = false
        assertEquals(16_000, Cfg.ctxTokenBudget)
    }

    // Writing the model window never leaks into the persisted preference store
    @Test
    fun modelWindowIsNotPersisted() {
        Cfg.profCtxTotal = 123_456
        assertEquals(123_456, Cfg.profCtxTotal)
        assertTrue(Cfg.ctxWin > 0)
        val prefs = b.ai.core.cfg.io.Prefs.get(ApplicationProvider.getApplicationContext())
        assertTrue(!prefs.contains("__prof_ctx_total"))
    }
}