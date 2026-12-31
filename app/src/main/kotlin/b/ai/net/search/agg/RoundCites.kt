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

package b.ai.net.search.agg

import b.ai.agent.tool.Tools
import b.ai.core.model.chat.ChatMsg

internal fun roundCites(list: List<ChatMsg>, msgId: Long): Map<Int, SearchHit> {
    val at = list.indexOfFirst { it.id == msgId }
    if (at < 0) return emptyMap()
    val out = LinkedHashMap<Int, SearchHit>()

    for (i in at - 1 downTo 0) {
        val m = list[i]
        if (m.role == "user") break
        if (m.role == "tool" && m.toolName == Tools.WEB_SEARCH)
            out.putAll(SearchAgg.citeMap(m.content))
    }
    return out
}
