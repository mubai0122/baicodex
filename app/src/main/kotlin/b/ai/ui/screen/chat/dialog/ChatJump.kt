/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-21
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * File: ChatJump.kt
 * Purpose: Pull the message ids out of a chat_search / chat_context tool output so the tool
 * detail card can offer a jump straight to the conversation that produced them.
 *
 * The jump has to work for a hit that is not in the current session, so both the message id
 * and the owning session id are collected. Everything here is string parsing over the exact
 * text the tool printed, which keeps the parser in step with the exec side without sharing
 * state with it.
 */

package b.ai.ui.screen.chat.dialog

/** One jumpable target: the message to land on and the session it lives in */
internal data class ChatJump(val id: Long, val sessionId: String)

/** Matches `session=<uuid>` as printed, both in the hit line and in the context header */
private val SESSION_RE = Regex("""session=([0-9a-zA-Z-]{4,})""")

/** Matches one printed message id, as `（id=123）` or `id=123`; a trailing space is disallowed so `id= ` never matches */
private val ID_RE = Regex("""id=(\d{1,18})(?!\d)""")

/** Tools whose output carries jumpable ids */
internal fun isChatHistoryTool(toolName: String?): Boolean =
    toolName == "chat_search" || toolName == "chat_context"

/**
 * Ids worth jumping to, in the order they were printed and without duplicates.
 *
 * A missing session id is returned as an empty string: the caller then treats the target as
 * belonging to the session already on screen, which is what chat_context implies when a user
 * opens the card inside that conversation.
 */
internal fun chatJumpTargets(text: String): List<ChatJump> {
    if (text.isBlank()) return emptyList()
    val sid = SESSION_RE.find(text)?.groupValues?.get(1).orEmpty()
    val out = LinkedHashMap<Long, ChatJump>()
    ID_RE.findAll(text).forEach { m ->
        val id = m.groupValues[1].toLongOrNull() ?: return@forEach
        if (id > 0L && id !in out) out[id] = ChatJump(id, sid)
    }
    return out.values.toList()
} //解析可跳转目标