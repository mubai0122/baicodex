/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 10:05:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the vendor table.
 *
 * The detection itself lives in the island module and cannot be faked here, so
 * these tests assert the invariants that must hold on any real device: exactly
 * one vendor is selected, the label is non blank, and the rollback flag agrees
 * with the vendor. Each vendor facade is then asked for its implementation name,
 * which proves the routing table has a class for every branch it can take.
 */

package b.ai.device.sys.hw

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.device.sys.hw.alarm.ClockAlarm
import b.ai.device.sys.hw.bright.Bright
import b.ai.device.sys.hw.calendar.SysCalendar
import b.ai.device.sys.hw.rotate.Rotate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VendorTest {

    @Test
    fun exactlyOneVendorMatches() {
        val flags = listOf(
            Vendor.isMi, Vendor.isOppo, Vendor.isVivo,
            Vendor.isHuawei, Vendor.isHonor, Vendor.isSamsung, Vendor.isPlain
        )
        assertEquals("ROM 判定必须且只能命中一项", 1, flags.count { it })
    } //single vendor

    @Test
    fun plainIsExactlyTheGenericRom() {
        val rom = Vendor.rom
        assertEquals(rom.label.isBlank(), false)
        assertEquals(rom == b.ai.device.sys.island.Rom.PLAIN, Vendor.isPlain)
    } //plain mapping

    @Test
    fun rollbackFlagFollowsVendor() {
        //Only the three power keeper ROMs are known to rewrite settings
        assertEquals(Vendor.isMi || Vendor.isOppo || Vendor.isVivo, Vendor.rollsBack)
    } //rollback flag

    @Test
    fun buildIdIsNotEmpty() {
        assertTrue(Vendor.build.isNotBlank())
    } //build id

    @Test
    fun everyFacadeNamesItsImplementation() {
        //A blank class name means the lazy branch threw and the facade is broken
        assertTrue(Bright.name.isNotBlank())
        assertTrue(Rotate.name.isNotBlank())
        assertTrue(ClockAlarm.name.isNotBlank())
        assertTrue(SysCalendar.name.isNotBlank())
        assertFalse(Bright.name.contains("$"))
    } //facade impl names
} //vendor tests