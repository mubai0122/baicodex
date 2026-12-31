/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-27 22:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Shared registry of the think blocks the user has expanded, the chat screen reads it to know
// when an idle auto scroll to the bottom is wanted
package b.ai.ui.screen.chat.list.fold

import androidx.compose.runtime.mutableStateMapOf

object ThinkOpen {

    // Message ids whose think block currently shows the full reasoning text
    private val expanded = mutableStateMapOf<Long, Unit>()

    val any: Boolean
        get() = expanded.isNotEmpty()

    val count: Int
        get() = expanded.size

    // Registers or drops one block, a block that leaves the list cleans itself up on dispose
    fun set(id: Long, open: Boolean) {
        if (open) expanded[id] = Unit else expanded.remove(id)
    }

    fun clear() {
        expanded.clear()
    }
}
