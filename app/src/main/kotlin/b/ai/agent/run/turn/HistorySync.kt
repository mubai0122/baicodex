/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 05:40:00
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

internal object HistorySync {
    data class Plan(val body: List<ChatMsg>, val visible: List<ChatMsg>?)

    fun afterRewrite(list: List<ChatMsg>, front: Boolean): Plan =
        Plan(body = list, visible = if (front) list else null)
}
