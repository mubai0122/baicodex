/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pure helpers behind the send queue ordering.
 *
 * The queue bar lets a row be dragged to another slot, so the slot math lives here and stays free
 * of Compose so the tests can pin the bounds and the move result.
 */

package b.ai.agent.run.aux

import kotlin.math.roundToInt

// A drop slot is always clamped inside the queue, an out of range index never escapes
internal fun queueMoveTo(from: Int, to: Int, size: Int): Int =
    if (size <= 0 || from !in 0 until size) from else to.coerceIn(0, size - 1)

// Moves one entry to a new slot and keeps the remaining entries in their relative order
internal fun <T> queueMoveBy(items: List<T>, from: Int, to: Int): List<T> {
    if (from !in items.indices) return items
    val target = queueMoveTo(from, to, items.size)
    if (target == from) return items
    val next = items.toMutableList()
    val moved = next.removeAt(from)
    next.add(target, moved)
    return next
}

// The slot a dragged row aims at for the finger travel measured in pixels
internal fun queueDragSlot(from: Int, dragDy: Float, rowPx: Float, size: Int): Int =
    if (size <= 0 || rowPx <= 0f) from
    else queueMoveTo(from, from + (dragDy / rowPx).roundToInt(), size)
