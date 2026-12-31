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
 * Instrumented tests for the drawer close key geometry.
 *
 * The close glyph was swapped from the hand drawn cross to the material arrow-left icon,
 * but it must stay inside the same rounded card container so the key still reads as a
 * tappable button instead of a bare arrow floating in the header.
 */

package b.ai.ui.overlay

import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.overlay.drawer.DrawerCloseCardSize
import b.ai.ui.overlay.drawer.DrawerCloseGlyphSize

@RunWith(AndroidJUnit4::class)
class DrawerCloseKeyTest {

    @Test
    fun closeKeyKeepsTheRoundedCardContainer() {
        // The container must stay the same 34dp rounded card the old close cross lived in
        assertEquals(34f, DrawerCloseCardSize.value, 0.01f)
    }

    @Test
    fun glyphIsTheSixteenDpArrow() {
        assertEquals(16f, DrawerCloseGlyphSize.value, 0.01f)
    }

    @Test
    fun glyphStaysSmallerThanTheCard() {
        assertTrue(DrawerCloseGlyphSize < DrawerCloseCardSize)
    }

    @Test
    fun glyphLeavesPaddingOnEverySide() {
        // Equal padding on all sides keeps the arrow visually centered in the container
        val pad = (DrawerCloseCardSize - DrawerCloseGlyphSize) / 2
        assertEquals(9f, pad.value, 0.01f)
        assertTrue(pad >= 4.dp)
    }
}
