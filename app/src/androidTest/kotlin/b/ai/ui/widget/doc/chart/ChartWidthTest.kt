/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-15 12:00:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the scrollable chart canvas width rule.
package b.ai.ui.widget.doc.chart

import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Covers adaptive and manual visible column policies of the chart canvas width. */
@RunWith(AndroidJUnit4::class)
class ChartWidthTest {

    private val gutters = 40.dp + 8.dp
    private val pitch = 52.dp

    @Test
    fun adaptiveModeUsesFixedPitchPerCategory() {
        // 0 means adaptive, which ignores the viewport and keeps a fixed per-category pitch
        val w = chartCanvasWidth(360.dp, count = 12, cols = 0)
        assertEquals(pitch * 12 + gutters, w)
    }

    @Test
    fun adaptiveModeTreatsEmptySeriesAsOneCategory() {
        assertEquals(pitch + gutters, chartCanvasWidth(360.dp, count = 0, cols = 0))
    }

    @Test
    fun manualModeFillsViewportWithRequestedColumns() {
        // Four visible columns over 360dp: each slot takes (360 - 48) / 4 = 78dp
        val viewport = 360.dp
        val w = chartCanvasWidth(viewport, count = 8, cols = 4)
        val slot = (viewport - gutters) / 4
        assertEquals(gutters + slot * 8, w)
    }

    @Test
    fun manualModeClampsToSeriesCountWhenColumnsExceedData() {
        // Asking for 50 columns on a 5 point series must not shrink slots below the full width
        val viewport = 360.dp
        val w = chartCanvasWidth(viewport, count = 5, cols = 50)
        assertEquals(viewport, w)
    }

    @Test
    fun manualModeOutOfRangeFallsBackToAdaptive() {
        // Negative or above 100 is treated as adaptive so a bad stored value never breaks layout
        assertEquals(pitch * 6 + gutters, chartCanvasWidth(360.dp, count = 6, cols = -1))
        assertEquals(pitch * 6 + gutters, chartCanvasWidth(360.dp, count = 6, cols = 101))
    }

    @Test
    fun manualModeKeepsAtLeastOneDpWhenViewportIsTiny() {
        // A viewport narrower than the gutters still reserves 1dp usable, 2 visible columns
        // spread over 4 categories gives 1dp / 2 * 4 = 2dp of canvas on top of the gutters
        val w = chartCanvasWidth(10.dp, count = 4, cols = 2)
        assertEquals(gutters + 2.dp, w)
    }
}