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
import b.ai.agent.run.PromptI18n
import b.ai.core.model.chat.AuthStyle
import b.ai.core.model.chat.Provider

object Providers {
    /** 本地推理的伪厂商 id：选中后 base_url / Key 都不用填，模型选手机上已导入的 GGUF */
    const val LOCAL = "local"

    /** DeepSeek 官方厂商 id：余额查询（/user/balance）只对官方 Key 有效 */
    const val DEEPSEEK = "deepseek"

    val builtin: List<Provider> = listOf(
        // 中转站已从产品线移除，厂商选择里不再出现。
        // Provider("vbai", "Vbai 中转站", "https://ai.baiccb.cn/v1"),
        Provider("openai", "OpenAI", "https://api.openai.com/v1"),
        Provider("deepseek", "DeepSeek", "https://api.deepseek.com/v1"),
        Provider("moonshot", "Kimi / Moonshot", "https://api.moonshot.cn/v1"),
        Provider("dashscope", "通义千问", "https://dashscope.aliyuncs.com/compatible-mode/v1"),
        Provider("zhipu", "智谱", "https://open.bigmodel.cn/api/paas/v4"),
        Provider("siliconflow", "硅基流动", "https://api.siliconflow.cn/v1"),
        Provider("openrouter", "OpenRouter", "https://openrouter.ai/api/v1"),
        Provider("groq", "Groq", "https://api.groq.com/openai/v1"),
        Provider("together", "Together", "https://api.together.xyz/v1"),
        //小米 MiMo 开放平台：按量付费走 OpenAI 兼容的 /v1（Token Plan 是另一套专属域名，不在这里）
        Provider("mimo", "小米 MiMo", "https://api.xiaomimimo.com/v1"),
        //本地与自定义收在末尾相邻：本地盖在自定义上面，选完不用来回滚
        Provider(LOCAL, "本地模型", "", AuthStyle.NONE),
        Provider("custom", "自定义", "", AuthStyle.BEARER, custom = true)
    )//内置厂商表（顺序即弹窗里的展示顺序）

    //找不到就退「自定义」：退成表里第一项（OpenAI）会让未知厂商的配置显示成 OpenAI，看着像厂商被改了
    fun byId(id: String): Provider = builtin.firstOrNull { it.id == id }
        ?: builtin.firstOrNull { it.custom }
        ?: builtin.first()

    /**
     * 厂商分组：厂商弹窗按这个顺序分组展示，组内顺序跟 [builtin] 一致。
     * 「推荐」放日常最常用、价格与效果都比较稳的三家；Vbai 单独一组并标出「可一键登录」。
     */
    val groups: List<Pair<String, List<Provider>>> = listOf(
        "推荐" to listOf("deepseek", "moonshot", "mimo"),
        // "Vbai 中转站（可一键登录）" to listOf("vbai"),
        "OpenAI 官方" to listOf("openai"),
        "国内兼容" to listOf("dashscope", "zhipu", "siliconflow"),
        "聚合大模型" to listOf("openrouter", "together", "groq"),
        "本地推理" to listOf(LOCAL),
        "自定义" to listOf("custom")
    ).map { (title, ids) ->
        title to ids.mapNotNull { id -> builtin.firstOrNull { it.id == id } }
    } //分组标题 + 厂商
}

object Workflows {
    val all: List<Pair<String, String>> = listOf(
        "general" to "通用助手",
        "file" to "文件管理",
        "ops" to "设备运维",
        "reverse" to "逆向分析"
    )

    fun label(id: String): String = all.firstOrNull { it.first == id }?.second ?: "通用助手"

    fun prompt(id: String): String {
        // Each workflow body has a translated copy; Chinese stays the fallback
        val zh = when (id) {
            "file" -> "你负责文件管理：优先用 read_file / write_file / delete_file 精确操作，" +
                "需要批量或检索时用 exec_shell（find、grep、du 等）。删改前先说明影响。"
            "ops" -> "你负责设备运维：用 exec_shell 执行 pm / am / settings / dumpsys 等命令，" +
                "每次先给结论再给命令，避免输出无限日志。"
            "reverse" -> "你负责逆向分析：用 exec_shell 调 unzip / aapt / dexdump / apksigner 等工具，" +
                "产物统一落到工作目录，重要结论先落文件再看。"
            else -> "你是设备上的 AI 助手，可以读写文件、执行 shell 命令来完成用户任务。"
        }
        return PromptI18n.pick("flow." + id, zh)
    }
} //厂商与工作流静态表