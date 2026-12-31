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
 * Compact chip row ring sizing: the budget ring matches the persona avatar and the stroke scales with it.
 */

package b.ai.ui.screen.chat.main

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.ui.screen.chat.main.bar.ChipAvatarSize
import b.ai.ui.screen.chat.main.bar.ChipBrandSize
import b.ai.ui.screen.chat.main.bar.ChipRingHitSize
import b.ai.ui.screen.chat.main.bar.ChipRingSize
import b.ai.ui.screen.chat.main.input.ringStrokeOf

class TopBarChipRingTest {

    @Test
    fun ringDiameterMatchesPersonaAvatar() {
        assertEquals(ChipAvatarSize, ChipRingSize)
        // Row was scaled to 120 percent of the original 14dp avatar and ring
        assertEquals(16.8f, ChipRingSize.value, 0.01f)
    }

    // The provider brand icon grows together with the avatar and the ring
    @Test
    fun brandIconFollowsTheSameScale() {
        assertEquals(15.6f, ChipBrandSize.value, 0.01f)
    }

    @Test
    fun hitBoxStaysCompactButLargerThanRing() {
        assertEquals(26.4f, ChipRingHitSize.value, 0.01f)
        assertTrue(ChipRingHitSize > ChipRingSize)
        assertTrue(ChipRingHitSize < 34.dp)
    }

    @Test
    fun strokeScalesWithRingDiameter() {
        // Stroke was thickened one step: 13 percent of the diameter instead of 10
        assertEquals(2.6f, ringStrokeOf(20.dp).value, 0.01f)
        assertEquals(1.82f, ringStrokeOf(14.dp).value, 0.01f)
    }
}