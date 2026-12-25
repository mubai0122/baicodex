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

package b.ai.core.pet.host

data class DockSpot(val x: Int, val y: Int, val left: Boolean)

fun petDock(x: Int, y: Int, w: Int, h: Int, screenW: Int, screenH: Int): DockSpot {
    val maxX = (screenW - w).coerceAtLeast(0)
    val maxY = (screenH - h).coerceAtLeast(0)
    val cx = x.coerceIn(0, maxX)
    val cy = y.coerceIn(0, maxY)
    val dl = cx
    val dr = maxX - cx
    val dt = cy
    val db = maxY - cy
    var nx = cx
    var ny = cy
    val best = minOf(dl, dr, dt, db)
    when (best) {
        dl -> nx = 0
        dr -> nx = maxX
        dt -> ny = 0
        else -> ny = maxY
    }
    val left = nx + w / 2 < screenW / 2
    return DockSpot(nx, ny, left)
}

fun petDockedLeft(x: Int, w: Int, screenW: Int): Boolean = x + w / 2 < screenW / 2
