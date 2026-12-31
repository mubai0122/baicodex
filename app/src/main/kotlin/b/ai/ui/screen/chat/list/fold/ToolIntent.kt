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

package b.ai.ui.screen.chat.list.fold

import b.ai.core.model.chat.ChatMsg

private const val INTENT_MAX = 72

private val LEAD_MARK = Regex("^\\s*(?:[-*+>]+|#{1,6}|\\d+[.)])\\s*")

internal fun intentLine(text: String, max: Int = INTENT_MAX): String {
    val first =
        text
            .lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() && !it.startsWith("```") } ?: return ""
    val clean = first.replace(LEAD_MARK, "").trimEnd(':', '：', ' ').replace(Regex("\\s+"), " ")
    if (clean.isEmpty()) return ""
    return if (clean.length <= max) clean else clean.take(max).trimEnd() + "…"
}

internal fun toolIntents(items: List<ChatMsg>): Map<Long, String> {
    if (items.isEmpty()) return emptyMap()
    val out = HashMap<Long, String>()
    var cur = ""
    for (m in items) {
        when (m.role) {
            "assistant" -> {
                if (m.isError) continue
                val line = intentLine(m.content)
                if (line.isNotEmpty()) cur = line
            }
            "tool" -> if (cur.isNotEmpty() && m.id != 0L) out[m.id] = cur
        }
    }
    return out
}

internal fun streamingIntent(text: String): String = intentLine(text)
