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
 * Instrumented tests for the ChatGPT share payload mapping.
 *
 * Two payload shapes shipped over time: a flat `linear_conversation` list and the older
 * `mapping` node tree that has to be walked backwards from `current_node`. Both must end up as
 * the same reading order, with hidden and non prose turns dropped.
 */

package b.ai.core.data.io

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.core.data.io.import.ChatGptImport

class ChatGptParseTest {

    /** Flat shape: one user turn followed by an assistant turn with a thinking trace */
    private val flat = """
        {
          "title": "关于索引优化",
          "linear_conversation": [
            { "message": { "author": { "role": "user" }, "content": { "content_type": "text", "parts": ["B+ 树和 LSM 树怎么选"] } } },
            { "message": { "author": { "role": "assistant" }, "content": { "content_type": "text", "parts": ["先看写放大"] } } },
            { "message": { "author": { "role": "assistant" }, "content": { "content_type": "thoughts", "parts": ["先想清楚读写比"] } } }
          ]
        }
    """.trimIndent()

    /** Tree shape: keys are shuffled, only the parent chain from current_node is the transcript */
    private val tree = """
        {
          "title": "树形对话",
          "current_node": "n3",
          "mapping": {
            "n3": { "parent": "n2", "children": [], "message": { "author": { "role": "assistant" }, "content": { "content_type": "text", "parts": ["第二句"] } } },
            "n1": { "parent": "root", "children": ["n2"], "message": { "author": { "role": "user" }, "content": { "content_type": "text", "parts": ["第一句"] } } },
            "n2": { "parent": "n1", "children": ["n3"], "message": { "author": { "role": "assistant" }, "content": { "content_type": "text", "parts": ["答一"] } } }
          }
        }
    """.trimIndent()

    /** The title is carried over as the session title */
    @Test
    fun titleIsRead() {
        val (title, _) = ChatGptImport.parse(flat)
        assertEquals("关于索引优化", title)
    }

    /** The flat list keeps its arrival order and maps roles correctly */
    @Test
    fun flatListKeepsOrder() {
        val (_, lines) = ChatGptImport.parse(flat)
        assertEquals(3, lines.size)
        assertTrue(lines[0].user)
        assertTrue(!lines[1].user)
    }

    /** A thinking turn is stored as reasoning with an empty body */
    @Test
    fun thoughtsBecomeReasoning() {
        val (_, lines) = ChatGptImport.parse(flat)
        assertEquals("先想清楚读写比", lines[2].think)
        assertEquals("", lines[2].text)
    }

    /** The node tree is reordered by following parent pointers */
    @Test
    fun treeIsWalkedFromCurrentNode() {
        val (title, lines) = ChatGptImport.parse(tree)
        assertEquals("树形对话", title)
        assertEquals(listOf("第一句", "答一", "第二句"), lines.map { it.text })
        assertEquals(listOf(true, false, false), lines.map { it.user })
    }

    /** A tree without current_node still resolves a leaf instead of returning nothing */
    @Test
    fun treeWithoutCurrentNodeFallsBackToLeaf() {
        val (_, lines) = ChatGptImport.parse(tree.replace("\"current_node\": \"n3\",", ""))
        assertEquals(listOf("第一句", "答一", "第二句"), lines.map { it.text })
    }

    /** Hidden turns are part of the payload but not part of the share page */
    @Test
    fun hiddenTurnIsDropped() {
        val json = """{"linear_conversation":[{"message":{"author":{"role":"assistant"},"metadata":{"is_visually_hidden_from_conversation":true},"content":{"content_type":"text","parts":["隐藏"]}}}]}"""
        val (_, lines) = ChatGptImport.parse(json)
        assertTrue(lines.isEmpty())
    }

    /** System turns are plumbing, never a bubble */
    @Test
    fun systemTurnIsDropped() {
        val json = """{"linear_conversation":[{"message":{"author":{"role":"system"},"content":{"content_type":"text","parts":["你是助手"]}}},{"message":{"author":{"role":"user"},"content":{"content_type":"text","parts":["你好"]}}}]}"""
        val (_, lines) = ChatGptImport.parse(json)
        assertEquals(1, lines.size)
        assertTrue(lines[0].user)
    }

    /** Tool plumbing content types are not shown on the share page */
    @Test
    fun systemErrorContentIsDropped() {
        val json = """{"linear_conversation":[{"message":{"author":{"role":"assistant"},"content":{"content_type":"system_error","parts":["出错了"]}}}]}"""
        val (_, lines) = ChatGptImport.parse(json)
        assertTrue(lines.isEmpty())
    }

    /** A message without parts falls back to content.text */
    @Test
    fun missingPartsFallsBackToText() {
        val json = """{"linear_conversation":[{"message":{"author":{"role":"user"},"content":{"content_type":"text","text":"直接给文本"}}}]}"""
        val (_, lines) = ChatGptImport.parse(json)
        assertEquals("直接给文本", lines[0].text)
    }

    /** A payload that is not JSON reports nothing instead of throwing */
    @Test
    fun brokenJsonYieldsEmpty() {
        val (title, lines) = ChatGptImport.parse("<html>not json</html>")
        assertEquals("", title)
        assertTrue(lines.isEmpty())
    }

    /** An empty conversation is valid, just empty */
    @Test
    fun emptyConversationYieldsNoLines() {
        val (title, lines) = ChatGptImport.parse("""{"title":"空的"}""")
        assertEquals("空的", title)
        assertTrue(lines.isEmpty())
    }
} //chatgpt share payload mapping