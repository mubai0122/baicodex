/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * File: PathChipGapTest.kt
 * Purpose: Pins the forced vertical gap of an inline file chip. The regression: two file paths
 * wrapped onto consecutive lines got a line pitch equal to the slot height, so with the default
 * line height setting the two pill rectangles were drawn 2dp apart and looked glued together.
 */

package b.ai.ui.widget.doc.md

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PathChipGapTest {

    // The file chip slot carries the forced gap above and below the drawn pill
    @Test
    fun pathChipSlotCarriesForcedGap() {
        assertEquals(CHIP_H + CHIP_FORCE_GAP_Y * 2, pathChipSlotH())
    }

    // The visible gap between two wrapped chip lines is at least twice the forced gap
    @Test
    fun wrappedChipLinesKeepForcedGap() {
        val visibleGap = pathChipSlotH() - CHIP_H
        assertEquals(CHIP_FORCE_GAP_Y * 2, visibleGap)
        assertTrue(visibleGap >= 6.dp)
    }

    // Two file chips are drawn at least 6dp apart even though the line height setting is ignored
    @Test
    fun forcedGapBeatsTheSmallestLineHeightSetting() {
        // Smallest line pitch the setting allows: mdFont 11sp at mdLine 100% = 11dp at fontScale 1
        val smallestPitch = 11.dp
        val effectivePitch = maxOf(pathChipSlotH(), smallestPitch)
        assertTrue(effectivePitch - CHIP_H >= 6.dp)
    }

    // The forced gap belongs to file chips only; citation chips keep their compact slot
    @Test
    fun citationChipSlotStaysCompact() {
        assertEquals(CHIP_H + CHIP_GAP_Y * 2, chipSlotH())
        assertTrue(pathChipSlotH() > chipSlotH())
    }
} //文件卡片间距测试
