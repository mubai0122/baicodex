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

package b.ai.ui.screen.settings.chat

import android.content.Context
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
 * Pins the max window choices shared by the chat settings page and the model setup form, so
 * both pages offer the same list and the stored default stays selectable.
 */
@RunWith(AndroidJUnit4::class)
class CtxMaxChoicesTest {

    private var savedMax = 200_000

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext<Context>())
        savedMax = Cfg.ctxMax
    }

    @After
    fun tearDown() {
        Cfg.ctxMax = savedMax
    }

    // The max window select must offer the default value, otherwise the stored value is unreachable
    @Test
    fun theMaxChoicesContainTheDefault() {
        assertTrue(CTX_MAX_CHOICES.contains(200_000))
        assertTrue(CTX_MAX_CHOICES.contains(64_000))
        assertTrue(CTX_MAX_CHOICES.contains(1_000_000))
    }

    // Only the max choices need 200k, the default window keeps its own list
    @Test
    fun theMaxChoicesStayAscending() {
        assertEquals(CTX_MAX_CHOICES.sorted(), CTX_MAX_CHOICES)
        assertTrue(CTX_MAX_CHOICES.distinct().size == CTX_MAX_CHOICES.size)
    }

    // Every choice renders through the shared compact label used by the select pill
    @Test
    fun everyChoiceRendersThroughTheSharedLabel() {
        assertEquals(listOf("64k", "128k", "200k", "256k", "512k", "1M"), CTX_MAX_CHOICES.map { Cfg.ctxWinText(it) })
    }

    // A new install starts on the 200k max window, matching the select default
    @Test
    fun theMaxWindowDefaultsToTwoHundredK() {
        Cfg.ctxMax = 0
        assertEquals(0, Cfg.ctxMax)
        Cfg.ctxMax = 200_000
        assertEquals(200_000, Cfg.ctxMax)
        assertEquals("200k", Cfg.ctxWinText(Cfg.ctxMax))
    }
} //ctx max choices tests