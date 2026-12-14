/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 11:44:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the NFC capability probe.
 *
 * NFC has no on / off action by design, so the only contract to pin is the honest
 * answer: a device without an NFC controller must report a capability miss with
 * the fixed log header, and a device with one must report a readable state. Both
 * branches are asserted on whichever hardware the test happens to run on.
 */

package b.ai.device.sys.hw

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.device.sys.hw.nfc.Nfc
import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NfcTest {

    @Test
    fun stateAlwaysAnswersSomethingUsable() {
        val r = Nfc.state()
        assertTrue(r.text.isNotBlank())
        assertTrue(r.ok || r.text.startsWith("失败："))
    } //state is safe

    @Test
    fun missingControllerReportsCapabilityInsteadOfSuccess() {
        val r = Nfc.state()
        if (!r.ok) {
            //The whole point of the limit "if the device has it"
            assertTrue(r.text.contains("NFC 控制器"))
            assertTrue(r.text.contains("  建议："))
        }
    } //capability miss

    @Test
    fun noOnOffActionExistsForNfc() {
        //A fake switch would be worse than no switch: the radio is not writable
        assertFalse(Hw.actions.contains("nfc_on"))
        assertFalse(Hw.actions.contains("nfc_off"))
        assertTrue(Hw.actions.contains("nfc_state"))
        assertTrue(Hw.actions.contains("nfc_open"))
    } //no fake switch

    @Test
    fun nfcStateIsReachableFromTheDispatcher() {
        val r = Hw.run("nfc_state", JSONObject())
        assertFalse(r.text.contains("不在支持清单里"))
        //Opening the settings page is app level: it is a plain intent, not a privilege
        assertTrue(Hw.appLevel("nfc_open"))
    } //dispatch wiring
} //nfc tests