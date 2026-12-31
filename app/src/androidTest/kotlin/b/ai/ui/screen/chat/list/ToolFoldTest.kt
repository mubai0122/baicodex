/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 01:30:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for grouping adjacent tool results into a single folded row.
package b.ai.ui.screen.chat.list

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.model.chat.ChatMsg
import b.ai.core.model.chat.ToolCall
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.screen.chat.list.fold.ChatRow
import b.ai.ui.screen.chat.list.fold.foldToolRuns
import b.ai.ui.screen.chat.list.fold.isToolCarrier

/** Covers the fold threshold: only runs longer than the limit collapse, everything else stays. */
@RunWith(AndroidJUnit4::class)
class ToolFoldTest {

    @Test
    fun runAtOrBelowThresholdStaysExpanded() {
        val items = listOf(user(1), tool(2), tool(3), ai(4))
        val rows = foldToolRuns(items, 2)
        // Two adjacent tools is still readable inline, so every message gets its own row
        assertEquals(items.size, rows.size)
        assertTrue(rows.all { it is ChatRow.One })
    }

    @Test
    fun runAboveThresholdFoldsIntoOneRow() {
        val items = listOf(user(1), tool(2), tool(3), tool(4), tool(5), tool(6), ai(7))
        val rows = foldToolRuns(items, 2)
        // user + one folded group of five + the closing answer
        assertEquals(3, rows.size)
        val group = rows[1]
        assertTrue(group is ChatRow.Tools)
        assertEquals(5, group.msgs.size)
    }

    @Test
    fun thresholdZeroDisablesFolding() {
        val items = listOf(tool(1), tool(2), tool(3), tool(4))
        val rows = foldToolRuns(items, 0)
        assertEquals(4, rows.size)
        assertTrue(rows.all { it is ChatRow.One })
    }

    @Test
    fun separatedToolBlocksFoldIndependently() {
        // A text message between the two blocks means they are two runs, not one big one
        val items = listOf(tool(1), tool(2), tool(3), ai(4), tool(5), tool(6), tool(7))
        val rows = foldToolRuns(items, 2)
        assertEquals(3, rows.size)
        assertEquals(3, rows[0].msgs.size)
        assertEquals(1, rows[1].msgs.size)
        assertEquals(3, rows[2].msgs.size)
    }

    @Test
    fun keysStayUniqueAcrossFoldedAndPlainRows() {
        val items = listOf(tool(1), tool(2), tool(3), ai(4))
        val rows = foldToolRuns(items, 2)
        // LazyColumn keys must not collide: the group key is prefixed so it never equals a raw id
        val keys = rows.map { it.key }
        assertEquals(keys.size, keys.toSet().size)
        assertEquals(4L, (rows[1] as ChatRow.One).key)
    }

    @Test
    fun callCarrierDoesNotBreakToolRun() {
        // Every step of a turn writes an empty assistant row holding only its tool calls,
        // so real transcripts look like: carrier, tool, carrier, tool, carrier, tool
        val items = listOf(
            user(1), carrier(2), tool(3), carrier(4), tool(5), carrier(6), tool(7), ai(8)
        )
        val rows = foldToolRuns(items, 2)
        // user + one folded group of three tools + the closing answer, carriers draw nothing
        assertEquals(3, rows.size)
        val group = rows[1]
        assertTrue(group is ChatRow.Tools)
        assertEquals(listOf(3L, 5L, 7L), group.msgs.map { it.id })
        assertTrue(rows.none { row -> row.msgs.any { it.id in setOf(2L, 4L, 6L) } })
    }

    @Test
    fun carrierRowsAreDroppedEvenBelowThreshold() {
        val items = listOf(user(1), carrier(2), tool(3), ai(4))
        val rows = foldToolRuns(items, 2)
        // One tool stays expanded, but the invisible carrier must not leave an empty row behind
        assertEquals(listOf(1L, 3L, 4L), rows.map { it.msgs.single().id })
    }

    @Test
    fun carrierRowsAreDroppedWhenFoldingIsDisabled() {
        val items = listOf(tool(1), carrier(2), tool(3))
        val rows = foldToolRuns(items, 0)
        assertEquals(listOf(1L, 3L), rows.map { it.msgs.single().id })
    }

    @Test
    fun reasoningStillSeparatesRuns() {
        // A thinking block is content the user can read, so it must keep both runs apart and
        // the carrier predicate must not swallow the message
        val items = listOf(
            tool(1), tool(2), tool(3), thinking(4), tool(5), tool(6), tool(7)
        )
        val rows = foldToolRuns(items, 2)
        assertEquals(3, rows.size)
        assertEquals(3, rows[0].msgs.size)
        assertEquals(listOf(4L), rows[1].msgs.map { it.id })
        assertEquals(3, rows[2].msgs.size)
        assertFalse(isToolCarrier(thinking(4)))
    }

    @Test
    fun carrierPredicateNeedsAnActualCall() {
        // Blank assistant rows without calls are ordinary empties, not call carriers
        assertFalse(isToolCarrier(ai(1).copy(content = "", toolCalls = emptyList())))
        assertTrue(isToolCarrier(carrier(2)))
        // Error replies and follow-up chips are user visible, so they stay on screen
        assertFalse(isToolCarrier(carrier(3).copy(isError = true)))
        assertFalse(isToolCarrier(carrier(4).copy(suggests = listOf("next?"))))
    }

    private fun user(id: Long) = ChatMsg(id = id, role = "user", content = "hi")

    private fun ai(id: Long) = ChatMsg(id = id, role = "assistant", content = "done")

    private fun tool(id: Long) = ChatMsg(id = id, role = "tool", content = "ok", toolName = "read_file")

    // Bare tool-call carrier: assistant row with calls only
    private fun carrier(id: Long) = ChatMsg(
        id = id,
        role = "assistant",
        toolCalls = listOf(ToolCall(id = "call_$id", name = "read_file", arguments = "{}"))
    )

    // Assistant row that carries a thinking block next to its calls
    private fun thinking(id: Long) = ChatMsg(
        id = id,
        role = "assistant",
        reasoning = "let me look at the file first",
        toolCalls = listOf(ToolCall(id = "call_$id", name = "read_file", arguments = "{}"))
    )
}