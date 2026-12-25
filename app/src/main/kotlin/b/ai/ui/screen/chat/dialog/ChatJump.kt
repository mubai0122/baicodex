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

package b.ai.ui.screen.chat.dialog

internal data class ChatJump(val id: Long, val sessionId: String)

private val SESSION_RE = Regex("""session=([0-9a-zA-Z-]{4,})""")

private val ID_RE = Regex("""id=(\d{1,18})(?!\d)""")

internal fun isChatHistoryTool(toolName: String?): Boolean =
    toolName == "chat_search" || toolName == "chat_context"

internal fun chatJumpTargets(text: String): List<ChatJump> {
    if (text.isBlank()) return emptyList()
    val sid = SESSION_RE.find(text)?.groupValues?.get(1).orEmpty()
    val out = LinkedHashMap<Long, ChatJump>()
    ID_RE.findAll(text).forEach { m ->
        val id = m.groupValues[1].toLongOrNull() ?: return@forEach
        if (id > 0L && id !in out) out[id] = ChatJump(id, sid)
    }
    return out.values.toList()
}
