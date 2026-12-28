/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-28
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Order and info affordance of the six mode segments shown in the minimal model panel.
 *
 * The plain mode card already explains the no injection mode behind an info glyph, so the
 * compact segment row has to offer the same entry. Both the order and the tip gate live here to
 * keep the row and its test on the same source of truth.
 */

package b.ai.ui.input

import b.ai.core.cfg.app.AgentMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object ModeSeg {

    // Info glyph of the no injection slot, shrunk to 60 percent of the previous 10dp / 12dp pair
    const val INFO_SCALE = 0.6f
    val INFO_SIDE: Dp = 10.dp * INFO_SCALE

    // The hit box is exactly the glyph, any padding around it swallowed taps meant for the slot
    val INFO_HIT: Dp = INFO_SIDE

    // The glyph is parked in the top right corner of its own slot, this inset keeps it off the edge
    val INFO_INSET: Dp = 1.dp

    // The stroke has to shrink with the glyph or the ring fills the whole box
    val INFO_STROKE: Dp = 1.3.dp * INFO_SCALE

    // Left to right order of the segments, index also drives the thumb offset
    val ORDER: List<AgentMode> =
        listOf(
            AgentMode.STANDARD,
            AgentMode.PLAN,
            AgentMode.CODE,
            AgentMode.MINIMAL,
            AgentMode.CREATOR,
            AgentMode.NONE,
        )

    // Index used for the sliding thumb, unknown stored modes fall back to the first slot
    fun indexOf(mode: AgentMode): Int = ORDER.indexOf(mode).coerceAtLeast(0)

    // Only the no injection slot carries the info glyph next to its label
    fun hasInfo(mode: AgentMode): Boolean = mode.noInject

    // The explanation line is shown once the user opened it from the glyph
    fun tipVisible(tipOn: Boolean): Boolean = tipOn

    // Slot under a horizontal position inside the track, used while dragging the thumb
    fun indexAt(x: Float, trackWidth: Int, count: Int = ORDER.size): Int {
        if (trackWidth <= 0 || count <= 0) return 0
        val ratio = (x / trackWidth.toFloat()).coerceIn(0f, 1f)
        return (ratio * count).toInt().coerceIn(0, count - 1)
    }

    // Centre of a slot so the thumb can be released mid drag
    fun centerOf(index: Int, trackWidth: Int, count: Int = ORDER.size): Float {
        if (trackWidth <= 0 || count <= 0) return 0f
        return trackWidth * (index.coerceIn(0, count - 1) + 0.5f) / count
    }
}