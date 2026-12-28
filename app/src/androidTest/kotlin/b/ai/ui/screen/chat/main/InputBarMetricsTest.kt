/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-28
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Metrics of the composer bar: the field keeps only the space its visible buttons really cover
 * and the shipped line budget is two rows.
 */

package b.ai.ui.screen.chat.main

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InputBarMetricsTest {

    // The two fixed buttons alone decide the smallest reserve
    @Test
    fun reserveCoversTheTwoFixedButtons() {
        assertEquals(70f, inputEndReserve(expand = false, optimize = false).value, 0.01f)
    }

    // The expand trigger only costs width while it is really rendered
    @Test
    fun reserveGrowsWithTheExpandButton() {
        assertEquals(94f, inputEndReserve(expand = true, optimize = false).value, 0.01f)
    }

    // The optimize button is the widest of the three
    @Test
    fun reserveGrowsWithTheOptimizeButton() {
        assertEquals(106f, inputEndReserve(expand = false, optimize = true).value, 0.01f)
        assertEquals(130f, inputEndReserve(expand = true, optimize = true).value, 0.01f)
    }

    // The reserve must stay smaller than the old hard coded value so the field gains room
    @Test
    fun reserveNeverExceedsTheOldConstant() {
        assertTrue(inputEndReserve(expand = true, optimize = true).value <= 130f)
        assertTrue(inputEndReserve(expand = false, optimize = false).value < 96f)
    }

    // A fresh install shows two rows, not five
    @Test
    fun shippedLineBudgetIsTwoRows() {
        assertEquals(2, Cfg.INPUT_LINES_DEFAULT)
    }
}