/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 02:15:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the mandatory question gate of ask_user.
package b.ai.agent.run

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.agent.run.aux.ask.AskCheck
import b.ai.agent.run.aux.ask.AskVerdict

/** Covers which question blocks a submit and which one is reported first. */
@RunWith(AndroidJUnit4::class)
class AskCheckTest {

    @Test
    fun allOptionalAlwaysSubmits() {
        val qs = listOf(q("a"), q("b"))
        // Nothing is mandatory, so an all blank answer list still goes through
        assertEquals(AskVerdict.Ok, AskCheck.check(qs, listOf("", "")))
    }

    @Test
    fun blankMandatoryBlocksSubmit() {
        val qs = listOf(q("a", must = true))
        assertEquals(AskVerdict.Missing(0), AskCheck.check(qs, listOf("")))
    }

    @Test
    fun answeredMandatorySubmits() {
        val qs = listOf(q("a", must = true))
        assertEquals(AskVerdict.Ok, AskCheck.check(qs, listOf("選項 A")))
    }

    @Test
    fun firstBlankMandatoryIsReported() {
        val qs = listOf(q("a", must = true), q("b", must = true), q("c", must = true))
        // Only the earliest blank one is reported so the sheet can jump straight to it
        assertEquals(AskVerdict.Missing(1), AskCheck.check(qs, listOf("x", "", "")))
    }

    @Test
    fun optionalGapIsSkipped() {
        val qs = listOf(q("a"), q("b", must = true))
        // Blank on an optional question does not mask the blank mandatory one behind it
        assertEquals(AskVerdict.Missing(1), AskCheck.check(qs, listOf("", "")))
    }

    @Test
    fun shortAnswerListCountsAsBlank() {
        val qs = listOf(q("a"), q("b", must = true))
        // Fewer answers than questions must not throw and must not pass the gate
        assertEquals(AskVerdict.Missing(1), AskCheck.check(qs, listOf("/")))
    }

    @Test
    fun whitespaceOnlyCountsAsBlank() {
        val qs = listOf(q("a", must = true))
        assertEquals(AskVerdict.Missing(0), AskCheck.check(qs, listOf("   ")))
    }

    private fun q(title: String, must: Boolean = false) =
        AskQuestion(title = title, options = listOf("A", "B"), multi = false, other = true, must = must)
}