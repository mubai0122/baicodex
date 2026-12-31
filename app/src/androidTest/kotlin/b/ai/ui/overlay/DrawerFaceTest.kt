/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Contract of the drawer search capsule and of the drawer card faces.
 *
 * The search slot became a capsule that is 3dp taller than the old row, so both the corner and
 * the height live in [searchPillMetrics] and [DrawerSlotHeight] and can be asserted without
 * building Compose. The glass switch lives in [drawerSurfaceIsGlass] for the same reason.
 */

package b.ai.ui.overlay

import androidx.compose.ui.text.font.FontWeight
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.overlay.drawer.AccountPanelRadius
import b.ai.ui.overlay.drawer.DrawerSlotHeight
import b.ai.ui.overlay.drawer.DrawerSurface
import b.ai.ui.overlay.drawer.drawerSurfaceIsGlass
import b.ai.ui.overlay.drawer.searchPillMetrics

@RunWith(AndroidJUnit4::class)
class DrawerFaceTest {

    // A capsule corner is always exactly half of the slot height
    @Test
    fun searchCornerIsHalfOfTheSlotHeight() {
        val pill = searchPillMetrics()
        assertEquals(DrawerSlotHeight.value / 2f, pill.cornerDp, 0.001f)
    }

    // The capsule grew by 3dp over the old 36dp row
    @Test
    fun searchSlotIsThreeDpTallerThanBefore() {
        assertEquals(39f, DrawerSlotHeight.value, 0.001f)
    }

    // Both the placeholder and the typed text are bold, the slot must never mix weights
    @Test
    fun searchTextIsBold() {
        val weight = searchPillMetrics().weight
        assertTrue("the search text must be bold", weight.weight >= FontWeight.SemiBold.weight)
    }

    // The horizontal padding stays where it was so the magnifier glyph does not move
    @Test
    fun searchPaddingStaysUnchanged() {
        assertEquals(12f, searchPillMetrics().padH, 0.001f)
    }

    // Only the expanded GitHub panel wears the glass, the account row under it is a plain card
    @Test
    fun onlyTheExpandedPanelIsGlass() {
        assertTrue(drawerSurfaceIsGlass(DrawerSurface.ExpandedPanel))
        assertFalse(drawerSurfaceIsGlass(DrawerSurface.AccountRow))
    }

    // The glass panel keeps the corner of the solid panel it replaces
    @Test
    fun expandedPanelKeepsTheOldCorner() {
        assertEquals(16f, AccountPanelRadius.value, 0.001f)
    }
}