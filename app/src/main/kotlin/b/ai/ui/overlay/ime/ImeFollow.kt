/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-19
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.overlay.ime

internal class ImeFollow {

    fun snap(px: Int, fallbackPx: Int, refHeightPx: Int): Boolean {
        val delta = kotlin.math.abs(px - lastPx)
        lastPx = px

        if (fallbackPx != 0) return false

        val limit =
            kotlin.math.max(JUMP_MIN_PX, kotlin.math.min(refHeightPx * JUMP_FRACTION, JUMP_MAX_PX))
        return delta < limit
    }

    private var lastPx = 0

    companion object {

        private const val JUMP_MIN_PX = 120f

        private const val JUMP_MAX_PX = 260f

        private const val JUMP_FRACTION = 0.12f
    }
}
