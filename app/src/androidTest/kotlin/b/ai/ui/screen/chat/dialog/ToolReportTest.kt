/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 07:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the tool card state rules and the report body.
 *
 * The card has to tell three states apart, and the rule deciding them used to live nowhere:
 * every truncating tool appended its own Chinese tail and only the red error flag was
 * stored. These tests pin the classification, the error-over-truncation priority, the
 * literal table shared with the write path, and the report header the user actually sends.
 */

package b.ai.ui.screen.chat.dialog

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.model.chat.ChatMsg
import b.ai.core.model.chat.ToolCut
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ToolReportTest {

    /** A plain tool message with nothing special about it. */
    private fun msg(
        content: String = "ok",
        isError: Boolean = false,
        truncated: Boolean = false,
        toolName: String? = "exec_shell",
        toolMs: Long = 12L
    ) = ChatMsg(
        id = 1L,
        role = "tool",
        content = content,
        toolCallId = "call_1",
        toolName = toolName,
        isError = isError,
        toolMs = toolMs,
        truncated = truncated
    )

    @Test
    fun cleanOutputIsOk() {
        assertEquals(ToolState.OK, ToolReport.stateOf(msg()))
    }

    @Test
    fun errorFlagWins() {
        assertEquals(ToolState.ERROR, ToolReport.stateOf(msg(isError = true)))
    }

    @Test
    fun errorWinsOverTruncation() {
        // A failed call that also printed a cut body is still a failure: the user needs the
        // retry path, not the report path.
        val m = msg(content = "boom\n…已截断（共 9000 字符）", isError = true, truncated = true)
        assertEquals(ToolState.ERROR, ToolReport.stateOf(m))
    }

    @Test
    fun storedFlagMarksTruncation() {
        assertEquals(ToolState.TRUNCATED, ToolReport.stateOf(msg(truncated = true)))
    }

    @Test
    fun everyTailInTableIsDetected() {
        // One case per truncating tool: http body, clipboard, browser, summary, outline,
        // directory listing and the unified diff.
        val tails = listOf(
            "body\n…已截断（共 9000 字符）",
            "clip\n…已截断（原长 5000 字符）",
            "page\n…已截断",
            "link\n…已截断（共 12000 字）",
            "sum\n…（已截断）",
            "outline\n…声明过多，已截断到 1200 条",
            "dir\n…共 800 项，已截断",
            "diff\n…（修改行太多，已截断）"
        )
        tails.forEach { body ->
            assertTrue("not detected: $body", ToolCut.marksCut(body))
            assertEquals("not truncated: $body", ToolState.TRUNCATED, ToolReport.stateOf(msg(content = body)))
        }
    }

    @Test
    fun oldRowWithoutFlagStillDetected() {
        // Rows written before the column existed carry no flag; the literal fallback keeps
        // them rendering as truncated instead of pretending the body was complete.
        val m = msg(content = "x\n…已截断（共 9000 字符）", truncated = false)
        assertEquals(ToolState.TRUNCATED, ToolReport.stateOf(m))
    }

    @Test
    fun normalTextIsNotMistakenForCut() {
        listOf("截断开关已关闭", "no truncation here", "已截断了这行日志").forEach { body ->
            assertFalse("false positive: $body", ToolCut.marksCut(body))
        }
    }

    @Test
    fun reportCarriesHeaderAndBody() {
        val body = "line one\nline two\n…已截断（共 9000 字符）"
        val text = ToolReport.text(msg(content = body, truncated = true))
        assertTrue(text.contains("Baicodex tool report"))
        assertTrue(text.contains("state     : truncated"))
        assertTrue(text.contains("tool      : exec_shell"))
        assertTrue(text.contains("call id   : call_1"))
        assertTrue(text.contains("elapsed   : 12 ms"))
        assertTrue(text.contains("cut        : yes"))
        assertTrue(text.contains("line one"))
    }

    @Test
    fun reportStateLinesMatchCard() {
        assertEquals(true, ToolReport.text(msg(isError = true)).contains("state     : error"))
        assertEquals(true, ToolReport.text(msg()).contains("state     : ok"))
        assertEquals(false, ToolReport.text(msg()).contains("cut        : yes"))
    }

    @Test
    fun fileNameIsSafeAndKeepsExtension() {
        val name = ToolReport.fileName(msg(toolName = "exec_shell"))
        assertTrue("bad name: $name", name.startsWith("tool-exec_shell-"))
        assertTrue("bad extension: $name", name.endsWith(".txt"))
        // A tool name with path separators must not escape the cache directory.
        val odd = ToolReport.fileName(msg(toolName = "../../etc/passwd"))
        assertFalse("path leaked: $odd", odd.contains("/"))
    }
} // Tool card state and report body