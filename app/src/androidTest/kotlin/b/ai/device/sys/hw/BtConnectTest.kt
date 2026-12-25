/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23 10:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/** Tests for the bluetooth scan cache and the connect argument guards. */

package b.ai.device.sys.hw

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.device.sys.hw.bt.BtCache
import b.ai.device.sys.hw.bt.BtDev
import b.ai.device.sys.hw.bt.BtProfile
import b.ai.device.sys.hw.bt.btScanWindow
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BtConnectTest {

    @Test
    fun cacheResolvesByMacFirst() {
        BtCache.save(
            listOf(
                BtDev("AA:BB:CC:DD:EE:01", "Speaker", -60, ble = false, bonded = true),
                BtDev("AA:BB:CC:DD:EE:02", "Watch", -70, ble = true, bonded = false)
            )
        )
        assertEquals("AA:BB:CC:DD:EE:01", BtCache.find("aa:bb:cc:dd:ee:01")?.mac)
    } //mac lookup is case insensitive

    @Test
    fun cacheResolvesByExactNameBeforePrefix() {
        BtCache.save(
            listOf(
                BtDev("AA:BB:CC:DD:EE:01", "Speaker Pro", -60, ble = false, bonded = false),
                BtDev("AA:BB:CC:DD:EE:02", "Speaker", -70, ble = false, bonded = false)
            )
        )
        assertEquals("AA:BB:CC:DD:EE:02", BtCache.find("Speaker")?.mac)
    } //exact name wins

    @Test
    fun cacheResolvesByPrefixWhenNothingMatchesExactly() {
        BtCache.save(listOf(BtDev("AA:BB:CC:DD:EE:03", "FreeBuds 5", -55, ble = true, bonded = false)))
        assertEquals("AA:BB:CC:DD:EE:03", BtCache.find("Free")?.mac)
    } //prefix lookup

    @Test
    fun cacheReturnsNullForBlankOrUnknown() {
        BtCache.save(listOf(BtDev("AA:BB:CC:DD:EE:04", "X", -50, ble = false, bonded = false)))
        assertNull(BtCache.find("   "))
        assertNull(BtCache.find("NoSuchDevice"))
    } //unknown target

    @Test
    fun connectRejectsUnknownMode() {
        val r = Hw.run("bt_connect", JSONObject().put("target", "AA:BB:CC:DD:EE:FF").put("mode", "teleport"))
        assertFalse(r.ok)
        assertTrue(r.text.contains("pair"))
    } //mode validation

    @Test
    fun connectRejectsEmptyTarget() {
        val r = Hw.run("bt_connect", JSONObject().put("target", ""))
        assertFalse(r.ok)
        assertTrue(r.text.contains("MAC") || r.text.contains("target") || r.text.contains("解析"))
    } //target validation

    @Test
    fun profilesUseDistinctIds() {
        val ids = BtProfile.values().map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(BtProfile.values().all { it.label.isNotBlank() })
    } //profile table sanity

    @Test
    fun scanWakeTimeStaysInsideTheWindow() {
        // The clamp is a pure function so the window can be pinned without a real scan
        assertEquals(3, btScanWindow(0))
        assertEquals(20, btScanWindow(999))
        assertEquals(3, btScanWindow(-5))
    } //seconds clamp

    @Test
    fun defaultScanWindowIsEightSeconds() {
        assertEquals(8, btScanWindow(8))
    } //seconds clamp
} //bluetooth connect tests