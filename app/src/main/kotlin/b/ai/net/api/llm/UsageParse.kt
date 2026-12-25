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

package b.ai.net.api.llm

import org.json.JSONObject

internal object UsageParse {

    fun map(u: JSONObject?): JSONObject? {
        if (u == null) return null
        val inTok = firstPositive(u, "input_tokens", "prompt_tokens")
        val outTok = firstPositive(u, "output_tokens", "completion_tokens")
        val total = u.optInt("total_tokens", 0).let { if (it > 0) it else inTok + outTok }
        val o =
            JSONObject()
                .put("prompt_tokens", inTok)
                .put("completion_tokens", outTok)
                .put("total_tokens", total)
        val cached = cachedOf(u)
        val cacheWrite = cacheWriteOf(u)
        if (cached > 0) {
            o.put("prompt_tokens_details", JSONObject().put("cached_tokens", cached))
        }
        if (cacheWrite > 0) o.put("cache_creation_input_tokens", cacheWrite)
        return o
    }

    // Prompt tokens the provider had to write into its cache on this call
    fun cacheWriteOf(u: JSONObject?): Int {
        if (u == null) return 0
        val candidates =
            listOf(
                u.optInt("cache_creation_input_tokens", 0),
                u.optInt("cache_write_tokens", 0),
                u.optInt("cached_write_tokens", 0),
            )
        return candidates.maxOrNull() ?: 0
    }

    fun cachedOf(u: JSONObject?): Int {
        if (u == null) return 0
        val candidates =
            listOf(
                u.optJSONObject("prompt_tokens_details")?.optInt("cached_tokens", 0) ?: 0,
                u.optJSONObject("input_tokens_details")?.optInt("cached_tokens", 0) ?: 0,
                u.optInt("cache_read_input_tokens", 0),
                u.optInt("prompt_cache_hit_tokens", 0),
                u.optInt("cached_tokens", 0),
                u.optJSONObject("usageMetadata")?.optInt("cachedContentTokenCount", 0) ?: 0,
            )
        return candidates.maxOrNull() ?: 0
    }

    private fun firstPositive(o: JSONObject, vararg keys: String): Int =
        keys.firstOrNull { o.optInt(it, 0) > 0 }?.let { o.optInt(it, 0) } ?: 0
}