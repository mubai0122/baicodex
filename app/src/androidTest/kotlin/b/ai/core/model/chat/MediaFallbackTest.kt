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
 * Instrumented tests for the three-tier attachment fallback on the user message body.
 *
 * Tier one: a vision model receives the image parts. Tier two: a model without vision gets the
 * multimodal description in place of the pictures. Tier three: with no description at all the
 * model is told explicitly that it cannot see the attachments.
 */

package b.ai.core.model.chat

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MediaFallbackTest {

    private fun userMsg(images: List<String> = emptyList(), files: List<String> = emptyList()) =
        ChatMsg(id = 1L, role = "user", content = "看看这个", images = images, files = files)

    @Test
    fun aVisionModelGetsTheImagePartsArray() {
        val o = userMsg(images = listOf("/tmp/does-not-exist.jpg")).toApiJson(vision = true)
        val content = o.opt("content")
        assertTrue(content is JSONArray)
        val arr = content as JSONArray
        // The missing file is dropped, the text part is still there
        assertEquals(1, arr.length())
        assertEquals("text", arr.getJSONObject(0).optString("type"))
    }

    @Test
    fun aNonVisionModelGetsTheMultimodalDescription() {
        val o = userMsg(images = listOf("/tmp/a.jpg")).toApiJson(desc = "一张猫在窗台上", vision = false)
        val body = o.optString("content")
        assertTrue(body.contains("一张猫在窗台上"))
        assertTrue(body.contains("看看这个"))
        assertTrue(body.contains("当前模型不支持图片输入"))
    }

    @Test
    fun aNonVisionModelWithNoDescriptionIsToldItCannotSee() {
        val o = userMsg(images = listOf("/tmp/a.jpg")).toApiJson(desc = null, vision = false)
        val body = o.optString("content")
        assertTrue(body.contains("看不到图片内容"))
    }

    @Test
    fun aBlankUserTextStillCarriesTheDescription() {
        val m = ChatMsg(id = 2L, role = "user", content = "  ", images = listOf("/tmp/a.jpg"))
        val body = m.toApiJson(desc = "画面是一只猫", vision = false).optString("content")
        assertEquals("（当前模型不支持图片输入，以下是多模态模型对 1 张图片的描述）\n画面是一只猫", body)
    }
}