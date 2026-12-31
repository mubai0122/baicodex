/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
// Instrumented tests for the reference counted high refresh hold
package b.ai.ui

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Pins the tag scheme and the idempotent hold and release of the refresh request. */
@RunWith(AndroidJUnit4::class)
class HiRefreshTest {

    // Every animation instance gets its own tag so two loaders never release each other
    @Test
    fun tagsAreUniquePerInstance() {
        val a = HiRefresh.tag("lattice")
        val b = HiRefresh.tag("lattice")
        assertNotEquals(a, b)
        assertTrue(a.startsWith("lattice-"))
        assertTrue(b.startsWith("lattice-"))
    }

    // The chat screen uses two fixed tags that must not collide with the generated ones
    @Test
    fun fixedTagsDifferFromEachOther() {
        assertNotEquals(HiRefreshTag, HiRefreshIdleTag)
        assertTrue(HiRefreshTag.isNotBlank())
        assertTrue(HiRefreshIdleTag.isNotBlank())
    }

    // Tag generation keeps counting up instead of reusing a released tag
    @Test
    fun tagSequenceKeepsCounting() {
        val first = HiRefresh.tag("t").removePrefix("t-").toInt()
        val second = HiRefresh.tag("t").removePrefix("t-").toInt()
        assertEquals(first + 1, second)
    }

    // Holding and releasing without a window must stay a silent no op
    @Test
    fun holdWithoutAnActivityIsSilent() {
        val tag = HiRefresh.tag("test")
        HiRefresh.hold(tag, true)
        HiRefresh.hold(tag, true)
        HiRefresh.hold(tag, false)
        HiRefresh.hold(tag, false)
    }
}