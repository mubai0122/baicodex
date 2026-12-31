/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:16
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.api.llm.think

import b.ai.core.cfg.app.Cfg
import org.json.JSONArray
import org.json.JSONObject
import b.ai.net.api.llm.text

object ThinkRules {
    class Level(
        var label: String = "",
        var path: String = "",
        var value: String = "",
    ) {
        fun toJson(): JSONObject =
            JSONObject().put("label", label).put("path", path).put("value", value)

        fun copy(
            label: String = this.label,
            path: String = this.path,
            value: String = this.value,
        ): Level = Level(label = label, path = path, value = value)
    }

    class Rule(
        val id: String = System.currentTimeMillis().toString(),
        var on: Boolean = true,
        var match: String = "contains",
        var pattern: String = "",
        var path: String = "thinking.type",
        var onValue: String = "enabled",
        var offValue: String = "disabled",
        var legacyLevels: String = "",
        var control: String = "slider",
        var alwaysOn: Boolean = false,
        var levels: List<Level> = emptyList(),
    ) {
        fun toJson(): JSONObject {
            val arr = JSONArray()
            levels.forEach { arr.put(it.toJson()) }
            return JSONObject()
                .put("id", id)
                .put("on", on)
                .put("match", match)
                .put("pattern", pattern)
                .put("path", path)
                .put("onValue", onValue)
                .put("offValue", offValue)
                .put("levels", legacyLevels)
                .put("lv", arr)
                .put("control", control)
                .put("alwaysOn", alwaysOn)
        }

        fun copy(): Rule =
            Rule(
                id = id,
                on = on,
                match = match,
                pattern = pattern,
                path = path,
                onValue = onValue,
                offValue = offValue,
                legacyLevels = legacyLevels,
                control = control,
                alwaysOn = alwaysOn,
                levels = levels.map { it.copy() },
            )
        fun levelList(): List<Level> {
            if (levels.isNotEmpty()) return levels
            if (legacyLevels.isBlank()) return emptyList()
            val arr =
                runCatching { JSONArray("[" + legacyLevels + "]") }.getOrNull()
                    ?: return emptyList()
            val out = ArrayList<Level>(arr.length())
            for (i in 0 until arr.length()) {
                // Legacy rows were stored as raw JSON literals, the plain text is the value now
                val text = arr.opt(i)?.toString().orEmpty()
                out += Level(label = unquote(text), path = path, value = unquote(text))
            }
            return out
        }

        fun levelText(): String = levelList().size.toString() + " 档"
    }

    // Older builds wrapped every stored value in JSON quotes, the editor shows the bare text so the
    // paired quotes have to come off before the value reaches a field
    internal fun unquote(v: String): String {
        val t = v.trim()
        if (t.length >= 2 && t.startsWith("\"") && t.endsWith("\"")) {
            return t.substring(1, t.length - 1)
        }
        return t
    }


    val MATCH_NAMES = listOf("contains" to "包含", "exact" to "完全相同", "regex" to "正则")

    private fun lv(name: String, v: String, p: String = ""): Level =
        Level(label = name, path = p, value = v)

    private fun builtins(): List<Rule> = ThinkAuto.rules()

    fun list(): List<Rule> {
        val raw = Cfg.thinkRules
        if (raw.isBlank()) return builtins()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return builtins()
        val out = ArrayList<Rule>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val lvArr = o.optJSONArray("lv")
            val levels = ArrayList<Level>()
            if (lvArr != null) {
                for (k in 0 until lvArr.length()) {
                    val lo = lvArr.optJSONObject(k) ?: continue
                    levels +=
                        Level(
                            label = lo.optString("label", ""),
                            path = lo.optString("path", ""),
                            value = unquote(lo.optString("value", "")),
                        )
                }
            }
            out +=
                Rule(
                    id = o.optString("id", i.toString()),
                    on = o.optBoolean("on", true),
                    match = o.optString("match", "contains"),
                    pattern = o.optString("pattern", ""),
                    path = o.optString("path", "thinking.type"),
                    // A rule saved by an older build still carries quoted values, strip them on load
                    onValue = unquote(o.optString("onValue", "enabled")),
                    offValue = unquote(o.optString("offValue", "disabled")),
                    legacyLevels = o.optString("levels", ""),
                    control = o.optString("control", "slider"),
                    alwaysOn = o.optBoolean("alwaysOn", false),
                    levels = levels,
                )
        }
        return out.ifEmpty { builtins() }
    }

    fun save(rules: List<Rule>) {
        val arr = JSONArray()
        rules.forEach { arr.put(it.toJson()) }
        Cfg.thinkRules = arr.toString()
    }

    fun reset() {
        Cfg.thinkRules = ""
    }

    fun hit(model: String): Rule? {
        if (model.isBlank()) return null
        return list().firstOrNull { r ->
            if (!r.on) return@firstOrNull false
            if (r.pattern.isBlank()) return@firstOrNull true
            r.pattern
                .split(',', '，')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .any { p ->
                    when (r.match) {
                        "exact" -> model.equals(p, ignoreCase = true)
                        "regex" ->
                            runCatching { Regex(p, RegexOption.IGNORE_CASE).containsMatchIn(model) }
                                .getOrDefault(false)
                        else -> model.contains(p, ignoreCase = true)
                    }
                }
        }
    }

    fun controlName(k: String): String =
        when (k) {
            "bool" -> "开关"
            "enum" -> "枚举"
            else -> "多档滑块"
        }

    fun apply(body: JSONObject, model: String, think: Boolean, level: Int): Boolean {
        val r = hit(model) ?: return false
        val wantThink = think
        val lvList = ladderFor(model, r.levelList())
        val picked = if (wantThink && level > 0) lvList.getOrNull(level - 1) else null
        val valText =
            if (wantThink) picked?.value?.ifBlank { r.onValue } ?: r.onValue else r.offValue
        if (valText.isBlank()) return true
        // A bare literal such as true or a number is written as that JSON type, any other text
        // falls through as a plain string, so the field never carries the quotes of the editor
        val v = runCatching { JSONObject("{\"v\":" + valText + "}").get("v") }.getOrElse { valText }
        val path = if (wantThink && picked?.path?.isNotBlank() == true) picked.path else r.path
        putPath(body, path, v)
        return true
    }

    // The venue catalog outranks the rule ladder when it publishes effort tiers, because only the
    // endpoint itself knows what its model accepts; a tier the venue accepted live is added to the
    // rule ladder instead of replacing it, and the rule keeps owning the write path
    internal fun ladderFor(model: String, levels: List<Level>): List<Level> {
        if (levels.isEmpty()) return levels
        val live = ThinkCaps.ladder(Cfg.baseUrl, model, levels.map { it.label })
        if (live.isEmpty()) return levels
        val lvPath = levels.firstOrNull { it.path.isNotBlank() }?.path.orEmpty()
        return live.map { label ->
            levels.firstOrNull { it.label.equals(label, ignoreCase = true) }
                ?: Level(label = label, path = lvPath, value = label)
        }
    }

    private fun putPath(body: JSONObject, path: String, value: Any?) {
        val seg = path.split('.').filter { it.isNotBlank() }
        if (seg.isEmpty()) return
        var cur = body
        for (i in 0 until seg.size - 1) {
            cur = cur.optJSONObject(seg[i]) ?: JSONObject().also { cur.put(seg[i], it) }
        }
        cur.put(seg.last(), value)
    }
}