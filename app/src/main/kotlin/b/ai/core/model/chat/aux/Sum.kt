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

package b.ai.core.model.chat.aux

import b.ai.core.plugin.skill.Providers
import b.ai.net.api.llm.LlmClient
import b.ai.net.api.llm.text
import org.json.JSONArray
import org.json.JSONObject

object Sum {

    const val MAX_IN = 16_000

    fun levelName(level: Int): String =
        when (level.coerceIn(0, 2)) {
            0 -> "简洁"
            1 -> "详细"
            else -> "全面"
        }

    fun levelHint(level: Int): String =
        when (level.coerceIn(0, 2)) {
            0 -> "上限 1500 字，只够应急，长对话会丢细节"
            1 -> "上限 12000 字，默认档，够放下完整现场"
            else -> "不限字数（硬上限 5 万 token），最完整"
        }

    fun llm(): Array<String> =
        b.ai.core.model.chat.aux.FnModel.conn(b.ai.core.model.chat.aux.FnModel.SUMMARY)

    fun label(): String = llm()[3].ifBlank { "未配置" }

    fun run(system: String, user: String, cap: Int = MAX_IN): String? {
        val m = llm()
        if (m[0].isBlank() || m[3].isBlank()) return null
        val text = if (user.length > cap) user.take(cap) + "\n…（已截断）" else user
        val pay =
            JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", system))
                put(JSONObject().put("role", "user").put("content", text))
            }
        val t0 = System.currentTimeMillis()
        val msg =
            runCatching {
                LlmClient(m[0], m[1], Providers.byId(m[2]).auth, protocol = m[4])
                    .chat(m[3], pay, temperature = 0.2, tools = JSONArray())
            }
                .getOrNull() ?: return null

        b.ai.core.data.usage.UsageLog.fromResp(msg, Providers.byId(m[2]).name, m[3], "", "sum", t0)
        return msg.optString("content").trim().ifBlank { null }
    }
}
