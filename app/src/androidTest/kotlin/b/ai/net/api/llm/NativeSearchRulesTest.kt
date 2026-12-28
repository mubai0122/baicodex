/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-28
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Guards the vendor rules that turn native web search on.
 *
 * Each venue writes its search field on the protocol it actually documents, so a rule declared
 * for one shape must never leak into the other, and the venues added last must resolve at all.
 */

package b.ai.net.api.llm

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NativeSearchRulesTest {

    // OpenAI writes a top level options object on chat and a flat tool on responses
    @Test
    fun openAiUsesDifferentFieldsPerProtocol() {
        val chat = JSONObject()
        NativeSearch.ruleOf("openai", "https://api.openai.com/v1", "gpt-6.3-astra", NativeSearch.CHAT)
            ?.apply
            ?.invoke(chat)
        assertNotNull(chat.optJSONObject("web_search_options"))
        assertFalse(chat.has("tools"))

        val resp = JSONObject()
        NativeSearch.ruleOf("openai", "https://api.openai.com/v1", "gpt-6.3-astra", NativeSearch.RESPONSES)
            ?.apply
            ?.invoke(resp)
        val tools = resp.optJSONArray("tools")
        assertEquals("web_search", tools?.optJSONObject(0)?.optString("type"))
        assertFalse(resp.has("web_search_options"))
    }

    // Volcengine Ark matches on the host and serves both shapes
    @Test
    fun volcengineArkIsCoveredOnBothProtocols() {
        val chat = JSONObject()
        NativeSearch
            .ruleOf("custom", "https://ark.cn-beijing.volces.com/api/v3", "doubao-seed-2-1-pro", NativeSearch.CHAT)
            ?.apply
            ?.invoke(chat)
        assertNotNull(chat.optJSONObject("web_search_options"))

        val resp = JSONObject()
        NativeSearch
            .ruleOf("custom", "https://ark.cn-beijing.volces.com/api/v3", "doubao-seed-2-1-pro", NativeSearch.RESPONSES)
            ?.apply
            ?.invoke(resp)
        assertEquals(
            "web_search",
            resp.optJSONArray("tools")?.optJSONObject(0)?.optString("type"),
        )
    }

    // xAI only searches through a tool on the responses endpoint
    @Test
    fun xAiSearchOnlyExistsOnResponses() {
        assertNotNull(
            NativeSearch.ruleOf("xai", "https://api.x.ai/v1", "grok-4.7", NativeSearch.RESPONSES),
        )
        assertNull(NativeSearch.ruleOf("xai", "https://api.x.ai/v1", "grok-4.7", NativeSearch.CHAT))

        val resp = JSONObject()
        NativeSearch.ruleOf("xai", "https://api.x.ai/v1", "grok-4.7", NativeSearch.RESPONSES)
            ?.apply
            ?.invoke(resp)
        assertEquals(
            "web_search",
            resp.optJSONArray("tools")?.optJSONObject(0)?.optString("type"),
        )
    }

    // A venue counts as searchable when either protocol carries a rule for it
    @Test
    fun supportedCoversVenuesWithAResponsesOnlyRule() {
        assertTrue(NativeSearch.supported("xai", "https://api.x.ai/v1", "grok-4.7"))
        assertTrue(NativeSearch.supported("xai", "https://api.x.ai/v1"))
        assertTrue(NativeSearch.supported("deepseek", "https://api.deepseek.com/v1"))
        assertFalse(NativeSearch.supported("openrouter", "https://openrouter.ai/api/v1"))
    }

    // The existing venues keep working unchanged
    @Test
    fun legacyVenuesKeepTheirFields() {
        val qwen = JSONObject()
        NativeSearch.ruleOf("dashscope", "https://dashscope.aliyuncs.com/compatible-mode/v1")
            ?.apply
            ?.invoke(qwen)
        assertTrue(qwen.optBoolean("enable_search"))

        val moonshot = JSONObject()
        NativeSearch.ruleOf("moonshot", "https://api.moonshot.cn/v1")?.apply?.invoke(moonshot)
        assertEquals(
            "builtin_function",
            moonshot.optJSONArray("tools")?.optJSONObject(0)?.optString("type"),
        )
    }

    // A gateway matches by model name, so a doubao model gets the doubao field not the openai one
    @Test
    fun gatewayMatchesRulesByModelName() {
        val doubao = JSONObject()
        NativeSearch.ruleOf("vbai", "https://api.vbai.cn/v1", "doubao-seed-2-1-pro", NativeSearch.CHAT)
            ?.apply
            ?.invoke(doubao)
        assertNotNull(doubao.optJSONObject("web_search_options"))
        assertEquals(
            "doubao",
            NativeSearch.ruleOf("vbai", "https://api.vbai.cn/v1", "doubao-seed-2-1-pro", NativeSearch.CHAT)?.id,
        )

        // An unknown model on the gateway still falls back to the openai chat rule
        assertEquals(
            "openai",
            NativeSearch.ruleOf("vbai", "https://api.vbai.cn/v1", "gpt-5.6", NativeSearch.CHAT)?.id,
        )
    }
}