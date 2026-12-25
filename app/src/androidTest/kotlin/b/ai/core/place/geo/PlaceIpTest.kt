/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the ip location path. The two endpoints answer in different encodings and field
 * names, and the settings page relies on the mode helpers to keep the three switches
 * exclusive, so every parser branch and both switch transitions need a test.
 */

package b.ai.core.place.geo

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlaceIpTest {

    @Test
    fun pconlinePairIsProvincePlusCity() {
        val raw = """{"ip":"1.2.3.4","pro":"辽宁省","city":"瓦房店市","addr":"中国辽宁省大连市瓦房店市"}"""
        assertEquals("辽宁省瓦房店市", PlaceIp.parsePconline(raw))
    }

    // Some addresses only ship the merged addr, the pair is empty there and the fallback takes over
    @Test
    fun pconlineFallsBackToAddr() {
        val raw = """{"pro":"","city":"","addr":"中国辽宁省大连市"}"""
        assertEquals("辽宁省大连市", PlaceIp.parsePconline(raw))
    }

    @Test
    fun pconlineRejectsBrokenJson() {
        assertEquals("", PlaceIp.parsePconline("<html>Just a moment...</html>"))
        assertEquals("", PlaceIp.parsePconline(""))
    }

    @Test
    fun ipinfoKeepsRegionAndCityOnly() {
        val raw = """{"ip":"1.2.3.4","city":"Wafangdian","region":"Liaoning","country":"CN","loc":"39.6,121.9"}"""
        assertEquals("LiaoningWafangdian", PlaceIp.parseIpinfo(raw))
        assertEquals("", PlaceIp.parseIpinfo("not json"))
    }

    @Test
    fun joinDropsCountryDigitsAndDuplicates() {
        assertEquals("辽宁省瓦房店市", PlaceIp.join(listOf("中国", "辽宁省", "瓦房店市")))
        assertEquals("辽宁省", PlaceIp.join(listOf("辽宁省", "第2街道")))
        assertEquals("瓦房店市", PlaceIp.join(listOf("瓦房店市", "瓦房店市")))
        assertEquals("", PlaceIp.join(listOf("   ", "中华人民共和国")))
    }

    @Test
    fun joinStopsBeforeGoingOverTheLimit() {
        val long = "a".repeat(20)
        val got = PlaceIp.join(listOf(long, long.uppercase()))
        assertEquals(long, got)
        assertTrue(got.length <= 32)
    }

    // Turning ip on drops both device switches so the two sources never run together
    @Test
    fun ipOnClearsBothDeviceSwitches() {
        val m = PlaceIp.afterIpSwitch(on = true, precise = true, geo = true)
        assertTrue(m.ip)
        assertFalse(m.precise)
        assertFalse(m.geo)
    }

    @Test
    fun ipOffKeepsDeviceSwitchesUntouched() {
        val m = PlaceIp.afterIpSwitch(on = false, precise = true, geo = false)
        assertFalse(m.ip)
        assertTrue(m.precise)
        assertFalse(m.geo)
    }

    // Any device switch turned on must clear the ip route
    @Test
    fun deviceSwitchClearsIp() {
        val m = PlaceIp.afterDeviceSwitch(precise = true, geo = false)
        assertFalse(m.ip)
        assertTrue(m.precise)
        assertFalse(m.geo)
    }

    @Test
    fun cacheKeyStaysShortAndStable() {
        assertEquals("ip", PlaceIp.CACHE_KEY)
    }
}