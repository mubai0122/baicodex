/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-08 19:30:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.run.aux

data class RetryInfo(
    val code: Int,
    val detail: String,
    val nth: Int,
    val total: Int,
    val phase: Int = PHASE_RUNNING,
) {
    companion object {
        const val PHASE_RUNNING = 0
        const val PHASE_OK = 1
        const val PHASE_FAIL = 2
        const val PHASE_ABORT = 3
    }
}
