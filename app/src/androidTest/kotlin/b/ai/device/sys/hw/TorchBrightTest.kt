/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23 10:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/** Tests for the torch brightness action surface and its capability probe. */

package b.ai.device.sys.hw

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.device.sys.hw.torch.Torch
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TorchBrightTest {

    @Test
    fun brightActionRejectsPercentOutOfRange() {
        val r = Hw.run("torch_bright", JSONObject().put("percent", 101))
        assertFalse(r.ok)
        assertTrue(r.text.contains("0..100"))
    } //range validation

    @Test
    fun brightActionRejectsMissingPercent() {
        val r = Hw.run("torch_bright", JSONObject())
        assertFalse(r.ok)
        assertTrue(r.text.contains("越界"))
    } //missing percent

    @Test
    fun dimProbeNeverThrowsAndAlwaysAnswers() {
        val r = Hw.run("torch_dim", JSONObject())
        assertTrue(r.ok)
        assertTrue(r.text.contains("手电筒"))
    } //capability probe

    @Test
    fun dimSupportedAgreesWithDimPath() {
        val supported = Torch.dimSupported()
        val path = Torch.dimPath()
        if (supported) assertTrue(path != "不支持")
        else assertEquals("不支持", path)
    } //path consistency

    @Test
    fun halLevelsIsAtLeastOne() {
        // A HAL that cannot dim still reports exactly one level, never zero
        assertTrue(Torch.halLevels() >= 1)
    } //hal level floor

    @Test
    fun torchBrightIsRegisteredInActions() {
        assertTrue(Hw.actions.contains("torch_bright"))
        assertTrue(Hw.actions.contains("torch_dim"))
        assertTrue(Hw.label("torch_bright").contains("手电"))
    } //action registration

    @Test
    fun torchDimCountsAsAppLevel() {
        // The probe only reads CameraManager, so the confirm dialog must not claim root
        assertTrue(Hw.appLevel("torch_dim"))
    } //app level classification

    @Test
    fun wifiAndBtScanAndConnectAreRegistered() {
        for (a in listOf("wifi_scan", "wifi_connect", "bt_scan", "bt_connect")) {
            assertTrue("missing $a", Hw.actions.contains(a))
        }
    } //new actions present

    @Test
    fun connectActionsAreHighRiskAndScanIsNot() {
        assertTrue(Hw.highRisk("wifi_connect"))
        assertTrue(Hw.highRisk("bt_connect"))
        assertFalse(Hw.highRisk("wifi_scan"))
        assertFalse(Hw.highRisk("bt_scan"))
    } //risk classification

    @Test
    fun scanActionsAreAppLevel() {
        assertTrue(Hw.appLevel("wifi_scan"))
        assertTrue(Hw.appLevel("bt_scan"))
    } //scan classification

    @Test
    fun actionListHasNoDuplicates() {
        // A duplicated action would show twice in the tool description and the @ menu
        assertEquals(Hw.actions.size, Hw.actions.toSet().size)
        assertTrue(Hw.actions.all { it.isNotBlank() && it == it.lowercase() })
    } //action list hygiene
} //torch brightness tests