/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:10
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.plugin.skill

import b.ai.agent.run.prompt.PromptI18n
import b.ai.core.model.chat.AuthStyle
import b.ai.core.model.chat.Provider

object Providers {

    const val LOCAL = "local"
    const val DEEPSEEK = "deepseek"
    const val CODEX = "codex"
    const val CLAUDE_CODE = "claudecode"
    const val OPENCODE = "opencode"

    val oauth: Set<String> = setOf(CODEX, CLAUDE_CODE)

    // The protocol a vendor speaks, blank means the caller keeps the global default
    fun defaultProtocol(id: String): String =
        when (id) {
            CODEX -> "responses"
            CLAUDE_CODE -> "anthropic"
            else -> ""
        }

    fun needsLogin(id: String): Boolean = id in oauth

    val builtin: List<Provider> =
        listOf(
            Provider("openai", "OpenAI", "https://api.openai.com/v1"),
            Provider("deepseek", "DeepSeek", "https://api.deepseek.com/v1"),
            Provider("moonshot", "Kimi / Moonshot", "https://api.moonshot.cn/v1"),
            Provider("dashscope", "通义千问", "https://dashscope.aliyuncs.com/compatible-mode/v1"),
            Provider("zhipu", "智谱", "https://open.bigmodel.cn/api/paas/v4"),
            Provider("siliconflow", "硅基流动", "https://api.siliconflow.cn/v1"),
            Provider("openrouter", "OpenRouter", "https://openrouter.ai/api/v1"),
            Provider("groq", "Groq", "https://api.groq.com/openai/v1"),
            Provider("together", "Together", "https://api.together.xyz/v1"),
            Provider("mimo", "小米 MiMo", "https://api.xiaomimimo.com/v1"),
            Provider(CODEX, "Codex", "https://chatgpt.com/backend-api/codex"),
            Provider(CLAUDE_CODE, "Claude Code", "https://api.anthropic.com/v1"),
            Provider(OPENCODE, "OpenCode", "https://opencode.ai/zen/v1"),
            Provider(LOCAL, "本地模型", "", AuthStyle.NONE),
            Provider("custom", "自定义", "", AuthStyle.BEARER, custom = true),
        )

    fun byId(id: String): Provider =
        builtin.firstOrNull { it.id == id } ?: builtin.firstOrNull { it.custom } ?: builtin.first()

    val groups: List<Pair<String, List<Provider>>> =
        listOf(
                "推荐" to listOf("deepseek", "moonshot", "mimo"),
                "OpenAI 官方" to listOf("openai"),
                "国内兼容" to listOf("dashscope", "zhipu", "siliconflow"),
                "编程工具" to listOf(CODEX, CLAUDE_CODE, OPENCODE),
                "聚合大模型" to listOf("openrouter", "together", "groq"),
                "本地推理" to listOf(LOCAL),
                "自定义" to listOf("custom"),
            )
            .map { (title, ids) ->
                title to ids.mapNotNull { id -> builtin.firstOrNull { it.id == id } }
            }
}

object Workflows {
    val all: List<Pair<String, String>> =
        listOf(
            "general" to "通用助手",
            "file" to "文件管理",
            "ops" to "设备运维",
            "reverse" to "逆向分析",
        )

    fun label(id: String): String = all.firstOrNull { it.first == id }?.second ?: "通用助手"

    fun prompt(id: String): String {

        return PromptI18n.pick("flow.$id").ifBlank { PromptI18n.pick("flow.general") }
    }
}