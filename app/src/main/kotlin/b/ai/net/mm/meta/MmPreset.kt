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

package b.ai.net.mm.meta

data class MmPreset(
    val id: String,
    val brand: String,
    val model: String,
    val base: String,
    val proto: String,
) {
    val label: String
        get() = "$brand · $model"
}

object MmPresets {
    val image: List<MmPreset> =
        listOf(
            MmPreset(
                "openai-gpt-image-1.5",
                "OpenAI",
                "gpt-image-1.5",
                "https://api.openai.com/v1",
                "openai",
            ),
            MmPreset(
                "gemini-nano-banana-pro",
                "Google Gemini",
                "gemini-3-pro-image-preview",
                "https://generativelanguage.googleapis.com/v1beta",
                "gemini",
            ),
            MmPreset(
                "volc-seedream-5",
                "火山方舟",
                "doubao-seedream-5-0-260128",
                "https://ark.cn-beijing.volces.com/api/v3",
                "volc",
            ),
            MmPreset(
                "qwen-wan2.6-t2i",
                "阿里通义",
                "wan2.6-t2i",
                "https://dashscope.aliyuncs.com/api/v1",
                "dashscope",
            ),
        )

    val video: List<MmPreset> =
        listOf(
            MmPreset(
                "openai-sora-2-pro",
                "OpenAI",
                "sora-2-pro",
                "https://api.openai.com/v1",
                "openai",
            ),
            MmPreset(
                "volc-seedance-1.5",
                "火山方舟",
                "doubao-seedance-1-5-pro-251215",
                "https://ark.cn-beijing.volces.com/api/v3",
                "volc",
            ),
            MmPreset(
                "qwen-wan3.0",
                "阿里通义",
                "wan3.0-video",
                "https://dashscope.aliyuncs.com/api/v1",
                "dashscope",
            ),
        )

    val voice: List<MmPreset> =
        listOf(
            MmPreset(
                "openai-4o-mini-tts",
                "OpenAI",
                "gpt-4o-mini-tts",
                "https://api.openai.com/v1",
                "openai",
            ),
            MmPreset(
                "gemini-2.5-pro-tts",
                "Google Gemini",
                "gemini-2.5-pro-preview-tts",
                "https://generativelanguage.googleapis.com/v1beta",
                "gemini",
            ),
            MmPreset(
                "qwen-cosyvoice-v2",
                "阿里通义",
                "cosyvoice-v2",
                "https://dashscope.aliyuncs.com/api/v1",
                "dashscope",
            ),
            MmPreset(
                "minimax-speech-02",
                "MiniMax",
                "speech-02-hd",
                "https://api.minimax.chat/v1",
                "minimax",
            ),
        )

    val decision: List<MmPreset> =
        listOf(
            MmPreset(
                "openai-gpt-5-mini",
                "OpenAI",
                "gpt-5-mini",
                "https://api.openai.com/v1",
                "chat",
            ),
            MmPreset(
                "gemini-3-flash",
                "Google Gemini",
                "gemini-3-flash-preview",
                "https://generativelanguage.googleapis.com/v1beta/openai",
                "chat",
            ),
            MmPreset(
                "deepseek-chat",
                "DeepSeek",
                "deepseek-chat",
                "https://api.deepseek.com/v1",
                "chat",
            ),
            MmPreset(
                "qwen3-flash",
                "阿里通义",
                "qwen3-flash",
                "https://dashscope.aliyuncs.com/compatible-mode/v1",
                "chat",
            ),
        )

    fun of(region: String): List<MmPreset> =
        when (region) {
            "image" -> image
            "video" -> video
            "voice" -> voice
            "decision" -> decision
            else -> emptyList()
        }

    fun find(region: String, id: String): MmPreset? =
        if (id.isBlank()) null else of(region).firstOrNull { it.id == id }
}
