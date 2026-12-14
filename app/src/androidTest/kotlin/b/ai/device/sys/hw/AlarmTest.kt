/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 10:15:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the system clock alarm bridge.
 *
 * An accepted alarm opens the clock app and writes a real alarm into the user's
 * list, so the accepted path is not exercised here. What is tested is the whole
 * validation surface, which is where a wrong argument would otherwise reach the
 * clock, plus the vendor fallback table, which must be non empty for every ROM
 * that ships a clock under a non AOSP package name.
 */

package b.ai.device.sys.hw

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.device.sys.hw.alarm.BaseAlarm
import b.ai.device.sys.hw.alarm.ClockAlarm
import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AlarmTest {

    /** Exposes the vendor fallback list without launching an intent. */
    private class Probe : BaseAlarm() {
        val pkgs: List<String> get() = fallbackPackages()
    } //clock probe

    @Test
    fun hourOutOfRangeIsRejected() {
        listOf(-1, 24, 99).forEach { h ->
            val r = ClockAlarm.setAlarm(h, 0, "", emptyList(), true)
            assertFalse("hour=$h", r.ok)
            assertTrue(r.text.contains("0..23"))
        }
    } //hour range

    @Test
    fun minuteOutOfRangeIsRejected() {
        listOf(-1, 60, 61).forEach { m ->
            val r = ClockAlarm.setAlarm(12, m, "", emptyList(), true)
            assertFalse("minute=$m", r.ok)
            assertTrue(r.text.contains("0..59"))
        }
    } //minute range

    @Test
    fun badWeekdayIsRejected() {
        //1 is Monday and 7 is Sunday; 0 and 8 are the classic off by one
        listOf(0, 8, 9).forEach { d ->
            val r = ClockAlarm.setAlarm(7, 30, "起床", listOf(1, d), true)
            assertFalse("day=$d", r.ok)
            assertTrue(r.text.contains("1..7"))
        }
    } //weekday range

    @Test
    fun timerRejectsNonPositiveAndTooLong() {
        listOf(0, -5, 86_401).forEach { s ->
            val r = ClockAlarm.setTimer(s, "", true)
            assertFalse("seconds=$s", r.ok)
            assertTrue(r.text.contains("86400"))
        }
    } //timer range

    @Test
    fun dispatcherPassesDaysArrayThrough() {
        //A bad day inside the JSON array must still be caught after parsing
        val r = Hw.run("alarm", JSONObject().put("hour", 8).put("minute", 0)
            .put("days", org.json.JSONArray().put(1).put(9)))
        assertFalse(r.ok)
        assertTrue(r.text.contains("1..7"))
    } //days array parsing

    @Test
    fun baseAlarmHasNoFallbackPackages() {
        //The generic ROM relies on the declared intent filter alone
        assertTrue(Probe().pkgs.isEmpty())
    } //base fallback

    @Test
    fun selectedImplementationIsANamedClass() {
        assertTrue(ClockAlarm.name.endsWith("Alarm"))
    } //impl name
} //alarm tests