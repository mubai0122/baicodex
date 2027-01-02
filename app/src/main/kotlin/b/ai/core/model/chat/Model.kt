/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:08
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.model.chat

import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.media.img.Images
import org.json.JSONArray
import org.json.JSONObject

enum class WorkMode(
    val id: String,
    val label: String,
    val desc: String,
    val labelRes: Int,
    val descRes: Int,
) {
    NORMAL("normal", "普通用户", "App 沙箱权限，可选零宽路径拓展", R.string.wm_normal, R.string.wm_normal_d),
    SHIZUKU(
        "shizuku",
        "Shizuku",
        "Binder 桥接，得到 shell(UID 2000) 能力",
        R.string.wm_shizuku,
        R.string.wm_shizuku_d,
    ),
    ROOT("root", "Root", "su -c 直接执行，无限制", R.string.wm_root, R.string.wm_root_d);

    companion object {
        fun of(id: String?): WorkMode = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

enum class AuthStyle(val id: String, val label: String) {
    BEARER("bearer", "Authorization: Bearer"),
    X_API_KEY("x-api-key", "api-key 头"),
    NONE("none", "无鉴权");

    companion object {
        fun of(id: String?): AuthStyle = entries.firstOrNull { it.id == id } ?: BEARER
    }
}

data class Provider(
    val id: String,
    val name: String,
    val baseUrl: String,
    val auth: AuthStyle = AuthStyle.BEARER,
    val custom: Boolean = false,
)

enum class Route(val label: String, val labelRes: Int) {
    SANDBOX("沙箱", R.string.rt_sandbox),
    ALL_FILES("全文件", R.string.rt_all),
    ZERO_WIDTH("零宽", R.string.rt_zero),
    SHIZUKU("Shizuku", R.string.rt_shizuku),
    ROOT("root", R.string.rt_root),
}

data class SessionRow(
    val id: String,
    val title: String,
    val category: String,
    val updatedAt: Long = 0L,
    val preview: String = "",
    val count: Int = 0,
    val descr: String = "",
    val pinned: Boolean = false,
    val persona: String = "",
    val workspace: String = "",
    val profile: String = "",
    val mode: String = "",
    val permQuick: String = "",
    val archived: Boolean = false,
    val locked: Boolean = false,
    val lockPolicy: Int = 0,
    val priv: String = "",
)

data class ToolCall(val id: String, val name: String, val arguments: String) {
    fun toJson(): JSONObject =
        JSONObject().put("id", id).put("name", name).put("arguments", arguments)
}

data class MsgMeta(
    val at: Long = 0L,
    val ms: Long = 0L,
    val firstMs: Long = 0L,
    // Milliseconds from the request to the first body token, the thinking phase length
    val thinkMs: Long = 0L,
    val promptTokens: Int = 0,
    val completionTokens: Int = 0,
    val cachedTokens: Int = 0,
    // Prompt tokens the provider wrote into its cache on this call
    val cacheWriteTokens: Int = 0,
    val provider: String = "",
    val model: String = "",
) {
    val totalTokens: Int
        get() = promptTokens + completionTokens

    operator fun plus(b: MsgMeta): MsgMeta =
        MsgMeta(
            at = if (b.at > 0L) b.at else at,
            ms = ms + b.ms,
            firstMs = if (firstMs > 0L) firstMs else b.firstMs,
            thinkMs = if (b.thinkMs > 0L) b.thinkMs else thinkMs,
            promptTokens = promptTokens + b.promptTokens,
            completionTokens = completionTokens + b.completionTokens,
            cachedTokens = cachedTokens + b.cachedTokens,
            cacheWriteTokens = cacheWriteTokens + b.cacheWriteTokens,
            provider = b.provider.ifBlank { provider },
            model = b.model.ifBlank { model },
        )

    val speed: Double
        get() {
            if (completionTokens <= 0) return 0.0
            val gen = (ms - firstMs).coerceAtLeast(1L) / 1000.0
            return completionTokens / gen
        }

    fun toJson(): JSONObject =
        JSONObject()
            .put("at", at)
            .put("ms", ms)
            .put("firstMs", firstMs)
            .put("thinkMs", thinkMs)
            .put("promptTokens", promptTokens)
            .put("completionTokens", completionTokens)
            .put("cachedTokens", cachedTokens)
            .put("cacheWriteTokens", cacheWriteTokens)
            .put("provider", provider)
            .put("model", model)

    companion object {
        fun of(o: JSONObject?): MsgMeta? {
            if (o == null) return null
            return MsgMeta(
                at = o.optLong("at", 0L),
                ms = o.optLong("ms", 0L),
                firstMs = o.optLong("firstMs", 0L),
                thinkMs = o.optLong("thinkMs", 0L),
                promptTokens = o.optInt("promptTokens", 0),
                completionTokens = o.optInt("completionTokens", 0),
                cachedTokens = o.optInt("cachedTokens", 0),
                cacheWriteTokens = o.optInt("cacheWriteTokens", 0),
                provider = o.optString("provider", ""),
                model = o.optString("model", ""),
            )
        }
    }
}

data class ChatMsg(
    val id: Long = 0L,
    val role: String,
    val content: String = "",
    val toolCalls: List<ToolCall> = emptyList(),
    val toolCallId: String? = null,
    val toolName: String? = null,
    val isError: Boolean = false,
    val errKind: String = "",
    val toolMs: Long = 0L,
    val truncated: Boolean = false,
    val reasoning: String = "",
    val images: List<String> = emptyList(),
    val files: List<String> = emptyList(),
    val meta: MsgMeta? = null,
    val starred: Boolean = false,
    val parentId: Long = 0L,
    val bIdx: Int = 0,
    val bTotal: Int = 0,
    val suggests: List<String> = emptyList(),
) {

    fun toApiJson(desc: String? = null, vision: Boolean = Cfg.modelVision): JSONObject {
        val o = JSONObject().put("role", role)

        val body =
            if (files.isEmpty()) content
            else
                buildString {
                    if (content.isNotBlank()) append(content).append("\n")
                    append("（用户附了 ").append(files.size).append(" 个文件，本地绝对路径如下，需要时用 read_file 读）\n")
                    files.forEach { append(it).append("\n") }
                }
        if (role == "assistant" && toolCalls.isNotEmpty()) {
            o.put("content", content)
            val arr = JSONArray()
            toolCalls.forEach { c ->
                arr.put(
                    JSONObject()
                        .put("id", c.id)
                        .put("type", "function")
                        .put(
                            "function",
                            JSONObject().put("name", c.name).put("arguments", c.arguments),
                        ),
                )
            }
            o.put("tool_calls", arr)
        } else if (role == "tool") {
            o.put("tool_call_id", toolCallId ?: "")
            if (!toolName.isNullOrBlank()) o.put("name", toolName)
            o.put("content", content.ifBlank { "[空]" })
        } else if (role == "user" && images.isNotEmpty()) {

            if (!vision) {

                val note =
                    if (!desc.isNullOrBlank()) {
                        "（当前模型不支持图片输入，以下是多模态模型对 ${images.size} 张图片的描述）\n" + desc.trim()
                    } else {
                        "（用户附了 ${images.size} 张图片，当前模型不支持图片输入，看不到图片内容）"
                    }
                o.put("content", if (body.isBlank()) note else body + "\n" + note)
                return o
            }

            val parts = JSONArray()
            parts.put(JSONObject().put("type", "text").put("text", body.ifBlank { "看这些图片" }))
            images.forEach { p ->
                val url = Images.dataUrl(p) ?: return@forEach
                parts.put(
                    JSONObject()
                        .put("type", "image_url")
                        .put("image_url", JSONObject().put("url", url)),
                )
            }
            o.put("content", parts)
        } else {
            o.put("content", body.ifBlank { "[空]" })
        }
        return o
    }
}

data class StarHit(
    val msg: ChatMsg,
    val at: Long,
    val sessionId: String,
    val title: String,
)