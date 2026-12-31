/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.pet.say.seq

data class BubbleSpot(val x: Int, val y: Int, val below: Boolean)

fun bubbleSpot(
    iconX: Int,
    iconW: Int,
    iconTop: Int,
    iconBottom: Int,
    bw: Int,
    bh: Int,
    screenW: Int,
    screenH: Int,
    gap: Int,
): BubbleSpot {
    val maxX = (screenW - bw).coerceAtLeast(0)
    val maxY = (screenH - bh).coerceAtLeast(0)
    val x = (iconX + iconW / 2 - bw / 2).coerceIn(0, maxX)
    val above = iconTop - bh - gap
    if (above >= 0) return BubbleSpot(x, above, false)
    val below = (iconBottom + gap).coerceIn(0, maxY)
    return BubbleSpot(x, below, true)
}

data class PetVisual(val x: Int, val w: Int, val top: Int, val bottom: Int)

fun petVisualRect(
    boxX: Int,
    boxY: Int,
    boxSize: Int,
    frameW: Int,
    frameH: Int,
    l: Float,
    t: Float,
    r: Float,
    b: Float,
): PetVisual {
    if (frameW <= 0 || frameH <= 0 || boxSize <= 0) {
        return PetVisual(boxX, boxSize.coerceAtLeast(1), boxY, boxY + boxSize.coerceAtLeast(1))
    }
    val scale = minOf(boxSize.toFloat() / frameW, boxSize.toFloat() / frameH)
    val dw = frameW * scale
    val dh = frameH * scale
    val ox = (boxSize - dw) / 2f
    val oy = (boxSize - dh) / 2f
    val left = l.coerceIn(0f, 1f)
    val top = t.coerceIn(0f, 1f)
    val right = r.coerceIn(left, 1f)
    val bottom = b.coerceIn(top, 1f)

    val x = Math.round(boxX + ox + left * dw)
    val w = Math.round((right - left) * dw).coerceAtLeast(1)
    val vy = Math.round(boxY + oy + top * dh)
    val vb = Math.round(boxY + oy + bottom * dh).coerceAtLeast(vy + 1)
    return PetVisual(x, w, vy, vb)
}
