/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 10:09:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the brightness range math.
 *
 * The write path is not tested because it changes the screen the test is
 * running on. What is tested is the part that is easy to get wrong and cheap to
 * verify: the probe of the raw maximum, the percentage to raw conversion at all
 * three interesting points, and the monotonicity across the whole range.
 */

package b.ai.device.sys.hw

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.device.sys.hw.bright.BaseBright
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BrightTest {

    /** Exposes the protected range probe and conversion without writing anything. */
    private class Probe : BaseBright() {
        fun max(): Int = maxRaw()

        fun min(m: Int): Int = minRaw(m)

        fun rawOf(percent: Int): Int {
            val m = maxRaw()
            return raw(percent, m, minRaw(m))
        } //raw conversion
    } //brightness probe

    private val probe = Probe()

    @Test
    fun maxRawIsAPlausibleRange() {
        val m = probe.max()
        //AOSP is 255, MIUI widened to 1023..8192, nothing legit is outside this
        assertTrue("maxRaw=$m", m in 2..8192)
    } //range probe

    @Test
    fun minIsOneOnTheAospRange() {
        //AOSP starts at 1; a widened vendor range may start higher but never at 0
        val m = probe.max()
        val min = probe.min(m)
        assertTrue("min=$min max=$m", min >= 1)
        assertTrue("min=$min max=$m", min <= m)
        if (m <= 255) assertEquals(1, min)
    } //range min

    @Test
    fun zeroPercentIsNeverFullyBlack() {
        val raw = probe.rawOf(0)
        assertTrue("raw=$raw", raw >= 1)
    } //zero percent clamp

    @Test
    fun hundredPercentReachesTheMaximum() {
        val m = probe.max()
        assertEquals(m, probe.rawOf(100))
    } //full percent

    @Test
    fun outOfRangePercentIsClamped() {
        assertEquals(probe.rawOf(0), probe.rawOf(-40))
        assertEquals(probe.rawOf(100), probe.rawOf(240))
    } //percent clamp

    @Test
    fun conversionIsMonotonic() {
        var prev = -1
        for (p in 0..100 step 5) {
            val raw = probe.rawOf(p)
            assertTrue("p=$p raw=$raw prev=$prev", raw >= prev)
            prev = raw
        }
    } //monotonic
} //brightness tests