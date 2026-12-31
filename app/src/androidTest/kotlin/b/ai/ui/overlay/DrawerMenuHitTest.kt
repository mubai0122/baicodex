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
 * Instrumented tests for the session menu drag hit testing.
 *
 * The menu is chosen by sliding a finger over its rows and releasing, so the row lookup and the
 * index to action mapping live in pure functions and are asserted here.
 */

package b.ai.ui.overlay

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.overlay.drawer.MenuAct
import b.ai.ui.overlay.drawer.menuActOf
import b.ai.ui.overlay.drawer.menuHit

@RunWith(AndroidJUnit4::class)
class DrawerMenuHitTest {

    private val rects = mapOf(
        0 to Rect(200f, 100f, 340f, 140f),
        1 to Rect(200f, 141f, 340f, 181f),
        2 to Rect(200f, 182f, 340f, 222f),
        3 to Rect(200f, 223f, 340f, 263f)
    )

    @Test
    fun pointerInsideARowResolvesToThatRow() {
        assertEquals(0, menuHit(rects, Offset(260f, 120f)))
        assertEquals(1, menuHit(rects, Offset(260f, 160f)))
        assertEquals(2, menuHit(rects, Offset(260f, 200f)))
        assertEquals(3, menuHit(rects, Offset(260f, 240f)))
    }

    @Test
    fun pointerOutsideEveryRowResolvesToMinusOne() {
        assertEquals(-1, menuHit(rects, Offset(100f, 150f)))
        assertEquals(-1, menuHit(rects, Offset(260f, 300f)))
    }

    @Test
    fun emptyRectMapNeverMatches() {
        assertEquals(-1, menuHit(emptyMap(), Offset(260f, 160f)))
    }

    @Test
    fun everyRowIndexMapsToTheExpectedAction() {
        assertEquals(MenuAct.Pin, menuActOf(0, confirmDel = false))
        assertEquals(MenuAct.Edit, menuActOf(1, confirmDel = true))
        assertEquals(MenuAct.Multi, menuActOf(2, confirmDel = false))
    }

    @Test
    fun deleteRowIsArmedOnlyAfterTheFirstPick() {
        assertEquals(MenuAct.AskDel, menuActOf(3, confirmDel = false))
        assertEquals(MenuAct.Del, menuActOf(3, confirmDel = true))
    }

    @Test
    fun outOfRangeIndexResolvesToNothing() {
        assertEquals(MenuAct.None, menuActOf(-1, confirmDel = false))
        assertEquals(MenuAct.None, menuActOf(4, confirmDel = true))
    }
}
