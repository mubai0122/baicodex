/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-20
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * File: RoundCites.kt
 * Purpose: Resolves the citation map of one reply from the search tool output of the very round
 * that reply belongs to.
 *
 * The old lookup always took the last web_search output of the whole conversation. That let a
 * reply from an older round pick up numbers from someone else's search, and it let a reply that
 * never searched render chips at all. A round is the span between the user message that opened
 * it and the reply being drawn; only search output inside that span may feed its citation chips.
 */

package b.ai.net.search

import b.ai.agent.tool.Tools
import b.ai.core.model.chat.ChatMsg

/**
 * Citation map for [msgId] built from the web_search tool output of its own round.
 *
 * @param list the visible branch in conversation order
 * @param msgId the reply whose [n] markers are being drawn
 * @return index to hit map; empty when the round ran no search, in which case no chip is drawn
 */
internal fun roundCites(list: List<ChatMsg>, msgId: Long): Map<Int, SearchHit> {
    val at = list.indexOfFirst { it.id == msgId }
    if (at < 0) return emptyMap()
    val out = LinkedHashMap<Int, SearchHit>()
    // Walk back to the user message that opened this round; anything before it belongs to
    // an earlier round and must not leak into this reply's chips
    for (i in at - 1 downTo 0) {
        val m = list[i]
        if (m.role == "user") break
        if (m.role == "tool" && m.toolName == Tools.WEB_SEARCH) out.putAll(SearchAgg.citeMap(m.content))
    }
    return out
} //本轮的引用映射
