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
 * File: RegenAnchor.kt
 * Purpose: Finds the point a regenerate must rewind to, so the whole round runs again including
 * its tool calls instead of reusing the results the previous attempt already produced.
 *
 * The bug this closes: regenerating a reply rewound exactly one node, which for a finished round
 * lands on the last tool result. The history then still contained the tool output, so the model
 * simply answered from it and never called the tool again. The user asked for the step to run
 * again and got an instant reply instead.
 *
 * Rewinding to the user message that opened the round is the only anchor that makes "run it again"
 * mean what it says: the response, its tool calls and their results all belong to the attempt being
 * replaced, so all of them leave the history together.
 *
 * Pure list work, so every shape of round is testable without a database or a device.
 */

package b.ai.agent.run

import b.ai.core.model.chat.ChatMsg

/**
 * The id a regenerate should rewind to for [msgId].
 *
 * @param list the current branch, in conversation order
 * @param msgId the message the user asked to regenerate
 * @return the id of the user message that opened the round, or 0 when there is none, in which case
 *   the caller keeps its old single node rewind rather than rewinding to the very beginning
 */
internal fun regenAnchor(list: List<ChatMsg>, msgId: Long): Long {
    val at = list.indexOfFirst { it.id == msgId }
    if (at <= 0) return 0L
    // Walk back through this round: tool results and intermediate steps all belong to it
    for (i in at - 1 downTo 0) {
        if (list[i].role == "user") return list[i].id
    }
    return 0L
} //重新生成的回溯锚点

/**
 * Whether rewinding to [msgId] would leave tool results from the same round in the history.
 *
 * Used by the run loop to tell the two cases apart: a plain one node rewind is fine at the start of
 * a round, but any round that already ran tools must rewind past them.
 */
internal fun wouldKeepToolResults(list: List<ChatMsg>, msgId: Long): Boolean {
    val at = list.indexOfFirst { it.id == msgId }
    if (at < 0) return false
    for (i in at - 1 downTo 0) {
        if (list[i].role == "user") return false
        if (list[i].role == "tool") return true
    }
    return false
}