/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-18 12:30:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.mm.meta

import android.util.Base64
import b.ai.App
import b.ai.core.data.io.store.Layout
import b.ai.core.misc.state.MainStateMap
import b.ai.core.model.chat.AuthStyle
import b.ai.net.api.llm.LlmClient
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import org.json.JSONArray
import org.json.JSONObject
import b.ai.net.mm.Mm
import b.ai.net.mm.MmChatConn

object MediaDesc {

    enum class Kind(val label: String) {
        IMAGE("图片"),
        AUDIO("音频"),
        VIDEO("视频"),
        OTHER("文件"),
    }

    private val IMG_EXT = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif")
    private val AUD_EXT = setOf("mp3", "wav", "m4a", "aac", "ogg", "opus", "flac", "amr")
    private val VID_EXT = setOf("mp4", "mov", "mkv", "webm", "avi", "3gp", "m4v")

    private const val MAX_RAW = 8L * 1024 * 1024

    private const val CACHE_MAX = 128

    private const val FILE = "mediadesc.json"

    private val byId = ConcurrentHashMap<Long, String>()

    private val state = MainStateMap<Long, String>()

    @Volatile private var loaded = false

    private fun file(): File = Layout.file(App.self, Layout.CACHE, FILE)

    private fun ensureLoaded() {
        if (loaded) return
        loaded = true
        val o = runCatching { JSONObject(file().readText()) }.getOrNull() ?: return
        o.keys().forEach { k ->
            val id = k.toLongOrNull() ?: return@forEach
            val v = o.optString(k)
            if (v.isNotBlank()) {
                byId[id] = v
                state[id] = v
            }
        }
    }

    private fun flush() {
        runCatching {
            val o = JSONObject()
            byId.forEach { (id, v) -> o.put(id.toString(), v) }
            file().writeText(o.toString())
        }
    }

    fun kindOf(path: String): Kind {
        val ext = path.substringAfterLast('.', "").lowercase()
        return when (ext) {
            in IMG_EXT -> Kind.IMAGE
            in AUD_EXT -> Kind.AUDIO
            in VID_EXT -> Kind.VIDEO
            else -> Kind.OTHER
        }
    }

    fun ready(): Boolean = Mm.chat() != null

    fun describe(msgId: Long, images: List<String>, files: List<String>): String? {
        val paths = images + files.filter { kindOf(it) != Kind.OTHER }
        if (paths.isEmpty()) return null
        ensureLoaded()
        byId[msgId]?.let {
            return it
        }
        val conn = Mm.chat() ?: return null
        val out = runCatching { ask(conn, paths) }.getOrNull()?.trim()
        if (out.isNullOrEmpty()) return null
        save(msgId, out)
        return out
    }

    internal fun save(msgId: Long, desc: String) {
        if (byId.size >= CACHE_MAX) {
            byId.clear()
            state.clear()
        }
        byId[msgId] = desc
        state[msgId] = desc
        flush()
    }

    fun relayed(msgId: Long): Boolean {
        ensureLoaded()
        return state.containsKey(msgId)
    }

    fun text(msgId: Long): String? {
        ensureLoaded()
        return state[msgId]
    }

    internal fun reload() {
        loaded = false
        byId.clear()
        state.clear()
        ensureLoaded()
    }

    fun clear() {
        byId.clear()
        state.clear()
        loaded = true
        runCatching { file().delete() }
    }

    private fun ask(conn: MmChatConn, paths: List<String>): String? {
        val msgs = buildMessages(paths) ?: return null
        val client =
            LlmClient(
                conn.baseUrl,
                conn.apiKey,
                AuthStyle.of(conn.auth),
                protocol = LlmClient.protocolOf(conn.proto),
            )
        val t0 = System.currentTimeMillis()
        val reply = client.chat(conn.model, msgs, temperature = 0.2, think = false)

        b.ai.core.data.usage.UsageLog.fromResp(reply, "", conn.model, "", "media", t0)
        return contentOf(reply)
    }

    internal fun buildMessages(paths: List<String>): JSONArray? {
        val counts = LinkedHashMap<Kind, Int>()
        paths.forEach { p ->
            val k = kindOf(p)
            if (k != Kind.OTHER) counts[k] = (counts[k] ?: 0) + 1
        }
        val list = counts.entries.joinToString("、") { "${it.value} 个${it.key.label}" }
        val parts = JSONArray()
        parts.put(
            JSONObject()
                .put("type", "text")
                .put("text", "请按顺序逐项客观描述用户附带的 $list。看不到或听不到的内容直接说明无法识别，不要猜测。"),
        )
        var usable = 0
        paths.forEach { p ->
            partOf(p, MAX_RAW)?.let {
                parts.put(it)
                usable++
            }
        }
        if (usable == 0) return null
        return JSONArray().put(JSONObject().put("role", "user").put("content", parts))
    }

    internal fun partOf(path: String, maxRaw: Long = MAX_RAW): JSONObject? {
        val f = File(path)
        if (!f.isFile || f.length() <= 0L || f.length() > maxRaw) return null
        val raw = runCatching { f.readBytes() }.getOrNull() ?: return null
        val ext = path.substringAfterLast('.', "").lowercase()
        val b64 = Base64.encodeToString(raw, Base64.NO_WRAP)
        return when (kindOf(path)) {
            Kind.IMAGE -> {
                val mime = if (ext == "jpg" || ext == "jpeg") "image/jpeg" else "image/$ext"
                JSONObject()
                    .put("type", "image_url")
                    .put("image_url", JSONObject().put("url", "data:$mime;base64,$b64"))
            }

            Kind.AUDIO ->
                JSONObject()
                    .put("type", "input_audio")
                    .put(
                        "input_audio",
                        JSONObject()
                            .put("data", b64)
                            .put("format", if (ext == "m4a") "mp3" else ext),
                    )

            Kind.VIDEO ->
                JSONObject()
                    .put("type", "video_url")
                    .put("video_url", JSONObject().put("url", "data:video/mp4;base64,$b64"))
            else -> null
        }
    }

    internal fun contentOf(msg: JSONObject): String? {
        val c = msg.opt("content") ?: return null
        return when (c) {
            is String -> c
            is JSONArray ->
                buildString {
                    for (i in 0 until c.length()) c.optJSONObject(i)?.optString("text")?.let {
                        append(it)
                    }
                }
            else -> c.toString()
        }.takeIf { it.isNotBlank() }
    }
}
