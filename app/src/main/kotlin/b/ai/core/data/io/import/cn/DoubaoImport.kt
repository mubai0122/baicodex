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

package b.ai.core.data.io.import.cn

import org.json.JSONArray
import org.json.JSONObject
import b.ai.core.data.io.store.ShareLine

object DoubaoImport {
    private const val FN = "data-fn-name=\""
    private const val HOST = "https://www.doubao.com/thread/"
    private const val API_A = "https://www.doubao.com/alice/message/share/get"
    private const val API_X = "https://www.doubao.com/im/message/share/get"
    private const val BLOCK_TEXT = 10000
    private const val BLOCK_IMAGE = 2074

    fun shareId(link: String): String {
        val raw = link.trim()
        if (raw.isEmpty()) return ""
        if (!raw.contains('/')) return if (isIdLike(raw)) raw else ""
        var rest = raw.substringAfter("://", raw)
        rest = rest.substringBefore('?').substringBefore('#')
        val parts = rest.split('/').filter { it.isNotBlank() }
        if (parts.size < 2) return ""
        val host = parts.first().lowercase()
        if (!host.contains("doubao.com")) return ""
        for (i in parts.lastIndex downTo 1) {
            val seg = parts[i]
            if (seg.lowercase() in setOf("thread", "share", "chat")) continue
            if (seg.contains('.')) return ""
            if (!isIdLike(seg)) return ""
            return seg
        }
        return ""
    }

    private fun isIdLike(s: String): Boolean =
        s.length in 6..64 && s.all { it.isLetterOrDigit() || it == '-' || it == '_' }

    fun pageUrl(id: String): String = HOST + id

    fun api(id: String): Pair<String, String>? {
        if (id.startsWith("c") || id.startsWith("d")) return null
        if (id.startsWith("x")) {
            val body =
                JSONObject()
                    .put("share_id", id)
                    .put("need_bot_info", true)
                    .put("need_lazy_load_big_message", true)
                    .put("need_lazy_load_thread_msg", true)
                    .toString()
            return API_X to body
        }
        return API_A to JSONObject().put("share_id", id).toString()
    }

    fun isLazyPage(html: String): Boolean =
        html.contains("needLazyLoadThreadMsg") || html.contains("need_lazy_load_thread_msg")

    fun parsePage(html: String): Pair<String, List<ShareLine>> {
        if (html.isBlank()) return "" to emptyList()
        val names = listOf("mergeLoaderData", "r")
        names.forEach { name ->
            val args = attrArgs(html, name) ?: return@forEach
            val doc = payloadNode(args) ?: return@forEach
            val r = readSnapshot(doc)
            if (r.second.isNotEmpty()) return r
        }
        val all = allArgs(html)
        all.forEach { args ->
            val doc = payloadNode(args) ?: return@forEach
            val r = readSnapshot(doc)
            if (r.second.isNotEmpty()) return r
        }
        return "" to emptyList()
    }

    fun parseApi(json: String): Pair<String, List<ShareLine>> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return "" to emptyList()
        if (root.optInt("code", 0) != 0) return "" to emptyList()
        val data = root.optJSONObject("data") ?: return "" to emptyList()
        val node = findSnapshot(data, 0) ?: return "" to emptyList()
        return readSnapshot(node)
    }

    private fun attrArgs(html: String, name: String): String? {
        val at = html.indexOf(FN + name + "\"")
        if (at < 0) return null
        val argsAt = html.indexOf("data-fn-args=", at)
        if (argsAt < 0) return null
        val q = html.getOrNull(argsAt + "data-fn-args=".length) ?: return null
        if (q != '"' && q != '\'') return null
        val start = argsAt + "data-fn-args=".length + 1
        val end = html.indexOf(q, start)
        if (end < 0) return null
        return unescape(html.substring(start, end))
    }

    private fun allArgs(html: String): List<String> {
        val out = ArrayList<String>()
        var from = 0
        while (true) {
            val at = html.indexOf("data-fn-args=", from)
            if (at < 0) break
            from = at + 14
            val q = html.getOrNull(from) ?: break
            if (q != '"' && q != '\'') continue
            val start = from + 1
            val end = html.indexOf(q, start)
            if (end < 0) break
            out.add(unescape(html.substring(start, end)))
            from = end + 1
        }
        return out
    }

    private fun unescape(s: String): String =
        s.replace("&" + "quot;", "\"")
            .replace("&#34;", "\"")
            .replace("&#39;", "'")
            .replace("&#x27;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")

    private fun payloadNode(args: String): JSONObject? {
        val v =
            runCatching { JSONArray(args) }.getOrNull()
                ?: runCatching { JSONObject(args) }.getOrNull()
        return v?.let { findSnapshot(it, 0) }
    }

    private fun findSnapshot(v: Any?, depth: Int): JSONObject? {
        if (depth > 12) return null
        if (v is JSONObject) {
            if (
                v.optJSONObject("share_info") != null || v.optJSONObject("message_snapshot") != null
            )
                return v
            val keys = v.keys()
            while (keys.hasNext()) {
                val hit = findSnapshot(v.opt(keys.next()), depth + 1)
                if (hit != null) return hit
            }
            return null
        }
        if (v is JSONArray) {
            for (i in 0 until v.length()) {
                val hit = findSnapshot(v.opt(i), depth + 1)
                if (hit != null) return hit
            }
            return null
        }
        if (v is String && v.length > 2 && (v.startsWith("{") || v.startsWith("["))) {
            val parsed =
                runCatching { JSONArray(v) }.getOrNull()
                    ?: runCatching { JSONObject(v) }.getOrNull()
            return findSnapshot(parsed, depth + 1)
        }
        return null
    }

    private fun readSnapshot(node: JSONObject): Pair<String, List<ShareLine>> {
        val info = node.optJSONObject("share_info")
        val rawTitle = info?.optString("share_name").orEmpty().trim()
        val snap = node.optJSONObject("message_snapshot")
        val list = snap?.optJSONArray("message_list") ?: return rawTitle to emptyList()
        val items = ArrayList<JSONObject>(list.length())
        for (i in 0 until list.length()) list.optJSONObject(i)?.let { items.add(it) }
        items.sortBy { it.optInt("index", Int.MAX_VALUE) }
        val out = ArrayList<ShareLine>(items.size)
        items.forEach { m ->
            val user = m.optInt("user_type", 0) == 1
            val blocks = blocks(m)
            val sb = StringBuilder()
            val imgs = ArrayList<String>()
            blocks.forEach { b ->
                val type = b.optInt("block_type", 0)
                if (type == BLOCK_TEXT) {
                    val t = textOf(b)
                    if (t.isNotBlank()) {
                        if (sb.isNotEmpty()) sb.append("\n\n")
                        sb.append(t.trim())
                    }
                } else if (type == BLOCK_IMAGE) {
                    imgs.addAll(imageUrls(b))
                }
            }
            val text = sb.toString().trim()
            if (text.isEmpty() && imgs.isEmpty()) return@forEach
            out.add(ShareLine(user = user, text = text, images = imgs))
        }
        return rawTitle to out
    }

    private fun blocks(m: JSONObject): List<JSONObject> {
        val out = ArrayList<JSONObject>()
        val cb = m.optJSONArray("content_block")
        if (cb != null) {
            for (i in 0 until cb.length()) cb.optJSONObject(i)?.let { out.add(it) }
            if (out.isNotEmpty()) return out
        }
        val raw = m.opt("content")
        val arr =
            when (raw) {
                is JSONArray -> raw
                is String -> runCatching { JSONArray(raw) }.getOrNull()
                else -> null
            } ?: return out
        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { out.add(it) }
        return out
    }

    private fun textOf(b: JSONObject): String {
        val raw = b.opt("content")
        if (raw is String) {
            if (!raw.startsWith("{")) return raw
            val o = runCatching { JSONObject(raw) }.getOrNull()
            val t = o?.optString("text").orEmpty()
            if (t.isNotEmpty()) return t
        }
        val v2 =
            b.optJSONObject("content_v2")?.optJSONObject("text_block")?.optString("text").orEmpty()
        return v2
    }

    private fun imageUrls(b: JSONObject): List<String> {
        val out = ArrayList<String>()
        val raw = b.opt("content")
        val o =
            when (raw) {
                is String -> runCatching { JSONObject(raw) }.getOrNull()
                is JSONObject -> raw
                else -> null
            } ?: return out
        val arr = o.optJSONArray("creations") ?: return out
        for (i in 0 until arr.length()) {
            val c = arr.optJSONObject(i) ?: continue
            val img = c.optJSONObject("image") ?: continue
            val url =
                img.optJSONObject("image_ori")?.optString("url").orEmpty().ifBlank {
                    img.optJSONObject("image_ori_raw")?.optString("url").orEmpty()
                }
            if (url.isNotBlank()) out.add(url)
        }
        return out
    }
}
