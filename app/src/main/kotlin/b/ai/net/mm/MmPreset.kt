/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-02 10:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * 作用：多模态与决策模型的「模型预设表」。
 * 每条预设 = 厂商 + 该厂商当前最新一代模型名 + 接口地址 + 协议族。
 * 设置页选中一条就同时写进 proto / base / model 三项，密钥仍需用户自己填（不动已有 Key）。
 * 表驱动：加厂商只改这里，UI 不用动。
 */

package b.ai.net.mm

/** 一条预设：选中后自动填充协议、接口地址与模型名 */
data class MmPreset(
    /** 唯一 id，存进 mm_{region}_preset 用于回显「当前选了哪条」 */
    val id: String,
    /** 厂商展示名 */
    val brand: String,
    /** 模型名（写进请求体的 model 字段） */
    val model: String,
    /** 接口根地址（不含 /images/generations 之类的具体路径） */
    val base: String,
    /** 协议族 id：openai / gemini / dashscope / volc / minimax（决策模型为 chat / responses） */
    val proto: String
) {
    /** 下拉里的一行：厂商 · 模型名 */
    val label: String get() = "$brand · $model"
} //预设条目

object MmPresets {
    /** 生图：各家当前最新的文生图 / 图像生成模型 */
    val image: List<MmPreset> = listOf(
        MmPreset("openai-gpt-image-1.5", "OpenAI", "gpt-image-1.5", "https://api.openai.com/v1", "openai"),
        MmPreset(
            "gemini-nano-banana-pro", "Google Gemini", "gemini-3-pro-image-preview",
            "https://generativelanguage.googleapis.com/v1beta", "gemini"
        ),
        MmPreset(
            "volc-seedream-5", "火山方舟", "doubao-seedream-5-0-260128",
            "https://ark.cn-beijing.volces.com/api/v3", "volc"
        ),
        MmPreset("qwen-wan2.6-t2i", "阿里通义", "wan2.6-t2i", "https://dashscope.aliyuncs.com/api/v1", "dashscope")
        // MmPreset("vbai-gpt-image-1.5", "Vbai 中转", "gpt-image-1.5", "https://ai.baiccb.cn/v1", "openai")
    )

    /** 生视频：只放本工程已实现协议的厂商（OpenAI 兼容 / 火山方舟 / 通义万相） */
    val video: List<MmPreset> = listOf(
        MmPreset("openai-sora-2-pro", "OpenAI", "sora-2-pro", "https://api.openai.com/v1", "openai"),
        MmPreset(
            "volc-seedance-1.5", "火山方舟", "doubao-seedance-1-5-pro-251215",
            "https://ark.cn-beijing.volces.com/api/v3", "volc"
        ),
        MmPreset("qwen-wan3.0", "阿里通义", "wan3.0-video", "https://dashscope.aliyuncs.com/api/v1", "dashscope")
        // MmPreset("vbai-sora-2", "Vbai 中转", "sora-2", "https://ai.baiccb.cn/v1", "openai")
    )

    /** 生语音：OpenAI 兼容 / Gemini TTS / 通义 CosyVoice / MiniMax */
    val voice: List<MmPreset> = listOf(
        MmPreset("openai-4o-mini-tts", "OpenAI", "gpt-4o-mini-tts", "https://api.openai.com/v1", "openai"),
        MmPreset(
            "gemini-2.5-pro-tts", "Google Gemini", "gemini-2.5-pro-preview-tts",
            "https://generativelanguage.googleapis.com/v1beta", "gemini"
        ),
        MmPreset("qwen-cosyvoice-v2", "阿里通义", "cosyvoice-v2", "https://dashscope.aliyuncs.com/api/v1", "dashscope"),
        MmPreset("minimax-speech-02", "MiniMax", "speech-02-hd", "https://api.minimax.chat/v1", "minimax")
        // MmPreset("vbai-4o-mini-tts", "Vbai 中转", "gpt-4o-mini-tts", "https://ai.baiccb.cn/v1", "openai")
    )

    /** 决策模型：便宜快、工具调用稳的「规划/路由」档，全部走 OpenAI 兼容 chat 协议 */
    val decision: List<MmPreset> = listOf(
        MmPreset("openai-gpt-5-mini", "OpenAI", "gpt-5-mini", "https://api.openai.com/v1", "chat"),
        MmPreset(
            "gemini-3-flash", "Google Gemini", "gemini-3-flash-preview",
            "https://generativelanguage.googleapis.com/v1beta/openai", "chat"
        ),
        MmPreset("deepseek-chat", "DeepSeek", "deepseek-chat", "https://api.deepseek.com/v1", "chat"),
        MmPreset(
            "qwen3-flash", "阿里通义", "qwen3-flash",
            "https://dashscope.aliyuncs.com/compatible-mode/v1", "chat"
        )
        // MmPreset("vbai-gpt-5-mini", "Vbai 中转", "gpt-5-mini", "https://ai.baiccb.cn/v1", "chat")
    )

    /** 按区名取预设表（区名与 Cfg.mmCfg 的第一段一致） */
    fun of(region: String): List<MmPreset> = when (region) {
        "image" -> image
        "video" -> video
        "voice" -> voice
        "decision" -> decision
        else -> emptyList()
    } //取预设表

    /** 按 id 找预设 */
    fun find(region: String, id: String): MmPreset? =
        if (id.isBlank()) null else of(region).firstOrNull { it.id == id }
} //预设表