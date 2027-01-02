/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2027-01-02
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/** Geometry contract of the floating tab bar selection pill, the pill must stay inside the bar */

package b.ai.ui.widget.kit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatPillTest {

    private val barLeft = 20f
    private val barWidth = 300f
    private val cellPad = 4f
    private val tabs = 4
    private val tabPx = (barWidth - cellPad * 2f) / tabs

    @Test
    fun restingPillMatchesTheSelectedCell() {
        val pill = floatPillRect(tabPx, offset = 0f, panelPx = 0f, press = 0f, barLeft, barWidth, cellPad)
        assertEquals(tabPx, pill.width, 0.001f)
        assertEquals(barLeft + cellPad, pill.x, 0.001f)
    }

    @Test
    fun pillNeverLeavesTheBarAtEitherEnd() {
        for (i in 0 until tabs) {
            val pill =
                floatPillRect(tabPx, offset = i.toFloat(), panelPx = 0f, press = 0f, barLeft, barWidth, cellPad)
            assertTrue("left edge of tab $i escaped", pill.x >= barLeft - 0.001f)
            assertTrue("right edge of tab $i escaped", pill.x + pill.width <= barLeft + barWidth + 0.001f)
        }
    }

    @Test
    fun pressedPillGrowthIsClampedInsideTheBar() {
        for (i in 0 until tabs) {
            for (panelPx in listOf(-4f, 0f, 4f)) {
                val pill =
                    floatPillRect(tabPx, offset = i.toFloat(), panelPx, press = 1f, barLeft, barWidth, cellPad)
                assertTrue("press grew past the bar", pill.width <= barWidth)
                assertTrue("pressed left edge escaped", pill.x >= barLeft - 0.001f)
                assertTrue("pressed right edge escaped", pill.x + pill.width <= barLeft + barWidth + 0.001f)
            }
        }
    }

    @Test
    fun pillHeightIsCappedAtTheBarHeight() {
        val base = 62f
        val extra = 24f
        val barHeight = 64f
        assertEquals(barHeight, floatPillHeight(base, extra, barHeight, press = 1f), 0.001f)
        assertEquals(base, floatPillHeight(base, extra, barHeight, press = 0f), 0.001f)
    }

    @Test
    fun stalledMeasurementFallsBackToTheBarLeft() {
        val pill = floatPillRect(tabPx = 0f, offset = 0f, panelPx = 0f, press = 0f, barLeft, barWidth, cellPad)
        assertEquals(barLeft, pill.x, 0.001f)
        assertEquals(0f, pill.width, 0.001f)
    }
}