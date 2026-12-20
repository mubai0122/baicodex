/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-18
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Which follow-up chip rows are still live.
 *
 * A chip row exists to start the very next turn. Once any turn starts, the row is stale: the
 * answer it hangs under is no longer the last one, and tapping it would send a question about a
 * conversation state that has moved on. So the row fades out and never comes back.
 *
 * Nothing is written to the database. Reopening the session shows the rows again, which is
 * correct: the turn counter of a fresh process is 0, and a restored history has no live turn to
 * invalidate them. The state here only tracks what happened since the app started.
 *
 * Two independent reasons a row is gone:
 *  - tapped, recorded in [used] so the row disappears in the same frame the question is sent;
 *  - born before the current [TurnSeq], so a send from the composer, a task alarm or a notice hit
 *    clears every chip row on screen.
 *
 * A row's birth turn is stored by message id the first time it is composed. Storing it instead of
 * reading it during composition is what keeps scrolling away and back from resurrecting a row.
 */

package b.ai.ui.screen.chat.list

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshots.SnapshotStateMap
import b.ai.agent.run.TurnSeq

internal object SuggestLive {

    /** Turn number each chip row was born in, keyed by message id. */
    private val born: SnapshotStateMap<Long, Int> = mutableStateMapOf()

    /** Rows the user already tapped. */
    private val used: SnapshotStateMap<Long, Boolean> = mutableStateMapOf()

    /** Keys for rows shown before their message was persisted, so id 0 cannot collide. */
    private var synthetic = -1L

    /** A key for a row whose message is not stored yet. */
    fun freshKey(): Long = synthetic--

    /** Record the birth turn of [id]. Idempotent, so recomposition cannot shift it. */
    fun note(id: Long) {
        born.putIfAbsent(id, TurnSeq.value.intValue)
    }

    /** Mark [id] as tapped, hiding the whole row immediately. */
    fun use(id: Long) {
        used[id] = true
    }

    /**
     * Whether the row for [id] still belongs to the live turn.
     *
     * Reading [TurnSeq.value] here is what subscribes the caller to the counter, so a send from
     * anywhere in the app recomposes the row and starts its exit animation.
     */
    fun alive(id: Long): Boolean {
        if (used[id] == true) return false
        val start = born[id] ?: return true
        return TurnSeq.value.intValue <= start
    }
} //追问胶囊存活