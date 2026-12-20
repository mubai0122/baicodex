/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-20
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * File: KeyRotateDefaultTest.kt
 * Purpose: Pins the API key rotation switch shipping disabled, so a fresh model profile keeps the
 * single key behaviour until rotation is turned on in the settings page.
 */

package b.ai.core.cfg.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KeyRotateDefaultTest {

    // The shipped default must be off; a fresh profile stays single key until the user opts in
    @Test
    fun defaultIsDisabled() {
        assertFalse("key rotation must ship disabled", Cfg.KEY_ROTATE_DEFAULT)
    }

    // Toggling keeps the stored value round tripped
    @Test
    fun toggleRoundTrips() {
        val before = Cfg.keyRotate
        try {
            Cfg.keyRotate = false
            assertEquals(false, Cfg.keyRotate)
            Cfg.keyRotate = true
            assertEquals(true, Cfg.keyRotate)
        } finally {
            Cfg.keyRotate = before
        }
    }
} //key rotation default tests