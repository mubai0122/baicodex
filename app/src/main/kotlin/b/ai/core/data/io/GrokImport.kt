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

package b.ai.core.data.io

import b.ai.core.cfg.app.Cfg
import b.ai.core.model.chat.ChatMsg
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONArray
import org.json.JSONObject

/**
 * Imports a shared Grok conversation from its public link.
 *
 * Unlike the DeepSeek path there is no export archive to download: grok.com serves the whole
 * conversation as JSON from a share link endpoint, so the import is one GET plus a mapping into
 * [ChatMsg]. Everything except [fetch] is a pure function over the parsed JSON, which keeps the
 * whole mapping assertable without a network.
 *
 * The endpoint is undocumented. The two failures that matter are a malformed id (400) and a
 * conversation that no longer exists (404); both are reported as readable text instead of an
 * exception, because a share link that stopped working is a normal thing for a user to hit.
 */
object GrokImport {
    /** Host that serves the share JSON; the x.com share page is an HTML shell and carries no data */
    private const val API = "https://grok.com/rest/app-chat/share_links/"

    /** Result of one import: how much landed, plus a transport or parse error */
    data class Result(
        val title: String = "",
        val msgs: Int = 0,
        val thinks: Int = 0,
        val images: Int = 0,
        val err: String? = null
    ) //import result

    /** One parsed reply line before it is written to the database */
    data class Line(
        val user: Boolean,
        val text: String,
        val think: String,
        val images: List<String>
    ) //one message

    /**
     * Pull the share id out of a link.
     *
     * Two shapes are in the wild: `grok.com/share/<id>` and `x.com/i/grok/share/<id>`. Both end
     * with the id, so the rule is "the last non empty path segment that is not a known filler",
     * which also tolerates a query string and a trailing slash. Returns an empty string when
     * nothing usable is there, so the caller can say "this is not a share link" instead of
     * sending a request that is certain to fail.
     */
    fun shareId(link: String): String {
        val raw = link.trim()
        if (raw.isEmpty()) return ""
        // Drop the scheme and the query, keeping host and path only
        var rest = raw.substringAfter("://", raw)
        rest = rest.substringBefore('?').substringBefore('#')
        val parts = rest.split('/').filter { it.isNotBlank() }
        if (parts.size < 2) return ""
        val host = parts.first().lowercase()
        if (!host.contains("grok.com") && !host.contains("x.com")) return ""
        // Walk back to the last segment that is neither a route word nor a host
        val filler = setOf("share", "i", "grok", "share_links", "c", "chat")
        for (i in parts.lastIndex downTo 1) {
            val seg = parts[i]
            if (seg.lowercase() in filler) continue
            // An id is a uuid or a short token, never something with a dot in it
            if (seg.contains('.')) return ""
            return seg
        }
        return ""
    } //share id

    /**
     * Map a share_links payload into messages.
     *
     * Only the two fields that carry content are read: `message` for the body, `sender` for the
     * role. `thinkingTrace` is carried as reasoning when present, and `generatedImageUrls` are
     * recorded as-is without downloading, since the point is to keep the conversation readable
     * offline rather than to mirror every artifact.
     */
    fun parse(json: String): Pair<String, List<Line>> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return "" to emptyList()
        val title = root.optJSONObject("conversation")?.optString("title").orEmpty()
        val arr = root.optJSONArray("responses") ?: JSONArray()
        val out = ArrayList<Line>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val user = o.optString("sender").equals("human", true)
            val text = o.optString("message").trim()
            val think = o.optString("thinkingTrace").trim()
            val imgs = ArrayList<String>()
            o.optJSONArray("generatedImageUrls")?.let { a ->
                for (k in 0 until a.length()) a.optString(k).takeIf { it.isNotBlank() }?.let { imgs.add(it) }
            }
            // A turn with neither prose nor reasoning carries nothing worth a bubble
            if (text.isEmpty() && think.isEmpty() && imgs.isEmpty()) continue
            out.add(Line(user = user, text = text, think = think, images = imgs))
        }
        return title.trim() to out
    } //parse payload

    /**
     * GET the share JSON.
     *
     * Returns the body on success, or a readable error. The status code is mapped to text before
     * the body is even looked at: a 400 here means the id is not a uuid, a 404 means the author
     * revoked or deleted the share, and neither is worth showing the raw payload for.
     */
    fun fetch(id: String, timeoutMs: Int = 20000): Pair<String, String?> {
        if (id.isBlank()) return "" to "链接里没有分享 ID"
        val conn = runCatching { URL(API + id).openConnection() as HttpURLConnection }.getOrNull()
            ?: return "" to "链接格式不对"
        return try {
            conn.connectTimeout = timeoutMs
            conn.readTimeout = timeoutMs
            conn.requestMethod = "GET"
            conn.setRequestProperty("Accept", "application/json")
            // A desktop UA keeps the endpoint from answering with an HTML shell
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
            val code = conn.responseCode
            when (code) {
                200 -> conn.inputStream.use { it.readBytes().toString(Charsets.UTF_8) } to null
                400 -> "" to "分享 ID 格式不对，检查链接是否被截断"
                404 -> "" to "这个分享已失效（对方可能删除了对话）"
                429 -> "" to "请求太频繁，稍后再试"
                else -> "" to "服务器返回 $code"
            }
        } catch (e: Exception) {
            "" to (e.message ?: "网络请求失败")
        } finally {
            runCatching { conn.disconnect() }
        }
    } //fetch payload

    /**
     * Import one share link into a new session.
     *
     * The title suffix follows [Cfg.importSuffix]: with it off the imported session is
     * indistinguishable from a hand written one, which is exactly what the setting warns about.
     */
    fun import(
        link: String,
        wsPath: String,
        onStep: (String) -> Unit,
        sink: DeepSeekImport.Sink = DeepSeekImport.RepoSink
    ): Result {
        val id = shareId(link)
        if (id.isEmpty()) return Result(err = "这不是 Grok 分享链接（要 grok.com/share/… 或 x.com/i/grok/share/…）")
        onStep("正在读取分享内容…")
        val (body, err) = fetch(id)
        if (err != null) return Result(err = err)
        val (rawTitle, lines) = parse(body)
        if (lines.isEmpty()) return Result(err = "分享内容里没有可导入的消息")
        val title = rawTitle.ifBlank { "Grok 对话" }
        val name = if (Cfg.importSuffix) "$title（Grok）" else title
        onStep("正在写入：$name")
        val sid = sink.newSession(name, "默认")
        if (wsPath.isNotBlank()) runCatching { sink.setWorkspace(sid, wsPath) }
        var msgs = 0
        var thinks = 0
        var imgs = 0
        lines.forEach { l ->
            val msg = if (l.user) {
                ChatMsg(role = "user", content = l.text, images = l.images)
            } else {
                ChatMsg(role = "assistant", content = l.text, reasoning = l.think)
            }
            sink.append(sid, msg)
            msgs++
            if (l.think.isNotEmpty()) thinks++
            imgs += l.images.size
        }
        return Result(title = title, msgs = msgs, thinks = thinks, images = imgs)
    } //import one link
} //grok import