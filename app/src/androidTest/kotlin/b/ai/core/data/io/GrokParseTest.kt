/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-18
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the Grok share payload mapping.
 *
 * The endpoint is undocumented, so the payload shape is the only contract there is. A field that
 * silently maps wrong produces a plausible but wrong conversation, which is worse than a loud
 * failure, so role mapping, empty turn skipping and title fallback are all pinned.
 */

package b.ai.core.data.io

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.core.data.io.import.GrokImport

class GrokParseTest {

    /** Two turns, one with a thinking trace and one with a generated image */
    private val payload = """
        {
          "conversation": { "title": "关于向量数据库" },
          "responses": [
            { "sender": "human", "message": "帮我比较一下三种向量库" },
            {
              "sender": "assistant",
              "message": "先说结论。",
              "thinkingTrace": "先想清楚比较维度",
              "generatedImageUrls": ["https://img.example/a.png"]
            }
          ]
        }
    """.trimIndent()

    /** The conversation title is carried over as the session title */
    @Test
    fun titleIsRead() {
        val (title, _) = GrokImport.parse(payload)
        assertEquals("关于向量数据库", title)
    }

    /** Both senders map to the right role, in arrival order */
    @Test
    fun sendersMapToRoles() {
        val (_, lines) = GrokImport.parse(payload)
        assertEquals(2, lines.size)
        assertTrue(lines[0].user)
        assertTrue(!lines[1].user)
        assertEquals("帮我比较一下三种向量库", lines[0].text)
    }

    /** The thinking trace becomes the reasoning shown in the think block */
    @Test
    fun thinkingTraceIsCarried() {
        val (_, lines) = GrokImport.parse(payload)
        assertEquals("先想清楚比较维度", lines[1].think)
        assertEquals("", lines[0].think)
    }

    /** Generated images are recorded as urls, never downloaded */
    @Test
    fun generatedImagesAreKeptAsUrls() {
        val (_, lines) = GrokImport.parse(payload)
        assertEquals(listOf("https://img.example/a.png"), lines[1].images)
        assertTrue(lines[0].images.isEmpty())
    }

    /** A payload that is not JSON at all reports nothing instead of throwing */
    @Test
    fun brokenJsonYieldsEmpty() {
        val (title, lines) = GrokImport.parse("<html>not json</html>")
        assertEquals("", title)
        assertTrue(lines.isEmpty())
    }

    /** A conversation with no responses is still a valid payload, just an empty one */
    @Test
    fun emptyResponsesYieldNoLines() {
        val (title, lines) = GrokImport.parse("""{"conversation":{"title":"空的"},"responses":[]}""")
        assertEquals("空的", title)
        assertTrue(lines.isEmpty())
    }

    /** A missing conversation object must not lose the messages */
    @Test
    fun missingConversationKeepsMessages() {
        val (title, lines) = GrokImport.parse("""{"responses":[{"sender":"human","message":"你好"}]}""")
        assertEquals("", title)
        assertEquals(1, lines.size)
    }

    /** A turn with no prose, no reasoning and no images is not worth a bubble */
    @Test
    fun emptyTurnIsSkipped() {
        val (_, lines) = GrokImport.parse(
            """{"responses":[{"sender":"assistant","message":"","thinkingTrace":""},{"sender":"human","message":"继续"}]}"""
        )
        assertEquals(1, lines.size)
        assertTrue(lines[0].user)
    }

    /** Body whitespace is trimmed, a leading newline must not become an empty bubble line */
    @Test
    fun bodyIsTrimmed() {
        val (_, lines) = GrokImport.parse("""{"responses":[{"sender":"human","message":"\n  你好  \n"}]}""")
        assertEquals("你好", lines[0].text)
    }

    /** An unknown sender is treated as the assistant side, never as the user */
    @Test
    fun unknownSenderIsNotUser() {
        val (_, lines) = GrokImport.parse("""{"responses":[{"sender":"system","message":"注入"}]}""")
        assertEquals(1, lines.size)
        assertTrue(!lines[0].user)
    }

    /** Sender comparison ignores case, the API is not consistent about it */
    @Test
    fun senderCaseIsIgnored() {
        val (_, lines) = GrokImport.parse("""{"responses":[{"sender":"HUMAN","message":"你好"}]}""")
        assertTrue(lines[0].user)
    }

    /** Blank entries in the image array are dropped instead of becoming empty paths */
    @Test
    fun blankImageUrlsAreDropped() {
        val (_, lines) = GrokImport.parse(
            """{"responses":[{"sender":"assistant","message":"图","generatedImageUrls":["","https://a/b.png"]}]}"""
        )
        assertEquals(listOf("https://a/b.png"), lines[0].images)
    }

    /** A turns array that is missing entirely is the same as an empty one */
    @Test
    fun missingResponsesKeyYieldsNoLines() {
        val (_, lines) = GrokImport.parse("""{"conversation":{"title":"只有标题"}}""")
        assertTrue(lines.isEmpty())
    }
} //share payload mapping