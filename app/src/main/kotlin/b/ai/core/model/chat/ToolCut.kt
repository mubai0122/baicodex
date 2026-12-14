/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 06:45:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Truncation marker for tool output.
 *
 * Every tool that shortens its own body appends one of these tails before returning, so a
 * truncated result is still readable by the model. The write path uses [marksCut] to set
 * ChatMsg.truncated once, and the UI falls back to the same check for rows written before
 * that column existed. Living in core keeps the agent layer free of any UI dependency.
 */

package b.ai.core.model.chat

object ToolCut {

    /**
     * All tails currently produced by truncating tools.
     * Adding a new truncation point means adding its tail here, otherwise the card keeps
     * showing 截断 as a plain success.
     */
    private val MARKS = listOf(
        "…已截断",              // http / clipboard / browser bodies
        "…（已截断）",           // session summary text
        "已截断到",              // file outline capped at a declaration count
        "，已截断",              // directory listing capped at an entry count
        "…（修改行太多，已截断）"   // unified diff capped at a row count
    )

    /** True when a tool body ends inside one of the truncation tails. */
    fun marksCut(text: String): Boolean = MARKS.any { text.contains(it) }
} // Truncation marker table