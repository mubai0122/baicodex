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

package b.ai.core.model.voice.asr

data class AsrPreset(
    val id: String,
    val label: String,
    val base: String,
    val models: List<String>,
    val maxMb: Int,
    val tip: String,
)

object AsrPresets {
    val all =
        listOf(
            AsrPreset(
                "openai",
                "OpenAI",
                "https://api.openai.com/v1",
                listOf("gpt-4o-transcribe", "gpt-4o-mini-transcribe", "whisper-1"),
                25,
                "单文件 25MB",
            ),
            AsrPreset(
                "groq",
                "Groq",
                "https://api.groq.com/openai/v1",
                listOf("whisper-large-v3-turbo", "whisper-large-v3", "distil-whisper-large-v3-en"),
                25,
                "单文件 25MB，速度最快",
            ),
            AsrPreset(
                "siliconflow",
                "硅基流动",
                "https://api.siliconflow.cn/v1",
                listOf("FunAudioLLM/SenseVoiceSmall"),
                0,
                "中文便宜，按音频时长计费",
            ),
            AsrPreset(
                "together",
                "Together",
                "https://api.together.xyz/v1",
                listOf("openai/whisper-large-v3"),
                0,
                "",
            ),
            AsrPreset(
                "fireworks",
                "Fireworks",
                "https://api.fireworks.ai/inference/v1",
                listOf("whisper-v3", "whisper-v3-turbo"),
                0,
                "",
            ),
            AsrPreset(
                "aliyun",
                "阿里百炼（OpenAI 兼容）",
                "https://dashscope.aliyuncs.com/compatible-mode/v1",
                listOf("qwen3-asr-flash"),
                10,
                "兼容接口只收公网音频 URL，本地录音用不了，仅作备选",
            ),
            AsrPreset(
                "local",
                "本地 whisper.cpp",
                "http://127.0.0.1:8080/v1",
                listOf("whisper-1"),
                0,
                "自建 whisper.cpp server，不联网",
            ),
            AsrPreset("custom", "自定义", "", emptyList(), 0, "baseUrl 与模型都自己填"),
        )

    fun of(id: String): AsrPreset = all.firstOrNull { it.id == id } ?: all.last()

    val rates = listOf(8000, 16000, 22050, 44100, 48000)

    val maxSecs = listOf(30, 60, 120, 300, 600)
}
