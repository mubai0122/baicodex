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

package b.ai.ui.overlay

/**
 * Decides per sample whether the page should follow the keyboard inset directly or ease towards it.
 *
 * Input methods do not agree on how they report the inset. Some (Baidu mi) deliver an animated
 * stream, one sample per frame, so easing on top of it restarts the tween every frame and the page
 * visibly trails the keyboard. Others (Breeno) report one jump after the keyboard has already
 * moved, so following directly would make the input bar pop with no animation at all.
 *
 * The tell is the step size of a single sample: an animation frame covers a small slice of the
 * keyboard height, a jump covers nearly all of it. Both directions are handled the same way.
 */
internal class ImeFollow {
    /**
     * True when this sample should be followed directly instead of eased towards.
     *
     * @param px keyboard height reported by this sample
     * @param fallbackPx non zero when the height comes from the visible frame estimate, which is a
     *   coarse single jump on every rom, so it always needs the local easing
     * @param refHeightPx root view height, used to scale the jump threshold across devices
     */
    fun snap(px: Int, fallbackPx: Int, refHeightPx: Int): Boolean {
        val delta = kotlin.math.abs(px - lastPx)
        lastPx = px
        // The visible frame estimate is a coarse jump by construction: always ease it
        if (fallbackPx != 0) return false
        // One animation frame never covers more than a small slice of the screen, so a step past the
        // limit means the input method reported the final height in one shot and we must ease it
        val limit = kotlin.math.max(JUMP_MIN_PX, kotlin.math.min(refHeightPx * JUMP_FRACTION, JUMP_MAX_PX))
        return delta < limit
    }

    /** Last seen inset, only to measure the step of the next sample */
    private var lastPx = 0

    companion object {
        /** Smallest step that still counts as a jump, keeps near noise height changes smooth */
        private const val JUMP_MIN_PX = 120f
        /** Ceiling of the jump threshold, keeps very tall screens from swallowing real jumps */
        private const val JUMP_MAX_PX = 260f
        /** Share of the root height that separates one animation frame from a single jump */
        private const val JUMP_FRACTION = 0.12f
    }
}