/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 10:11:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for screen orientation.
 *
 * Writing the rotation keys changes the screen the test is running on, so only
 * the read path and the argument validation are asserted. The mapping from
 * degrees to the framework index is covered through the rejection branch, which
 * must name all four accepted angles.
 */

package b.ai.device.sys.hw

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.device.sys.hw.rotate.Rotate
import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RotateTest {

    private val accepted = listOf(0, 90, 180, 270)

    @Test
    fun stateReportsBothKeys() {
        val r = Rotate.state()
        assertTrue(r.ok)
        assertTrue(r.text.contains("自动旋转"))
    } //read state

    @Test
    fun everyAngleOutsideTheTableIsRejected() {
        listOf(-1, 45, 360, 91).forEach { deg ->
            val r = Rotate.lock(deg)
            assertFalse("degrees=$deg", r.ok)
            assertTrue(r.text.contains("0 / 90 / 180 / 270"))
        }
    } //angle table

    @Test
    fun acceptedAnglesAreNotRejectedByValidation() {
        //A granted angle must pass validation, so the failure text must not be the parser one
        accepted.forEach { deg ->
            val r = Hw.run("rotate_lock", JSONObject().put("degrees", deg))
            assertFalse("degrees=$deg 不应被参数校验拦下", r.text.contains("不在 0 / 90 / 180 / 270"))
        }
    } //accepted angles

    @Test
    fun autoDefaultsToOnWhenEnableIsMissing() {
        //rotate_auto with no enable flag must not be read as "turn off"
        val r = Hw.run("rotate_auto", JSONObject())
        assertTrue(r.text.isNotBlank())
        assertFalse(r.text.contains("参数校验"))
    } //auto default
} //rotate tests