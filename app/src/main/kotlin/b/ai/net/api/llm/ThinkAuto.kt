/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22 12:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.api.llm

object ThinkAuto {

    data class Spec(
        val id: String,
        val keys: List<String>,
        val path: String,
        val on: String,
        val off: String,
        val levels: List<Pair<String, String>>,
        // Optional per level field: the toggle keeps writing `path`, a picked tier writes here
        val levelPath: String = "",
        // Family that accepts the 24 hour persistent reason mode on top of its fixed ladder
        val persistent: Boolean = false,
        // Coarse family id when a version split publishes a narrower spec of the same line
        val family: String = "",
    )

    private val OFF_ON = listOf("关闭" to "\"disabled\"", "开启" to "\"enabled\"")
    private val OFF_ON_BOOL = listOf("关闭" to "false", "开启" to "true")
    private val LOW_MED_HIGH =
        listOf("low" to "\"low\"", "medium" to "\"medium\"", "high" to "\"high\"")
    private val LOW_HIGH = listOf("low" to "\"low\"", "high" to "\"high\"")
    // Three tier ladder used by the lines that stop before xhigh, Kimi K3 and GLM 5.3 included
    private val LOW_HIGH_MAX =
        listOf("low" to "\"low\"", "high" to "\"high\"", "max" to "\"max\"")
    // GPT-5.6 exposes six tiers and rejects minimal
    private val NONE_TO_MAX =
        listOf(
            "none" to "\"none\"",
            "low" to "\"low\"",
            "medium" to "\"medium\"",
            "high" to "\"high\"",
            "xhigh" to "\"xhigh\"",
            "max" to "\"max\"",
        )

    // GPT-5.2 / 5.4 / 5.5 stop at xhigh
    private val NONE_TO_XHIGH =
        listOf(
            "none" to "\"none\"",
            "low" to "\"low\"",
            "medium" to "\"medium\"",
            "high" to "\"high\"",
            "xhigh" to "\"xhigh\"",
        )

    // GPT-5.1 stops at high
    private val NONE_TO_HIGH =
        listOf(
            "none" to "\"none\"",
            "low" to "\"low\"",
            "medium" to "\"medium\"",
            "high" to "\"high\"",
        )

    // Every tier from low up to max, the ladder shared by Claude, GPT-6 and MiniMax M4
    private val LOW_TO_MAX =
        listOf(
            "low" to "\"low\"",
            "medium" to "\"medium\"",
            "high" to "\"high\"",
            "xhigh" to "\"xhigh\"",
            "max" to "\"max\"",
        )

    // Gemini 3 publishes a minimal tier below low
    private val MINIMAL_TO_HIGH =
        listOf(
            "minimal" to "\"minimal\"",
            "low" to "\"low\"",
            "medium" to "\"medium\"",
            "high" to "\"high\"",
        )

    // Grok 4.6 and 4.7 stop at xhigh
    private val LOW_MED_HIGH_XHIGH =
        listOf(
            "low" to "\"low\"",
            "medium" to "\"medium\"",
            "high" to "\"high\"",
            "xhigh" to "\"xhigh\"",
        )

    // Claude Opus 4.6 and Sonnet 4.6 ship no xhigh tier
    private val LOW_MED_HIGH_MAX =
        listOf(
            "low" to "\"low\"",
            "medium" to "\"medium\"",
            "high" to "\"high\"",
            "max" to "\"max\"",
        )

    // Doubao Seed 2.2 Turbo publishes none, low, high and max with no medium step
    private val NONE_LOW_HIGH_MAX =
        listOf(
            "none" to "\"none\"",
            "low" to "\"low\"",
            "high" to "\"high\"",
            "max" to "\"max\"",
        )

    // Qwen 3.8 publishes low, medium and xhigh with no high step in between
    private val LOW_MED_XHIGH =
        listOf(
            "low" to "\"low\"",
            "medium" to "\"medium\"",
            "xhigh" to "\"xhigh\"",
        )

    // Grok 4.3 only documents none, low and medium as real tiers
    private val NONE_LOW_MED =
        listOf(
            "none" to "\"none\"",
            "low" to "\"low\"",
            "medium" to "\"medium\"",
        )

    // Qwen 4 drops the medium step and jumps from low to xhigh
    private val LOW_HIGH_XHIGH =
        listOf(
            "low" to "\"low\"",
            "high" to "\"high\"",
            "xhigh" to "\"xhigh\"",
        )

    // Mistral Medium 3.5 and Small 4 only document none and high
    private val NONE_HIGH = listOf("none" to "\"none\"", "high" to "\"high\"")

    // GLM 5.2 walks none up to max with a minimal step included
    private val NONE_MINIMAL_TO_MAX =
        listOf(
            "none" to "\"none\"",
            "minimal" to "\"minimal\"",
            "low" to "\"low\"",
            "medium" to "\"medium\"",
            "high" to "\"high\"",
            "xhigh" to "\"xhigh\"",
            "max" to "\"max\"",
        )

    private val SPECS: List<Spec> =
        listOf(
            Spec(
                "deepseek",
                listOf("deepseek"),
                "thinking.type",
                "\"enabled\"",
                "\"disabled\"",
                LOW_TO_MAX,
                // All five names are accepted on the wire while the server folds medium and xhigh
                // onto high, so the ladder stays five wide and only max buys more depth
                levelPath = "reasoning_effort",
            ),
            // MiMo accepts the whole effort enum on the wire and only none stops thinking, so it
            // carries the same five tier ladder as every other current vendor
            Spec("mimo", listOf("mimo"), "reasoning_effort", "\"medium\"", "\"low\"", LOW_TO_MAX),
            // Kimi K3.2 Flash publishes the full five tier ladder and still cannot stop thinking
            Spec(
                "kimi-k3.2",
                listOf("kimi-k3.2"),
                "reasoning_effort",
                "\"max\"",
                "\"low\"",
                LOW_TO_MAX,
                family = "kimi",
            ),
            // Kimi K3 dropped the thinking toggle for an effort field and can no longer stop thinking
            Spec(
                "kimi-k3",
                listOf("kimi-k3"),
                "reasoning_effort",
                "\"high\"",
                "\"low\"",
                LOW_HIGH_MAX,
                family = "kimi",
            ),
            Spec(
                "kimi",
                listOf("kimi", "moonshot"),
                "thinking.type",
                "\"enabled\"",
                "\"disabled\"",
                OFF_ON,
            ),
            // Qwen 4 folds minimal onto low and medium onto high, so only three names stay real
            Spec(
                "qwen4",
                listOf("qwen4", "qwen-4"),
                "enable_thinking",
                "true",
                "false",
                LOW_HIGH_XHIGH,
                levelPath = "reasoning_effort",
                family = "qwen",
            ),
            // Qwen 3.8 keeps the boolean toggle and takes the effort tier on reasoning_effort
            Spec(
                "qwen3.8",
                listOf("qwen3.8"),
                "enable_thinking",
                "true",
                "false",
                LOW_MED_XHIGH,
                levelPath = "reasoning_effort",
                family = "qwen",
            ),
            Spec("qwen", listOf("qwen", "qwq"), "enable_thinking", "true", "false", OFF_ON_BOOL),
            // GLM 5.2 still accepts an explicit off state and publishes seven effort tiers
            Spec(
                "glm-5.2",
                listOf("glm-5.2"),
                "thinking.type",
                "\"enabled\"",
                "\"disabled\"",
                NONE_MINIMAL_TO_MAX,
                levelPath = "reasoning_effort",
                family = "glm",
            ),
            // GLM 5.3 and newer always think, so the closed state falls back to the lowest tier
            Spec(
                "glm-5.3",
                listOf("glm-5.3", "glm-5.4"),
                "reasoning_effort",
                "\"high\"",
                "\"low\"",
                LOW_HIGH_MAX,
                family = "glm",
            ),
            Spec(
                "glm",
                listOf("glm", "chatglm"),
                "thinking.type",
                "\"enabled\"",
                "\"disabled\"",
                OFF_ON,
            ),
            Spec(
                "o-series",
                listOf("o1", "o3", "o4"),
                "reasoning_effort",
                "\"medium\"",
                "\"low\"",
                LOW_MED_HIGH,
            ),
            // The GPT-6 line splits by version, so the narrowest name has to be listed first
            // GPT-6.1 Terra still accepts none while the rest of the 6.1 to 6.3 line refuses it
            Spec(
                "gpt-6.1-terra",
                listOf("gpt-6.1-terra", "gpt-6-1-terra"),
                "reasoning_effort",
                "\"medium\"",
                "\"none\"",
                NONE_TO_MAX,
                persistent = true,
                family = "gpt-6",
            ),
            // GPT-6.1 to 6.3 refuse the none effort, so closing falls back to the lowest tier
            Spec(
                "gpt-6.1-6.3",
                listOf("gpt-6.3", "gpt-6.2", "gpt-6.1"),
                "reasoning_effort",
                "\"medium\"",
                "\"low\"",
                LOW_TO_MAX,
                persistent = true,
                family = "gpt-6",
            ),
            Spec(
                "gpt-6",
                listOf("gpt-6"),
                "reasoning_effort",
                "\"medium\"",
                "\"none\"",
                NONE_TO_MAX,
                persistent = true,
            ),
            Spec(
                "gpt-5.6",
                listOf("gpt-5.6"),
                "reasoning_effort",
                "\"medium\"",
                "\"none\"",
                NONE_TO_MAX,
            ),
            Spec(
                "gpt-5.5",
                listOf("gpt-5.5", "gpt-5.4", "gpt-5.2", "codex-max"),
                "reasoning_effort",
                "\"medium\"",
                "\"none\"",
                NONE_TO_XHIGH,
            ),
            Spec(
                "gpt-5.1",
                listOf("gpt-5.1"),
                "reasoning_effort",
                "\"medium\"",
                "\"none\"",
                NONE_TO_HIGH,
            ),
            Spec(
                "gpt-5",
                listOf("gpt-5"),
                "reasoning_effort",
                "\"medium\"",
                "\"minimal\"",
                LOW_MED_HIGH,
            ),
            // Claude Opus 4.6 and Sonnet 4.6 stop one tier below max and ship no xhigh
            Spec(
                "claude-4.6",
                listOf("claude-opus-4-6", "claude-sonnet-4-6", "opus-4-6", "sonnet-4-6"),
                "thinking.type",
                "\"enabled\"",
                "\"disabled\"",
                LOW_MED_HIGH_MAX,
                levelPath = "reasoning_effort",
                family = "claude",
            ),
            // Claude 4.5 ships the off to high ladder without a max step
            Spec(
                "claude-4.5",
                listOf("claude-opus-4-5", "claude-sonnet-4-5", "opus-4-5", "sonnet-4-5"),
                "thinking.type",
                "\"enabled\"",
                "\"disabled\"",
                LOW_MED_HIGH,
                levelPath = "reasoning_effort",
                family = "claude",
            ),
            Spec(
                "claude",
                listOf("claude"),
                "thinking.type",
                "\"enabled\"",
                "\"disabled\"",
                LOW_TO_MAX,
                // Claude effort rides on reasoning_effort in the OpenAI shaped relays we speak
                levelPath = "reasoning_effort",
            ),
            // Gemini 3.1 Pro and the 3.7 / 3.8 Flash line drop the minimal tier
            Spec(
                "gemini-3.1-pro",
                listOf("gemini-3.1-pro", "gemini-3-1-pro"),
                "reasoning_effort",
                "\"high\"",
                "\"low\"",
                LOW_MED_HIGH,
                family = "gemini",
            ),
            Spec(
                "gemini-3.7",
                listOf("gemini-3.7", "gemini-3-7", "gemini-3.8", "gemini-3-8"),
                "reasoning_effort",
                "\"high\"",
                "\"low\"",
                LOW_MED_HIGH,
                family = "gemini",
            ),
            // Gemini 3 published a minimal tier below low and defaults to high
            Spec(
                "gemini-3",
                listOf("gemini-3"),
                "reasoning_effort",
                "\"high\"",
                "\"low\"",
                MINIMAL_TO_HIGH,
                family = "gemini",
            ),
            Spec(
                "gemini",
                listOf("gemini"),
                "reasoning_effort",
                "\"medium\"",
                "\"low\"",
                LOW_MED_HIGH,
            ),
            // Grok splits by version: 4.6 and 4.7 reach xhigh, 4.3 still accepts none
            Spec(
                "grok-4.6",
                listOf("grok-4.6", "grok-4.7"),
                "reasoning_effort",
                "\"high\"",
                "\"low\"",
                LOW_MED_HIGH_XHIGH,
                family = "grok",
            ),
            Spec(
                "grok-4.5",
                listOf("grok-4.5"),
                "reasoning_effort",
                "\"high\"",
                "\"low\"",
                LOW_MED_HIGH,
                family = "grok",
            ),
            Spec(
                "grok-4.3",
                listOf("grok-4.3", "grok-4-3"),
                "reasoning_effort",
                "\"medium\"",
                "\"none\"",
                NONE_LOW_MED,
                family = "grok",
            ),
            Spec("grok", listOf("grok"), "reasoning_effort", "\"medium\"", "\"low\"", LOW_HIGH),
            // Doubao splits by release: Seed 2.1 ships minimal to high and stops on enabled or
            // disabled, Seed 2.0 spells its closed state as minimal
            Spec(
                "doubao-seed-2-1",
                listOf("doubao-seed-2-1", "doubao-seed-2.1", "doubao-seed-evolving"),
                "thinking.type",
                "\"enabled\"",
                "\"disabled\"",
                MINIMAL_TO_HIGH,
                levelPath = "reasoning_effort",
                family = "doubao",
            ),
            Spec(
                "doubao-seed-2-0",
                listOf("doubao-seed-2-0", "doubao-seed-2.0"),
                "thinking.type",
                "\"enabled\"",
                "\"minimal\"",
                LOW_MED_HIGH,
                levelPath = "reasoning_effort",
                family = "doubao",
            ),
            // Seed 2.2 Turbo publishes none, low, high and max
            Spec(
                "doubao-seed-2-2",
                listOf("doubao-seed-2-2", "doubao-seed-2.2"),
                "thinking.type",
                "\"enabled\"",
                "\"none\"",
                NONE_LOW_HIGH_MAX,
                levelPath = "reasoning_effort",
                family = "doubao",
            ),
            // A doubao name that carries no release stamp falls back to the Seed 2.1 ladder
            Spec(
                "doubao",
                listOf("doubao"),
                "thinking.type",
                "\"enabled\"",
                "\"disabled\"",
                MINIMAL_TO_HIGH,
                levelPath = "reasoning_effort",
            ),
            // MiniMax M4 and M3.1 Flash always think and default to the max depth
            Spec(
                "minimax-m4",
                listOf("minimax-m4", "minimax-m3.1"),
                "reasoning_effort",
                "\"max\"",
                "\"low\"",
                LOW_TO_MAX,
                family = "minimax",
            ),
            Spec(
                "minimax-m3",
                listOf("minimax-m3"),
                "thinking.type",
                "\"enabled\"",
                "\"disabled\"",
                OFF_ON,
                family = "minimax",
            ),
            // Mistral Large 4 walks low to high, Medium 3.5 and Small 4 only document none and high
            Spec(
                "mistral-large-4",
                listOf("mistral-large-4"),
                "reasoning_effort",
                "\"high\"",
                "\"none\"",
                LOW_MED_HIGH,
                family = "mistral",
            ),
            Spec(
                "mistral-medium",
                listOf("mistral-medium-3", "mistral-small-2603", "mistral-small-4"),
                "reasoning_effort",
                "\"high\"",
                "\"none\"",
                NONE_HIGH,
                family = "mistral",
            ),
            Spec(
                "mistral",
                listOf("mistral"),
                "reasoning_effort",
                "\"high\"",
                "\"none\"",
                LOW_MED_HIGH,
            ),
            Spec(
                "hunyuan",
                listOf("hunyuan"),
                "thinking.type",
                "\"enabled\"",
                "\"disabled\"",
                OFF_ON,
            ),
            Spec("ernie", listOf("ernie"), "enable_thinking", "true", "false", OFF_ON_BOOL),
            Spec(
                "local",
                listOf("llama", "ollama", "vllm"),
                "reasoning_effort",
                "\"medium\"",
                "\"low\"",
                LOW_MED_HIGH,
            ),
        )

    private fun specOf(model: String): Spec? {
        val m = model.trim().lowercase()
        if (m.isEmpty()) return null
        return SPECS.firstOrNull { s -> s.keys.any { m.contains(it) } }
    }

    // Family ladder published by the spec table, empty when the name belongs to no known family
    fun ladderOf(model: String): List<String> = specOf(model)?.levels?.map { it.first }.orEmpty()

    // Family id of a model name, null when no built in family claims it. A version split spec
    // names the coarse family it belongs to, so the versioned names still answer as their line
    fun familyOf(model: String): String? =
        specOf(model)?.let { it.family.ifBlank { it.id } }
    // Family that accepts the persistent reason mode, false for every other name
    fun persistent(model: String): Boolean = specOf(model)?.persistent == true

    fun fieldOf(model: String): String? = specOf(model)?.path

    fun idOf(model: String): String? = specOf(model)?.id

    fun rule(model: String): ThinkRules.Rule? = specOf(model)?.let { toRule(it) }

    fun rules(): List<ThinkRules.Rule> = SPECS.map { toRule(it) }

    private fun toRule(s: Spec): ThinkRules.Rule =
        ThinkRules.Rule(
            id = "auto-" + s.id,
            on = true,
            match = "contains",
            pattern = s.keys.joinToString(", "),
            path = s.path,
            onValue = s.on,
            offValue = s.off,
            levels = s.levels.map { (label, value) -> thinkLevel(label, value, s) },
        )

    private fun thinkLevel(label: String, value: String, s: Spec): ThinkRules.Level =
        // A picked tier writes the per model field when one is declared, otherwise the toggle path
        ThinkRules.Level(label = label, path = s.levelPath, value = value)
}