/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-27
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.dialog

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the picker card width rule: the old shell spanned the screen with only a 20dp inset on
 * each side, which is what made the dropdown pickers look stretched edge to edge.
 */
class PickCardWidthTest {

    // A phone width must keep a visible margin on both sides
    @Test
    fun phoneWidthLeavesRoomOnBothSides() {
        val screen = 347.dp
        val card = pickCardWidth(screen)
        val margin = (screen - card) / 2
        assertTrue("card must be narrower than the screen", card < screen)
        assertTrue("margin per side must stay readable", margin >= 30.dp)
    }

    // Tablets and wide screens are capped, so the card never grows into a full width panel
    @Test
    fun wideScreenIsCapped() {
        assertEquals(360.dp, pickCardWidth(800.dp))
    }

    // The minimum must never overtake the screen, a narrow device keeps a small inset
    @Test
    fun narrowScreenKeepsAMinimum() {
        val screen = 200.dp
        val card = pickCardWidth(screen)
        assertEquals(screen - 16.dp, card)
        assertTrue("the card must stay inside the screen", card < screen)
    }

    // The width grows with the screen instead of jumping between two fixed sizes
    @Test
    fun widthGrowsWithTheScreen() {
        val small = pickCardWidth(300.dp)
        val large = pickCardWidth(400.dp)
        assertTrue("wider screen must not shrink the card", large >= small)
    }
}