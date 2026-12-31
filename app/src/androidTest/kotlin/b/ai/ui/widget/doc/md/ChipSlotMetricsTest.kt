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
 * File: ChipSlotMetricsTest.kt
 * Purpose: Pins the inline chip slot metric. The regression: the placeholder was only one
 * dp wider than the drawn pill, so the pill background painted over the neighbouring glyphs.
 */

package b.ai.ui.widget.doc.md

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.ui.widget.doc.md.CHIP_GAP
import b.ai.ui.widget.doc.md.CHIP_GAP_X
import b.ai.ui.widget.doc.md.CHIP_GAP_Y
import b.ai.ui.widget.doc.md.CHIP_H
import b.ai.ui.widget.doc.md.CHIP_ICON
import b.ai.ui.widget.doc.md.CHIP_PAD_H
import b.ai.ui.widget.doc.md.CHIP_SLACK
import b.ai.ui.widget.doc.md.ChipStyle
import b.ai.ui.widget.doc.md.chipSlotH
import b.ai.ui.widget.doc.md.chipSlotW
import b.ai.ui.widget.doc.md.chipStyleOf

class ChipSlotMetricsTest {

    // Slot width is the label plus pads, icon, gap, rounding slack and side breathing room
    @Test
    fun slotWidthAddsEveryPiece() {
        val expected = 100.dp + CHIP_PAD_H * 2 + CHIP_ICON + CHIP_GAP + CHIP_SLACK + CHIP_GAP_X * 2
        assertEquals(expected, chipSlotW(100.dp))
    }

    // The slot is wider than the drawn pill so the pill never touches the next glyph
    @Test
    fun slotWidthLeavesRoomAroundThePill() {
        val pill = 100.dp + CHIP_PAD_H * 2 + CHIP_ICON + CHIP_GAP
        assertTrue(chipSlotW(100.dp) > pill)
    }

    // Slot height leaves vertical breathing room above and below the pill
    @Test
    fun slotHeightAddsVerticalRoom() {
        assertEquals(CHIP_H + CHIP_GAP_Y * 2, chipSlotH())
        assertTrue(chipSlotH() > CHIP_H)
    }

    // The measuring style keeps the chip font size but takes the ambient font family
    @Test
    fun chipStyleKeepsSizeAndTakesFamily() {
        val style = chipStyleOf(FontFamily.Monospace)
        assertEquals(ChipStyle.fontSize, style.fontSize)
        assertEquals(FontFamily.Monospace, style.fontFamily)
    }

    // Without a custom family the style stays the bare chip style
    @Test
    fun plainChipStyleIsUnchanged() {
        assertEquals(ChipStyle, ChipStyle.copy())
    }
} //角标占位尺寸测试