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

/**
 * Normalizes the per-request usage object across vendors.
 *
 * Every provider reports cached prompt tokens under a different key:
 *  - OpenAI chat:      prompt_tokens + prompt_tokens_details.cached_tokens
 *  - OpenAI responses: input_tokens  + input_tokens_details.cached_tokens
 *  - Anthropic relay:  cache_read_input_tokens
 *  - DeepSeek:         prompt_cache_hit_tokens
 *  - Gemini:           usageMetadata.cachedContentTokenCount (read at the response root)
 *
 * The usage panel and the cost statistics only understand one shape, so everything is folded
 * into prompt/completion plus `prompt_tokens_details.cached_tokens` here. A missing key must
 * read as "unknown", not as a zero that shadows a later shape: the old Kotlin `?:` chain
 * stopped at the first present object and reported zero cached tokens for every non-OpenAI
 * vendor.
 */

package b.ai.net.api.llm

import org.json.JSONObject

internal object UsageParse {

    /** Folds any vendor usage object into the canonical prompt/completion pair. */
    fun map(u: JSONObject?): JSONObject? {
        if (u == null) return null
        val inTok = firstPositive(u, "input_tokens", "prompt_tokens")
        val outTok = firstPositive(u, "output_tokens", "completion_tokens")
        val total = u.optInt("total_tokens", 0).let { if (it > 0) it else inTok + outTok }
        val o = JSONObject()
            .put("prompt_tokens", inTok)
            .put("completion_tokens", outTok)
            .put("total_tokens", total)
        val cached = cachedOf(u)
        if (cached > 0) {
            o.put("prompt_tokens_details", JSONObject().put("cached_tokens", cached))
        }
        return o
    }

    /** Cached prompt tokens across the vendor shapes, 0 when the provider reports none. */
    fun cachedOf(u: JSONObject?): Int {
        if (u == null) return 0
        val candidates = listOf(
            u.optJSONObject("prompt_tokens_details")?.optInt("cached_tokens", 0) ?: 0,
            u.optJSONObject("input_tokens_details")?.optInt("cached_tokens", 0) ?: 0,
            u.optInt("cache_read_input_tokens", 0),
            u.optInt("prompt_cache_hit_tokens", 0),
            u.optInt("cached_tokens", 0),
            u.optJSONObject("usageMetadata")?.optInt("cachedContentTokenCount", 0) ?: 0
        )
        return candidates.maxOrNull() ?: 0
    }

    /** First key in [keys] that carries a positive token count, 0 when none does. */
    private fun firstPositive(o: JSONObject, vararg keys: String): Int =
        keys.firstOrNull { o.optInt(it, 0) > 0 }?.let { o.optInt(it, 0) } ?: 0
}