/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-21
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * File: MindMapFitTest.kt
 * Purpose: Pins the inline mind map view math: the fit scale shows the whole map on both axes
 * without the old 0.2 floor that clipped large maps, and the pan offset is clamped so the map
 * can never be dragged off screen.
 */

package b.ai.ui.widget.doc.chart

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MindMapFitTest {

    // A map wider than the box shrinks by width, a tall one shrinks by height
    @Test
    fun fitScaleHonorsBothAxes() {
        assertEquals(0.5f, mmFitScale(200f, 100f, 100f, 1000f), 0.0001f)
        assertEquals(0.25f, mmFitScale(200f, 2000f, 1000f, 500f), 0.0001f)
    }

    // A map that already fits keeps its natural size instead of being blown up
    @Test
    fun fitScaleNeverUpscales() {
        assertEquals(1f, mmFitScale(10f, 10f, 1000f, 1000f), 0.0001f)
        assertEquals(1f, mmFitScale(1000f, 1000f, 1000f, 1000f), 0.0001f)
    }

    // The old 0.2 floor cut big maps off; the fit scale must be allowed to go far below it
    @Test
    fun fitScaleHasNoOldFloor() {
        assertEquals(0.0225f, mmFitScale(400f, 40_000f, 1000f, 900f), 0.00001f)
        assertEquals(0.05f, mmFitScale(10_000f, 100f, 500f, 100_000f), 0.00001f)
    }

    // Degenerate sizes fall back to 1 instead of dividing by zero or producing NaN
    @Test
    fun fitScaleIsSafeOnZeroSize() {
        assertEquals(1f, mmFitScale(0f, 100f, 100f, 100f), 0f)
        assertEquals(1f, mmFitScale(100f, 0f, 100f, 100f), 0f)
        assertEquals(1f, mmFitScale(100f, 100f, 0f, 100f), 0f)
        assertEquals(1f, mmFitScale(100f, 100f, 100f, 0f), 0f)
    }

    // Content smaller than the view is centered on both axes, whatever the offset was
    @Test
    fun clampCentersSmallContent() {
        val o = mmClampOff(Offset(500f, -300f), 100f, 100f, 40f, 40f)
        assertEquals(30f, o.x, 0.001f)
        assertEquals(30f, o.y, 0.001f)
    }

    // Content larger than the view is clamped so no edge ever leaves a gap
    @Test
    fun clampStopsDragAtTheEdges() {
        assertEquals(Offset(0f, 0f), mmClampOff(Offset(0f, 0f), 100f, 100f, 200f, 200f))
        assertEquals(Offset(-100f, -100f), mmClampOff(Offset(-500f, -500f), 100f, 100f, 200f, 200f))
        assertEquals(Offset(0f, 0f), mmClampOff(Offset(50f, 50f), 100f, 100f, 200f, 200f))
    }

    // Axes are clamped independently: only the wide axis moves, the short one stays centered
    @Test
    fun clampIsPerAxis() {
        val o = mmClampOff(Offset(-30f, 999f), 100f, 100f, 200f, 40f)
        assertEquals(-30f, o.x, 0.001f)
        assertEquals(30f, o.y, 0.001f)
    }

    // A view without a size yet leaves the offset untouched instead of collapsing it
    @Test
    fun clampIgnoresZeroView() {
        val off = Offset(12f, 34f)
        assertEquals(off, mmClampOff(off, 0f, 100f, 200f, 200f))
        assertEquals(off, mmClampOff(off, 100f, 0f, 200f, 200f))
    }

    // The fit offset centers the drawn span: left edge is not zero, both edges stay symmetric
    @Test
    fun fitOffsetCentersTheDrawnSpan() {
        // A map narrower than the box is centered, the extra width split evenly on both sides
        assertEquals(300f, mmFitOffX(1000f, 400f, 1f), 0.001f)
        // A map that exactly fills the box starts at the left edge
        assertEquals(0f, mmFitOffX(1000f, 2000f, 0.5f), 0.001f)
    }

    // Origin anchored drawing: with the fit scale and the fit offset every drawn point, including
    // all four corners, stays inside the clip rect. This is the contract the draw transform has
    // to honor; a centre pivoted scale would shift the span right and clip the far edge
    @Test
    fun fittedSpanStaysInsideTheBox() {
        val cases = listOf(
            // mapW, mapH, availW, maxH
            floatArrayOf(1596f, 432f, 1120f, 990f),  // wide map: width decides
            floatArrayOf(400f, 3000f, 1120f, 990f),  // tall map: height decides
            floatArrayOf(200f, 100f, 1120f, 990f)    // small map: natural size, centered
        )
        for (c in cases) {
            val mapW = c[0]
            val mapH = c[1]
            val availW = c[2]
            val maxH = c[3]
            val s = mmFitScale(mapW, mapH, availW, maxH)
            val offX = mmFitOffX(availW, mapW, s)
            // Drawn point p lands at offX + p * s on x and p * s on y (y offset is zero)
            val left = offX
            val right = offX + mapW * s
            val top = 0f
            val bottom = mapH * s
            assertTrue("left edge $left left the box", left >= -0.01f)
            assertTrue("right edge $right left the box", right <= availW + 0.01f)
            assertTrue("top edge $top left the box", top >= -0.01f)
            assertTrue("bottom edge $bottom left the box", bottom <= maxH + 0.01f)
        }
    }
}