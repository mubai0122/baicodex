/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the in-memory rate mirrors of Cfg. They have to behave like normal properties while
 * living in Compose state, otherwise writing the switch never repaints the settings row and
 * the user sees the toggle snap back.
 */

package b.ai.core.cfg

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CfgRateMirrorTest {

    // Keep the shared object clean for other tests
    @After
    fun restore() {
        Cfg.profRateOn = false
        Cfg.profRpm = 0
        Cfg.profTpm = 0
    }

    // The switch write must be visible on the next read (Compose state, not a plain var)
    @Test
    fun switchRoundTrips() {
        assertFalse(Cfg.profRateOn)
        Cfg.profRateOn = true
        assertTrue(Cfg.profRateOn)
        Cfg.profRateOn = false
        assertFalse(Cfg.profRateOn)
    }

    // RPM / TPM numbers round trip through the mirrors too
    @Test
    fun quotaRoundTrips() {
        Cfg.profRpm = 60
        Cfg.profTpm = 120_000
        assertEquals(60, Cfg.profRpm)
        assertEquals(120_000, Cfg.profTpm)
    }
} //cfg rate mirror tests
