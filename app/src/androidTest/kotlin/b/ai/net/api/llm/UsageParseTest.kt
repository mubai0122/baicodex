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
 * Pins the cached-token extraction across the vendor usage shapes.
 *
 * The old code used a `?:` chain over optInt(..., 0), so a present-but-zero field shadowed every
 * later shape and the cache hit rate reported zero for every non-OpenAI vendor.
 */

package b.ai.net.api.llm

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UsageParseTest {

    @Test
    fun openAiChatShapeKeepsCachedTokens() {
        val u = JSONObject(
            """{"prompt_tokens":1000,"completion_tokens":20,
                "prompt_tokens_details":{"cached_tokens":900}}"""
        )
        assertEquals(900, UsageParse.cachedOf(u))
        val mapped = UsageParse.map(u)!!
        assertEquals(1000, mapped.optInt("prompt_tokens"))
        assertEquals(900, mapped.optJSONObject("prompt_tokens_details")!!.optInt("cached_tokens"))
    }

    @Test
    fun openAiResponsesShapeIsNormalized() {
        val u = JSONObject(
            """{"input_tokens":1000,"output_tokens":20,
                "input_tokens_details":{"cached_tokens":800}}"""
        )
        val mapped = UsageParse.map(u)!!
        assertEquals(1000, mapped.optInt("prompt_tokens"))
        assertEquals(20, mapped.optInt("completion_tokens"))
        assertEquals(800, mapped.optJSONObject("prompt_tokens_details")!!.optInt("cached_tokens"))
    }

    @Test
    fun zeroInFirstShapeDoesNotShadowAnotherVendorField() {
        // prompt_tokens_details exists but carries 0; the real hit is in the Anthropic field
        val u = JSONObject(
            """{"prompt_tokens":1000,"completion_tokens":20,
                "prompt_tokens_details":{"cached_tokens":0},
                "cache_read_input_tokens":750}"""
        )
        assertEquals(750, UsageParse.cachedOf(u))
    }

    @Test
    fun deepSeekCacheHitFieldIsRead() {
        val u = JSONObject("""{"prompt_tokens":500,"completion_tokens":10,"prompt_cache_hit_tokens":400}""")
        assertEquals(400, UsageParse.cachedOf(u))
    }

    @Test
    fun geminiCachedCountIsRead() {
        val u = JSONObject("""{"usageMetadata":{"cachedContentTokenCount":300}}""")
        assertEquals(300, UsageParse.cachedOf(u))
    }

    @Test
    fun noUsageReportsNoCache() {
        assertEquals(0, UsageParse.cachedOf(null))
        assertEquals(0, UsageParse.cachedOf(JSONObject("""{"prompt_tokens":10}""")))
    }
}