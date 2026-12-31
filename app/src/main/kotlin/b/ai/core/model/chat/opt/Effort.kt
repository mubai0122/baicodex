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

package b.ai.core.model.chat.opt

import b.ai.core.cfg.app.Cfg
import b.ai.net.api.llm.think.ThinkAuto
import b.ai.net.api.llm.think.ThinkCaps
import b.ai.net.api.llm.think.ThinkRules
import org.json.JSONArray

object Effort {

    private val RANK = listOf("none", "minimal", "low", "medium", "high", "xhigh", "max")

    private val SAFE = listOf("low", "medium", "high")

    class Table(val levels: List<ThinkRules.Level>, val source: String) {

        val labels: List<String>
            get() = levels.map { it.label }

        val showable: Boolean
            get() = levels.size >= 2

        fun find(label: String): ThinkRules.Level? = levels.firstOrNull {
            it.label.equals(label.trim(), ignoreCase = true)
        }

        fun indexOf(effort: String): Int {
            if (levels.isEmpty()) return 0
            val want = effort.trim().lowercase()
            val hit = labels.indexOfFirst { it.lowercase() == want }
            if (hit >= 0) return hit
            val wantRank = RANK.indexOf(want).let { if (it < 0) RANK.indexOf("medium") else it }
            val up = labels.firstOrNull { lv ->
                RANK.indexOf(lv.lowercase()).let { if (it < 0) 0 else it } >= wantRank
            }
            return labels.indexOf(up ?: labels.last())
        }
    }

    private fun fromProfile(customCsv: String, customJson: String): List<ThinkRules.Level> {
        if (customJson.isNotBlank()) {
            val arr = runCatching { JSONArray(customJson) }.getOrNull()
            if (arr != null) {
                val out = ArrayList<ThinkRules.Level>(arr.length())
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val label = o.optString("label", "").trim()
                    if (label.isEmpty()) continue
                    out +=
                        ThinkRules.Level(
                            label = label,
                            path = o.optString("path", ""),
                            value = o.optString("value", ""),
                        )
                }
                if (out.isNotEmpty()) return out
            }
        }
        return customCsv
            .split(',', '，')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { ThinkRules.Level(label = it, value = it) }
    }

    // Family ladder taken from the same spec table the rule engine reads, so no ladder is written twice
    private fun builtin(providerId: String, model: String): List<String>? {
        val ladder =
            ThinkAuto.ladderOf(model.lowercase()).ifEmpty {
                ThinkAuto.ladderOf(providerId.lowercase())
            }
        return ladder.ifEmpty { null }
    }

    fun table(
        providerId: String,
        model: String,
        customCsv: String = "",
        customJson: String = "",
    ): Table {
        val own = fromProfile(customCsv, customJson)
        if (own.isNotEmpty()) return Table(own, "profile")

        // A ladder the venue publishes outranks every guess, because only the endpoint knows it
        val catalog = ThinkCaps.levels(ThinkCaps.get(Cfg.baseUrl, model))
        if (catalog.isNotEmpty()) return Table(catalog, "catalog")

        // A rule the user owns keeps its write paths and only borrows the extra live tiers
        val rule = runCatching { ThinkRules.hit(model)?.levelList() }.getOrNull().orEmpty()
        if (model.isNotBlank() && rule.isNotEmpty()) {
            return Table(ThinkRules.ladderFor(model, rule), "rule")
        }

        // No rule claims the model: the built in family ladder plus whatever tiers the venue took
        val family = builtin(providerId, model).orEmpty()
        val live = ThinkCaps.ladder(Cfg.baseUrl, model, family)
        if (live.isNotEmpty()) {
            val src = if (family.isEmpty()) "proven" else "builtin"
            return Table(live.map { ThinkRules.Level(label = it, value = it) }, src)
        }
        return Table(SAFE.map { ThinkRules.Level(label = it, value = it) }, "fallback")
    }

    fun sendValue(table: Table, effort: String): String {
        if (table.levels.isEmpty()) return effort.trim().ifBlank { "medium" }

        val lv = table.find(effort) ?: table.levels[table.indexOf(effort)]
        return lv.value.trim().ifBlank { lv.label }
    }
}