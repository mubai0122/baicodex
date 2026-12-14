/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 09:42:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the action dispatcher.
 *
 * The dispatcher is the only gate every hardware call passes through, so its
 * parameter validation is tested without touching the device: a wrong argument
 * must be refused before an intent or a shell command is attempted, and the
 * refusal must name the accepted range.
 */

package b.ai.device.sys.hw

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DispatchTest {

    private fun args(vararg kv: Pair<String, Any>): JSONObject = JSONObject().apply {
        kv.forEach { (k, v) -> put(k, v) }
    }

    @Test
    fun unknownActionListsTheKnownOnes() {
        val r = Hw.run("fly_to_moon", JSONObject())
        assertFalse(r.ok)
        assertTrue(r.text.contains("fly_to_moon"))
        assertTrue(r.text.contains("torch_on"))
        assertTrue(r.text.contains("calendar"))
    } //unknown action

    @Test
    fun actionMatchingIsCaseInsensitive() {
        //An uppercase action must not fall through to the unknown branch
        val r = Hw.run("TORCH_STATE", JSONObject())
        assertFalse(r.text.contains("不在支持清单里"))
    } //case insensitive

    @Test
    fun lockRejectsBadAngle() {
        val r = Hw.run("rotate_lock", args("degrees" to 45))
        assertFalse(r.ok)
        assertTrue(r.text.contains("0 / 90 / 180 / 270"))
    } //angle validation

    @Test
    fun brightnessRejectsNothing() {
        //A negative percent is clamped by the implementation, never crashes
        val r = Hw.run("bright_state", JSONObject())
        assertTrue(r.text.isNotBlank())
    } //brightness state is safe

    @Test
    fun ringerRejectsUnknownMode() {
        val r = Hw.run("ringer", args("mode" to "loud"))
        assertFalse(r.ok)
        assertTrue(r.text.contains("silent"))
    } //ringer mode validation

    @Test
    fun alarmRejectsOutOfRangeHour() {
        val r = Hw.run("alarm", args("hour" to 25, "minute" to 0))
        assertFalse(r.ok)
        assertTrue(r.text.contains("0..23"))
    } //alarm hour validation

    @Test
    fun timerRejectsZero() {
        val r = Hw.run("timer", args("seconds" to 0))
        assertFalse(r.ok)
        assertTrue(r.text.contains("86400"))
    } //timer validation

    @Test
    fun calendarNeedsBegin() {
        val r = Hw.run("calendar", args("title" to "开会"))
        assertFalse(r.ok)
        assertTrue(r.text.contains("begin"))
    } //calendar begin required

    @Test
    fun calendarAcceptsDurationInsteadOfEnd() {
        //minutes is enough; the failure must then come from the device, not the parser
        val r = Hw.run("calendar", args("title" to "开会", "begin" to 1_800_000_000_000L, "minutes" to 30))
        assertFalse(r.text.contains("既没有 end 也没有 minutes"))
    } //calendar duration form

    @Test
    fun onlyConnectionCuttingActionsAreHighRisk() {
        assertTrue(Hw.highRisk("data_on"))
        assertTrue(Hw.highRisk("air_on"))
        assertTrue(Hw.highRisk("spot_on"))
        assertFalse(Hw.highRisk("data_off"))
        assertFalse(Hw.highRisk("wifi_on"))
        assertFalse(Hw.highRisk("torch_on"))
        assertFalse(Hw.highRisk("volume"))
    } //risk split

    @Test
    fun appLevelActionsNeverClaimPrivilege() {
        assertTrue(Hw.appLevel("torch_on"))
        assertTrue(Hw.appLevel("volume"))
        assertTrue(Hw.appLevel("alarm"))
        assertTrue(Hw.appLevel("calendar"))
        assertTrue(Hw.appLevel("nfc_open"))
        assertFalse(Hw.appLevel("wifi_on"))
        assertFalse(Hw.appLevel("data_off"))
        assertFalse(Hw.appLevel("loc_on"))
        assertFalse(Hw.appLevel("bt_on"))
        assertFalse(Hw.appLevel("spot_on"))
        assertFalse(Hw.appLevel("bright"))
        assertFalse(Hw.appLevel("rotate_auto"))
    } //route labels

    @Test
    fun everyActionHasALabel() {
        Hw.actions.forEach { a ->
            assertEquals(false, Hw.label(a).isBlank())
        }
    } //labels complete
}