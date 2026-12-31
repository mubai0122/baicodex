/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-20
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the Gemini batchexecute share payload mapping.
 *
 * The response is a length prefixed envelope whose rows carry the conversation as a JSON string,
 * so the payload is built here exactly the way Google nests it: frame line, row, escaped string,
 * inner array, turns. Any offset mistake turns the whole import into an empty session.
 */

package b.ai.core.data.io

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.core.data.io.import.GeminiImport

class GeminiParseTest {

    /** One turn: user prose at turn[2][0][0] and model prose at turn[3][0][0][1] */
    private fun turn(user: String?, model: String?): JSONArray {
        val t = JSONArray()
        t.put(JSONObject.NULL)
        t.put(JSONObject.NULL)
        t.put(JSONArray().put(JSONArray().put(user ?: JSONObject.NULL)))
        t.put(JSONArray().put(JSONArray().put(JSONArray().put(JSONObject.NULL).put(model ?: JSONObject.NULL))))
        return t
    }

    /** Wrap a conversation array into the batchexecute frame shape the endpoint returns */
    private fun envelope(conv: JSONArray): String {
        val row = JSONArray()
            .put("wrb.fr")
            .put("ujx1Bf")
            .put(conv.toString())
            .put(JSONObject.NULL)
            .put(JSONObject.NULL)
            .put(JSONObject.NULL)
            .put("generic")
        val frame = JSONArray().put(row)
        // The real response starts with an anti XSSI prefix line and a length line
        return ")]}'\n\n123\n" + frame.toString() + "\n"
    }

    /** Build a conversation with the given title and turns */
    private fun conv(title: String, vararg turns: JSONArray): JSONArray {
        val list = JSONArray()
        turns.forEach { list.put(it) }
        val data = JSONArray()
            .put(JSONObject.NULL)
            .put(list)
            .put(JSONArray().put(JSONObject.NULL).put(title))
        return JSONArray().put(data)
    }

    /** Title sits at data[2][1] */
    @Test
    fun titleIsRead() {
        val body = envelope(conv("测试会话", turn("你好", "你好呀")))
        val (title, _) = GeminiImport.parse(body)
        assertEquals("测试会话", title)
    }

    /** Both sides of a turn map to the right role and text */
    @Test
    fun turnMapsToTwoLines() {
        val body = envelope(conv("标题", turn("问题", "回答")))
        val (_, lines) = GeminiImport.parse(body)
        assertEquals(2, lines.size)
        assertTrue(lines[0].user)
        assertEquals("问题", lines[0].text)
        assertTrue(!lines[1].user)
        assertEquals("回答", lines[1].text)
    }

    /** "Untitled" is the placeholder title and must not become the session name */
    @Test
    fun untitledBecomesBlank() {
        val body = envelope(conv("Untitled", turn("问题", "回答")))
        val (title, _) = GeminiImport.parse(body)
        assertEquals("", title)
    }

    /** A turn with only a user side still yields the user line */
    @Test
    fun turnWithoutModelTextKeepsUserLine() {
        val body = envelope(conv("标题", turn("只有问题", null)))
        val (_, lines) = GeminiImport.parse(body)
        assertEquals(1, lines.size)
        assertTrue(lines[0].user)
    }

    /** A turn with only a model side yields the model line */
    @Test
    fun turnWithoutUserTextKeepsModelLine() {
        val body = envelope(conv("标题", turn(null, "只有回答")))
        val (_, lines) = GeminiImport.parse(body)
        assertEquals(1, lines.size)
        assertTrue(!lines[0].user)
    }

    /** An empty conversation is valid, just empty */
    @Test
    fun emptyConversationYieldsNoLines() {
        val body = envelope(conv("空的"))
        val (title, lines) = GeminiImport.parse(body)
        assertEquals("空的", title)
        assertTrue(lines.isEmpty())
    }

    /** Model text arriving as a chunk list is joined instead of dropped */
    @Test
    fun chunkedModelTextIsJoined() {
        val t = JSONArray()
        t.put(JSONObject.NULL)
        t.put(JSONObject.NULL)
        t.put(JSONArray().put(JSONArray().put("问题")))
        val chunks = JSONArray().put(JSONObject.NULL).put(JSONArray().put("前半").put("后半"))
        t.put(JSONArray().put(JSONArray().put(chunks)))
        val body = envelope(conv("标题", t))
        val (_, lines) = GeminiImport.parse(body)
        assertEquals("前半后半", lines[1].text)
    }

    /** A body with no frame at all reports nothing instead of throwing */
    @Test
    fun brokenBodyYieldsEmpty() {
        val (title, lines) = GeminiImport.parse("<html>not a batch response</html>")
        assertEquals("", title)
        assertTrue(lines.isEmpty())
    }

    /** A blank body reports nothing instead of throwing */
    @Test
    fun blankBodyYieldsEmpty() {
        val (title, lines) = GeminiImport.parse("")
        assertEquals("", title)
        assertTrue(lines.isEmpty())
    }

    /** The f.req body carries the rpc id and an encoded payload string */
    @Test
    fun requestBodyEncodesShareId() {
        val body = GeminiImport.body("abc123def")
        assertTrue(body.startsWith("f.req="))
        assertTrue(body.contains("ujx1Bf"))
        assertTrue(body.contains("abc123def"))
    }
} //gemini share payload mapping