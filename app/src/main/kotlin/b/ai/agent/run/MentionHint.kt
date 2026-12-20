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
 * File: MentionHint.kt
 * Purpose: Turns the @tokens a user picked in the composer into one instruction the model can
 * act on, and reports the tokens that name nothing so the model does not invent them.
 *
 * The composer colours @tokens but sends the raw text through untouched. Without this pass the
 * model only ever sees a bare "@flash_module" and no statement about what the user meant by it:
 * whether the tool was picked on purpose, whether it is a real tool at all, and how to call it.
 * The hint closes that gap.
 *
 * Everything here is pure string work over an injected catalog, so the whole mapping is testable
 * without a device, a database or a live model.
 */

package b.ai.agent.run

/**
 * One resolved @token.
 *
 * @param token the text after the @ sign, exactly as typed
 * @param kind what it resolved to; [Kind.NONE] means nothing matched and the model must not use it
 * @param name the canonical name to call: tool name, skill id, or MCP full name
 * @param label the human readable name, empty for MCP and unknown tokens
 */
internal data class MentionRef(
    val token: String,
    val kind: Kind,
    val name: String,
    val label: String = ""
) {
    internal enum class Kind { TOOL, SKILL, MCP, SEARCH, NONE }
}

/**
 * Lookup tables the resolver needs, passed in rather than read from globals.
 *
 * Keeping this a plain data holder is what makes the resolver testable: a test can build any
 * combination of tools and skills without touching Tools, SkillPacks or the network layer.
 *
 * @param skills display names, which is what the composer inserts
 * @param skillIds display name -> pack id, because the model needs the id for skill_read
 * @param searches ids of the enabled search providers, so @tavily can pin web_search to it
 */
internal data class MentionCatalog(
    val tools: List<String> = emptyList(),
    val toolLabels: Map<String, String> = emptyMap(),
    val skills: List<String> = emptyList(),
    val skillIds: Map<String, String> = emptyMap(),
    val mcp: List<String> = emptyList(),
    val searches: List<String> = emptyList(),
    val searchLabels: Map<String, String> = emptyMap()
) {
    companion object {
        /**
         * Catalog backed by the live registries.
         *
         * The only place that touches them, and it is called once per send rather than per token,
         * because building it walks the whole tool list.
         */
        fun live(): MentionCatalog {
            val all = b.ai.agent.tool.Tools.all
            val packs = b.ai.core.plugin.skill.SkillPacks.packs
            val providers = b.ai.net.search.Search.actives
            return MentionCatalog(
                tools = all,
                toolLabels = all.associateWith { b.ai.agent.tool.Tools.label(it) },
                skills = packs.map { it.name.ifBlank { it.id } },
                skillIds = packs.associate { it.name.ifBlank { it.id } to it.id },
                mcp = b.ai.net.mcp.Mcp.tools.map { it.full },
                searches = providers.map { it.id },
                searchLabels = providers.associate { it.id to it.label }
            )
        } //从实际注册表取一份
    }
}

/** Same shape the composer highlights: a token ends at whitespace and is at most 40 chars */
private val TOKEN_RE = Regex("(?<![\\w@])@([^\\s@]{1,40})")

/**
 * Every @token in one message, in order of appearance and without duplicates.
 *
 * Duplicates are dropped because the model only needs to be told once that a tool was picked;
 * repeating it would read as if several calls were being requested.
 */
internal fun mentionTokens(text: String): List<String> =
    TOKEN_RE.findAll(text).map { it.groupValues[1] }.distinct().toList()

/**
 * Resolve one token against the catalog.
 *
 * An exact tool name wins over a label: a tool named "read" and another labelled "读取文件" must
 * both resolve, and the exact name is the only unambiguous case. A token matching nothing is
 * reported as [MentionRef.Kind.NONE] with an empty name so the caller can list it back to the user.
 */
internal fun resolveMention(token: String, cat: MentionCatalog): MentionRef {
    val t = token.trim()
    if (t.isEmpty()) return MentionRef(token, MentionRef.Kind.NONE, "")
    if (t in cat.tools) return MentionRef(token, MentionRef.Kind.TOOL, t, cat.toolLabels[t].orEmpty())
    val byLabel = cat.toolLabels.entries.firstOrNull { it.value.equals(t, ignoreCase = true) }
    if (byLabel != null) return MentionRef(token, MentionRef.Kind.TOOL, byLabel.key, byLabel.value)
    val skill = cat.skillIds.entries.firstOrNull {
        it.key.equals(t, ignoreCase = true) || it.value.equals(t, ignoreCase = true)
    }
    if (skill != null) return MentionRef(token, MentionRef.Kind.SKILL, skill.value, skill.key)
    if (t in cat.mcp) return MentionRef(token, MentionRef.Kind.MCP, t, "")
    val search = cat.searches.firstOrNull { it.equals(t, ignoreCase = true) }
    if (search != null) return MentionRef(token, MentionRef.Kind.SEARCH, search, cat.searchLabels[search].orEmpty())
    return MentionRef(token, MentionRef.Kind.NONE, "")
} //解析单个 @token

/** Resolve everything a message mentions, in order of appearance */
internal fun collectMentions(text: String, cat: MentionCatalog): List<MentionRef> =
    mentionTokens(text).map { resolveMention(it, cat) }

/**
 * Build the instruction appended to the request body for one user message.
 *
 * Returns an empty string when the message names nothing, so the caller can skip the append
 * entirely and leave the body byte identical to what it would have been without this feature.
 *
 * The rule about tool_help is stated up front on purpose: a pick says which tool the user wants,
 * not how to call it. That is exactly the gap tool_help was added for, and naming it here is what
 * makes a pick usable without the user having to describe the parameters themselves.
 */
internal fun mentionHint(text: String, cat: MentionCatalog): String {
    val refs = collectMentions(text, cat)
    if (refs.isEmpty()) return ""
    val tools = refs.filter { it.kind == MentionRef.Kind.TOOL }
    val skills = refs.filter { it.kind == MentionRef.Kind.SKILL }
    val mcps = refs.filter { it.kind == MentionRef.Kind.MCP }
    val searches = refs.filter { it.kind == MentionRef.Kind.SEARCH }
    val missing = refs.filter { it.kind == MentionRef.Kind.NONE }
    val sb = StringBuilder()
    sb.append("用户在输入框里勾选了这些内容，本次请求与它们相关：")
    if (tools.isNotEmpty()) {
        sb.append("\n· 工具：").append(
            tools.joinToString("、") { r ->
                val label = r.label.takeIf { it.isNotBlank() && it != r.name }
                if (label == null) r.name else "${r.name}（$label）"
            }
        )
        sb.append("\n调用这些工具之前，如果参数名、可选值或必填项拿不准，先用 tool_help 查它的用法再调用，不要凭印象拼参数。")
    }
    if (searches.isNotEmpty()) {
        sb.append("\n· 搜索平台：").append(searches.joinToString("、") { r ->
            if (r.label.isBlank()) r.name else "${r.name}（${r.label}）"
        })
        sb.append("\n本次联网搜索用 web_search 的 provider 参数指定上面这些平台 id")
        if (searches.size == 1) sb.append("（只查这一个）")
        sb.append("，不要改用其他平台。")
    }
    if (skills.isNotEmpty()) {
        sb.append("\n· 技能：").append(skills.joinToString("、") { r ->
            if (r.label.isBlank() || r.label == r.name) r.name else "${r.name}（id ${r.name}）"
        })
        sb.append("\n技能正文不在这里，先用 skill_read 取回再照着做。")
    }
    if (mcps.isNotEmpty()) {
        sb.append("\n· MCP 能力：").append(mcps.joinToString("、") { it.name })
        sb.append("\n这些能力已经注册成工具，按工具名直接调用。")
    }
    if (missing.isNotEmpty()) {
        sb.append("\n· 下面这些 @ 对不上任何已注册的工具或技能：")
            .append(missing.joinToString("、") { "@" + it.token })
        sb.append("\n不要假设它们可用，也不要自己编一个同名工具去调用；" +
            "如果确实需要该能力，先用 tool_help 不带参数列出当前可用工具，再决定怎么做，或直接告诉用户这个名字不存在。")
    }
    return sb.toString()
} //生成勾选提示

/**
 * Whether the text carries at least one @ that resolves to something callable.
 *
 * Used by the caller to decide whether the pick list is worth rebuilding at all.
 */
internal fun hasMention(text: String, cat: MentionCatalog): Boolean =
    collectMentions(text, cat).any { it.kind != MentionRef.Kind.NONE }