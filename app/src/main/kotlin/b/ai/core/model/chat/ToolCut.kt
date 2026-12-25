/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 06:45:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.model.chat

object ToolCut {

    private val MARKS =
        listOf(
            "…已截断",
            "…（已截断）",
            "已截断到",
            "，已截断",
            "…（修改行太多，已截断）",
        )

    fun marksCut(text: String): Boolean = MARKS.any { text.contains(it) }
}
