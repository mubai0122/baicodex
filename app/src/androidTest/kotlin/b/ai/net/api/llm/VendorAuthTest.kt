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
 * Pins the vendor detection plus the protocol the provider catalog hands out.
 */

package b.ai.net.api.llm

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.plugin.skill.Providers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.net.api.llm.wire.VendorAuth

@RunWith(AndroidJUnit4::class)
class VendorAuthTest {

    // The codex backend is recognized by host and path together, host alone is not enough
    @Test
    fun codexNeedsBothTheHostAndThePath() {
        assertTrue(VendorAuth.isCodex("https://chatgpt.com/backend-api/codex"))
        assertFalse("host alone must not match", VendorAuth.isCodex("https://chatgpt.com/backend-api/other"))
        assertFalse(VendorAuth.isCodex("https://api.openai.com/v1"))
    }

    // Anthropic is recognized by host, and only the subscription prefix flips the beta flag
    @Test
    fun anthropicDetectionSeparatesKeysFromSubscriptionTokens() {
        assertTrue(VendorAuth.isAnthropic("https://api.anthropic.com/v1"))
        assertFalse(VendorAuth.isAnthropic("https://api.openai.com/v1"))
        val base = "https://api.anthropic.com/v1"
        assertTrue(VendorAuth.isClaudeOAuth(base, "sk-ant-oat01-abc"))
        assertFalse("a plain api key must not take the oauth path", VendorAuth.isClaudeOAuth(base, "sk-ant-api03-abc"))
        assertFalse("another host never counts", VendorAuth.isClaudeOAuth("https://api.openai.com/v1", "sk-ant-oat01-abc"))
    }

    // The protocol parser folds the vendor spellings into the three wire shapes
    @Test
    fun protocolParserFoldsVendorSpellings() {
        assertEquals(LlmClient.PROTO_RESPONSES, LlmClient.protocolOf("responses"))
        assertEquals(LlmClient.PROTO_RESPONSES, LlmClient.protocolOf("resp"))
        assertEquals(LlmClient.PROTO_ANTHROPIC, LlmClient.protocolOf("anthropic"))
        assertEquals(LlmClient.PROTO_ANTHROPIC, LlmClient.protocolOf("claude"))
        assertEquals(LlmClient.PROTO_ANTHROPIC, LlmClient.protocolOf("messages"))
        assertEquals(LlmClient.PROTO_CHAT, LlmClient.protocolOf(""))
        assertEquals(LlmClient.PROTO_CHAT, LlmClient.protocolOf("chat"))
    }

    // The catalog pins each coding tool vendor to the one protocol it speaks
    @Test
    fun codingVendorsPinTheirProtocol() {
        assertEquals(LlmClient.PROTO_RESPONSES, Providers.defaultProtocol(Providers.CODEX))
        assertEquals(LlmClient.PROTO_ANTHROPIC, Providers.defaultProtocol(Providers.CLAUDE_CODE))
        assertEquals("opencode takes an api key only", "", Providers.defaultProtocol(Providers.OPENCODE))
        assertEquals("", Providers.defaultProtocol("deepseek"))
    }

    // Only the two subscription vendors take a login instead of an api key
    @Test
    fun onlySubscriptionVendorsNeedLogin() {
        assertTrue(Providers.needsLogin(Providers.CODEX))
        assertTrue(Providers.needsLogin(Providers.CLAUDE_CODE))
        assertFalse(Providers.needsLogin(Providers.OPENCODE))
        assertFalse(Providers.needsLogin("deepseek"))
    }

    // The three coding tool vendors share one group and their preset urls stay pinned
    @Test
    fun codingGroupHoldsTheThreeVendors() {
        val group = Providers.groups.firstOrNull { it.first == "编程工具" }
        assertTrue("the coding tool group must exist", group != null)
        val ids = group!!.second.map { it.id }
        assertEquals(listOf(Providers.CODEX, Providers.CLAUDE_CODE, Providers.OPENCODE), ids)
        assertEquals("https://chatgpt.com/backend-api/codex", Providers.byId(Providers.CODEX).baseUrl)
        assertEquals("https://api.anthropic.com/v1", Providers.byId(Providers.CLAUDE_CODE).baseUrl)
        assertEquals("https://opencode.ai/zen/v1", Providers.byId(Providers.OPENCODE).baseUrl)
    }
}