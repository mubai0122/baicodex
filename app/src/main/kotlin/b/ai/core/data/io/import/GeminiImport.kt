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

package b.ai.core.data.io.import

import java.net.URLEncoder
import org.json.JSONArray
import org.json.JSONObject
import b.ai.core.data.io.backup.ShareNet
import b.ai.core.data.io.store.ShareLine

object GeminiImport {
    private const val RPC = "ujx1Bf"

    private const val API =
        "https://gemini.google.com/_/BardChatUi/data/batchexecute?rpcids=$RPC&rt=c"

    fun shareId(link: String): String {
        val raw = link.trim()
        if (raw.isEmpty()) return ""
        if (!raw.contains('/')) return if (isIdLike(raw)) raw else ""
        var rest = raw.substringAfter("://", raw)
        rest = rest.substringBefore('?').substringBefore('#')
        val parts = rest.split('/').filter { it.isNotBlank() }
        if (parts.size < 2) return ""
        val host = parts.first().lowercase()
        val okHost =
            host.contains("gemini.google") ||
                host.contains("gemini.google.com") ||
                host == "g.co" ||
                host.contains("google.com")
        if (!okHost) return ""
        val filler = setOf("share", "gemini", "app")
        for (i in parts.lastIndex downTo 1) {
            val seg = parts[i]
            if (seg.lowercase() in filler) continue
            if (seg.contains('.')) return ""
            if (!isIdLike(seg)) return ""
            return seg
        }
        return ""
    }

    private fun isIdLike(s: String): Boolean =
        s.length in 6..64 && s.all { it.isLetterOrDigit() || it == '-' || it == '_' }

    fun body(id: String): String {
        val payload = "[null,\"" + id + "\",[4]]"
        val outer =
            JSONArray()
                .put(
                    JSONArray()
                        .put(
                            JSONArray().put(RPC).put(payload).put(JSONObject.NULL).put("generic"),
                        ),
                )
                .toString()
        return "f.req=" + URLEncoder.encode(outer, "UTF-8")
    }

    fun fetch(id: String, timeoutMs: Int = 20000): Pair<String, String?> {
        if (id.isBlank()) return "" to "链接里没有分享 ID"
        val headers =
            mapOf(
                "Content-Type" to "application/x-www-form-urlencoded;charset=UTF-8",
                "X-Same-Domain" to "1",
                "Origin" to "https://gemini.google.com",
                "Referer" to "https://gemini.google.com/",
            )
        return ShareNet.postRaw(API, body(id), headers, timeoutMs)
    }

    fun parse(body: String): Pair<String, List<ShareLine>> {
        val conv = findConv(body) ?: return "" to emptyList()
        val data = conv.optJSONArray(0) ?: return "" to emptyList()
        val meta = data.optJSONArray(2)
        val title = strAt(meta, 1).trim().let { if (it == "Untitled") "" else it }
        val turns = data.optJSONArray(1) ?: return title to emptyList()
        val out = ArrayList<ShareLine>(turns.length())
        for (i in 0 until turns.length()) {
            val turn = turns.optJSONArray(i) ?: continue
            val userText = userText(turn)
            val modelText = modelText(turn)
            if (userText.isNotEmpty() || modelText.isNotEmpty()) {
                if (userText.isNotEmpty()) out.add(ShareLine(user = true, text = userText))
                if (modelText.isNotEmpty()) out.add(ShareLine(user = false, text = modelText))
            }
        }
        return title to out
    }

    private fun findConv(body: String): JSONArray? {
        if (body.isBlank()) return null
        val frames = ArrayList<JSONArray>()
        body.split('\n').forEach { line ->
            val s = line.trim()
            if (s.startsWith("[[")) runCatching { frames.add(JSONArray(s)) }
        }
        if (frames.isEmpty()) {
            val at = body.indexOf("[[")
            if (at >= 0) {
                val rest = body.substring(at).substringBefore('\n')
                runCatching { frames.add(JSONArray(rest)) }
            }
        }
        frames.forEach { frame ->
            for (i in 0 until frame.length()) {
                val row = frame.optJSONArray(i) ?: continue
                for (k in 0 until row.length()) {
                    val raw = row.opt(k) as? String ?: continue
                    if (!raw.startsWith("[")) continue
                    val conv = runCatching { JSONArray(raw) }.getOrNull() ?: continue
                    if (conv.optJSONArray(0) != null) return conv
                }
            }
        }
        return null
    }

    private fun strAt(arr: JSONArray?, i: Int): String = arr?.opt(i) as? String ?: ""

    private fun userText(turn: JSONArray): String {
        val parts = turn.optJSONArray(2)?.optJSONArray(0) ?: return ""
        val raw = parts.opt(0)
        val s =
            when (raw) {
                is String -> raw
                is JSONArray -> joinStrings(raw)
                else -> ""
            }
        return s.trim()
    }

    private fun modelText(turn: JSONArray): String {
        val slot = turn.optJSONArray(3)?.optJSONArray(0)?.optJSONArray(0) ?: return ""
        val raw = slot.opt(1)
        val s =
            when (raw) {
                is String -> raw
                is JSONArray -> joinStrings(raw)
                else -> ""
            }
        return s.trim()
    }

    private fun joinStrings(arr: JSONArray): String {
        val sb = StringBuilder()
        for (i in 0 until arr.length()) {
            val v = arr.opt(i)
            if (v is String) sb.append(v)
        }
        return sb.toString()
    }
}
