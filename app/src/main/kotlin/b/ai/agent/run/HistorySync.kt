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

/**
 * Keeps the two in memory history snapshots of a run in step.
 *
 * A run carries the request body history in one field and the visible list in another, and the
 * request body reads the former first. Any operation that rewrites history (rollback, head
 * move, branch switch) must therefore refresh both. Refreshing only the visible list is what
 * made an edit and resend ship the previous answer together with the new question: the model
 * saw the old reply in the body and continued from there.
 */

package b.ai.agent.run

import b.ai.core.model.chat.ChatMsg

internal object HistorySync {

    /**
     * Result of a history rewrite.
     *
     * @param body the list the request body must use from now on, always set
     * @param visible the list the UI must use, null when the session is not on screen and the
     *   visible list belongs to someone else and must not be touched
     */
    data class Plan(val body: List<ChatMsg>, val visible: List<ChatMsg>?)

    /**
     * Both snapshots move together when the session is in front, and the body alone moves when
     * it is running in the background, because the visible list then belongs to another
     * conversation.
     */
    fun afterRewrite(list: List<ChatMsg>, front: Boolean): Plan =
        Plan(body = list, visible = if (front) list else null)
} // History snapshot sync