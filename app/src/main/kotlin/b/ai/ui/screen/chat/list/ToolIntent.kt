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
 * File: ToolIntent.kt
 * Purpose: Recovers the sentence the model wrote just before a tool call, so the tool row can
 * state why that step happened instead of showing a bare tool name.
 *
 * A tool call on its own says what ran, never why. The why is always in the assistant text that
 * preceded it, which is already stored: this file only maps each tool message back to the last
 * sentence the model said. Nothing is added to the database, so old conversations get the same
 * treatment as new ones and no migration is needed.
 *
 * Both functions are pure string and list work, so the whole mapping is testable without Compose.
 */

package b.ai.ui.screen.chat.list

import b.ai.core.model.chat.ChatMsg

/**
 * Longest intent kept on screen.
 *
 * One line has to fit next to an 18dp icon without wrapping into a paragraph; the full body is
 * still one tap away in the tool detail dialog, so truncating here loses nothing.
 */
private const val INTENT_MAX = 72

/** Leading markers stripped before the sentence is used: list bullets and heading marks */
private val LEAD_MARK = Regex("^\\s*(?:[-*+>]+|#{1,6}|\\d+[.)])\\s*")

/**
 * Reduce one assistant body to a single readable line.
 *
 * The model often answers with a short lead sentence followed by a plan or a code block; the lead
 * sentence is the intent, everything after it is the work. Only that first real line is used, and
 * a trailing colon is dropped because the line was introducing the content below it, not ending.
 *
 * Returns an empty string when the body carries no usable text, which is the common case for a
 * pure tool-call turn: the model emits the call with no prose at all.
 */
internal fun intentLine(text: String, max: Int = INTENT_MAX): String {
    val first = text.lineSequence()
        .map { it.trim() }
        .firstOrNull { it.isNotEmpty() && !it.startsWith("```") }
        ?: return ""
    val clean = first.replace(LEAD_MARK, "").trimEnd(':', '：', ' ').replace(Regex("\\s+"), " ")
    if (clean.isEmpty()) return ""
    return if (clean.length <= max) clean else clean.take(max).trimEnd() + "…"
} //取正文首句

/**
 * Map each tool message id to the intent that led to it.
 *
 * Walking in order is enough because the conversation is linear per branch: the last non-blank
 * assistant sentence before a tool row is the reason for it. A silent assistant turn (a bare tool
 * call with no prose) does not clear the remembered sentence, so a model that emits three calls in
 * a row still shows one reason rather than three blanks. That can leave a slightly older sentence
 * on screen, which reads far better than a row with no explanation at all.
 *
 * Error rows and summary rows are skipped: a failure notice is not an intent, and a summary is the
 * compacted form of history rather than the model speaking.
 */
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
} //按顺序回填意图

/** Fallback used while a reply is still streaming: the live body is the intent of the running card */
internal fun streamingIntent(text: String): String = intentLine(text)
