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

    @Test
    fun dayPeriodLetterIsMappedInsteadOfDropped() {
        // 'b' is the CLDR 32+ flexible day period behind the Android 7 crash report. The
        // rewrite maps it to the am/pm marker so the rendered text keeps a day period,
        // and the check stays timezone independent by matching only the letter itself.
        assertEquals("HH:mm a", Dates.clean("HH:mm b"))
        val text = Dates.of("HH:mm b", Locale.US).format(at)
        assertTrue(text.isNotBlank())
        assertFalse(text.contains("b"))
    }

    @Test
    fun localeWeekdayDegradesToNumericWeekday() {
        // 'e' has no API 24 equivalent, the numeric weekday 'E' renders a usable field
        assertEquals("EEE", Dates.clean("eee"))
        assertEquals("E", Dates.clean("c"))
    }

    @Test
    fun chinesePatternKeepsItsLiterals() {
        // 年月日 are non-ASCII literals to SimpleDateFormat, stripping them would break the format
        assertEquals("yyyy年MM月dd日", Dates.clean("yyyy年MM月dd日"))
    }

    @Test
    fun quotedLiteralIsCopiedVerbatim() {
        // Text inside single quotes is plain text: a 'b' there must survive the rewrite,
        // while the same letter outside the quotes is mapped to 'a'
        assertEquals("yyyy'-b-'MM", Dates.clean("yyyy'-b-'MM"))
        assertEquals("yyyy a MM", Dates.clean("yyyy b MM"))
    }

    @Test
    fun escapedQuoteStaysLiteral() {
        // '' is an escaped single quote, so the run after it is still quoted text
        assertEquals("HH''mm'b'", Dates.clean("HH''mm'b'"))
    }

    @Test
    fun separatorOnlyPatternFallsBack() {
        // A pattern left with nothing but separators renders no field at all
        assertEquals(Dates.FALLBACK, Dates.clean("-- ::"))
    }

    @Test
    fun unsupportedLetterWithoutMappingIsDropped() {
        // 'n' is an ICU addition with no API 24 meaning and no equivalent to substitute
        assertEquals("yyyy", Dates.clean("yyyynn"))
    }
}