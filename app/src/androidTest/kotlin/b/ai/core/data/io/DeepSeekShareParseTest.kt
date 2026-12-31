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
 * Instrumented tests for the DeepSeek share link payload mapping.
 *
 * The share endpoint returns the same message fragments as the export archive, one layer less
 * deep. Two business codes guard it, and a non zero one has to become a readable error rather
 * than an empty session, which is the main thing pinned here.
 */

package b.ai.core.data.io

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.core.data.io.import.cn.DeepSeekShareImport

class DeepSeekShareParseTest {

    /** A healthy payload with one user turn and one assistant turn carrying reasoning */
    private val ok = """
        {
          "code": 0,
          "data": {
            "biz_code": 0,
            "biz_data": {
              "title": "分享标题",
              "messages": [
                { "role": "USER", "fragments": [{ "type": "REQUEST", "content": "问题" }] },
                {
                  "role": "ASSISTANT",
                  "fragments": [
                    { "type": "THINK", "content": "先想一想" },
                    { "type": "RESPONSE", "content": "回答" }
                  ]
                }
              ]
            }
          }
        }
    """.trimIndent()

    /** The title travels with the payload */
    @Test
    fun titleIsRead() {
        val (title, _, err) = DeepSeekShareImport.parse(ok)
        assertEquals("分享标题", title)
        assertNull(err)
    }

    /** Role is compared case insensitively and both sides map correctly */
    @Test
    fun rolesAndTextsAreMapped() {
        val (_, lines, _) = DeepSeekShareImport.parse(ok)
        assertEquals(2, lines.size)
        assertTrue(lines[0].user)
        assertEquals("问题", lines[0].text)
        assertTrue(!lines[1].user)
        assertEquals("回答", lines[1].text)
    }

    /** The THINK fragment becomes the reasoning field */
    @Test
    fun thinkFragmentBecomesReasoning() {
        val (_, lines, _) = DeepSeekShareImport.parse(ok)
        assertEquals("先想一想", lines[1].think)
    }

    /** A user attachment becomes a file url unless it is flagged as an image */
    @Test
    fun fileFragmentsSplitByImageFlag() {
        val json = """{"code":0,"data":{"biz_code":0,"biz_data":{"title":"附件","messages":[{"role":"USER","fragments":[{"type":"FILE","files":[{"url":"https://a/b.png","is_image":true},{"url":"https://a/c.pdf"}]}]}]}}}"""
        val (_, lines, _) = DeepSeekShareImport.parse(json)
        assertEquals(listOf("https://a/b.png"), lines[0].images)
        assertEquals(listOf("https://a/c.pdf"), lines[0].files)
    }

    /** An unknown fragment type is dropped rather than breaking the turn */
    @Test
    fun unknownFragmentIsIgnored() {
        val json = """{"code":0,"data":{"biz_code":0,"biz_data":{"title":"未知","messages":[{"role":"USER","fragments":[{"type":"SEARCH","content":"忽略"},{"type":"REQUEST","content":"保留"}]}]}}}"""
        val (_, lines, _) = DeepSeekShareImport.parse(json)
        assertEquals(1, lines.size)
        assertEquals("保留", lines[0].text)
    }

    /** A non zero top level code is reported as an error, not as an empty session */
    @Test
    fun topLevelErrorIsReported() {
        val (_, lines, err) = DeepSeekShareImport.parse("""{"code":40001,"msg":"分享已失效"}""")
        assertEquals("分享已失效", err)
        assertTrue(lines.isEmpty())
    }

    /** A non zero biz_code means the link is dead as well */
    @Test
    fun bizErrorIsReported() {
        val (_, lines, err) = DeepSeekShareImport.parse("""{"code":0,"data":{"biz_code":1,"biz_msg":"链接已过期"}}""")
        assertEquals("链接已过期", err)
        assertTrue(lines.isEmpty())
    }

    /** A payload that is not JSON reports a readable error instead of throwing */
    @Test
    fun brokenJsonReportsError() {
        val (_, lines, err) = DeepSeekShareImport.parse("<html>not json</html>")
        assertEquals("分享内容不是有效的 JSON", err)
        assertTrue(lines.isEmpty())
    }

    /** An empty message list is valid, just empty */
    @Test
    fun emptyMessagesYieldNoLines() {
        val (title, lines, err) = DeepSeekShareImport.parse("""{"code":0,"data":{"biz_code":0,"biz_data":{"title":"空","messages":[]}}}""")
        assertEquals("空", title)
        assertTrue(lines.isEmpty())
        assertNull(err)
    }
} //deepseek share payload mapping