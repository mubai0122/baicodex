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
 * Pins the pkce material and the authorize url of the two subscription vendors.
 */

package b.ai.core.model.oauth

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OAuthVendorsTest {

    // Rfc 7636 appendix b: the challenge is the sha256 of the verifier in base64url
    @Test
    fun challengeMatchesTheRfcVector() {
        val verifier = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"
        assertTrue(
            "s256 challenge mismatch",
            OAuthVendors.challenge(verifier) == "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM",
        )
    }

    // A fresh verifier stays inside the rfc length range and carries no padding
    @Test
    fun verifierIsUnpaddedBase64Url() {
        val v = OAuthVendors.verifier()
        assertTrue("verifier too short: ${v.length}", v.length in 43..128)
        assertFalse("verifier must not carry padding", v.contains('='))
        assertFalse("verifier must not carry base64 plus", v.contains('+'))
        assertFalse("verifier must not carry base64 slash", v.contains('/'))
    }

    // Two calls never hand out the same state, otherwise the csrf check would be useless
    @Test
    fun stateIsRandomPerCall() {
        val a = OAuthVendors.state()
        val b = OAuthVendors.state()
        assertTrue("state is empty", a.isNotEmpty())
        assertNotEquals("state repeated", a, b)
    }

    // The codex authorize url carries the cli flow extras and the loopback callback
    @Test
    fun codexAuthorizeUrlCarriesTheCliExtras() {
        val url =
            OAuthVendors.authorizeUrl(
                OAuthVendors.CODEX_VENDOR,
                "CHAL",
                "STATE",
            )
        assertTrue("authorize host missing", url.startsWith("https://auth.openai.com/oauth/authorize?"))
        assertTrue("response type missing", url.contains("response_type=code"))
        assertTrue("challenge method missing", url.contains("code_challenge_method=S256"))
        assertTrue("challenge missing", url.contains("code_challenge=CHAL"))
        assertTrue("state missing", url.contains("state=STATE"))
        assertTrue("originator extra missing", url.contains("originator=codex_cli_rs"))
        assertTrue("simplified flow extra missing", url.contains("codex_cli_simplified_flow=true"))
        assertTrue("loopback callback missing", url.contains("localhost%3A1455"))
    }

    // The claude authorize url keeps its own code flag and console callback
    @Test
    fun claudeAuthorizeUrlCarriesItsCodeFlag() {
        val url =
            OAuthVendors.authorizeUrl(
                OAuthVendors.CLAUDE_VENDOR,
                "CHAL",
                "STATE",
            )
        assertTrue("authorize host missing", url.startsWith("https://claude.ai/oauth/authorize?"))
        assertTrue("code flag missing", url.contains("code=true"))
        assertTrue("console callback missing", url.contains("console.anthropic.com"))
        assertTrue("inference scope missing", url.contains("user%3Ainference"))
    }

    // Every vendor in the list resolves by id and both ids are distinct
    @Test
    fun vendorsResolveById() {
        assertTrue(OAuthVendors.byId(OAuthVendors.CODEX) != null)
        assertTrue(OAuthVendors.byId(OAuthVendors.CLAUDE_CODE) != null)
        assertTrue("unknown vendor must not resolve", OAuthVendors.byId("nope") == null)
        assertNotEquals(OAuthVendors.CODEX, OAuthVendors.CLAUDE_CODE)
    }

    // One attempt fixes the verifier, the state and the url the sheet shows
    @Test
    fun startFreezesTheAttempt() {
        val a = OAuthSession.start(OAuthVendors.CODEX_VENDOR)
        assertTrue("attempt url must carry the state", a.url.contains("state=" + a.state))
        assertTrue(
            "attempt url must carry the challenge of the verifier",
            a.url.contains("code_challenge=" + OAuthVendors.challenge(a.verifier)),
        )
    }
}
