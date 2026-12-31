/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:16
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.api.llm.call

import b.ai.agent.run.prompt.PromptStore
import b.ai.core.cfg.app.AgentMode
import b.ai.core.cfg.app.Cfg
import b.ai.core.model.chat.aux.FnModel
import b.ai.core.plugin.skill.Providers
import org.json.JSONArray
import org.json.JSONObject
import b.ai.net.api.llm.LlmClient
import b.ai.net.api.llm.text

sealed interface OptResult {
    data class Ok(val text: String) : OptResult

    data object EmptyInput : OptResult

    data object TooLong : OptResult

    data object NoModel : OptResult

    data object EmptyOut : OptResult

    data class Failed(val reason: String) : OptResult
}

object PromptOptimizer {
    const val MAX_IN = 4000

    private fun conn(): Array<String> = FnModel.conn(FnModel.PROMPT_OPT)

    suspend fun run(
        text: String,
        mode: AgentMode,
        attach: List<String> = emptyList(),
        modeName: String = "",
    ): OptResult {
        val src = text.trim()
        if (src.isEmpty()) return OptResult.EmptyInput
        if (src.length > MAX_IN) return OptResult.TooLong
        val m = conn()
        if (m[0].isBlank() || m[3].isBlank()) return OptResult.NoModel
        val rules = buildString {
            append("1) 只输出改写后的提示词正文，不要解释、不要加引号、不要加「优化后：」这类前缀；\n")
            append("2) 只优化表达，不新增用户没提的需求，不替他做技术选型或决定性取舍；\n")
            if (Cfg.promptOptKeep) {
                append("3) 保持用户原本的意图和语言（中文就写中文），不要翻译；\n")
            } else {
                val lang = Cfg.promptOptLang.trim()
                if (lang.isNotEmpty() && lang != "auto") {
                    append("3) 结果统一用「").append(lang).append("」输出，专有名词、代码标识符与命令保持原样；\n")
                }
            }
            append("4) 用户已经写清楚的部分原样保留，别改写成另一件事；\n")
            if (Cfg.promptOptNoAsk) {
                append("5) 严禁向用户提问：不要输出「请先确认」「请补充」之类反问，也不要留待确认项；")
                append("信息不足时按最简短最合理的一种理解直接改写，哪怕原文只有一两个字（比如「一」）也当成一个完整指令去补全；")
                append("实在无法理解到能改写时，就原样返回用户那句话，不解释、不反问、不道歉。\n")
            } else {
                append("5) 信息不足以判断关键点时，把待确认点作为一行「请先确认：…」写在最后，不要自己编。\n")
            }
            if (mode == AgentMode.CODE) {
                append("\n场景：代码。补全时优先写清——要改哪个文件/模块、期望行为、约束（技术栈与风格沿用仓库现状）、")
                append("验收方式（怎么验证改对了）。不要凭空指定库或版本，不确定就列为待确认。\n")
            } else {
                append("\n场景：日常任务。补全时优先写清——目标、已知背景、限制条件、期望的产出形式与长度。")
                append("不要替用户加需求，也不要写成客套话。\n")
            }
            if (Cfg.promptOptPrefOn) {
                levelRule(Cfg.promptOptLevel)?.let { append("\n篇幅档位：").append(it).append('\n') }
                toneRule(Cfg.promptOptTone)?.let { append("风格取向：").append(it).append('\n') }
            }
            val style = if (Cfg.promptOptExtraOn) Cfg.promptOptStyle.trim() else ""
            if (style.isNotEmpty()) append("\n额外的写法要求（必须遵守）：\n").append(style).append('\n')
        }
        val system = PromptStore.optimizer(rules)
        val user = buildString {
            append("运行模式：").append(modeName.ifBlank { mode.id }).append('\n')
            if (attach.isNotEmpty()) {
                append("当前附着内容（只用来理解上下文，不要写进结果）：\n")
                attach.take(12).forEach { append("- ").append(it).append('\n') }
            }
            append("原话：\n").append(src)
        }
        val pay =
            JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", system))
                put(JSONObject().put("role", "user").put("content", user))
            }
        val r = runCatching {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                LlmClient(m[0], m[1], Providers.byId(m[2]).auth, protocol = m[4])
                    .chat(m[3], pay, temperature = 0.4, tools = JSONArray())
            }
        }
        val msg = r.getOrElse { e ->
            val why = e.message?.trim().orEmpty().ifBlank { e::class.simpleName ?: "未知错误" }
            return OptResult.Failed(why.take(160))
        }
        val out = msg.optString("content").trim()
        return if (out.isBlank()) OptResult.EmptyOut else OptResult.Ok(out)
    }

    private fun levelRule(level: String): String? =
        when (level) {
            "brief" -> "极简。只保留动作与关键约束，一句话能说清就别写两句，去掉客套、背景铺垫和解释性从句。"
            "full" -> "全面。目标、背景、约束、期望产出都写全，但不要展开成教程。"
            "detail" -> "详细。在全面的基础上补出边界情况、失败处理与一个最小示例，允许比原话长。"
            else -> null
        }

    private fun toneRule(tone: String): String? =
        when (tone) {
            "strict" -> "严谨。术语精确、条件完整、避免「大概/可能/尽量」这类模糊措辞，凡是约束都写成可判定的条件。"
            "code" -> "代码。按工程需求写：改哪个文件或模块、期望行为、技术栈与风格约束、怎么验证改对了，不指定没提过的库与版本。"
            "draw" -> "绘图。写清画面主体、构图与视角、风格、镜头与光线、配色，以及分辨率与画面比例；不写技术栈。"
            "science" -> "科学。按学术表述写：变量与单位明确、步骤可复现、假设与结论分开，不给无依据的数值。"
            else -> null
        }

    fun label(): String = FnModel.label(FnModel.PROMPT_OPT)
}
