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
import b.ai.core.cfg.app.Cfg
import b.ai.core.media.img.Images

import b.ai.R

import org.json.JSONArray
import org.json.JSONObject

/** 工作方式：三档权限档位 */
enum class WorkMode(
    val id: String,
    val label: String,
    val desc: String,
    val labelRes: Int,
    val descRes: Int
) {
    NORMAL("normal", "普通用户", "App 沙箱权限，可选零宽路径拓展", R.string.wm_normal, R.string.wm_normal_d),
    SHIZUKU("shizuku", "Shizuku", "Binder 桥接，得到 shell(UID 2000) 能力", R.string.wm_shizuku, R.string.wm_shizuku_d),
    ROOT("root", "Root", "su -c 直接执行，无限制", R.string.wm_root, R.string.wm_root_d);

    companion object {
        fun of(id: String?): WorkMode = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

/** 鉴权方式 */
enum class AuthStyle(val id: String, val label: String) {
    BEARER("bearer", "Authorization: Bearer"),
    X_API_KEY("x-api-key", "api-key 头"),
    NONE("none", "无鉴权");

    companion object {
        fun of(id: String?): AuthStyle = entries.firstOrNull { it.id == id } ?: BEARER
    }
}

/** 厂商条目：只存名称 + base_url + 鉴权方式 */
data class Provider(
    val id: String,
    val name: String,
    val baseUrl: String,
    val auth: AuthStyle = AuthStyle.BEARER,
    val custom: Boolean = false
)

/** 权限路径 */
enum class Route(val label: String, val labelRes: Int) {
    SANDBOX("沙箱", R.string.rt_sandbox),
    ALL_FILES("全文件", R.string.rt_all),
    ZERO_WIDTH("零宽", R.string.rt_zero),
    SHIZUKU("Shizuku", R.string.rt_shizuku),
    ROOT("root", R.string.rt_root)
}

/** 会话 */
data class SessionRow(
    val id: String,
    val title: String,
    val category: String,
    val updatedAt: Long = 0L,
    val preview: String = "",
    val count: Int = 0,
    val descr: String = "",
    val pinned: Boolean = false,
    /** 会话自己的智能体角色 id，空 = 默认助手 */
    val persona: String = "",
    /** 会话自己的工作区目录，空 = 用全局兜底 */
    val workspace: String = "",
    /** 会话自己绑定的模型配置 id（models.json 里的条目），空 = 跟随全局当前选中 */
    val profile: String = "",
    /**
     * 会话自己的运行模式 id（AgentMode.id：standard / plan / code / minimal / creative），
     * 空 = 老会话，按 STANDARD 处理。
     * 以前模式是全局单值，A 会话切计划模式会把 B 也一起带过去，B 的工具面被收紧后任务直接卡死。
     */
    val mode: String = ""
) //一条会话记录

/** 工具调用 */
data class ToolCall(val id: String, val name: String, val arguments: String) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("arguments", arguments)
}

/** 一轮请求的统计：token / 速度 / 耗时 / 供应商与模型，展示在气泡下面 */
data class MsgMeta(
    val at: Long = 0L,
    val ms: Long = 0L,
    val firstMs: Long = 0L,
    val promptTokens: Int = 0,
    val completionTokens: Int = 0,
    val cachedTokens: Int = 0,
    val provider: String = "",
    val model: String = ""
) {
    val totalTokens: Int get() = promptTokens + completionTokens

    /**
     * Fold another request's stats into this one, used to build the whole-turn total.
     * Token counts add up, latency adds up, the first-token delay comes from the request
     * that saw it first, and provider/model/at follow the newest request.
     */
    operator fun plus(b: MsgMeta): MsgMeta = MsgMeta(
        at = if (b.at > 0L) b.at else at,
        ms = ms + b.ms,
        firstMs = if (firstMs > 0L) firstMs else b.firstMs,
        promptTokens = promptTokens + b.promptTokens,
        completionTokens = completionTokens + b.completionTokens,
        cachedTokens = cachedTokens + b.cachedTokens,
        provider = b.provider.ifBlank { provider },
        model = b.model.ifBlank { model }
    )

    /** 生成速度：首字到达之后才算，首字前的时间属于排队，不该摊到 tok/s 里 */
    val speed: Double
        get() {
            if (completionTokens <= 0) return 0.0
            val gen = (ms - firstMs).coerceAtLeast(1L) / 1000.0
            return completionTokens / gen
        }

    fun toJson(): JSONObject = JSONObject()
        .put("at", at)
        .put("ms", ms)
        .put("firstMs", firstMs)
        .put("promptTokens", promptTokens)
        .put("completionTokens", completionTokens)
        .put("cachedTokens", cachedTokens)
        .put("provider", provider)
        .put("model", model)

    companion object {
        fun of(o: JSONObject?): MsgMeta? {
            if (o == null) return null
            return MsgMeta(
                at = o.optLong("at", 0L),
                ms = o.optLong("ms", 0L),
                firstMs = o.optLong("firstMs", 0L),
                promptTokens = o.optInt("promptTokens", 0),
                completionTokens = o.optInt("completionTokens", 0),
                cachedTokens = o.optInt("cachedTokens", 0),
                provider = o.optString("provider", ""),
                model = o.optString("model", "")
            )
        } //从 JSON 还原
    }
} //单轮请求统计

/** 一条会话记录（消息 / 工具调用 / 工具结果） */
data class ChatMsg(
    val id: Long = 0L,
    val role: String,
    val content: String = "",
    val toolCalls: List<ToolCall> = emptyList(),
    val toolCallId: String? = null,
    val toolName: String? = null,
    val isError: Boolean = false,
    /**
     * 错误回复的类型，只有 isError 的 assistant 消息有意义：
     * "model" 没配模型 / 口令无效 / 模型不存在、"perm" 权限缺失、"env" 本地环境缺失；
     * 空串 = 网络或服务端错误（不涉及用户去改配置）。
     * 界面据此决定错误气泡上挂两个按钮还是三个（多一个「去配置」）。
     */
    val errKind: String = "",
    /** 工具执行耗时（毫秒），只对 tool 消息有意义；0 = 没记到（老记录或非执行路径） */
    val toolMs: Long = 0L,
    /**
     * Tool output was cut before being stored, so the model never saw the full body.
     * Written once on the write path by ToolReport.marksCut, never recomputed in the UI:
     * the dialog has to tell 失败 and 截断 apart and old rows stay false until re-run.
     */
    val truncated: Boolean = false,
    /** 模型思考过程（reasoning_content），仅展示，不回传给模型 */
    val reasoning: String = "",
    /** 附带的图片（本应用私有目录里的绝对路径），仅用户消息使用 */
    val images: List<String> = emptyList(),
    /** 附带的文件（本地绝对路径），仅用户消息使用；模型拿 read_file 自己去读 */
    val files: List<String> = emptyList(),
    /** 本轮统计，只有 assistant 消息带 */
    val meta: MsgMeta? = null,
    /** 已收藏：长按菜单里钉住，收藏夹里能翻回来 */
    val starred: Boolean = false,
    /** 父消息 id：0 表示会话根；重发 / 重新生成靠它长出新分支 */
    val parentId: Long = 0L,
    /** 同父兄弟里的序号（从 1 起）与总数，只有总数 > 1 时界面才显示 ‹ n/m › */
    val bIdx: Int = 0,
    val bTotal: Int = 0,
    /**
     * Suggested follow-up questions the model appended to this reply.
     *
     * The model writes them as a fenced ```options block at the very end of the body; the parser
     * strips that block out of [content] and hands the lines back here, so a bubble never shows the
     * raw protocol. Only the last assistant message of a finished turn carries them.
     */
    val suggests: List<String> = emptyList()
) {
    /**
     * Build one OpenAI Chat Completions message object.
     *
     * [desc] is a multimodal description of [images] used when [vision] is off, so the main model
     * still learns what the pictures contain. [vision] is passed in by the caller because the
     * per-session backend snapshot can differ from the global config.
     */
    fun toApiJson(desc: String? = null, vision: Boolean = Cfg.modelVision): JSONObject {
        val o = JSONObject().put("role", role)
        //附件文件不走进图片那种多模态结构：路径直接写进正文，模型用 read_file 自己读
        val body = if (files.isEmpty()) content else buildString {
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
                        .put("function", JSONObject().put("name", c.name).put("arguments", c.arguments))
                )
            }
            o.put("tool_calls", arr)
        } else if (role == "tool") {
            o.put("tool_call_id", toolCallId ?: "")
            if (!toolName.isNullOrBlank()) o.put("name", toolName)
            o.put("content", content.ifBlank { "[空]" })
        } else if (role == "user" && images.isNotEmpty()) {
            //模型不支持视觉：不塞图片，降级成一句话，省得上游直接 400
            if (!vision) {
                // 有多模态描述就用描述，没有就明说看不到，绝不让模型误以为图是空的
                val note = if (!desc.isNullOrBlank()) {
                    "（当前模型不支持图片输入，以下是多模态模型对 ${images.size} 张图片的描述）\n" + desc.trim()
                } else {
                    "（用户附了 ${images.size} 张图片，当前模型不支持图片输入，看不到图片内容）"
                }
                o.put("content", if (body.isBlank()) note else body + "\n" + note)
                return o
            }
            //多模态：内容走数组，文本在前图片在后，OpenAI 兼容接口都认这个结构
            val parts = JSONArray()
            parts.put(JSONObject().put("type", "text").put("text", body.ifBlank { "看这些图片" }))
            images.forEach { p ->
                val url = Images.dataUrl(p) ?: return@forEach
                parts.put(
                    JSONObject().put("type", "image_url")
                        .put("image_url", JSONObject().put("url", url))
                )
            }
            o.put("content", parts)
        } else {
            o.put("content", body.ifBlank { "[空]" })
        }
        return o
    } //转成 OpenAI Chat Completions 的 message 结构
} //一条会话记录

/** 收藏夹一条：消息本体 + 所属会话（会话被删掉时 title 为空，仍可读原文） */
data class StarHit(
    val msg: ChatMsg,
    val at: Long,
    val sessionId: String,
    val title: String
) //收藏夹条目