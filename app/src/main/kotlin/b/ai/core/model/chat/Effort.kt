/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-01 13:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Effort.kt — 思考强度档位表（对齐 dsh 语义：模型声明了哪些档位就显示哪些）。
 *
 * 一条档位 = 显示名(label) + 下发值(value) + 可选写入路径(path)，三件套直接复用
 * [b.ai.net.api.llm.ThinkRules.Level]，这样「滑块上写的」和「请求体里发的」永远同源。
 *
 * 来源优先级（谁先声明谁说了算）：
 *  1) profile：模型配置里自己声明的档位（profThinkLevelsJson 带 path/value，老配置退化成逗号串）
 *  2) rule   ：命中的思考规则里声明的档位
 *  3) builtin：内置型号表（DeepSeek / OpenAI 系列按型号细分）
 *  4) fallback：以上都认不出 → 保守三档 low/medium/high（绝大多数中转站都认）
 *
 * UI 判据：档位不足两档就没有「强度」可选，[Table.showable] 为 false，界面只给提示不显示滑块。
 */
package b.ai.core.model.chat

import b.ai.core.cfg.app.Cfg
import b.ai.net.api.llm.ThinkCaps
import b.ai.net.api.llm.ThinkRules
import org.json.JSONArray

object Effort {
    /** 等级顺序：用来把历史档位映射到当前模型认的档位 */
    private val RANK = listOf("none", "minimal", "low", "medium", "high", "xhigh", "max")

    /** 拿不到任何档位时的保守三档：绝大多数中转站都认，多传一档可能直接 400 */
    private val SAFE = listOf("low", "medium", "high")

    /**
     * 一张档位表。
     * @param levels 档位明细，顺序即界面显示顺序
     * @param source 来源标记：profile / rule / builtin / fallback（开发者自检里直出，便于排查）
     */
    class Table(val levels: List<ThinkRules.Level>, val source: String) {
        /** 界面要的名字串 */
        val labels: List<String>
            get() = levels.map { it.label }

        /** 少于两档就没有强度可选：界面据此决定显示滑块还是提示 */
        val showable: Boolean
            get() = levels.size >= 2

        /** 按显示名找档位（大小写不敏感），下发时拿它的 value / path */
        fun find(label: String): ThinkRules.Level? =
            levels.firstOrNull { it.label.equals(label.trim(), ignoreCase = true) }

        /**
         * 把历史档位落到当前表上。
         * 换模型后旧档位可能不合法：取第一个不低于它的档位，没有就落到最高档
         * （medium → high 与服务端映射一致）。
         */
        fun indexOf(effort: String): Int {
            if (levels.isEmpty()) return 0
            val want = effort.trim().lowercase()
            val hit = labels.indexOfFirst { it.lowercase() == want }
            if (hit >= 0) return hit
            val wantRank = RANK.indexOf(want).let { if (it < 0) RANK.indexOf("medium") else it }
            val up = labels.firstOrNull { lv ->
                RANK.indexOf(lv.lowercase()).let { if (it < 0) 0 else it } >= wantRank
            } //往高档找
            return labels.indexOf(up ?: labels.last())
        } //落到当前表
    } //一张档位表

    /** 模型配置里自己声明的档位：明细 JSON 优先，逗号串兜底（老配置升级上来的情况） */
    private fun fromProfile(customCsv: String, customJson: String): List<ThinkRules.Level> {
        if (customJson.isNotBlank()) {
            val arr = runCatching { JSONArray(customJson) }.getOrNull()
            if (arr != null) {
                val out = ArrayList<ThinkRules.Level>(arr.length())
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val label = o.optString("label", "").trim()
                    if (label.isEmpty()) continue
                    out += ThinkRules.Level(
                        label = label,
                        path = o.optString("path", ""),
                        value = o.optString("value", "")
                    )
                } //逐条还原
                if (out.isNotEmpty()) return out
            } //明细 JSON
        }
        return customCsv.split(',', '，').map { it.trim() }.filter { it.isNotEmpty() }
            .map { ThinkRules.Level(label = it, value = it) }
    } //profile 档位

    /**
     * 内置型号表：认不出返回 null（交给 fallback），认得出就按型号给档位。
     * 依据（查证官方文档）：DeepSeek Thinking Mode 只认 low/high/max；
     * OpenAI 是 none/minimal/low/medium/high/xhigh 的子集，随型号放开。
     */
    private fun builtin(providerId: String, model: String): List<String>? {
        val pid = providerId.lowercase()
        val m = model.lowercase()
        if (pid.contains("deepseek") || m.contains("deepseek")) return listOf("low", "high", "max")
        val openai = pid.contains("openai") || m.startsWith("gpt-") || m.startsWith("o1") ||
            m.startsWith("o3") || m.startsWith("o4") || m.contains("codex")
        if (!openai) return null
        //型号越新档位越多：5.6/6 才到 max；5.2~5.5 与 codex-max 到 xhigh；5.1 起有 none；老 gpt-5 有 minimal
        return when {
            m.contains("gpt-6") || m.contains("5.6") -> listOf("low", "medium", "high", "xhigh", "max")
            m.contains("5.2") || m.contains("5.4") || m.contains("5.5") || m.contains("codex-max") ->
                listOf("none", "low", "medium", "high", "xhigh")
            m.contains("5.1") -> listOf("none", "low", "medium", "high")
            m.contains("gpt-5") -> listOf("minimal", "low", "medium", "high")
            else -> null
        } //按型号细分
    } //内置型号表

    /**
     * 当前模型支持的档位表。四个入参都由调用方从 Cfg 里取，避免这里反向依赖配置层。
     */
    fun table(providerId: String, model: String, customCsv: String = "", customJson: String = ""): Table {
        val own = fromProfile(customCsv, customJson)
        if (own.isNotEmpty()) return Table(own, "profile")
        // Provider catalog wins over name heuristics: an aggregator model id carries its own
        // supported effort list, and a tier the model does not list is a 400 on the wire.
        val auto = ThinkCaps.levels(ThinkCaps.get(Cfg.baseUrl, model))
        if (auto.isNotEmpty()) return Table(auto, "catalog")
        val rule = runCatching { ThinkRules.hit(model)?.levelList() }.getOrNull().orEmpty()
        if (model.isNotBlank() && rule.isNotEmpty()) return Table(rule, "rule")
        val b = builtin(providerId, model)
        if (b != null && b.isNotEmpty()) {
            return Table(b.map { ThinkRules.Level(label = it, value = it) }, "builtin")
        } //内置命中
        return Table(SAFE.map { ThinkRules.Level(label = it, value = it) }, "fallback")
    } //当前模型档位表

    /** 下发取值：档位声明了 value 就用它（如显示 xhigh、实际发 max），没写就用显示名 */
    fun sendValue(table: Table, effort: String): String {
        if (table.levels.isEmpty()) return effort.trim().ifBlank { "medium" }
        // A value the table does not know must still resolve to a tier the model accepts
        val lv = table.find(effort) ?: table.levels[table.indexOf(effort)]
        return lv.value.trim().ifBlank { lv.label }
    } //档位 → 下发值
} //思考强度档位表