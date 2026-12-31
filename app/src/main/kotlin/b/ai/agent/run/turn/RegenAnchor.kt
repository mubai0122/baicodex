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

package b.ai.agent.run.turn

import b.ai.core.model.chat.ChatMsg

internal fun regenAnchor(list: List<ChatMsg>, msgId: Long): Long {
    val at = list.indexOfFirst { it.id == msgId }
    if (at <= 0) return 0L
    for (i in at - 1 downTo 0) {
        if (list[i].role == "user") return list[i].id
    }
    return 0L
}

internal fun wouldKeepToolResults(list: List<ChatMsg>, msgId: Long): Boolean {
    val at = list.indexOfFirst { it.id == msgId }
    if (at < 0) return false
    for (i in at - 1 downTo 0) {
        if (list[i].role == "user") return false
        if (list[i].role == "tool") return true
    }
    return false
}
