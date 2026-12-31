/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-20
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.run.aux

internal fun keyShouldFreeze(code: Int): Boolean = code >= 0

internal fun nextLiveIdx(frozen: List<Boolean>, from: Int): Int {
    val n = frozen.size
    if (n == 0) return 0
    for (step in 0 until n) {
        val i = (((from + step) % n) + n) % n
        if (!frozen[i]) return i
    }
    return ((from % n) + n) % n
}
