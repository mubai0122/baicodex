/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the send queue reorder helpers
package b.ai.agent.run

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.agent.run.aux.queueDragSlot
import b.ai.agent.run.aux.queueMoveBy
import b.ai.agent.run.aux.queueMoveTo

/**
 * Pins the slot math behind dragging a queue row.
 *
 * The failure this guards against is a drag that reports a slot outside the list, which would
 * make the queue drop or duplicate an entry.
 */
@RunWith(AndroidJUnit4::class)
class QueueLogicTest {

    @Test
    fun dropSlotStaysInsideTheQueue() {
        assertEquals(0, queueMoveTo(0, -5, 4))
        assertEquals(3, queueMoveTo(0, 9, 4))
        assertEquals(2, queueMoveTo(0, 2, 4))
    }

    @Test
    fun dropSlotFallsBackToTheSourceOnBadInput() {
        assertEquals(2, queueMoveTo(2, 0, 0))
        assertEquals(2, queueMoveTo(2, 0, -1))
        assertEquals(5, queueMoveTo(5, 0, 4))
        assertEquals(0, queueMoveTo(-1, 3, 4))
    }

    @Test
    fun movingForwardKeepsTheRestInOrder() {
        assertEquals(listOf("b", "c", "a", "d"), queueMoveBy(listOf("a", "b", "c", "d"), 0, 2))
    }

    @Test
    fun movingBackwardKeepsTheRestInOrder() {
        assertEquals(listOf("a", "c", "d", "b"), queueMoveBy(listOf("a", "b", "c", "d"), 3, 1))
    }

    @Test
    fun aNoOpMoveReturnsTheSameListInstance() {
        val src = listOf("a", "b", "c")
        assertSame(src, queueMoveBy(src, 1, 1))
        assertSame(src, queueMoveBy(src, 7, 1))
        assertSame(src, queueMoveBy(emptyList<String>(), 0, 0))
    }

    @Test
    fun dragTravelPicksTheSlotItCovers() {
        assertEquals(0, queueDragSlot(0, 0f, 100f, 5))
        assertEquals(1, queueDragSlot(0, 99f, 100f, 5))
        assertEquals(1, queueDragSlot(0, 100f, 100f, 5))
        assertEquals(0, queueDragSlot(0, 40f, 100f, 5))
    }

    @Test
    fun dragTravelCannotLeaveTheQueue() {
        assertEquals(4, queueDragSlot(2, 900f, 100f, 5))
        assertEquals(0, queueDragSlot(2, -900f, 100f, 5))
    }

    @Test
    fun dragSlotStaysPutWithoutARowHeight() {
        assertEquals(2, queueDragSlot(2, 300f, 0f, 5))
        assertEquals(2, queueDragSlot(2, 300f, -1f, 5))
        assertEquals(3, queueDragSlot(3, 300f, 100f, 0))
    }
}
