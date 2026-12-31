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

package b.ai.ui.overlay

import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.overlay.drawer.DrawerCloseCardSize
import b.ai.ui.overlay.drawer.DrawerColumnPad
import b.ai.ui.overlay.drawer.DrawerSlotHeight
import b.ai.ui.overlay.drawer.drawerTopRowWidths

/**
 * Pins the merged drawer top row. The search capsule and the close key now share one row, so the
 * capsule width is the panel width minus both insets, the gap and the close card. The close key
 * keeps its geometry, only its vertical position moved into the same row as the search slot.
 */
@RunWith(AndroidJUnit4::class)
class DrawerTopRowTest {

    // The default panel width leaves enough room for the capsule next to the close key
    @Test
    fun defaultWidthLeavesRoomForTheCapsule() {
        val w = drawerTopRowWidths(LocalDrawerWidthDefault.value)
        assertEquals(261f - 14f * 2 - 8f - 34f, w.pillDp, 0.01f)
        assertTrue(w.pillDp > MIN_ROOM_FOR_CAPSULE)
    }

    // The three parts of the row never exceed the usable width
    @Test
    fun widthsNeverOverflowThePanel() {
        listOf(240f, 261f, 320f, 356f).forEach { drawer ->
            val w = drawerTopRowWidths(drawer)
            val used = w.pillDp + w.closeDp + w.gapDp + 14f * 2
            assertTrue("row overflows at $drawer dp", used <= drawer + 0.01f)
        }
    }

    // A narrow panel keeps the capsule readable instead of squeezing it to nothing
    @Test
    fun narrowPanelKeepsTheCapsuleReadable() {
        val w = drawerTopRowWidths(120f)
        assertTrue(w.pillDp >= MIN_ROOM_FOR_CAPSULE)
    }

    // The close key keeps the old 34dp card and the old gap to its neighbour
    @Test
    fun closeKeyKeepsItsSizeInsideTheRow() {
        val w = drawerTopRowWidths(261f)
        assertEquals(DrawerCloseCardSize.value, w.closeDp, 0.01f)
        assertEquals(8f, w.gapDp, 0.01f)
        assertEquals(14f, DrawerColumnPad.value, 0.01f)
    }

    // The capsule is taller than the close card, so the row centres the smaller close key
    @Test
    fun capsuleIsTallerThanTheCloseKey() {
        assertTrue(DrawerSlotHeight > DrawerCloseCardSize)
    }

    private companion object {
        val LocalDrawerWidthDefault = 261.dp

        // Same floor the production row keeps so the placeholder never collapses
        const val MIN_ROOM_FOR_CAPSULE = 120f
    }
}