/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29 20:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.overlay

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.overlay.drawer.drawerScrimTapStart

/**
 * Pins the close scrim hit box: the scrim covers only the page right of the drawer, so tapping the
 * search slot inside the drawer can not fall through and close the panel.
 */
@RunWith(AndroidJUnit4::class)
class DrawerScrimTapTest {

    // The scrim hit area starts exactly at the panel edge on a phone width screen
    @Test
    fun scrimStartsAtPanelEdge() {
        assertEquals(261.dp, drawerScrimTapStart(panelWidth = 261.dp, totalWidth = 411.dp))
    }

    // A narrow panel keeps the old full width behaviour only when it collapses to nothing
    @Test
    fun zeroPanelKeepsFullWidthScrim() {
        assertEquals(0.dp, drawerScrimTapStart(panelWidth = 0.dp, totalWidth = 411.dp))
    }

    // The scrim never starts past the right edge of the screen
    @Test
    fun scrimStartClampsToScreenWidth() {
        assertEquals(300.dp, drawerScrimTapStart(panelWidth = 400.dp, totalWidth = 300.dp))
    }

    // A non finite width falls back to the whole page instead of an unbounded offset
    @Test
    fun nonFiniteWidthFallsBackToWholePage() {
        val start: Dp = drawerScrimTapStart(panelWidth = Dp.Infinity, totalWidth = 411.dp)
        assertEquals(0.dp, start)
        // An unbounded page width clamps the scrim back to the panel edge
        assertEquals(261.dp, drawerScrimTapStart(panelWidth = 261.dp, totalWidth = Dp.Infinity))
    }

    // Whatever the numbers, the panel itself is never covered by the scrim
    @Test
    fun panelAreaIsNeverCovered() {
        listOf(120f, 261f, 320f, 356f).forEach { drawer ->
            val total = 411f
            val start = drawerScrimTapStart(panelWidth = drawer.dp, totalWidth = total.dp)
            assertTrue("scrim covers the panel at $drawer dp", start.value >= drawer)
        }
    }
}