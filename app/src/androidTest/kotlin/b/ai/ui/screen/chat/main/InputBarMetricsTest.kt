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
 *
 * The overlaid action row shares its right edge with the voice and send row below it, so only the
 * part of it that sticks out past that bottom row may be reserved from the text field. Reserving
 * the whole action row is what used to squeeze the field to about half the card.
 */

package b.ai.ui.screen.chat.main

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.screen.chat.main.input.inputBottomRowWidth
import b.ai.ui.screen.chat.main.input.inputEndReserve
import b.ai.ui.screen.chat.main.input.inputOverlayWidth

@RunWith(AndroidJUnit4::class)
class InputBarMetricsTest {

    // The overlaid action row grows one button at a time
    @Test
    fun overlayWidthFollowsTheVisibleButtons() {
        assertEquals(64f, inputOverlayWidth(expand = false, optimize = false).value, 0.01f)
        assertEquals(88f, inputOverlayWidth(expand = true, optimize = false).value, 0.01f)
        assertEquals(100f, inputOverlayWidth(expand = false, optimize = true).value, 0.01f)
        assertEquals(124f, inputOverlayWidth(expand = true, optimize = true).value, 0.01f)
    }

    // The bottom row is just the send button unless minimal mode adds the voice circle
    @Test
    fun bottomRowWidthDependsOnMinimalAndVoice() {
        assertEquals(42f, inputBottomRowWidth(minimal = false, voiceOn = true).value, 0.01f)
        assertEquals(42f, inputBottomRowWidth(minimal = true, voiceOn = false).value, 0.01f)
        assertEquals(82f, inputBottomRowWidth(minimal = true, voiceOn = true).value, 0.01f)
    }

    // Nothing to reserve while the action row fits inside the bottom row footprint
    @Test
    fun reserveIsZeroWhileTheOverlayFitsTheBottomRow() {
        assertEquals(
            0f,
            inputEndReserve(
                    expand = false,
                    optimize = false,
                    minimal = true,
                    voiceOn = true,
                )
                .value,
            0.01f,
        )
    }

    // The reported regression: optimize on and voice on must not reserve the whole action row
    @Test
    fun optimizeWithVoiceKeepsTheFieldWide() {
        val reserve = inputEndReserve(expand = false, optimize = true, minimal = true, voiceOn = true)
        assertTrue("reserve too wide: $reserve", reserve.value <= 20f)
    }

    // With every button visible the reserve stays well under the old hard coded constants
    @Test
    fun reserveNeverExceedsTheOldConstant() {
        val full =
            inputEndReserve(expand = true, optimize = true, minimal = false, voiceOn = false)
        assertTrue("reserve too wide: $full", full.value < 96f)
        val minimal = inputEndReserve(expand = true, optimize = true, minimal = true, voiceOn = true)
        assertTrue("reserve too wide: $minimal", minimal.value <= 60f)
    }

    // A fresh install shows two rows, not five
    @Test
    fun shippedLineBudgetIsTwoRows() {
        assertEquals(2, Cfg.INPUT_LINES_DEFAULT)
    }
}