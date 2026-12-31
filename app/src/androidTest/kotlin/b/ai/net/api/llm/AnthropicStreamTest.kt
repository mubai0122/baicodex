/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-28
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the anthropic sse reader: text, thinking, partial json tool args and usage.
 */

package b.ai.net.api.llm

import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.BufferedReader
import java.io.StringReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.net.api.llm.wire.AnthropicStream

@RunWith(AndroidJUnit4::class)
class AnthropicStreamTest {

    private fun reader(text: String): BufferedReader = BufferedReader(StringReader(text))

    // Text and thinking deltas are collected and the callbacks see each fragment
    @Test
    fun textAndThinkingDeltasReachTheCallbacks() {
        val sse =
            listOf(
                    "event: message_start",
                    "data: {\"type\":\"message_start\",\"message\":{\"usage\":{\"input_tokens\":12}}}",
                    "event: content_block_delta",
                    "data: {\"type\":\"content_block_delta\",\"index\":0,\"delta\":{\"type\":\"thinking_delta\",\"thinking\":\"why\"}}",
                    "data: {\"type\":\"content_block_delta\",\"index\":1,\"delta\":{\"type\":\"text_delta\",\"text\":\"hello \"}}",
                    "data: {\"type\":\"content_block_delta\",\"index\":1,\"delta\":{\"type\":\"text_delta\",\"text\":\"world\"}}",
                    "event: message_delta",
                    "data: {\"type\":\"message_delta\",\"delta\":{\"stop_reason\":\"end_turn\"},\"usage\":{\"output_tokens\":7}}",
                )
                .joinToString("\n")
        val texts = StringBuilder()
        val reasons = StringBuilder()
        val msg =
            AnthropicStream.read(
                reader(sse),
                { false },
                { d, r ->
                    texts.append(d)
                    reasons.append(r)
                },
            )
        assertEquals("hello world", msg.optString("content"))
        assertEquals("why", msg.optString("reasoning_content"))
        assertEquals("hello world", texts.toString())
        assertEquals("why", reasons.toString())
        val u = msg.optJSONObject("usage")
        assertNotNull("usage must be assembled", u)
        assertEquals(12, u!!.optInt("prompt_tokens"))
        assertEquals(7, u.optInt("completion_tokens"))
    }

    // A tool call arrives as partial json strings that have to be glued back together
    @Test
    fun partialJsonIsGluedIntoTheToolArguments() {
        val sse =
            listOf(
                    "data: {\"type\":\"content_block_start\",\"index\":0,\"content_block\":{\"type\":\"tool_use\",\"id\":\"call_1\",\"name\":\"read\"}}",
                    "data: {\"type\":\"content_block_delta\",\"index\":0,\"delta\":{\"type\":\"input_json_delta\",\"partial_json\":\"{\\\"pa\"}}",
                    "data: {\"type\":\"content_block_delta\",\"index\":0,\"delta\":{\"type\":\"input_json_delta\",\"partial_json\":\"th\\\":\\\"a.txt\\\"}\"}}",
                    "data: {\"type\":\"message_delta\",\"delta\":{\"stop_reason\":\"tool_use\"}}",
                )
                .joinToString("\n")
        val tools = ArrayList<String>()
        val lens = ArrayList<Int>()
        val msg =
            AnthropicStream.read(
                reader(sse),
                { false },
                { _, _ -> },
                onTool = { id, name -> tools.add("$id:$name") },
                onToolArgs = { _, len -> lens.add(len) },
            )
        val calls = msg.getJSONArray("tool_calls")
        assertEquals(1, calls.length())
        assertEquals(
            "{\"path\":\"a.txt\"}",
            calls.getJSONObject(0).getJSONObject("function").optString("arguments"),
        )
        assertEquals(listOf("call_1:read"), tools)
        assertEquals("the arg length callback fires per delta", 2, lens.size)
        assertEquals(
            "the last reported length is the merged one",
            calls.getJSONObject(0).getJSONObject("function").optString("arguments").length,
            lens.last(),
        )
    }

    // An error event must raise instead of leaving the caller with a half empty message
    @Test(expected = LlmException::class)
    fun errorEventRaises() {
        val sse =
            "data: {\"type\":\"error\",\"error\":{\"message\":\"overloaded\"}}"
        AnthropicStream.read(reader(sse), { false }, { _, _ -> })
    }

    // A stop hit by the token cap with pending tool calls trips the guard
    @Test(expected = LlmException::class)
    fun truncatedToolCallsTripTheGuard() {
        val sse =
            listOf(
                    "data: {\"type\":\"content_block_start\",\"index\":0,\"content_block\":{\"type\":\"tool_use\",\"id\":\"c1\",\"name\":\"read\"}}",
                    "data: {\"type\":\"message_delta\",\"delta\":{\"stop_reason\":\"max_tokens\"}}",
                )
                .joinToString("\n")
        AnthropicStream.read(reader(sse), { false }, { _, _ -> })
    }

    // A stop signal aborts the read, the agent uses it when the user cancels
    @Test(expected = kotlinx.coroutines.CancellationException::class)
    fun stopSignalAbortsTheRead() {
        val sse = "data: {\"type\":\"content_block_delta\",\"index\":0,\"delta\":{\"type\":\"text_delta\",\"text\":\"x\"}}"
        AnthropicStream.read(reader(sse), { true }, { _, _ -> })
    }
}