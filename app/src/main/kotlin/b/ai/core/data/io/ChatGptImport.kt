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
 * Imports a shared ChatGPT conversation from its public link.
 *
 * ChatGPT serves the shared chat as JSON from `backend-api/share/{id}` and has shipped two
 * shapes over time: a flat `linear_conversation` array and the older node tree under `mapping`
 * with a `current_node` pointer. The tree cannot be walked in key order, the branches are
 * interleaved, so it is walked backwards from the current node and reversed.
 */
object ChatGptImport {
    /** Endpoint that publishes a shared conversation as JSON */
    private const val API = "https://chatgpt.com/backend-api/share/"

    /** Path words that are never the share id */
    private val FILLER = setOf("share", "e", "c", "chat")

    /**
     * Pull the share id out of a link.
     *
     * Accepted shapes: `chatgpt.com/share/<id>` and `chat.openai.com/share/<id>`, with or without
     * the scheme, a trailing slash, a query or a fragment. A bare id is passed through so a user
     * who copied only the id can still import.
     */
    fun shareId(link: String): String {
        val raw = link.trim()
        if (raw.isEmpty()) return ""
        if (!raw.contains('/')) return if (isIdLike(raw)) raw else ""
        var rest = raw.substringAfter("://", raw)
        rest = rest.substringBefore('?').substringBefore('#')
        val parts = rest.split('/').filter { it.isNotBlank() }
        if (parts.size < 2) return ""
        val host = parts.first().lowercase()
        if (!host.contains("chatgpt.com") && !host.contains("openai.com")) return ""
        for (i in parts.lastIndex downTo 1) {
            val seg = parts[i]
            if (seg.lowercase() in FILLER) continue
            if (seg.contains('.')) return ""
            if (!isIdLike(seg)) return ""
            return seg
        }
        return ""
    } //share id
    /** A share id is a uuid or a short token, never punctuation or a route word */
    private fun isIdLike(s: String): Boolean =
        s.length in 6..64 && s.all { it.isLetterOrDigit() || it == '-' || it == '_' }

    /** GET the share payload for one id */
    fun fetch(id: String, timeoutMs: Int = 20000): Pair<String, String?> {
        if (id.isBlank()) return "" to "链接里没有分享 ID"
        return ShareNet.get(API + id, timeoutMs = timeoutMs)
    } //fetch payload


    /**
     * Map a share payload into messages.
     *
     * Both shapes are handled: the flat `linear_conversation` list first, then the node tree.
     * System turns, hidden turns and tool plumbing are dropped: they are not part of what the
     * user saw on the share page. `thoughts` content is carried as reasoning.
     */
    fun parse(json: String): Pair<String, List<ShareLine>> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return "" to emptyList()
        val title = root.optString("title").trim()
        val nodes = linearNodes(root) ?: treeNodes(root)
        val out = ArrayList<ShareLine>(nodes.size)
        nodes.forEach { node ->
            val msg = node.optJSONObject("message") ?: node
            val role = msg.optJSONObject("author")?.optString("role").orEmpty().lowercase()
            val meta = msg.optJSONObject("metadata")
            if (meta?.optBoolean("is_visually_hidden_from_conversation") == true) return@forEach
            if (role != "user" && role != "assistant") return@forEach
            val content = msg.optJSONObject("content")
            val type = content?.optString("content_type").orEmpty().lowercase()
            if (type == "system_error" || type == "tether_browsing_display") return@forEach
            val text = partsText(content)
            val think = if (type == "thoughts" || type == "reasoning_recap") text else ""
            val body = if (think.isNotEmpty()) "" else text.trim()
            if (body.isEmpty() && think.isEmpty()) return@forEach
            out.add(ShareLine(user = role == "user", text = body, think = think.trim()))
        }
        return title to out
    } //parse payload

    /** Flatten `linear_conversation[]` into message nodes */
    private fun linearNodes(root: JSONObject): List<JSONObject>? {
        val arr = root.optJSONArray("linear_conversation") ?: return null
        val out = ArrayList<JSONObject>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(o)
        }
        return out
    } //flat shape

    /**
     * Walk the node tree backwards from `current_node` and return the chain in reading order.
     *
     * The mapping is keyed by node id and children branch, so iterating the keys gives a
     * shuffled transcript. Following `parent` from the active leaf is the only order that
     * matches what the share page shows.
     */
    private fun treeNodes(root: JSONObject): List<JSONObject> {
        val map = root.optJSONObject("mapping") ?: return emptyList()
        var id = root.optString("current_node")
        if (id.isBlank() || map.optJSONObject(id) == null) {
            // Fall back to the first leaf so a payload without current_node still parses
            id = map.keys().asSequence().firstOrNull { key ->
                val n = map.optJSONObject(key) ?: return@firstOrNull false
                n.optJSONArray("children")?.length() == 0
            }.orEmpty()
            if (id.isBlank()) return emptyList()
        }
        val chain = ArrayList<JSONObject>()
        val seen = HashSet<String>()
        var guard = 0
        while (id.isNotBlank() && guard++ < 10000) {
            if (!seen.add(id)) break
            val n = map.optJSONObject(id) ?: break
            chain.add(n)
            id = n.optString("parent").takeIf { it.isNotBlank() && it != "root" }.orEmpty()
        }
        chain.reverse()
        return chain
    } //node tree

    /** Concatenate the text parts of a content block, ignoring non text parts */
    private fun partsText(content: JSONObject?): String {
        if (content == null) return ""
        val parts: JSONArray = content.optJSONArray("parts") ?: return content.optString("text")
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            val p = parts.opt(i)
            val s = when (p) {
                is String -> p
                is JSONObject -> p.optString("text")
                else -> ""
            }
            if (s.isBlank()) continue
            if (sb.isNotEmpty()) sb.append("\n\n")
            sb.append(s)
        }
        return sb.toString()
    } //parts text
} //chatgpt share import