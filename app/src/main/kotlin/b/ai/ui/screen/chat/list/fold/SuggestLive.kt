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

package b.ai.ui.screen.chat.list.fold

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshots.SnapshotStateMap
import b.ai.agent.run.turn.TurnSeq

internal object SuggestLive {

    private val born: SnapshotStateMap<Long, Int> = mutableStateMapOf()

    private val used: SnapshotStateMap<Long, Boolean> = mutableStateMapOf()

    private var synthetic = -1L

    fun freshKey(): Long = synthetic--

    fun note(id: Long) {
        born.putIfAbsent(id, TurnSeq.value.intValue)
    }

    fun use(id: Long) {
        used[id] = true
    }

    fun alive(id: Long): Boolean {
        if (used[id] == true) return false
        val start = born[id] ?: return true
        return TurnSeq.value.intValue <= start
    }
}
