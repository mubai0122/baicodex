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

package b.ai.agent.run

/**
 * One live retry episode of a chat turn, read by the composer card in the chat screen.
 *
 * The agent writes it the moment a request fails and a retry is scheduled, then keeps updating
 * [nth] on every further attempt and finally flips [phase] once the turn settles. The UI only
 * renders it; it never decides when to retry.
 */
data class RetryInfo(
    /** HTTP status code of the failure, or [b.ai.core.cfg.app.Cfg.RETRY_NET] when there was none */
    val code: Int,
    /** Raw error text as reported by the client, already trimmed for display */
    val detail: String,
    /** 1 based number of the retry that is currently running */
    val nth: Int,
    /** How many retries the user allowed in total */
    val total: Int,
    /** See the PHASE_* constants */
    val phase: Int = PHASE_RUNNING
) {
    companion object {
        /** A retry is scheduled or in flight: the card shows a spinner */
        const val PHASE_RUNNING = 0
        /** A retry produced a reply: the card confirms recovery */
        const val PHASE_OK = 1
        /** Every retry failed: the card keeps the last failure and stops counting */
        const val PHASE_FAIL = 2
        /** The user pressed cancel on the card: retrying stopped, the last failure stands */
        const val PHASE_ABORT = 3
    }
}