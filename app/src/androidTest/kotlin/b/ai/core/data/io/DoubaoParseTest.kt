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
 * Instrumented tests for the Doubao share payload mapping.
 *
 * The snapshot arrives in two places: server rendered inside a `data-fn-args` attribute, or as
 * JSON from the share endpoint when the page is a lazy shell. Both paths share the same snapshot
 * reader, so the block vocabulary and the display order are pinned once against each carrier.
 */

package b.ai.core.data.io

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.core.data.io.import.cn.DoubaoImport

class DoubaoParseTest {

    /** One text block as the page stores it: a JSON string of content blocks */
    private fun textBlock(text: String): String =
        JSONArray().put(JSONObject().put("block_type", 10000).put("content", JSONObject().put("text", text)))
            .toString()

    /** One image block carrying a single creation url */
    private fun imageBlock(url: String): String {
        val img = JSONObject().put("creations", JSONArray().put(
            JSONObject().put("image", JSONObject().put("image_ori", JSONObject().put("url", url)))
        ))
        return JSONArray().put(JSONObject().put("block_type", 2074).put("content", img.toString())).toString()
    }

    /** Build a snapshot object with the given title and raw message entries */
    private fun snapshot(title: String, vararg messages: JSONObject): JSONObject {
        val list = JSONArray()
        messages.forEach { list.put(it) }
        return JSONObject()
            .put("share_info", JSONObject().put("share_name", title))
            .put("message_snapshot", JSONObject().put("message_list", list))
    }

    /** One message entry, `user` maps to user_type 1 */
    private fun msg(index: Int, user: Boolean, content: String): JSONObject =
        JSONObject().put("index", index).put("user_type", if (user) 1 else 2).put("content", content)

    /** Wrap a snapshot in a page shaped attribute, quote escaped like a real share page */
    private fun page(node: JSONObject, name: String = "mergeLoaderData"): String {
        val args = JSONArray().put(node).toString().replace("\"", "&" + "quot;")
        return "<html><body><div data-fn-name=\"$name\" data-fn-args=\"$args\"></div></body></html>"
    }

    /** Title, user and assistant text are read out of the server rendered page */
    @Test
    fun pageIsParsed() {
        val snap = snapshot(
            "豆包分享",
            msg(0, true, textBlock("问题")),
            msg(1, false, textBlock("回答"))
        )
        val (title, lines) = DoubaoImport.parsePage(page(snap))
        assertEquals("豆包分享", title)
        assertEquals(2, lines.size)
        assertTrue(lines[0].user)
        assertEquals("问题", lines[0].text)
        assertTrue(!lines[1].user)
        assertEquals("回答", lines[1].text)
    }

    /** Messages arrive out of order; index is the display position */
    @Test
    fun messagesAreSortedByIndex() {
        val snap = snapshot(
            "顺序",
            msg(1, false, textBlock("第二句")),
            msg(0, true, textBlock("第一句"))
        )
        val (_, lines) = DoubaoImport.parsePage(page(snap))
        assertEquals(listOf("第一句", "第二句"), lines.map { it.text })
    }

    /** The image block carries the original image url, never downloaded here */
    @Test
    fun imageBlockYieldsUrl() {
        val snap = snapshot("图", msg(0, false, imageBlock("https://img.example/a.png")))
        val (_, lines) = DoubaoImport.parsePage(page(snap))
        assertEquals(listOf("https://img.example/a.png"), lines[0].images)
        assertEquals("", lines[0].text)
    }

    /** A message with neither text nor image is not worth a bubble */
    @Test
    fun emptyMessageIsDropped() {
        val snap = snapshot("空", msg(0, false, "[]"), msg(1, true, textBlock("还有内容")))
        val (_, lines) = DoubaoImport.parsePage(page(snap))
        assertEquals(1, lines.size)
        assertTrue(lines[0].user)
    }

    /** The snapshot may also be served from the JSON endpoint */
    @Test
    fun apiResponseIsParsed() {
        val snap = snapshot("接口", msg(0, true, textBlock("问")), msg(1, false, textBlock("答")))
        val body = JSONObject().put("code", 0).put("data", JSONObject().put("message_snapshot", snap.optJSONObject("message_snapshot")).put("share_info", snap.optJSONObject("share_info"))).toString()
        val (title, lines) = DoubaoImport.parseApi(body)
        assertEquals("接口", title)
        assertEquals(2, lines.size)
    }

    /** A non zero business code means the link is dead */
    @Test
    fun apiErrorCodeYieldsEmpty() {
        val (title, lines) = DoubaoImport.parseApi("""{"code":40001,"data":{}}""")
        assertEquals("", title)
        assertTrue(lines.isEmpty())
    }

    /** A page with no snapshot at all yields nothing instead of throwing */
    @Test
    fun brokenPageYieldsEmpty() {
        val (title, lines) = DoubaoImport.parsePage("<html><body>空壳</body></html>")
        assertEquals("", title)
        assertTrue(lines.isEmpty())
    }

    /** A lazy shell is detected from its loader flag */
    @Test
    fun lazyPageIsDetected() {
        assertTrue(DoubaoImport.isLazyPage("<script>window.needLazyLoadThreadMsg=1</script>"))
        assertTrue(!DoubaoImport.isLazyPage("<html><body>完整页面</body></html>"))
    }

    /** Tokens with an x prefix go to the im endpoint, others to the alice endpoint */
    @Test
    fun endpointChoiceByPrefix() {
        assertTrue(DoubaoImport.api("x123abcdef")!!.first.contains("/im/message/share/get"))
        assertTrue(DoubaoImport.api("abcdef123")!!.first.contains("/alice/message/share/get"))
        assertNull(DoubaoImport.api("c123abcdef"))
        assertNull(DoubaoImport.api("d123abcdef"))
    }

    /** The page url is built from the token so a failed link can be reported */
    @Test
    fun pageUrlCarriesToken() {
        assertEquals("https://www.doubao.com/thread/abcdef123", DoubaoImport.pageUrl("abcdef123"))
    }
} //doubao share payload mapping