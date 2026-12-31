/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-25 10:00:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the flow column placement pass.
package b.ai.ui.widget.doc.chart

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Covers center alignment of parents over children and the total width of the tree. */
@RunWith(AndroidJUnit4::class)
class FlowColumnsTest {

    /** Center of a node once its left edge and width are known. */
    private fun center(cols: FlowCols, id: Int, width: Float): Float =
        (cols.xs[id] ?: 0f) + width / 2f

    @Test
    fun chainOfSingleChildrenStaysOnOneAxis() {
        // 0 -> 1 -> 2 with equal widths must share one vertical center line
        val cols = flowColumns(listOf(0, 1, 2), mapOf(1 to 0, 2 to 1), mapOf(0 to 40f, 1 to 40f, 2 to 40f), 10f)
        val c0 = center(cols, 0, 40f)
        assertEquals(c0, center(cols, 1, 40f), 0.01f)
        assertEquals(c0, center(cols, 2, 40f), 0.01f)
    }

    @Test
    fun parentCentersOverTwoChildren() {
        // Two leaves under one parent: the parent must sit on the seam between them
        val cols = flowColumns(listOf(0, 1, 2), mapOf(1 to 0, 2 to 0), mapOf(0 to 40f, 1 to 40f, 2 to 40f), 10f)
        val leftKid = center(cols, 1, 40f)
        val rightKid = center(cols, 2, 40f)
        assertEquals((leftKid + rightKid) / 2f, center(cols, 0, 40f), 0.01f)
    }

    @Test
    fun wideParentDoesNotPushChildrenOffCenter() {
        // A parent wider than its children block keeps the children centered under it
        val cols = flowColumns(listOf(0, 1), mapOf(1 to 0), mapOf(0 to 200f, 1 to 40f), 10f)
        assertEquals(center(cols, 0, 200f), center(cols, 1, 40f), 0.01f)
    }

    @Test
    fun siblingSubtreeDoesNotOverlapWhenParentIsNarrow() {
        // Subtree widths decide the horizontal band, so two leaves under narrow parents stay apart
        val cols = flowColumns(
            listOf(0, 1, 2, 3),
            mapOf(1 to 0, 2 to 0, 3 to 2),
            mapOf(0 to 30f, 1 to 30f, 2 to 30f, 3 to 30f),
            10f,
        )
        val rightOfOne = (cols.xs[1] ?: 0f) + 30f
        assertTrue("leaf 1 must end before leaf 2 starts", rightOfOne <= (cols.xs[2] ?: 0f))
    }

    @Test
    fun cycleTerminatesAndStillPlacesEveryNode() {
        // 0 -> 1 -> 2 -> 0 never reaches a root, every id must still receive a column
        val cols = flowColumns(
            listOf(0, 1, 2),
            mapOf(1 to 0, 2 to 1, 0 to 2),
            mapOf(0 to 40f, 1 to 40f, 2 to 40f),
            10f,
        )
        assertEquals(3, cols.xs.size)
        assertTrue(cols.width > 0f)
    }

    @Test
    fun twoRootsAreLaidOutSideBySide() {
        // Disconnected trees get separate bands ordered by declaration
        val cols = flowColumns(listOf(0, 1), emptyMap(), mapOf(0 to 40f, 1 to 40f), 10f)
        assertTrue((cols.xs[0] ?: 0f) < (cols.xs[1] ?: 0f))
        assertEquals(90f, cols.width, 0.01f)
    }
}