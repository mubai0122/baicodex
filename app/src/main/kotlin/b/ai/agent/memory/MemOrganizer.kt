/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:03
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.memory

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import b.ai.agent.run.prompt.PromptStore
import b.ai.core.misc.state.MainState
import b.ai.core.model.chat.aux.FnModel
import b.ai.core.plugin.skill.Providers
import b.ai.net.api.llm.LlmClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object MemOrganizer {
    var busy by MainState(false)
        private set

    var error by MainState("")
        private set

    var suggestions by MainState<List<String>>(emptyList())
        private set

    fun clear() {
        suggestions = emptyList()
        error = ""
    }

    suspend fun run() {
        if (busy) return
        val rows = Memory.rows
        error = ""
        suggestions = emptyList()
        if (rows.isEmpty()) {
            error = "还没有记忆条目，没什么可整理的"
            return
        }
        val m = FnModel.conn(FnModel.MEM)
        if (m[0].isBlank() || m[3].isBlank()) {
            error = "还没配可用的模型：设置 → 模型 → 记忆 → 整理用模型"
            return
        }
        busy = true
        try {
            val list = rows.joinToString("\n") { "- ${it.text}" }
            val pay =
                JSONArray()
                    .put(
                        JSONObject()
                            .put("role", "system")
                            .put(
                                "content",
                                PromptStore.memOrganizer,
                            ),
                    )
                    .put(JSONObject().put("role", "user").put("content", list))
            val txt =
                withContext(Dispatchers.IO) {
                    LlmClient(m[0], m[1], Providers.byId(m[2]).auth, protocol = m[4])
                        .chat(m[3], pay, temperature = 0.2, tools = JSONArray())
                        .optString("content")
                }
            val arr = runCatching {
                val s = txt.indexOf('[')
                val e = txt.lastIndexOf(']')
                if (s >= 0 && e > s) JSONArray(txt.substring(s, e + 1)) else JSONArray()
            }
                .getOrNull()
            val out = ArrayList<String>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val t = arr.optString(i).trim().replace("\n", " ")
                    if (t.isNotEmpty() && t.length <= 300) out.add(t)
                }
            }
            if (out.isEmpty()) {
                error = "模型没给出可用的条目，换个整理模型再试"
            } else {
                suggestions = out.distinct().take(40)
            }
        } catch (e: Exception) {
            error = "整理失败：" + (e.message?.take(120) ?: e.javaClass.simpleName)
        } finally {
            busy = false
        }
    }

    fun apply(): String {
        val list = suggestions
        if (list.isEmpty()) return "没有待应用的整理结果"
        Memory.clear()
        var n = 0
        list.forEach { if (Memory.add(it, "organize")) n++ }
        clear()
        return "已用 $n 条整理结果替换原有记忆"
    }
}
