/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-17
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Execution side of the tool that explains other tools.
 *
 * The help text is read back out of the live tool definitions instead of being kept in a second
 * copy. A hand written manual would drift the moment a parameter is renamed, and a manual that
 * is wrong is worse than no manual: the model would trust it and pass arguments that no longer
 * exist. Reading Tools.definitions() guarantees that what is described is exactly what the
 * request carries.
 *
 * Two costs come with that choice and both are handled here. Definitions are expensive to build
 * (they probe device state), so nothing is built unless a call actually arrives. And the lookup
 * runs while the model is mid turn, so a name that resolves to this tool itself is answered from
 * a fixed string rather than recursing into another build.
 */

package b.ai.agent.tool

import b.ai.core.model.chat.Route
import org.json.JSONArray
import org.json.JSONObject

/** One tool definition unwrapped into the parts the help text talks about */
private data class HelpEntry(
    val name: String,
    val desc: String,
    val params: JSONObject,
    val required: List<String>
)

/**
 * Answer one help request.
 *
 * An empty name is a listing request: the model gets every visible tool with its one line
 * description, which is how it finds out what it could do rather than what one tool takes.
 * A named request gets the full parameter table plus a call example, because a parameter table
 * alone still leaves the model guessing about shapes such as enums and booleans.
 */
internal fun toolHelp(a: JSONObject): ToolOutcome {
    val want = a.optString("name").trim()
    val detail = a.optBoolean("detail", true)
    // Asking about itself is answered from a constant: the live definitions would be rebuilt
    val self = HelpEntry(
        Tools.HELP,
        "查任何工具的准确用法：参数名、类型、可选值、哪些必填，以及调用示例。name 留空列出全部可用工具。",
        JSONObject()
            .put("name", str("要查的工具名，留空则列出全部可用工具"))
            .put("detail", JSONObject().put("type", "boolean").put("description", "是否输出完整参数表，默认 true")),
        emptyList()
    )
    if (want == Tools.HELP) return ToolOutcome(true, render(self, detail), Route.SANDBOX)
    val all = entries()
    if (all.isEmpty()) {
        return ToolOutcome(false, "失败：读不到当前的工具定义，无法回答用法。", Route.SANDBOX)
    }
    if (want.isEmpty()) {
        // Listing is the discovery path, so it names every tool but stays one line each
        val body = all.joinToString("\n") { "· " + it.name + "：" + it.desc.lineSequence().firstOrNull().orEmpty().take(90) }
        return ToolOutcome(
            true,
            "当前模式下可用工具 " + all.size + " 个（查具体用法：给 name）：\n" + body,
            Route.SANDBOX
        )
    }
    val one = all.firstOrNull { it.name.equals(want, true) }
        ?: all.firstOrNull { it.name.equals(alias(want), true) }
    if (one == null) {
        // A miss must still be useful: the name may have been mangled, so offer the close ones
        val near = all.map { it.name }
            .filter { it.contains(want, true) || want.contains(it, true) }
            .take(12)
        val hint = if (near.isEmpty()) {
            "用 tool_help 不带 name 可以列出全部可用工具。"
        } else {
            "相近的有：" + near.joinToString(" / ")
        }
        return ToolOutcome(false, "失败：没有叫「" + want + "」的工具。它可能不在当前模式下，或名字写错了。" + hint, Route.SANDBOX)
    }
    return ToolOutcome(true, render(one, detail), Route.SANDBOX)
} //工具用法查询

/**
 * Every tool the current mode can actually call, in request order.
 *
 * The list comes from Tools.definitions() rather than Tools.all because that is the surface the
 * request really carries: mode filtering, the manager gate on module flashing and the skill and
 * MCP additions are already applied there. Reading Tools.all instead would document tools the
 * model can not call and omit the ones it can.
 */
private fun entries(): List<HelpEntry> {
    val defs = runCatching { Tools.definitions() }.getOrNull() ?: return emptyList()
    val out = ArrayList<HelpEntry>(defs.length())
    for (i in 0 until defs.length()) {
        val f = defs.optJSONObject(i)?.optJSONObject("function") ?: continue
        val n = f.optString("name")
        if (n.isEmpty()) continue
        val p = f.optJSONObject("parameters") ?: JSONObject()
        val req = p.optJSONArray("required")
        val required = if (req == null) emptyList() else (0 until req.length()).mapNotNull { req.optString(it).ifEmpty { null } }
        // The transport level timeout knob is injected into every schema; it is not the tool's own
        out.add(HelpEntry(n, f.optString("description"), p.optJSONObject("properties") ?: JSONObject(), required))
    }
    return out
} //当前可用工具表

/** Render one entry as the text the model gets back */
private fun render(e: HelpEntry, detail: Boolean): String = buildString {
    append(e.name)
    append("（").append(Tools.label(e.name)).append("）")
    append("\n\n").append(e.desc.trim())
    // Name only: used when the model just needs to recall what the tool does
    if (!detail) return@buildString
    val props = e.params
    val keys = props.keys().asSequence().toList()
    // The timeout knob is transport level, so it is reported apart from the real arguments
    val own = keys.filter { it != Tools.TIMEOUT_KEY }
    if (own.isEmpty()) {
        append("\n\n参数：无")
    } else {
        append("\n\n参数：")
        own.forEach { k ->
            val o = props.optJSONObject(k) ?: JSONObject()
            append("\n· ").append(k)
            append("（").append(o.optString("type").ifBlank { "string" }).append("）")
            if (k in e.required) append(" 必填") else append(" 可选")
            val d = o.optString("description")
            if (d.isNotBlank()) append("：").append(d)
            val en = o.optJSONArray("enum")
            if (en != null && en.length() > 0) {
                // Enums are where guessed values fail hardest, so they are spelled out
                append(" 取值：").append((0 until en.length()).joinToString(" | ") { en.optString(it) })
            }
        }
        val missing = e.required.filter { it !in own }
        if (missing.isNotEmpty()) append("\n· 必填但表里没有：").append(missing.joinToString(" / "))
    }
    if (e.required.isEmpty()) append("\n必填参数：无")
    // A literal example is what turns a table into something the model can copy without guessing
    append("\n\n调用示例：\n").append(sample(e, own))
    if (Tools.TIMEOUT_KEY in keys) {
        append("\n\n另可带 ").append(Tools.TIMEOUT_KEY).append("（integer）：本次调用允许的最长秒数，不填跟随设置。")
    }
    if (Tools.isHighRisk(e.name)) append("\n\n这是高危工具：调用会弹确认，用户不同意就不执行。")
    if (Tools.alwaysConfirm(e.name)) append("\n每次调用都必须重新确认，之前设过的「允许」对它无效。")
    if (!Tools.allowed(e.name)) append("\n当前模式下它不可用。")
} //输出单个工具说明

/**
 * Build one copyable call for the entry.
 *
 * Only required parameters are emitted, each filled with a value that matches its type and its
 * enum, because an example that shows optional noise teaches the model to send noise.
 */
private fun sample(e: HelpEntry, own: List<String>): String {
    val args = JSONObject()
    e.required.filter { it in own }.forEach { k ->
        val o = e.params.optJSONObject(k) ?: JSONObject()
        val en = o.optJSONArray("enum")
        when (o.optString("type")) {
            "boolean" -> args.put(k, false)
            "integer", "number" -> args.put(k, 0)
            "array" -> args.put(k, JSONArray())
            "object" -> args.put(k, JSONObject())
            else -> args.put(k, if (en != null && en.length() > 0) en.optString(0) else placeholder(k))
        }
    }
    if (e.required.isEmpty()) args.put("…", "见上面的可选参数")
    return "{\"name\":\"" + e.name + "\",\"arguments\":" + args.toString() + "}"
} //生成调用示例

/** A value hint that reads like a real argument instead of like a token */
private fun placeholder(k: String): String = when (k) {
    "path", "from", "to" -> "/sdcard/Download/a.txt"
    "content" -> "文件内容"
    "old" -> "要替换的原文"
    "new" -> "替换成的新内容"
    "command" -> "ls -l /sdcard"
    "query" -> "搜索词"
    "name" -> "名称"
    "id" -> "标识"
    "url" -> "https://example.com"
    else -> "值"
} //参数示例值

/**
 * Map a colloquial name onto a real tool name.
 *
 * The model sometimes asks about a capability by what it does rather than by its registered
 * name. Only the unambiguous handful is mapped; anything else is left to the miss path so a
 * wrong guess never silently resolves to a tool that does something else.
 */
private fun alias(raw: String): String {
    val s = raw.trim().lowercase().replace('-', '_').replace(' ', '_')
    return when (s) {
        "flash", "刷模块", "刷入模块", "module" -> Tools.MOD
        "shell", "exec", "命令", "执行命令" -> Tools.SHELL
        "read", "读取文件" -> Tools.READ
        "write", "写入文件" -> Tools.WRITE
        "edit", "修改文件" -> Tools.EDIT
        "ask", "提问" -> Tools.ASK
        "search", "搜索" -> Tools.WEB_SEARCH
        "help", "工具帮助", "用法" -> Tools.HELP
        else -> raw
    }
} //口语名映射