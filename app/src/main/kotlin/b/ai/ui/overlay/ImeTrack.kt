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

package b.ai.ui.overlay

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/**
 * Keyboard tracking values that must stay out of snapshot state.
 *
 * The platform reports one ime inset per animation frame. Holding those values in mutableStateOf
 * made every keyboard frame invalidate the entire chat screen: the layout pass re-measured the
 * list, the input bar and the whole message tree, which is the stutter the user sees. These fields
 * are written on the main thread and read from layout callbacks and coroutine bodies only, so plain
 * fields are both correct and free.
 */
internal class ImeTrack {
    /** Current keyboard height in px, mirrors Ime.inset */
    var rawPx = 0

    /** False while the inset is still moving, here so layout callbacks can skip position capture */
    var settled = true

    /**
     * Bumped once every time the inset animation finishes.
     *
     * The layout callbacks skip position capture while the inset moves, so the input bar's top
     * value held in snapshot state is stale right after the keyboard closes. Observing this tick
     * lets the input bar publish the last bounds it saw and re-anchor its popups.
     */
    var settleTick by mutableIntStateOf(0)
}