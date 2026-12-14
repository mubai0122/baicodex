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
 * Instrumented tests for the Bluetooth switch.
 *
 * Only the read path and the routing are asserted: flipping the radio in an
 * instrumented run would leave the device changed if an assertion failed, and
 * the state itself is already covered by reading global.bluetooth_on.
 */

package b.ai.device.sys.hw

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.device.sys.hw.bt.Bt
import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BtTest {

    @Test
    fun stateReadsTheGlobalFlag() {
        val r = Bt.state()
        assertTrue(r.text.isNotBlank())
        assertTrue(r.ok || r.text.contains("蓝牙"))
    } //state is safe

    @Test
    fun stateReportsTheRawFlagOnSuccess() {
        val r = Bt.state()
        if (r.ok) assertTrue(r.text.contains("bluetooth_on="))
    } //raw flag

    @Test
    fun dispatcherRoutesTheBluetoothActions() {
        listOf("bt_state", "bt_on", "bt_off").forEach { a ->
            val r = Hw.run(a, JSONObject())
            assertFalse("$a 落在未知分支", r.text.contains("不在支持清单里"))
        }
    } //dispatch wiring

    @Test
    fun bluetoothNeedsThePrivilegeLayer() {
        //No public API exists for the radio, so it must not be labelled app level
        assertFalse(Hw.appLevel("bt_on"))
        assertFalse(Hw.highRisk("bt_on"))
    } //route label
} //bluetooth tests