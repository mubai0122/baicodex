/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-31 00:00:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.tool.exec.device

import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.app.CfgEntries
import b.ai.core.cfg.app.CfgEntry
import b.ai.core.cfg.app.CfgEntryOf
import b.ai.core.cfg.app.CfgKind
import b.ai.core.cfg.app.CfgPages
import b.ai.core.cfg.app.CfgSecretOf
import b.ai.core.cfg.app.CfgSecrets
import b.ai.core.model.chat.Route
import java.util.Locale
import org.json.JSONObject
import b.ai.agent.tool.ToolOutcome
import b.ai.agent.tool.exec.net.search

// Actions of app_setting, kept here so the executor and the schema never drift apart
internal const val SET_ACT_LIST = "list"
internal const val SET_ACT_SEARCH = "search"
internal const val SET_ACT_GET = "get"
internal const val SET_ACT_SET = "set"
internal const val SET_ACT_RESET = "reset"
internal const val SET_ACT_REPLACE_KEY = "replace_key"

// Page bucket reported for keys whose page is unknown, never happens with a healthy catalog
private const val SET_PAGE_UNKNOWN = "其它设置"

// Rows printed per page turn, the model pages further with offset when it needs more
private const val SET_PAGE_ROWS = 60
private const val SET_PAGE_ROWS_MAX = 200

internal fun appSettingKindLabel(kind: CfgKind): String =
    when (kind) {
        CfgKind.BOOL -> "布尔(true/false)"
        CfgKind.INT -> "整数"
        CfgKind.FLOAT -> "小数"
        CfgKind.STRING -> "字符串"
    }

// Chinese title of one settings page, falls back to the raw id so a new page never prints blank
internal fun appSettingPageTitle(page: String): String =
    CfgPages.firstOrNull { it.first == page }?.second ?: SET_PAGE_UNKNOWN

// Shown values are quoted for strings so an empty value stays visible
internal fun appSettingShow(kind: CfgKind, value: String): String =
    if (kind == CfgKind.STRING) "\"" + value + "\"" else value

// One catalog row: key, type, live value, shipped default and the closed choices when present
internal fun appSettingLine(e: CfgEntry): String = buildString {
    append(e.key)
    append("（").append(appSettingKindLabel(e.kind)).append("）")
    append(" = ").append(appSettingShow(e.kind, e.read()))
    append("，默认 ").append(appSettingShow(e.kind, e.defText))
    if (e.choices.isNotEmpty()) append("，可选 ").append(e.choices.joinToString("/"))
}

// Keys of the catalog filtered by page id or page title, empty page filter means every page
internal fun appSettingPageEntries(page: String): List<CfgEntry> {
    val want = page.trim()
    if (want.isEmpty()) return CfgEntries
    val hit = CfgPages.filter { it.first == want || it.second.contains(want) }.map { it.first }
    if (hit.isEmpty()) return emptyList()
    return CfgEntries.filter { it.page in hit }
}

// Fuzzy search over key, property name and owning page title, page filter applied first
internal fun appSettingSearchEntries(page: String, query: String): List<CfgEntry> {
    val q = query.trim().lowercase(Locale.ROOT)
    val base = appSettingPageEntries(page)
    if (q.isEmpty()) return base
    return base.filter { e ->
        val pageTitle = appSettingPageTitle(e.page)
        e.key.lowercase(Locale.ROOT).contains(q) ||
            e.prop.lowercase(Locale.ROOT).contains(q) ||
            pageTitle.lowercase(Locale.ROOT).contains(q)
    }
}

// Writes one value. The setter of the real Cfg property keeps its coerceIn guard, so a value
// outside the range is clamped instead of corrupting the preference
internal fun appSettingWrite(e: CfgEntry, raw: String): String? {
    val text = raw.trim()
    if (e.choices.isNotEmpty() && text !in e.choices) {
        return "失败：" + e.key + " 只接受 " + e.choices.joinToString(" / ") + "，收到「" + text + "」"
    }
    if (!e.write(raw)) {
        return "失败：" + e.key + " 的值「" + text + "」不是合法的" + appSettingKindLabel(e.kind)
    }
    return null
}

private fun setRange(a: JSONObject): Pair<Int, Int> {
    val offset = a.optInt("offset", 0).coerceAtLeast(0)
    val limit = a.optInt("limit", SET_PAGE_ROWS).coerceIn(1, SET_PAGE_ROWS_MAX)
    return offset to limit
}

private fun setList(a: JSONObject): ToolOutcome {
    val page = a.optString("page").trim()
    val all = appSettingPageEntries(page)
    if (all.isEmpty()) {
        val ids = CfgPages.joinToString(" / ") { it.first }
        return ToolOutcome(
            false,
            "失败：没有叫「" + page + "」的设置页。可用 page 取值：" + ids,
            Route.SANDBOX,
        )
    }
    val (offset, limit) = setRange(a)
    val rows = all.drop(offset).take(limit)
    val body = buildString {
        append("设置页「").append(
            if (page.isEmpty()) "全部" else appSettingPageTitle(rows.firstOrNull()?.page ?: page),
        )
        append("」共 ").append(all.size).append(" 项")
        if (offset > 0) append("，从第 ").append(offset + 1).append(" 项起")
        append("：\n")
        var last = ""
        rows.forEach { e ->
            val title = appSettingPageTitle(e.page)
            if (title != last) {
                append("【").append(title).append("】\n")
                last = title
            }
            append("· ").append(appSettingLine(e)).append("\n")
        }
        val rest = all.size - offset - rows.size
        if (rest > 0) {
            append("…还有 ").append(rest).append(" 项，用 offset=").append(offset + rows.size)
            append(" 继续翻，或用 page / search 缩小范围\n")
        }
        append("凭据类 key（api_key、ssh_pass、gh_token 等）不在目录里，值不可读，")
        append("只能用 action=").append(SET_ACT_REPLACE_KEY).append(" 替换。")
    }
    return ToolOutcome(true, body.trimEnd(), Route.SANDBOX)
}

private fun setSearch(a: JSONObject): ToolOutcome {
    val query = a.optString("query").trim().ifEmpty { a.optString("keyword").trim() }
    val page = a.optString("page").trim()
    if (query.isEmpty() && page.isEmpty()) {
        return ToolOutcome(
            false,
            "失败：search 至少要给 query（按 key / 属性名 / 设置页标题模糊搜）或 page",
            Route.SANDBOX,
        )
    }
    val hits = appSettingSearchEntries(page, query)
    if (hits.isEmpty()) {
        return ToolOutcome(
            true,
            "没有匹配「" + query + "」的配置项。可先用 action=" + SET_ACT_LIST + " 看有哪些设置页，"
                + "page 取值：" + CfgPages.joinToString(" / ") { it.first },
            Route.SANDBOX,
        )
    }
    val (offset, limit) = setRange(a)
    val rows = hits.drop(offset).take(limit)
    val body = buildString {
        append("匹配「").append(query).append("」的配置项 ").append(hits.size).append(" 项：\n")
        rows.forEach { e ->
            append("· ").append(appSettingLine(e))
            append("  [").append(e.page).append(" ").append(appSettingPageTitle(e.page)).append("]\n")
        }
        val rest = hits.size - offset - rows.size
        if (rest > 0) append("…还有 ").append(rest).append(" 项，用 offset=").append(offset + rows.size).append(" 继续\n")
    }
    return ToolOutcome(true, body.trimEnd(), Route.SANDBOX)
}

private fun setGet(a: JSONObject): ToolOutcome {
    val key = a.optString("key").trim()
    if (key.isEmpty()) return ToolOutcome(false, "失败：get 需要 key", Route.SANDBOX)
    if (key in CfgSecretOf) {
        return ToolOutcome(
            false,
            "失败：" + key + " 是凭据，值不可读。只能替换：action=" + SET_ACT_REPLACE_KEY,
            Route.SANDBOX,
        )
    }
    val e = CfgEntryOf[key]
        ?: return ToolOutcome(
            false,
            "失败：没有配置项「" + key + "」。它可能不在可编辑目录里（凭据、内部簿记、文件型设置），"
                + "可用 action=" + SET_ACT_SEARCH + " 查",
            Route.SANDBOX,
        )
    val body = buildString {
        append(e.key).append("（").append(appSettingKindLabel(e.kind)).append("）\n")
        append("当前值：").append(appSettingShow(e.kind, e.read())).append("\n")
        append("默认值：").append(appSettingShow(e.kind, e.defText)).append("\n")
        append("所属页：").append(e.page).append("（").append(appSettingPageTitle(e.page)).append("）\n")
        append("Cfg 属性：").append(e.prop)
        if (e.choices.isNotEmpty()) append("\n可选取值：").append(e.choices.joinToString(" / "))
    }
    return ToolOutcome(true, body, Route.SANDBOX)
}

private fun setSet(a: JSONObject): ToolOutcome {
    val key = a.optString("key").trim()
    if (key.isEmpty()) return ToolOutcome(false, "失败：set 需要 key 和 value", Route.SANDBOX)
    if (key in CfgSecretOf) {
        return ToolOutcome(
            false,
            "失败：" + key + " 是凭据，不能用 set 改。要用 action=" + SET_ACT_REPLACE_KEY,
            Route.SANDBOX,
        )
    }
    val e = CfgEntryOf[key]
        ?: return ToolOutcome(
            false,
            "失败：没有配置项「" + key + "」。可用 action=" + SET_ACT_SEARCH + " 查正确的 key",
            Route.SANDBOX,
        )
    if (!a.has("value")) {
        return ToolOutcome(
            false,
            "失败：set 需要 value。当前 " + key + " = " + appSettingShow(e.kind, e.read()),
            Route.SANDBOX,
        )
    }
    val before = e.read()
    val raw = a.optString("value")
    appSettingWrite(e, raw)?.let { return ToolOutcome(false, it, Route.SANDBOX) }
    val after = e.read()
    val body = buildString {
        append(key).append(" 已改：")
        append(appSettingShow(e.kind, before)).append(" → ").append(appSettingShow(e.kind, after))
        if (after != raw.trim() && e.kind != CfgKind.STRING) {
            // A coerceIn guard clamped the number, say so instead of pretending it was accepted
            append("（请求值 ").append(raw.trim()).append("，被取值范围修正为 ").append(after).append("）")
        }
        append("\n所属页：").append(appSettingPageTitle(e.page))
    }
    return ToolOutcome(true, body, Route.SANDBOX)
}

private fun setReset(a: JSONObject): ToolOutcome {
    val key = a.optString("key").trim()
    if (key.isEmpty()) return ToolOutcome(false, "失败：reset 需要 key", Route.SANDBOX)
    if (key in CfgSecretOf) {
        return ToolOutcome(false, "失败：" + key + " 是凭据，不能重置为默认。", Route.SANDBOX)
    }
    val e = CfgEntryOf[key]
        ?: return ToolOutcome(
            false,
            "失败：没有配置项「" + key + "」。可用 action=" + SET_ACT_SEARCH + " 查正确的 key",
            Route.SANDBOX,
        )
    val before = e.read()
    if (!Cfg.resetKey(key)) {
        return ToolOutcome(false, "失败：重置 " + key + " 没有生效，读不到这一项", Route.SANDBOX)
    }
    return ToolOutcome(
        true,
        key + " 已回到默认：" + appSettingShow(e.kind, before) + " → " +
            appSettingShow(e.kind, e.read()) + "（默认 " + appSettingShow(e.kind, e.defText) + "）",
        Route.SANDBOX,
    )
}

// Credential replacement: the value never comes back, not even the one just written
private fun setReplaceKey(a: JSONObject): ToolOutcome {
    val key = a.optString("key").trim()
    if (key.isEmpty()) {
        val names = CfgSecrets.joinToString(" / ") { it.key }
        return ToolOutcome(false, "失败：replace_key 需要 key 和 value。可替换的凭据：" + names, Route.SANDBOX)
    }
    val s = CfgSecretOf[key]
        ?: return ToolOutcome(
            false,
            "失败：没有叫「" + key + "」的凭据。可替换的凭据：" +
                CfgSecrets.joinToString(" / ") { it.key },
            Route.SANDBOX,
        )
    val value = a.optString("value")
    if (value.isBlank()) {
        return ToolOutcome(false, "失败：replace_key 的 value 不能为空，凭据不支持清空。", Route.SANDBOX)
    }
    if (!s.replace(value)) {
        return ToolOutcome(false, "失败：替换 " + key + " 时写入凭据库出错。", Route.SANDBOX)
    }
    return ToolOutcome(
        true,
        key + " 已替换为新值（长度 " + value.length + "），旧值已作废。凭据值不回显，不要向用户索要或复述它。",
        Route.SANDBOX,
    )
}

internal fun appSetting(a: JSONObject): ToolOutcome {
    val act = a.optString("action").trim().lowercase(Locale.ROOT)
    return when (act) {
        SET_ACT_LIST -> setList(a)
        SET_ACT_SEARCH -> setSearch(a)
        SET_ACT_GET -> setGet(a)
        SET_ACT_SET -> setSet(a)
        SET_ACT_RESET -> setReset(a)
        SET_ACT_REPLACE_KEY -> setReplaceKey(a)
        else ->
            ToolOutcome(
                false,
                "不认识的 action：「" + act + "」（" + SET_ACT_LIST + " / " + SET_ACT_SEARCH + " / "
                    + SET_ACT_GET + " / " + SET_ACT_SET + " / " + SET_ACT_RESET + " / "
                    + SET_ACT_REPLACE_KEY + "）",
                Route.SANDBOX,
            )
    }
}