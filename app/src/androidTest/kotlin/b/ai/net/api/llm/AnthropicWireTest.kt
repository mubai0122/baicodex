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
 * Pins the two way translation between the internal transcript and anthropic blocks.
 */

package b.ai.net.api.llm

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.net.api.llm.wire.AnthropicWire

@RunWith(AndroidJUnit4::class)
class AnthropicWireTest {

    // The oauth branch must lead with the exact cli identity line the validator checks
    @Test
    fun systemLeadsWithTheCliIdentityOnOauth() {
        val blocks = AnthropicWire.system("be brief", true)
        assertEquals("oauth needs two blocks", 2, blocks.length())
        assertEquals(AnthropicWire.CLAUDE_IDENTITY, blocks.getJSONObject(0).optString("text"))
        assertEquals("be brief", blocks.getJSONObject(1).optString("text"))
        val plain = AnthropicWire.system("be brief", false)
        assertEquals("the api key branch adds no identity", 1, plain.length())
    }

    // System and developer turns are collected out of the transcript into the system field
    @Test
    fun systemTurnsAreLiftedOutOfTheTranscript() {
        val src =
            JSONArray()
                .put(JSONObject().put("role", "system").put("content", "a"))
                .put(JSONObject().put("role", "developer").put("content", "b"))
                .put(JSONObject().put("role", "user").put("content", "hi"))
        val (msgs, sys) = AnthropicWire.messages(src)
        assertEquals("a\n\nb", sys)
        assertEquals("only the user turn stays", 1, msgs.length())
        assertEquals("user", msgs.getJSONObject(0).optString("role"))
    }

    // Anthropic rejects a broken turn, so consecutive same role messages merge into one block list
    @Test
    fun consecutiveSameRoleMessagesMerge() {
        val src =
            JSONArray()
                .put(JSONObject().put("role", "user").put("content", "one"))
                .put(JSONObject().put("role", "user").put("content", "two"))
        val (msgs, _) = AnthropicWire.messages(src)
        assertEquals("two user turns must merge", 1, msgs.length())
        assertEquals(2, msgs.getJSONObject(0).getJSONArray("content").length())
    }

    // A tool result turn becomes a user turn holding a tool_result block
    @Test
    fun toolTurnsBecomeToolResultBlocks() {
        val src =
            JSONArray()
                .put(
                    JSONObject()
                        .put("role", "tool")
                        .put("tool_call_id", "call_1")
                        .put("content", "42"),
                )
        val (msgs, _) = AnthropicWire.messages(src)
        val m = msgs.getJSONObject(0)
        assertEquals("user", m.optString("role"))
        val b = m.getJSONArray("content").getJSONObject(0)
        assertEquals("tool_result", b.optString("type"))
        assertEquals("call_1", b.optString("tool_use_id"))
        assertEquals("42", b.optString("content"))
    }

    // Assistant tool calls become tool_use blocks with a parsed input object
    @Test
    fun assistantToolCallsBecomeToolUseBlocks() {
        val src =
            JSONArray()
                .put(
                    JSONObject()
                        .put("role", "assistant")
                        .put("content", "calling")
                        .put(
                            "tool_calls",
                            JSONArray()
                                .put(
                                    JSONObject()
                                        .put("id", "call_1")
                                        .put("type", "function")
                                        .put(
                                            "function",
                                            JSONObject()
                                                .put("name", "read")
                                                .put("arguments", "{\"path\":\"a.txt\"}"),
                                        ),
                                ),
                        ),
                )
        val (msgs, _) = AnthropicWire.messages(src)
        val blocks = msgs.getJSONObject(0).getJSONArray("content")
        assertEquals(2, blocks.length())
        val use = blocks.getJSONObject(1)
        assertEquals("tool_use", use.optString("type"))
        assertEquals("call_1", use.optString("id"))
        assertEquals("a.txt", use.getJSONObject("input").optString("path"))
    }

    // The tool definitions lose the openai envelope and move their schema to input_schema
    @Test
    fun toolDefinitionsMoveTheSchemaToInputSchema() {
        val defs =
            JSONArray()
                .put(
                    JSONObject()
                        .put("type", "function")
                        .put(
                            "function",
                            JSONObject()
                                .put("name", "read")
                                .put("description", "read a file")
                                .put("parameters", JSONObject().put("type", "object")),
                        ),
                )
        val out = AnthropicWire.tools(defs)
        assertEquals(1, out.length())
        val t = out.getJSONObject(0)
        assertEquals("read", t.optString("name"))
        assertNotNull("schema must move into input_schema", t.optJSONObject("input_schema"))
        assertTrue("the openai envelope must be gone", t.optJSONObject("function") == null)
    }

    // A complete reply body is read into the internal assistant message
    @Test
    fun readAssemblesTextThinkingAndToolCalls() {
        val raw =
            JSONObject()
                .put(
                    "content",
                    JSONArray()
                        .put(JSONObject().put("type", "thinking").put("thinking", "hmm"))
                        .put(JSONObject().put("type", "text").put("text", "answer"))
                        .put(
                            JSONObject()
                                .put("type", "tool_use")
                                .put("id", "call_9")
                                .put("name", "read")
                                .put("input", JSONObject().put("path", "b.txt")),
                        ),
                )
                .put("stop_reason", "tool_use")
                .put("usage", JSONObject().put("input_tokens", 10).put("output_tokens", 5))
                .toString()
        val msg = AnthropicWire.read(raw)
        assertEquals("answer", msg.optString("content"))
        assertEquals("hmm", msg.optString("reasoning_content"))
        val calls = msg.getJSONArray("tool_calls")
        assertEquals(1, calls.length())
        assertEquals("read", calls.getJSONObject(0).getJSONObject("function").optString("name"))
        assertNotNull("usage must be mapped", msg.optJSONObject("usage"))
    }

    // An error envelope must raise instead of coming back as an empty reply
    @Test(expected = LlmException::class)
    fun errorEnvelopeRaises() {
        AnthropicWire.read(JSONObject().put("error", JSONObject().put("message", "boom")).toString())
    }
}