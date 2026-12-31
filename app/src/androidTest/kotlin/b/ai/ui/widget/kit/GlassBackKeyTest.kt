/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Sizing contract of the floating glass back key: one compact icon chip as the only page chrome.
 */

package b.ai.ui.widget.kit

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class GlassBackKeyTest {

    @Test
    fun backKeyIsOneSmallGlassGlyph() {
        assertEquals(15.dp, GlassBackKeyIconSize)
        assertEquals(8.dp, GlassBackKeyPadding)
    }

    @Test
    fun backKeyKeepsATappableChip() {
        // The whole chip is the tap target: glyph plus both paddings stays a compact 31dp square
        assertEquals(31.dp, GlassBackKeyIconSize + GlassBackKeyPadding * 2)
    }
}