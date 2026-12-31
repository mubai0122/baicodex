/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-21
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the chat_context tool surface and its pure formatting helpers.
 *
 * Nothing here touches the message table: the repo lives in the same database the running app
 * uses, so a test that wrote rows would edit real conversations. The database walk itself is
 * exercised through the argument checks and through the formatting helpers, both of which are
 * reachable without a single insert.
 */

package b.ai.agent.tool

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.AgentMode
import b.ai.core.cfg.app.Cfg
import b.ai.core.model.chat.ChatMsg
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.agent.tool.exec.flow.chatContext
import b.ai.agent.tool.exec.flow.roleWord
import b.ai.agent.tool.exec.flow.snippetOf
import b.ai.agent.tool.schema.fn
import b.ai.agent.tool.schema.params

@RunWith(AndroidJUnit4::class)
class ChatContextToolTest {

    private var modeBefore = AgentMode.STANDARD

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        modeBefore = Cfg.agentMode
    }

    @After
    fun tearDown() {
        Cfg.agentMode = modeBefore
    }

    // The tool has to be reachable, labelled and treated as a plain read
    @Test
    fun toolIsRegistered() {
        assertTrue("chat_context missing from Tools.all", Tools.CHAT_CONTEXT in Tools.all)
        assertEquals("chat_context", Tools.CHAT_CONTEXT)
        assertTrue("label must not fall back to the raw name", Tools.label(Tools.CHAT_CONTEXT) != Tools.CHAT_CONTEXT)
        // Every tool is high risk, and reading history is never the extreme module flash
        assertEquals(ToolRisk.HIGH, Tools.risk(Tools.CHAT_CONTEXT))
        assertFalse(Tools.alwaysConfirm(Tools.CHAT_CONTEXT))
    }

    // Plan mode only blocks tools that write or act, so context reading stays available
    @Test
    fun contextSurvivesPlanMode() {
        Cfg.agentMode = AgentMode.PLAN
        assertTrue(Tools.allowed(Tools.CHAT_CONTEXT))
    }

    // The definition has to advertise the one required field, or the model will call it blind
    @Test
    fun schemaDeclaresMessageIdAsRequired() {
        val defs = Tools.allDefinitions()
        var found: JSONObject? = null
        for (i in 0 until defs.length()) {
            val o = defs.optJSONObject(i) ?: continue
            val f = o.optJSONObject("function") ?: continue
            if (f.optString("name") == Tools.CHAT_CONTEXT) found = f
        }
        val fn = found ?: error("chat_context definition missing")
        val params = fn.optJSONObject("parameters") ?: error("no parameters")
        val req = params.optJSONArray("required") ?: error("no required list")
        assertEquals(1, req.length())
        assertEquals("message_id", req.optString(0))
        val props = params.optJSONObject("properties") ?: error("no properties")
        // The three window knobs are what makes one hit readable in one call
        listOf("before", "after", "max_chars").forEach {
            assertTrue("parameter $it missing from the schema", props.has(it))
        }
    }

    // A call with no id must fail loudly instead of returning an empty body
    @Test
    fun missingIdIsRejected() {
        val r = chatContext(JSONObject())
        assertFalse(r.ok)
        assertTrue(r.text.contains("message_id"))
    }

    // Zero is not a message id either, and the check must not reach the database
    @Test
    fun zeroIdIsRejected() {
        val r = chatContext(JSONObject().put("message_id", 0))
        assertFalse(r.ok)
        assertTrue(r.text.contains("message_id"))
    }

    // Speaker words: a tool row has to name the tool and its failure, or context reads as noise
    @Test
    fun roleWordsNameTheSpeaker() {
        assertEquals("用户", roleWord(ChatMsg(role = "user", content = "hi")))
        assertEquals("助手（AI）", roleWord(ChatMsg(role = "assistant", content = "hello")))
        assertEquals("压缩摘要", roleWord(ChatMsg(role = "summary", content = "sum")))
        assertEquals("工具 read_file", roleWord(ChatMsg(role = "tool", content = "ok", toolName = "read_file")))
        assertEquals(
            "工具 exec_shell（失败）",
            roleWord(ChatMsg(role = "tool", content = "boom", toolName = "exec_shell", isError = true))
        )
    }

    // One turn is printed on one line: newlines collapse and the cap is respected with an ellipsis
    @Test
    fun snippetCollapsesNewlinesAndCapsTheBody() {
        val long = ChatMsg(role = "user", content = "a".repeat(50) + "\n" + "b".repeat(50))
        val cut = snippetOf(long, 40)
        assertTrue(cut.endsWith("…"))
        assertEquals(41, cut.length)
        assertFalse("newlines must not survive into one printed row", cut.contains("\n"))
        // A body under the cap comes back whole
        assertEquals("short", snippetOf(ChatMsg(role = "user", content = "short"), 40))
    }

    // Reasoning is shown next to the body, and a message with neither says so instead of printing nothing
    @Test
    fun snippetKeepsReasoningAndMarksEmptyMessages() {
        val withThink = ChatMsg(role = "assistant", content = "answer", reasoning = "because")
        assertTrue(snippetOf(withThink, 200).contains("answer"))
        assertTrue(snippetOf(withThink, 200).contains("because"))
        assertEquals("（空消息）", snippetOf(ChatMsg(role = "assistant", content = "  "), 200))
    }
} //看上下文工具测试