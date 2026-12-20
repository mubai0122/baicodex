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

package b.ai.core.data.io

import org.json.JSONArray
import org.json.JSONObject

/**
 * Imports a shared DeepSeek conversation straight from the web share link.
 *
 * This is the same payload the export archive carries, minus the zip: one GET returns
 * `data.biz_data.messages` whose fragments use the exact REQUEST / RESPONSE / THINK / FILE
 * vocabulary already handled by [DeepSeekImport]. Share links therefore import with the same
 * shape and the same session suffix as the archive path.
 */
object DeepSeekShareImport {
    /** Endpoint that publishes a shared conversation as JSON */
    private const val API = "https://chat.deepseek.com/api/v0/share/content?share_id="

    /**
     * Pull the share id out of a link.
     *
     * Three shapes exist: `chat.deepseek.com/share/<id>`, `chat.deepseek.com/share?id=<id>` and
     * `?share_id=<id>`. A bare token is accepted so the id can be pasted on its own.
     */
    fun shareId(link: String): String {
        val raw = link.trim()
        if (raw.isEmpty()) return ""
        if (!raw.contains('/')) {
            val t = raw.substringBefore('?').substringBefore('&').substringBefore('#')
            return if (isIdLike(t)) t else ""
        }
        val head = raw.substringBefore('?').substringBefore('#')
        val rest = head.substringAfter("://", head)
        val parts = rest.split('/').filter { it.isNotBlank() }
        if (parts.size >= 2 && parts.first().lowercase().contains("deepseek.com")) {
            for (i in parts.lastIndex downTo 1) {
                val seg = parts[i]
                if (seg.lowercase() in setOf("share", "chat", "a", "s")) continue
                if (seg.contains('.')) return ""
                if (isIdLike(seg)) return seg
            }
        }
        // Fall back to the query form: ?share_id=<id> or ?id=<id>
        val q = raw.substringAfter('?', "")
        if (q.isNotEmpty()) {
            q.split('&').forEach { kv ->
                val k = kv.substringBefore('=')
                val v = kv.substringAfter('=', "")
                if ((k == "share_id" || k == "id") && isIdLike(v)) return v
            }
        }
        return ""
    } //share id

    /** A share id is a short token, never punctuation or a route word */
    private fun isIdLike(s: String): Boolean =
        s.length in 6..64 && s.all { it.isLetterOrDigit() || it == '-' || it == '_' }

    /**
     * Map a share payload into messages.
     *
     * Two numeric echoes guard the body: `code` at the top level and `biz_code` inside `data`.
     * Either non zero means the link is dead and the caller should say so rather than import an
     * empty session. Fragments other than the four known types are dropped, matching the
     * archive importer.
     */
    fun parse(json: String): Triple<String, List<ShareLine>, String?> {
        val root = runCatching { JSONObject(json) }.getOrNull()
            ?: return Triple("", emptyList(), "分享内容不是有效的 JSON")
        if (root.optInt("code", 0) != 0) {
            val msg = root.optString("msg").ifBlank { "分享已失效" }
            return Triple("", emptyList(), msg)
        }
        val data = root.optJSONObject("data") ?: return Triple("", emptyList(), "分享内容里没有数据")
        if (data.optInt("biz_code", 0) != 0) {
            val msg = data.optString("biz_msg").ifBlank { "分享已失效" }
            return Triple("", emptyList(), msg)
        }
        val biz = data.optJSONObject("biz_data") ?: return Triple("", emptyList(), "分享内容里没有会话")
        val title = biz.optString("title").trim()
        val arr = biz.optJSONArray("messages") ?: return Triple(title, emptyList(), null)
        val out = ArrayList<ShareLine>(arr.length())
        for (i in 0 until arr.length()) {
            val m = arr.optJSONObject(i) ?: continue
            val user = m.optString("role").equals("USER", true)
            val frs = m.optJSONArray("fragments") ?: JSONArray()
            val body = StringBuilder()
            val think = StringBuilder()
            val imgs = ArrayList<String>()
            val files = ArrayList<String>()
            for (k in 0 until frs.length()) {
                val fr = frs.optJSONObject(k) ?: continue
                when (fr.optString("type")) {
                    "REQUEST" -> if (user) join(body, fr.optString("content"))
                    "RESPONSE" -> if (!user) join(body, fr.optString("content"))
                    "THINK" -> join(think, fr.optString("content"))
                    "FILE" -> {
                        val fa = fr.optJSONArray("files") ?: continue
                        for (t in 0 until fa.length()) {
                            val fo = fa.optJSONObject(t) ?: continue
                            // Attachments arrive as urls here; the archive path copies them
                            val url = fo.optString("url").ifBlank { fo.optString("download_url") }
                            if (url.isBlank()) continue
                            if (fo.optBoolean("is_image")) imgs.add(url) else files.add(url)
                        }
                    }
                    else -> Unit
                }
            }
            val text = body.toString().trim()
            val reason = think.toString().trim()
            if (user) {
                if (text.isEmpty() && imgs.isEmpty() && files.isEmpty()) continue
                out.add(ShareLine(user = true, text = text, images = imgs, files = files))
            } else {
                if (text.isEmpty() && reason.isEmpty()) continue
                out.add(ShareLine(user = false, text = text, think = reason))
            }
        }
        return Triple(title, out, null)
    } //parse payload
    /** Append a fragment with a blank line between two paragraphs */
    private fun join(sb: StringBuilder, s: String) {
        if (s.isBlank()) return
        if (sb.isNotEmpty()) sb.append("\n\n")
        sb.append(s.trim())
    } //join fragment

    /** GET the share payload for one id */
    fun fetch(id: String, timeoutMs: Int = 20000): Pair<String, String?> {
        if (id.isBlank()) return "" to "链接里没有分享 ID"
        return ShareNet.get(API + id, timeoutMs = timeoutMs)
    } //fetch payload
} //deepseek share import