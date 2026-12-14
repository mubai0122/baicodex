/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 10:17:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the system calendar bridge.
 *
 * Inserting an accepted event opens the calendar app, so only the validation and
 * the pure helpers are asserted. The helpers matter most: the day parser and the
 * midnight normalizer are what makes an all day event land on the right date
 * instead of being shifted by the zone offset.
 */

package b.ai.device.sys.hw

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.device.sys.hw.calendar.BaseCalendar
import b.ai.device.sys.hw.calendar.Event
import b.ai.device.sys.hw.calendar.SysCalendar
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar
import java.util.TimeZone

@RunWith(AndroidJUnit4::class)
class CalendarTest {

    /** Exposes the protected helpers; no intent is launched by these. */
    private class Probe : BaseCalendar() {
        fun parsed(text: String): Long? = parse(text)

        fun zero(ms: Long): Long = midnight(ms)

        fun summary(e: Event): String = describe(e)
    } //calendar probe

    private val probe = Probe()

    @Test
    fun emptyTitleIsRejected() {
        val r = SysCalendar.insert(Event(title = "  ", begin = 1_800_000_000_000L, end = 1_800_000_600_000L))
        assertFalse(r.ok)
        assertTrue(r.text.contains("title"))
    } //title required

    @Test
    fun endBeforeBeginIsRejected() {
        val r = SysCalendar.insert(
            Event(title = "开会", begin = 1_800_000_600_000L, end = 1_800_000_000_000L)
        )
        assertFalse(r.ok)
        assertTrue(r.text.contains("end < begin"))
    } //order check

    @Test
    fun dateOnlyAndDateTimeBothParse() {
        assertNotNull(probe.parsed("2026-03-05"))
        assertNotNull(probe.parsed("2026-03-05 08:30"))
    } //parse formats

    @Test
    fun garbageTextDoesNotParse() {
        assertNull(probe.parsed("随便写的"))
    } //parse rejection

    @Test
    fun parsedDateStartsAtLocalMidnight() {
        //The day only pattern must resolve to 00:00 local, not to UTC midnight
        val ms = probe.parsed("2026-03-05")!!
        val c = Calendar.getInstance().apply { timeInMillis = ms }
        assertEquals(0, c.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, c.get(Calendar.MINUTE))
        assertEquals(0, c.get(Calendar.SECOND))
    } //day normalization

    @Test
    fun midnightNormalizerClearsTheClock() {
        val now = System.currentTimeMillis()
        val z = probe.zero(now)
        val c = Calendar.getInstance().apply { timeInMillis = z }
        assertEquals(0, c.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, c.get(Calendar.MILLISECOND))
        //Same day, so the delta must be under one full day
        assertTrue(now - z in 0..86_400_000L)
    } //midnight helper

    @Test
    fun summaryMentionsAllDayAndRepeat() {
        val begin = probe.parsed("2026-03-05")!!
        val once = probe.summary(Event(title = "开会", begin = begin, end = begin + 3_600_000L))
        assertFalse(once.contains("全天"))
        assertFalse(once.contains("重复规则"))
        val rep = probe.summary(
            Event(
                title = "站会",
                begin = begin,
                end = begin + 86_400_000L,
                allDay = true,
                rrule = "FREQ=WEEKLY;BYDAY=MO"
            )
        )
        assertTrue(rep.contains("全天"))
        assertTrue(rep.contains("FREQ=WEEKLY"))
    } //summary shape

    @Test
    fun openRejectsUnparsableDay() {
        val r = Hw.run("calendar_open", JSONObject().put("day", "随便写的"))
        assertFalse(r.ok)
        assertTrue(r.text.contains("yyyy-MM-dd"))
    } //open day validation

    @Test
    fun timezoneDefaultsToLocalZone() {
        val e = Event(title = "t", begin = 0L, end = 1L)
        assertEquals(TimeZone.getDefault().id, e.timezone)
    } //timezone default
} //calendar tests