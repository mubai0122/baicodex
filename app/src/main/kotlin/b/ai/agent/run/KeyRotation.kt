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

/**
 * File: KeyRotation.kt
 * Purpose: Pure rules of the API key rotation pool. Which failure freezes a key and which
 * index to try next given the frozen mask. No Cfg, no Android, so tests can pin the policy.
 */

package b.ai.agent.run

/**
 * Whether a failed request freezes the key that served it.
 *
 * Every failure counts. 401 / 402 / 403 / 429 mean the key itself is dead (bad auth, no
 * balance, forbidden, rate limited), 5xx means the upstream behind that key is down, and 0
 * (no status code: connect failure, timeout, reset) means the route to that key is broken.
 * Parking a live key for the freeze window is cheap; retrying a dead key burns the whole turn.
 */
internal fun keyShouldFreeze(code: Int): Boolean = code >= 0

/**
 * First usable index at or after [from], skipping frozen slots.
 *
 * When every key is frozen the pool is exhausted and something must still be tried, so the
 * caller gets [from] modulo size instead of no answer at all.
 */
internal fun nextLiveIdx(frozen: List<Boolean>, from: Int): Int {
    val n = frozen.size
    if (n == 0) return 0
    for (step in 0 until n) {
        val i = (((from + step) % n) + n) % n
        if (!frozen[i]) return i
    }
    return ((from % n) + n) % n
} //可用的下标
