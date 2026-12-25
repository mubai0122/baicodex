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
    )

    private val OFF_ON = listOf("关闭" to "\"disabled\"", "开启" to "\"enabled\"")
    private val OFF_ON_BOOL = listOf("关闭" to "false", "开启" to "true")
    private val LOW_MED_HIGH =
        listOf("low" to "\"low\"", "medium" to "\"medium\"", "high" to "\"high\"")
    private val LOW_HIGH = listOf("low" to "\"low\"", "high" to "\"high\"")
    // DeepSeek documents exactly low / high / max for reasoning_effort; medium and xhigh are
    // compat aliases the server maps back onto high, so they are not real tiers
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

    // Claude exposes five effort tiers; the switch itself stays on `thinking.type`
    private val CLAUDE_LEVELS =
        listOf(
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
                LOW_HIGH_MAX,
                // DeepSeek takes the tier on reasoning_effort while the toggle stays on thinking.type
                levelPath = "reasoning_effort",
            ),
            Spec("mimo", listOf("mimo"), "reasoning_effort", "\"medium\"", "\"low\"", LOW_MED_HIGH),
            Spec(
                "kimi",
                listOf("kimi", "moonshot"),
                "thinking.type",
                "\"enabled\"",
                "\"disabled\"",
                OFF_ON,
            ),
            Spec("qwen", listOf("qwen", "qwq"), "enable_thinking", "true", "false", OFF_ON_BOOL),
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
            // The GPT-5 line splits by version, so the narrowest name has to be listed first
            Spec(
                "gpt-6",
                listOf("gpt-6"),
                "reasoning_effort",
                "\"medium\"",
                "\"none\"",
                NONE_TO_MAX,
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
            Spec(
                "claude",
                listOf("claude"),
                "thinking.type",
                "\"enabled\"",
                "\"disabled\"",
                CLAUDE_LEVELS,
                // Claude effort rides on reasoning_effort in the OpenAI shaped relays we speak
                levelPath = "reasoning_effort",
            ),
            Spec(
                "gemini",
                listOf("gemini"),
                "reasoning_effort",
                "\"medium\"",
                "\"low\"",
                LOW_MED_HIGH,
            ),
            Spec("grok", listOf("grok"), "reasoning_effort", "\"medium\"", "\"low\"", LOW_HIGH),
            Spec(
                "doubao",
                listOf("doubao"),
                "thinking.type",
                "\"enabled\"",
                "\"disabled\"",
                OFF_ON,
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

    // Family id of a model name, null when no built in family claims it
    fun familyOf(model: String): String? = specOf(model)?.id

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