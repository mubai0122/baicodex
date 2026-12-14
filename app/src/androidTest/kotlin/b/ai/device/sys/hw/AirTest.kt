/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 11:42:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for airplane mode.
 *
 * Airplane mode cuts every radio, so the test must never put the device into it by
 * accident: only air_state is executed, and air_on / air_off are verified through
 * the dispatcher's risk table instead. The high risk flag matters here because
 * enabling airplane mode while the model is streaming would kill the turn.
 */

package b.ai.device.sys.hw

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.device.sys.hw.air.Air
import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AirTest {

    @Test
    fun stateTellsWhetherAirplaneModeIsOn() {
        val r = Air.state()
        assertTrue(r.text.isNotBlank())
        assertTrue(r.ok || r.text.contains("飞行模式"))
    } //state is safe

    @Test
    fun stateExposesTheRawFlag() {
        val r = Air.state()
        if (r.ok) assertTrue(r.text.contains("airplane_mode_on="))
    } //raw flag

    @Test
    fun airplaneModeIsHighRisk() {
        //Turning it on drops the very connection the model is streaming over; turning it
        //off only restores radios, so it needs no confirmation
        assertTrue(Hw.highRisk("air_on"))
        assertFalse(Hw.highRisk("air_off"))
        assertFalse(Hw.appLevel("air_on"))
    } //risk split

    @Test
    fun dispatcherRoutesTheAirplaneActions() {
        //state only: never switch the radio from a test run
        val r = Hw.run("air_state", JSONObject())
        assertFalse(r.text.contains("不在支持清单里"))
        assertTrue(Hw.actions.contains("air_on"))
        assertTrue(Hw.actions.contains("air_off"))
    } //dispatch wiring
} //airplane mode tests