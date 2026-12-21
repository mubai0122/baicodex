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

package b.ai.core.data.usage

import b.ai.core.data.db.Repo
import b.ai.net.api.llm.UsageParse
import org.json.JSONObject

/**
 * Books the usage of auxiliary one-shot requests (session title, summary, sub agents, media
 * description) into the same ledger as the main chat loop, tagged with the feature that spent
 * the tokens. The main loop records its own rows because it also knows the streaming latency.
 */
object UsageLog {
    /**
     * Parse usage from a non-streaming response and record one successful row.
     * Returns true when a row was actually written (the response carried usage).
     */
    fun fromResp(
        resp: JSONObject,
        provider: String,
        model: String,
        sessionId: String,
        src: String,
        t0: Long,
        t1: Long = System.currentTimeMillis()
    ): Boolean {
        val u = resp.optJSONObject("usage")
        val p = u?.optInt("prompt_tokens", 0) ?: 0
        val c = u?.optInt("completion_tokens", 0) ?: 0
        if (p + c <= 0) return false
        val cached = UsageParse.cachedOf(u)
        Repo.recordUsage(
            t1, provider, model, sessionId, p, cached.coerceIn(0, p), c,
            ms = (t1 - t0).coerceAtLeast(0L), firstMs = 0L, ok = true, src = src
        )
        return true
    } //记一笔带来源的用量

    /** Record one failed auxiliary attempt so the error rate has a base */
    fun fail(provider: String, model: String, sessionId: String, src: String, t0: Long, code: Int = 0) {
        val now = System.currentTimeMillis()
        Repo.recordUsage(
            now, provider, model, sessionId, 0, 0, 0,
            ms = (now - t0).coerceAtLeast(0L), ok = false, code = code, src = src
        )
    } //记一笔失败
}