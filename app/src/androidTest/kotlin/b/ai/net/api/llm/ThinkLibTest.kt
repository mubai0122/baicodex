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
 * Guards the flag driven "thinking library can be updated" prompt.
 *
 * One stored int is the whole state: zero asks, one never asks again, and the update action is
 * the same restore call the settings page runs.
 */

package b.ai.net.api.llm

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.net.api.llm.think.ThinkAuto
import b.ai.net.api.llm.think.ThinkLib

@RunWith(AndroidJUnit4::class)
class ThinkLibTest {

    private var ackBefore = 0

    private var rulesBefore = ""

    @Before
    fun setUp() {
        ackBefore = Cfg.thinkLibAck
        rulesBefore = Cfg.thinkRules
        Cfg.thinkLibAck = 0
        Cfg.thinkRules = ""
    }

    @After
    fun tearDown() {
        Cfg.thinkLibAck = ackBefore
        Cfg.thinkRules = rulesBefore
    }

    // A fresh install carries the default zero flag, so the prompt is owed once
    @Test
    fun zeroFlagAsksOnce() {
        assertTrue(ThinkLib.pending())
    }

    // Any answer closes the prompt for good, the stored rules play no part in it
    @Test
    fun answerClosesThePrompt() {
        ThinkLib.ack()
        assertEquals(ThinkLib.ASKED, Cfg.thinkLibAck)
        assertFalse(ThinkLib.pending())
    }

    // The prompt ignores the table completely, an empty one is not a reason to skip
    @Test
    fun emptyTableStillAsks() {
        Cfg.thinkRules = ""
        assertTrue(ThinkLib.pending())
    }

    // Update drops the stored table, closes the prompt and reports the built in rule count the
    // result line of the dialog shows
    @Test
    fun updateDropsTheTableAndCloses() {
        Cfg.thinkRules = "[]"
        val count = ThinkLib.apply()
        assertEquals("", Cfg.thinkRules)
        assertEquals(ThinkLib.ASKED, Cfg.thinkLibAck)
        assertFalse(ThinkLib.pending())
        assertEquals(ThinkAuto.rules().size, count)
        assertTrue(count > 0)
    }

    // A different stored value still counts as answered, the check is against the exact one
    @Test
    fun onlyOneClosesThePrompt() {
        Cfg.thinkLibAck = 2
        assertTrue(ThinkLib.pending())
        Cfg.thinkLibAck = ThinkLib.ASKED
        assertFalse(ThinkLib.pending())
    }
}