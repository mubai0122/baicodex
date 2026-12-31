/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-21
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.tool.exec.net

import b.ai.core.model.chat.Route
import b.ai.net.qq.QqApi
import b.ai.net.qq.QqConf
import java.util.Locale
import org.json.JSONObject
import b.ai.agent.tool.ToolOutcome

internal val QQ_KINDS = listOf("c2c", "group", "channel", "dms")

internal fun qqKind(raw: String): String? {
    val s = raw.trim().lowercase(Locale.ROOT)
    return if (s in QQ_KINDS) s else null
}

internal fun qqTarget(raw: String): String? {
    val s = raw.trim()
    if (s.length !in 4..128) return null
    val ok = s.all { it.isLetterOrDigit() || it == '_' || it == '-' }
    return if (ok) s else null
}

internal fun qqBool(a: JSONObject, key: String, fallback: Boolean): Boolean {
    if (!a.has(key)) return fallback
    val v = a.opt(key)
    return when (v) {
        is Boolean -> v
        is Number -> v.toInt() != 0
        is String ->
            when (v.trim().lowercase(Locale.ROOT)) {
                "true",
                "1",
                "yes",
                "on" -> true
                "false",
                "0",
                "no",
                "off" -> false
                else -> fallback
            }
        else -> fallback
    }
}

internal const val QQ_MAX_CONTENT = 2000

internal fun qqRate(a: JSONObject): ToolOutcome {
    val c = QqConf.load()
    if (!c.enabled) {
        return ToolOutcome(
            false,
            "QQ 机器人还没启用：设置 → 扩展 → 工具集 → QQ 机器人 里打完 appId 与 appSecret 后打开开关",
            Route.SANDBOX,
        )
    }
    if (c.appId.isBlank() || c.appSecret.isBlank()) {
        return ToolOutcome(
            false,
            "QQ 机器人缺 appId 或 appSecret：去设置 → 扩展 → 工具集 → QQ 机器人 里补齐",
            Route.SANDBOX,
        )
    }

    val sandbox = qqBool(a, "sandbox", c.sandbox)
    val cfg =
        QqConf.Cfg(
            enabled = c.enabled,
            appId = c.appId,
            appSecret = c.appSecret,
            sandbox = sandbox,
            markdown = c.markdown,
            c2cOn = c.c2cOn,
            groupOn = c.groupOn,
            guildOn = c.guildOn,
            timeoutMs = c.timeoutMs,
        )
    val action = a.optString("action").trim().lowercase(Locale.ROOT).ifEmpty { "send" }
    return when (action) {
        "token" -> {
            val t = QqApi.token(cfg, force = true)
            if (t.ok)
                ToolOutcome(
                    true,
                    "凭据可用：已换到 access_token（长度 ${t.text.length}，有效期约 2 小时）",
                    Route.SANDBOX,
                )
            else ToolOutcome(false, "换 token 失败：${t.text}", Route.SANDBOX)
        }
        "gateway" -> {
            val g = QqApi.gateway(cfg)
            if (!g.ok) return ToolOutcome(false, "查网关失败：${g.text}", Route.SANDBOX)
            val url = runCatching { JSONObject(g.text).optString("url") }.getOrNull().orEmpty()
            if (url.isBlank()) ToolOutcome(false, "网关接口没返回 url：${g.text.take(200)}", Route.SANDBOX)
            else ToolOutcome(true, "事件网关：$url", Route.SANDBOX)
        }
        "send" -> {
            val kind =
                qqKind(a.optString("kind"))
                    ?: return ToolOutcome(
                        false,
                        "kind 填错了：只能是 c2c / group / channel / dms",
                        Route.SANDBOX,
                    )

            val closed =
                when (kind) {
                    "c2c" -> !cfg.c2cOn
                    "group" -> !cfg.groupOn
                    else -> !cfg.guildOn
                }
            if (closed) {
                return ToolOutcome(
                    false,
                    "通道 $kind 已在设置里关闭：设置 → 扩展 → 工具集 → QQ 机器人 → 允许的通道",
                    Route.SANDBOX,
                )
            }
            val target =
                qqTarget(a.optString("target"))
                    ?: return ToolOutcome(
                        false,
                        "target 不合法：需要是 openid、group_openid、channel_id 或 guild_id",
                        Route.SANDBOX,
                    )
            val raw = a.optString("content").trim()
            if (raw.isEmpty()) return ToolOutcome(false, "content 不能为空：要发出去的正文必须填", Route.SANDBOX)
            val content = if (raw.length > QQ_MAX_CONTENT) raw.take(QQ_MAX_CONTENT) else raw
            val md = qqBool(a, "markdown", cfg.markdown)
            val msgId = a.optString("msg_id").trim()
            val seq = a.optInt("msg_seq", 1).coerceIn(1, 5)
            val r = QqApi.send(cfg, kind, target, content, md, msgId, seq)
            if (!r.ok) return ToolOutcome(false, "发送失败：${r.text}", Route.SANDBOX)
            val id = runCatching { JSONObject(r.text).optString("id") }.getOrNull().orEmpty()
            val cut = if (raw.length > content.length) "（正文超 $QQ_MAX_CONTENT 字，已截断）" else ""
            ToolOutcome(
                true,
                "已发送到 ${kind}·$target，消息 id：${id.ifBlank { "接口未返回" }}" +
                    if (sandbox) "（沙箱环境）" else "" + cut,
                Route.SANDBOX,
            )
        }
        else -> ToolOutcome(false, "不认识的 action：$action（token / gateway / send）", Route.SANDBOX)
    }
}
