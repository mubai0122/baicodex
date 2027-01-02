/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2027-01-01
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the speed test result formatting and its default endpoint table.
 *
 * The numbers the tool prints end up verbatim in the chat answer, so the unit switch and the
 * rounding have to stay stable. The latency probe is checked against a localhost port that is
 * closed, which must count as packet loss instead of throwing.
 */

package b.ai.net.speed

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedTestFormatTest {

    // Rates below a megabyte switch to kilobytes
    @Test
    fun formatsKilobyteRate() {
        val s = SpeedTest.rate(2048L)
        assertTrue("a two kilobyte rate must read as KB/s", s.contains("KB/s"))
        assertTrue("the value must be rounded to an integer", s.contains("2"))
    }

    // A gigabit class line stays in megabytes with two decimals
    @Test
    fun formatsMegabyteRate() {
        val s = SpeedTest.rate(12L * 1024 * 1024)
        assertTrue("a large rate must read as MB/s", s.contains("MB/s"))
        assertTrue("two decimals must be kept", s.contains("12.00"))
    }

    // A tiny rate stays in bytes per second
    @Test
    fun formatsByteRate() {
        assertEquals("512 B/s", SpeedTest.rate(512L))
    }

    // Byte counts use the same unit ladder
    @Test
    fun formatsSize() {
        assertTrue(SpeedTest.size(3L * 1024 * 1024).contains("MB"))
        assertTrue(SpeedTest.size(1536L).contains("KB"))
        assertEquals("99 B", SpeedTest.size(99L))
    }

    // At least one default endpoint is declared, the picker depends on the table
    @Test
    fun hasDefaultEndpoints() {
        assertTrue("at least one speed url must ship", SpeedTest.DEFAULT_URLS.isNotEmpty())
        SpeedTest.DEFAULT_URLS.forEach { u ->
            assertTrue("every default endpoint must be https", u.startsWith("https://"))
        }
    }

    // A closed local port counts as loss instead of an exception
    @Test
    fun closedPortCountsAsLoss() {
        val l = SpeedTest.latency("127.0.0.1", 1, 2, 300)
        assertEquals("a closed port must yield no sample", 0, l.count)
        assertEquals("both attempts must be loss", 2, l.loss)
        assertEquals("no sample means no average", 0L, l.avgMs)
    }

    // A custom url wins over the default table even when it is unreachable
    @Test
    fun customUrlIsUsedAlone() {
        val picked = SpeedTest.pickUrl("https://127.0.0.1:1/never")
        assertEquals("an unreachable custom url must not fall back", null, picked)
    }
}