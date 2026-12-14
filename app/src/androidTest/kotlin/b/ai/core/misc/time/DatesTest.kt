/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 19:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the crash-proof date formatter.
 *
 * A rejected pattern letter inside a class initializer becomes
 * ExceptionInInitializerError during Application.onCreate, which kills the app before
 * any UI exists. These cases pin the contract that no pattern input can throw, that
 * illegal letters are stripped instead of propagated, and that the returned instance
 * formats a real date.
 */

package b.ai.core.misc.time

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Date
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class DatesTest {

    // A fixed instant keeps the formatted output stable: 2024-05-06 07:08:09 UTC
    private val at = Date(1714979289000L)

    @Test
    fun flexibleDayPeriodPatternDoesNotThrow() {
        // 'P' is the letter behind the Android 7 crash: API 24 rejects it outright
        val f = Dates.of("yyyy-MM-dd HH:mm:ss P", Locale.US)
        assertTrue(f.format(at).isNotBlank())
    }

    @Test
    fun illegalLetterIsStrippedAndDatePartSurvives() {
        val f = Dates.of("yyyy-MM-dd P", Locale.US)
        val text = f.format(at)
        // The legal part must still render, so the year shows up as four digits
        assertTrue(text.contains("2024"))
        assertFalse(text.contains("P"))
    }

    @Test
    fun cleanKeepsLegalLettersAndSeparators() {
        assertEquals("yyyy-MM-dd HH:mm:ss", Dates.clean("yyyy-MM-dd HH:mm:ss"))
        assertEquals("yyyy-MM-dd", Dates.clean("yyyy-MM-dd P"))
    }

    @Test
    fun cleanReturnsFallbackWhenNothingUsableIsLeft() {
        // Only illegal letters remain, an empty pattern would throw on retry
        assertEquals(Dates.FALLBACK, Dates.clean("PPPPP"))
    }

    @Test
    fun blankPatternReturnsFallbackFormatter() {
        val f = Dates.of("")
        assertTrue(f.format(at).isNotBlank())
    }

    @Test
    fun legalPatternKeepsRequestedShape() {
        val f = Dates.of("yyyy-MM-dd", Locale.US)
        assertEquals("2024-05-06", f.format(at))
    }

    @Test
    fun everyCallReturnsFreshInstance() {
        // SimpleDateFormat is mutable and not thread safe, sharing one instance races
        val a = Dates.of("yyyy-MM-dd")
        val b = Dates.of("yyyy-MM-dd")
        assertNotSame(a, b)
    }
}