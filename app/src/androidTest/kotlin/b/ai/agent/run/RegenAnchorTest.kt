/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-17
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the regenerate anchor used by resend and regenerate.
package b.ai.agent.run

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.model.chat.ChatMsg
import b.ai.core.model.chat.ToolCall
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.agent.run.turn.regenAnchor
import b.ai.agent.run.turn.wouldKeepToolResults

/**
 * Pins the rule that "run it again" means the tool calls run again too.
 *
 * The failure this guards against is subtle: the reply is regenerated, looks finished in under a
 * second, and silently reuses the tool output from the attempt the user just replaced.
 */
@RunWith(AndroidJUnit4::class)
class RegenAnchorTest {

    private fun user(id: Long) = ChatMsg(id = id, role = "user", content = "u$id")

    private fun ai(id: Long, calls: Int = 0) = ChatMsg(
        id = id,
        role = "assistant",
        content = "a$id",
        toolCalls = (1..calls).map { ToolCall("call_${id}_$it", "read_file", "{}") }
    )

    private fun tool(id: Long, callId: String) =
        ChatMsg(id = id, role = "tool", content = "r$id", toolCallId = callId, toolName = "read_file")

    @Test
    fun anchorIsTheUserMessageThatOpenedTheRound() {
        val list = listOf(
            user(1), ai(2, 1), tool(3, "call_2_1"), ai(4, 1), tool(5, "call_4_1"), ai(6)
        )
        assertEquals(1L, regenAnchor(list, 6))
    }

    @Test
    fun anchorSkipsBackOverEveryToolResultOfTheRound() {
        val list = listOf(user(1), ai(2, 2), tool(3, "call_2_1"), tool(4, "call_2_2"), ai(5))
        assertEquals(1L, regenAnchor(list, 5))
    }

    @Test
    fun anchorOfTheLastToolResultIsStillTheUserMessage() {
        // This is the exact rewind the old one node rollback performed
        val list = listOf(user(1), ai(2, 1), tool(3, "call_2_1"))
        assertEquals(1L, regenAnchor(list, 3))
    }

    @Test
    fun anchorOnlyReachesTheCurrentRoundNotTheWholeHistory() {
        val list = listOf(
            user(1), ai(2, 1), tool(3, "call_2_1"), ai(4),
            user(5), ai(6, 1), tool(7, "call_6_1"), ai(8)
        )
        assertEquals(5L, regenAnchor(list, 8))
    }

    @Test
    fun noUserMessageReturnsZeroSoTheCallerKeepsItsOldRewind() {
        val list = listOf(ai(1, 1), tool(2, "call_1_1"))
        assertEquals(0L, regenAnchor(list, 2))
    }

    @Test
    fun unknownMessageReturnsZero() {
        assertEquals(0L, regenAnchor(listOf(user(1), ai(2)), 999))
        assertEquals(0L, regenAnchor(emptyList(), 1))
    }

    @Test
    fun rewindThatKeepsToolResultsIsDetected() {
        val list = listOf(user(1), ai(2, 1), tool(3, "call_2_1"), ai(4))
        // Rewinding to the last assistant would leave the tool output in history
        assertTrue(wouldKeepToolResults(list, 4))
    }

    @Test
    fun rewindAtRoundStartKeepsNothing() {
        val list = listOf(user(1), ai(2))
        assertFalse(wouldKeepToolResults(list, 2))
    }

    @Test
    fun rewindPastTheRoundBoundaryKeepsNothing() {
        val list = listOf(user(1), ai(2, 1), tool(3, "call_2_1"), ai(4), user(5), ai(6))
        assertFalse(wouldKeepToolResults(list, 6))
    }
}