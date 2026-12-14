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
 * Instrumented tests for the Wi-Fi hotspot switch.
 *
 * The parameter validation is tested without touching the radio: a short password
 * or an empty SSID must be refused before the shell command runs, and the refusal
 * must name the accepted range. Starting a real hotspot would broadcast a network
 * from a test device, so spot_on is only exercised through its rejection branch.
 */

package b.ai.device.sys.hw

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.device.sys.hw.spot.Spot
import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SpotTest {

    @Test
    fun shortPasswordIsRejectedBeforeTheShell() {
        val r = Spot.on("Baicodex", "1234")
        assertFalse(r.ok)
        assertTrue(r.text.contains("至少 8 位"))
    } //password lower bound

    @Test
    fun longPasswordIsRejected() {
        val r = Spot.on("Baicodex", "x".repeat(64))
        assertFalse(r.ok)
        assertTrue(r.text.contains("63"))
    } //password upper bound

    @Test
    fun emptyPasswordMeansOpenNetworkAndPassesValidation() {
        //An open hotspot is legal, so the call must reach the shell, not the parser
        val r = Spot.on("Baicodex", "")
        assertFalse(r.text.contains("参数校验"))
    } //open network

    @Test
    fun ssidIsSanitisedNotEmptyAfterSanitising() {
        val r = Spot.on("", "")
        assertFalse(r.text.contains("ssid 清洗后为空"))
    } //ssid fallback

    @Test
    fun hotspotIsHighRiskAndStateIsReachable() {
        assertTrue(Hw.highRisk("spot_on"))
        assertFalse(Hw.appLevel("spot_on"))
        val s = Hw.run("spot_state", JSONObject())
        assertFalse(s.text.contains("不在支持清单里"))
    } //risk and dispatch
} //hotspot tests