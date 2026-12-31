/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24 15:05:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
/**
 * Capsule switch geometry: the tapped cell maps to the right index, the drag position clamps to
 * the track ends and an unmeasured track never divides by zero.
 */
package b.ai.ui.widget.base.set
import org.junit.Assert.assertEquals
import org.junit.Test
class CapsuleSwitchTest {
    // Two cells of 50 px each after a 2 px inner pad: the boundary sits at x = 52
    @Test
    fun indexFollowsTheCellUnderThePointer() {
        assertEquals(0, capsuleIndexAt(10f, 2f, 50f, 1))
        assertEquals(0, capsuleIndexAt(51f, 2f, 50f, 1))
        assertEquals(1, capsuleIndexAt(53f, 2f, 50f, 1))
        assertEquals(1, capsuleIndexAt(500f, 2f, 50f, 1))
    }
    // A pointer left of the track still resolves to the first cell
    @Test
    fun pointerLeftOfTheTrackReadsFirstCell() {
        assertEquals(0, capsuleIndexAt(-30f, 2f, 50f, 1))
    }
    // An unmeasured track has zero cell width and must not blow up
    @Test
    fun unmeasuredTrackIsSafe() {
        assertEquals(0, capsuleIndexAt(40f, 2f, 0f, 1))
        assertEquals(0f, capsuleThumbPos(40f, 10f, 2f, 0f, 1), 0.001f)
    }
    // Dragging right by one cell width moves the thumb exactly one cell
    @Test
    fun thumbMovesWithTheDragDistance() {
        assertEquals(0.5f, capsuleThumbPos(2f, 25f, 2f, 50f, 1), 0.001f)
        assertEquals(0f, capsuleThumbPos(2f, 0f, 2f, 50f, 1), 0.001f)
        assertEquals(0f, capsuleThumbPos(52f, 0f, 2f, 50f, 1), 0.001f)
    }
    // Dragging past either end clamps instead of running off the track
    @Test
    fun thumbClampsToTheTrackEnds() {
        assertEquals(1f, capsuleThumbPos(2f, 900f, 2f, 50f, 1), 0.001f)
        assertEquals(0f, capsuleThumbPos(2f, -900f, 2f, 50f, 1), 0.001f)
    }
}