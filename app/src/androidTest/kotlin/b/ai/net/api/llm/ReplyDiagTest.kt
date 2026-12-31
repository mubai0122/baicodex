/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the empty reply rule and the diagnostic line for a spent output budget.
 *
 * A reasoning model that burns the whole budget on hidden thinking used to land in the chat as
 * a blank turn. Every reader now fails such a turn, names the thinking size, and writes one log
 * line carrying the protocol, the cap and the thinking state.
 */

package b.ai.net.api.llm

import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.BufferedReader
import java.io.StringReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.net.api.llm.wire.AnthropicStream
import b.ai.net.api.llm.wire.AnthropicWire
import b.ai.net.api.llm.wire.ReplyDiag

@RunWith(AndroidJUnit4::class)
class ReplyDiagTest {

    // Only the three limit type failures deserve a diagnostic line
    @Test
    fun onlyLimitFailuresAreLogged() {
        assertTrue(ReplyDiag.isLimit("响应为空：status=incomplete reason=max_output_tokens"))
        assertTrue(ReplyDiag.isLimit("工具调用被截断：本轮输出在上限处中断"))
        assertTrue(ReplyDiag.isLimit("HTTP 400: max_output_tokens too large"))
        assertFalse(ReplyDiag.isLimit("网络错误: timeout"))
        assertFalse(ReplyDiag.isLimit("HTTP 401: unauthorized"))
    }

    // A reply with visible text passes no matter what the status said
    @Test
    fun visibleTextPasses() {
        assertNull(
            ReplyDiag.emptyOrNull("answer", "thinking", 0, "finish_reason", "stop"),
        )
    }

    // A tool call without text is a legal turn, the model is calling a tool
    @Test
    fun toolCallPasses() {
        assertNull(ReplyDiag.emptyOrNull("", "", 2, "finish_reason", "tool_calls"))
    }

    // Thinking only is the failure this task is about, the text names the spent budget
    @Test
    fun thinkingOnlyFails() {
        val err = ReplyDiag.emptyOrNull("", "思考很长的内容", 0, "status", "incomplete")
        assertNotNull(err)
        assertTrue("the state must be named", err!!.contains("status=incomplete"))
        assertTrue("the thinking size must be named", err.contains("思考"))
    }

    // A plain empty body still fails and names the field and its value
    @Test
    fun plainEmptyBodyFails() {
        val err = ReplyDiag.emptyOrNull("  ", "", 0, "stop_reason", "end_turn")
        assertNotNull(err)
        assertTrue(err!!.contains("stop_reason=end_turn"))
        assertFalse("no thinking hint when there is no thinking", err.contains("思考"))
    }

    // A blank value is rendered as a question mark, never as an empty gap
    @Test
    fun blankValueBecomesAQuestionMark() {
        val err = ReplyDiag.emptyError("finish_reason", "", "")
        assertTrue(err.contains("finish_reason=?"))
    }

    // A value that already carries the field name must not repeat it
    @Test
    fun fieldNameIsNeverDoubled() {
        val err = ReplyDiag.emptyError("status", "status=incomplete reason=max_output_tokens", "")
        assertTrue("the field name must appear once, got: $err", err.contains("status=incomplete"))
        assertFalse("the prefix must not be doubled, got: $err", err.contains("status=status="))
        assertFalse("no field name may repeat, got: $err", err.contains("status=status"))
    }

    // A caller that only passed the bare state keeps the single prefix
    @Test
    fun bareStateKeepsOnePrefix() {
        val err = ReplyDiag.emptyError("status", "incomplete reason=max_output_tokens", "")
        assertTrue("got: $err", err.contains("status=incomplete reason=max_output_tokens"))
        assertFalse("got: $err", err.contains("status=status"))
    }

    // The log line carries every field needed to tell truncation from an empty body
    @Test
    fun logLineCarriesEveryField() {
        val line =
            ReplyDiag.line(
                "responses",
                "gpt-5.2-codex",
                "https://api.example.com/v1",
                "none",
                "on=true lv=2 effort=high persist=false",
                "响应为空：status=incomplete reason=max_output_tokens",
            )
        assertTrue(line.startsWith("reply-fail "))
        assertTrue(line.contains("proto=responses"))
        assertTrue(line.contains("model=gpt-5.2-codex"))
        assertTrue(line.contains("base=https://api.example.com/v1"))
        assertTrue(line.contains("cap=none"))
        assertTrue(line.contains("effort=high"))
        assertTrue(line.contains("reason=max_output_tokens"))
    }

    // One failure stays one record, so embedded newlines collapse
    @Test
    fun logLineStaysOneRecord() {
        val line = ReplyDiag.line("chat", "m", "u", "0", "s", "line1\nline2\r\nline3")
        assertFalse("no newline may survive", line.contains('\n'))
        assertTrue(line.contains("line1 line2 line3"))
    }

    // A very long error is cut so the record fits the log line cap
    @Test
    fun logLineCutsLongDetails() {
        val line = ReplyDiag.line("chat", "m", "u", "0", "s", "x".repeat(5000))
        assertTrue("detail must be cut", line.length < 2000)
    }

    // The anthropic reader refuses a thinking only body instead of returning a blank turn
    @Test
    fun anthropicReaderRefusesAThinkingOnlyBody() {
        val raw =
            """
            {"content":[{"type":"thinking","thinking":"a long thought"}],"stop_reason":"max_tokens"}
            """
                .trimIndent()
        var msg = ""
        try {
            AnthropicWire.read(raw)
        } catch (e: LlmException) {
            msg = e.message.orEmpty()
        }
        assertTrue("must fail, got: $msg", msg.contains("stop_reason=max_tokens"))
        assertTrue("the thinking size must be named", msg.contains("思考"))
    }

    // The anthropic stream reader refuses the same shape
    @Test
    fun anthropicStreamRefusesAThinkingOnlyStream() {
        val sse =
            listOf(
                    "data: {\"type\":\"content_block_delta\",\"index\":0,\"delta\":{\"type\":\"thinking_delta\",\"thinking\":\"hmm\"}}",
                    "data: {\"type\":\"message_delta\",\"delta\":{\"stop_reason\":\"max_tokens\"}}",
                )
                .joinToString("\n")
        var msg = ""
        try {
            AnthropicStream.read(
                BufferedReader(StringReader(sse)),
                { false },
                { _, _ -> },
            )
        } catch (e: LlmException) {
            msg = e.message.orEmpty()
        }
        assertTrue("must fail, got: $msg", msg.contains("stop_reason=max_tokens"))
    }

    // A stream that ends with text still passes untouched
    @Test
    fun anthropicStreamKeepsATextReply() {
        val sse =
            listOf(
                    "data: {\"type\":\"content_block_delta\",\"index\":0,\"delta\":{\"type\":\"text_delta\",\"text\":\"hi\"}}",
                    "data: {\"type\":\"message_delta\",\"delta\":{\"stop_reason\":\"end_turn\"}}",
                )
                .joinToString("\n")
        val msg =
            AnthropicStream.read(
                BufferedReader(StringReader(sse)),
                { false },
                { _, _ -> },
            )
        assertEquals("hi", msg.optString("content"))
    }
}