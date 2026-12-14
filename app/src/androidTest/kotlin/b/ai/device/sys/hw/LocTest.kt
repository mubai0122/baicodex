/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 11:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the location switch.
 *
 * Toggling the switch changes device state, so only the read path and the
 * dispatcher wiring are asserted: the state must answer with a sentence, a
 * failure must carry the fixed log header, and loc_* must be reachable through
 * Hw.run. Reading location_mode needs the privilege layer, so a host without
 * root is allowed to fail, but never silently or without the log shape.
 */

package b.ai.device.sys.hw

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.device.sys.hw.loc.Loc
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocTest {

    @Test
    fun stateAnswersWithAnOneLineSentence() {
        val r = Loc.state()
        assertTrue(r.text.isNotBlank())
        assertTrue(r.ok || r.text.contains("定位"))
    } //state is safe

    @Test
    fun stateFailureCarriesTheFixedLogHeader() {
        val r = Loc.state()
        if (!r.ok) {
            assertTrue(r.text.startsWith("失败："))
            assertTrue(r.text.contains("  路径："))
        }
    } //failure shape

    @Test
    fun dispatcherRoutesTheLocationActions() {
        listOf("loc_state", "loc_on", "loc_off").forEach { a ->
            val r = Hw.run(a, org.json.JSONObject())
            assertFalse("$a 落在未知分支", r.text.contains("不在支持清单里"))
        }
    } //dispatch wiring

    @Test
    fun locationIsNotTreatedAsHighRisk() {
        //A switch the user can flip from the quick panel does not need a confirmation
        assertFalse(Hw.highRisk("loc_on"))
        assertFalse(Hw.highRisk("loc_off"))
        assertFalse(Hw.appLevel("loc_on"))
    } //risk split
} //location tests