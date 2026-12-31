/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-19
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the drawer session row look.
 *
 * The rules live in [rowLook] so the rounded corner, the horizontal padding and the border
 * fade can be asserted without building Compose.
 */

package b.ai.ui.overlay

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.overlay.drawer.rowLook

@RunWith(AndroidJUnit4::class)
class DrawerRowLookTest {

    @Test
    fun compactRowIsTighterThanFullRow() {
        val compact = rowLook(active = false, checked = false, compact = true)
        val full = rowLook(active = false, checked = false, compact = false)
        assertTrue("compact padding must stay smaller", compact.padH < full.padH)
        assertTrue("compact corner must stay smaller", compact.cornerDp < full.cornerDp)
    }

    @Test
    fun cornersGrewWithTheWiderDrawer() {
        assertEquals(16f, rowLook(false, false, false).cornerDp, 0.001f)
        assertEquals(12f, rowLook(false, false, true).cornerDp, 0.001f)
    }

    @Test
    fun horizontalPaddingGrewWithTheWiderDrawer() {
        assertEquals(12f, rowLook(false, false, false).padH, 0.001f)
        assertEquals(8f, rowLook(false, false, true).padH, 0.001f)
    }

    @Test
    fun compactRowsNeverDrawTheBorder() {
        assertEquals(0f, rowLook(false, false, true).borderAlpha, 0.001f)
        assertTrue("a plain full row keeps its hairline", rowLook(false, false, false).borderAlpha > 0f)
    }

    @Test
    fun activeAndCheckedRowsDropTheBorder() {
        assertEquals(0f, rowLook(active = true, checked = false, compact = false).borderAlpha, 0.001f)
        assertEquals(0f, rowLook(active = false, checked = true, compact = false).borderAlpha, 0.001f)
    }

    @Test
    fun onlyActiveOrCheckedRowsUseTheAccentInk() {
        assertTrue(rowLook(active = true, checked = false, compact = false).accentInk)
        assertTrue(rowLook(active = false, checked = true, compact = true).accentInk)
        assertFalse(rowLook(active = false, checked = false, compact = false).accentInk)
    }
}
