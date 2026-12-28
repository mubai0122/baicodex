/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:15
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * 思考强度档位表（与手机端 core/model/chat/Effort.kt 同规则）
 */

package b.ai.desktop.data

object Effort {
    /** 等级顺序：用来把历史档位映射到当前模型认的档位 */
    private val RANK = listOf("none", "minimal", "low", "medium", "high", "xhigh", "max")

    /** 最保守的三档：绝大多数中转站都认 */
    private val SAFE = listOf("low", "medium", "high")

    /**
     * 按厂商与型号给档位表。
     * @param model 模型名（Windows MVP 只有展示名，例如 deepseek-chat / gpt-4o）
     * @param providerId 来源标识，可为空
     * @param custom 配置里手填的档位（逗号分隔），非空时以它为准
     */
    fun levels(model: String, providerId: String = "", custom: String = ""): List<String> {
        val own = custom.split(',', '，').map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        if (own.isNotEmpty()) return own.distinct()

        val pid = providerId.lowercase()
        val m = model.lowercase()
        // DeepSeek and MiMo both publish the five tier ladder every current vendor ships
        if (pid.contains("deepseek") || m.contains("deepseek")) return FULL_FIVE
        if (m.contains("mimo") || pid.contains("mimo")) return FULL_FIVE

        // Version split vendors come first, so the narrowest name wins the lookup
        versionSplit(m)?.let { return it }

        val openai = pid.contains("openai") || m.startsWith("gpt-") || m.startsWith("o1") ||
            m.startsWith("o3") || m.startsWith("o4") || m.contains("codex")
        if (openai) return when {
            m.contains("gpt-6") || m.contains("5.6") -> FULL_FIVE
            m.contains("5.2") || m.contains("5.4") || m.contains("5.5") || m.contains("codex-max") ->
                listOf("none", "low", "medium", "high", "xhigh")

            m.contains("5.1") -> listOf("none", "low", "medium", "high")
            m.contains("gpt-5") -> listOf("minimal", "low", "medium", "high")
            else -> SAFE
        }

        // Every remaining vendor publishes its own ladder, an unknown name keeps the safe three
        return vendor(m, pid) ?: SAFE
    }

    private val FULL_FIVE = listOf("low", "medium", "high", "xhigh", "max")

    // Vendors that split one ladder across releases; the versioned name decides the rung count
    private fun versionSplit(m: String): List<String>? =
        when {
            // GPT-6.1 Terra is the one 6.1 sibling that still accepts none
            m.contains("gpt-6.1-terra") || m.contains("gpt-6-1-terra") ->
                listOf("none", "low", "medium", "high", "xhigh", "max")

            m.contains("gpt-6.3") || m.contains("gpt-6.2") || m.contains("gpt-6.1") -> FULL_FIVE
            // Claude Opus 4.6 and Sonnet 4.6 ship no xhigh tier
            m.contains("claude-opus-4-6") || m.contains("claude-sonnet-4-6") ||
                m.contains("opus-4-6") || m.contains("sonnet-4-6") ->
                listOf("low", "medium", "high", "max")

            // Claude 4.5 stops one tier below max
            m.contains("claude-opus-4-5") || m.contains("claude-sonnet-4-5") ||
                m.contains("opus-4-5") || m.contains("sonnet-4-5") ->
                listOf("low", "medium", "high")

            m.contains("claude") -> FULL_FIVE
            // Gemini 3.1 Pro and the 3.7 / 3.8 Flash line drop the minimal tier and start on low
            m.contains("gemini-3.1-pro") || m.contains("gemini-3-1-pro") ||
                m.contains("gemini-3.7") || m.contains("gemini-3-7") ||
                m.contains("gemini-3.8") || m.contains("gemini-3-8") -> SAFE

            m.contains("gemini-3") -> listOf("minimal", "low", "medium", "high")
            m.contains("grok-4.6") || m.contains("grok-4.7") -> listOf("low", "medium", "high", "xhigh")
            m.contains("grok-4.5") -> listOf("low", "medium", "high")
            // Grok 4.3 only documents none, low and medium as real tiers
            m.contains("grok-4.3") || m.contains("grok-4-3") -> listOf("none", "low", "medium")
            m.contains("grok-4") -> listOf("low", "high")
            // Kimi K3 dropped the toggle and walks the three step ladder
            m.contains("kimi-k3.2") -> FULL_FIVE
            m.contains("kimi-k3") -> listOf("low", "high", "max")
            // Qwen 4 jumps from low to xhigh with no medium step
            m.contains("qwen4") || m.contains("qwen-4") -> listOf("low", "high", "xhigh")
            m.contains("qwen3.8") -> listOf("low", "medium", "xhigh")
            m.contains("glm-5.3") || m.contains("glm-5.4") -> listOf("low", "high", "max")
            m.contains("glm-5.2") -> listOf("none", "minimal", "low", "medium", "high", "xhigh", "max")
            // MiniMax M4 and M3.1 Flash always think and walk the full ladder
            m.contains("minimax-m4") || m.contains("minimax-m3.1") -> FULL_FIVE
            m.contains("mistral-large-4") -> listOf("low", "medium", "high")
            m.contains("mistral-medium-3") || m.contains("mistral-small") -> listOf("none", "high")
            else -> null
        }

    // Vendors whose ladder is flat across their whole line
    private fun vendor(m: String, pid: String): List<String>? =
        when {
            // Doubao splits by Seed release, so the versioned name is checked first
            m.contains("doubao-seed-2-2") || m.contains("doubao-seed-2.2") ->
                listOf("none", "low", "high", "max")

            m.contains("doubao-seed-2-0") || m.contains("doubao-seed-2.0") -> SAFE
            m.contains("doubao") || pid.contains("doubao") || pid.contains("volces") ->
                listOf("minimal", "low", "medium", "high")

            m.contains("qwen") || m.contains("qwq") || pid.contains("dashscope") -> SAFE
            m.contains("kimi") || m.contains("moonshot") || pid.contains("moonshot") -> SAFE
            m.contains("glm") || m.contains("chatglm") || pid.contains("zhipu") -> SAFE
            m.contains("gemini") || pid.contains("gemini") -> SAFE
            m.contains("minimax") -> SAFE
            m.contains("mistral") -> listOf("low", "medium", "high")
            m.contains("grok") || pid.contains("xai") -> listOf("low", "high")
            else -> null
        }

    /** 把历史档位落到当前表上：优先精确命中，其次取第一个不低于它的档位，最后落到最高档 */
    fun indexOf(levels: List<String>, effort: String): Int {
        if (levels.isEmpty()) return 0
        val want = effort.lowercase()
        val hit = levels.indexOf(want)
        if (hit >= 0) return hit
        val wantRank = RANK.indexOf(want).let { if (it < 0) RANK.indexOf("medium") else it }
        val up = levels.firstOrNull { level ->
            RANK.indexOf(level).let { if (it < 0) 0 else it } >= wantRank
        }
        return levels.indexOf(up ?: levels.last())
    }
}