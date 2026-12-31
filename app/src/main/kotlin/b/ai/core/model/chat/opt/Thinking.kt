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

package b.ai.core.model.chat.opt

import b.ai.core.cfg.app.Cfg
import b.ai.net.api.llm.think.ThinkAuto
import b.ai.net.api.llm.think.ThinkCaps
import b.ai.net.api.llm.think.ThinkRules
object Thinking {
    // Models whose family exposes the 24 hour persistent reason mode
    fun persistent(model: String): Boolean = model.isNotBlank() && ThinkAuto.persistent(model)


    private val NOT_THINK =
        listOf(
            "deepseek-chat",
            "-instruct",
            "embed",
            "rerank",
            "tts",
            "whisper",
            "dall-e",
            "moderation",
        )

    private val THINK_KEYS =
        listOf(
            "deepseek-reasoner",
            "deepseek-r1",
            // The flash line has no reasoner suffix, so the family name has to carry it
            "deepseek-flash",
            "reasoner",
            "o1",
            "o3",
            "o4",
            "gpt-5",
            "-reasoning",
            "thinking",
            "qwen3",
            "qwq",
            "glm-4.5",
            "glm-4.6",
            "glm-z1",
            "kimi-k2-thinking",
            "kimi-thinking",
            "gemini-2.5",
            "gemini-3",
        )

    fun supported(providerId: String, model: String): Boolean {
        val m = model.lowercase()

        if (model.isNotBlank() && ThinkRules.hit(model) != null) return true
        if (model.isBlank()) return false

        if (NOT_THINK.any { m.contains(it) }) return false

        // A catalog that publishes a real ladder for this model settles the question on its own
        if (ThinkCaps.ladder(Cfg.baseUrl, model).isNotEmpty()) return true

        val pid = providerId.lowercase()
        return THINK_KEYS.any { m.contains(it) || pid.contains(it) }
    }
}