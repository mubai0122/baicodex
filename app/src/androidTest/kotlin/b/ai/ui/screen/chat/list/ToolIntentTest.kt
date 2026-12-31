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

// Instrumented tests for the intent line shown above each tool row.
package b.ai.ui.screen.chat.list

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.model.chat.ChatMsg
import b.ai.core.model.chat.ToolCall
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.screen.chat.list.fold.intentLine
import b.ai.ui.screen.chat.list.fold.streamingIntent
import b.ai.ui.screen.chat.list.fold.toolIntents

/**
 * The intent line is recovered from stored text only, so it holds for old conversations too.
 *
 * These assertions pin both halves: which sentence is picked, and which tool rows get none.
 */
@RunWith(AndroidJUnit4::class)
class ToolIntentTest {

    private fun user(id: Long) = ChatMsg(id = id, role = "user", content = "u$id")

    private fun ai(id: Long, text: String, calls: Int = 0) = ChatMsg(
        id = id,
        role = "assistant",
        content = text,
        toolCalls = (1..calls).map { ToolCall("call_${id}_$it", "read_file", "{}") }
    )

    private fun tool(id: Long, callId: String) =
        ChatMsg(id = id, role = "tool", content = "r", toolCallId = callId, toolName = "read_file")

    @Test
    fun takesTheFirstNonEmptyLine() {
        assertEquals("先看一眼目录结构", intentLine("先看一眼目录结构\n\n然后再说"))
    }

    @Test
    fun stripsListBulletsAndHeadingMarks() {
        assertEquals("改配置", intentLine("- 改配置"))
        assertEquals("改配置", intentLine("### 改配置"))
        assertEquals("改配置", intentLine("1. 改配置"))
    }

    @Test
    fun dropsATrailingColonBecauseTheLineWasIntroducingContent() {
        assertEquals("我先查一下工具清单", intentLine("我先查一下工具清单："))
    }

    @Test
    fun collapsesWhitespaceSoTheRowStaysOneLine() {
        assertEquals("a b c", intentLine("a    b\tc"))
    }

    @Test
    fun skipsFencedCodeOpener() {
        assertEquals("看这段代码", intentLine("```kotlin\n看这段代码\n```"))
    }

    @Test
    fun truncatesLongLineAndMarksIt() {
        val long = "字".repeat(200)
        val out = intentLine(long)
        assertTrue(out.length <= 73)
        assertTrue(out.endsWith("…"))
    }

    @Test
    fun emptyBodyHasNoIntent() {
        assertEquals("", intentLine(""))
        assertEquals("", intentLine("   \n\n  "))
    }

    @Test
    fun toolRowInheritsTheSentenceAboveIt() {
        val list = listOf(
            user(1),
            ai(2, "我先查一下 flash_module 的用法", calls = 1),
            tool(3, "call_2_1")
        )
        assertEquals("我先查一下 flash_module 的用法", toolIntents(list)[3L])
    }

    @Test
    fun silentAssistantTurnDoesNotClearTheReason() {
        val list = listOf(
            user(1),
            ai(2, "先读一下文件", calls = 1),
            tool(3, "call_2_1"),
            ai(4, "", calls = 1),
            tool(5, "call_4_1")
        )
        val m = toolIntents(list)
        assertEquals("先读一下文件", m[3L])
        // Second call has no prose of its own, so it keeps the round's reason rather than going blank
        assertEquals("先读一下文件", m[5L])
    }

    @Test
    fun newSentenceReplacesThePreviousOne() {
        val list = listOf(
            user(1),
            ai(2, "先读配置", calls = 1),
            tool(3, "call_2_1"),
            ai(4, "再写回去", calls = 1),
            tool(5, "call_4_1")
        )
        val m = toolIntents(list)
        assertEquals("先读配置", m[3L])
        assertEquals("再写回去", m[5L])
    }

    @Test
    fun toolRowWithNoPrecedingTextGetsNoIntent() {
        val list = listOf(user(1), ai(2, "", calls = 1), tool(3, "call_2_1"))
        assertTrue(toolIntents(list).isEmpty())
    }

    @Test
    fun errorReplyIsNotAnIntent() {
        val err = ChatMsg(id = 2, role = "assistant", content = "模型不存在", isError = true)
        val list = listOf(user(1), err, tool(3, "call_x"))
        assertTrue(toolIntents(list).isEmpty())
    }

    @Test
    fun streamingIntentUsesTheSameRule() {
        assertEquals("我查一下工具列表", streamingIntent("我查一下工具列表\n后面还有"))
    }
}