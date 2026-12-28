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
 * Pins the pasted callback parsing plus the token payload plumbing.
 */

package b.ai.core.model.oauth

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OAuthCallbackTest {

    // The browser lands on a query string, both the code and the state come back
    @Test
    fun queryCallbackIsParsed() {
        val pair =
            OAuthVendors.parseCallback(
                "http://localhost:1455/auth/callback?code=abc123&state=ST",
                "ST",
            )
        assertNotNull(pair)
        assertEquals("abc123", pair!!.first)
        assertEquals("ST", pair.second)
    }

    // A mismatched state must be rejected, otherwise the csrf check is decorative
    @Test
    fun stateMismatchIsRejected() {
        assertNull(
            OAuthVendors.parseCallback(
                "http://localhost:1455/auth/callback?code=abc&state=OTHER",
                "ST",
            )
        )
    }

    // Claude puts the pair behind the hash fragment, the parser has to read that too
    @Test
    fun fragmentCallbackIsParsed() {
        val pair = OAuthVendors.parseCallback("https://console.anthropic.com/cb#code=xyz&state=ST", "ST")
        assertNotNull(pair)
        assertEquals("xyz", pair!!.first)
    }

    // A bare code without any query is accepted with an empty state
    @Test
    fun bareCodeIsAccepted() {
        val pair = OAuthVendors.parseCallback("plaincode", "ST")
        assertNotNull(pair)
        assertEquals("plaincode", pair!!.first)
        assertEquals("", pair.second)
        assertNull("empty paste must fail", OAuthVendors.parseCallback("   ", "ST"))
    }

    // Codex exchanges on a form body, claude on a json body with the state included
    @Test
    fun exchangeBodyFollowsTheVendorStyle() {
        val form =
            OAuthVendors.exchangeBody(
                OAuthVendors.CODEX_VENDOR,
                "abc",
                "ver",
                "ST",
            )
        assertTrue("form body must carry the grant", form.contains("grant_type=authorization_code"))
        assertTrue("form body must carry the verifier", form.contains("code_verifier=ver"))
        assertFalse("codex must not send the state in the body", form.contains("state="))
        val json =
            OAuthVendors.exchangeBody(
                OAuthVendors.CLAUDE_VENDOR,
                "abc",
                "ver",
                "ST",
            )
        val o = JSONObject(json)
        assertEquals("abc", o.optString("code"))
        assertEquals("ST", o.optString("state"))
        assertEquals("ver", o.optString("code_verifier"))
    }

    // The refresh body keeps the client id and, on codex, the scope
    @Test
    fun refreshBodyKeepsTheClientId() {
        val form = OAuthVendors.refreshBody(OAuthVendors.CODEX_VENDOR, "r1")
        assertTrue(form.contains("grant_type=refresh_token"))
        assertTrue(form.contains("refresh_token=r1"))
        assertTrue("codex refresh must ask for the scope", form.contains("scope="))
        val json = JSONObject(OAuthVendors.refreshBody(OAuthVendors.CLAUDE_VENDOR, "r1"))
        assertEquals("r1", json.optString("refresh_token"))
        assertEquals(OAuthVendors.CLAUDE_VENDOR.clientId, json.optString("client_id"))
    }

    // expires_in becomes an absolute stamp and the account id is read from the id token
    @Test
    fun tokensCarryAnAbsoluteExpiry() {
        val idToken = jwt(JSONObject().put("chatgpt_account_id", "acct-1"))
        val raw =
            JSONObject()
                .put("access_token", "at")
                .put("refresh_token", "rt")
                .put("expires_in", 3600)
                .put("id_token", idToken)
                .toString()
        val t = OAuthVendors.parseTokens(raw, 1_000L)
        assertNotNull(t)
        assertEquals("at", t!!.access)
        assertEquals("rt", t.refresh)
        assertEquals(1_000L + 3600_000L, t.expiresAt)
        assertEquals("acct-1", t.accountId)
        assertNull("a body without an access token must fail", OAuthVendors.parseTokens("{}"))
    }

    // The account id also lives under the openai auth namespace of the id token
    @Test
    fun accountIdIsReadFromTheNestedClaim() {
        val nested = JSONObject().put("https://api.openai.com/auth", JSONObject().put("chatgpt_account_id", "acct-2"))
        assertEquals("acct-2", OAuthVendors.accountIdOf(jwt(nested)))
        assertEquals("", OAuthVendors.accountIdOf("not-a-jwt"))
    }

    // A token without an expiry never triggers a refresh, an almost expired one does
    @Test
    fun needsRefreshOnlyFiresWithAKnownExpiry() {
        assertFalse("unknown expiry must not refresh", OAuthVendors.needsRefresh(0L, 5_000L))
        assertFalse(OAuthVendors.needsRefresh(100_000L, 5_000L))
        assertTrue("the refresh window opens a minute early", OAuthVendors.needsRefresh(50_000L, 5_000L))
    }

    // Builds a jwt whose middle segment decodes to the given payload
    private fun jwt(payload: JSONObject): String {
        val seg =
            android.util.Base64.encodeToString(
                payload.toString().toByteArray(),
                android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or
                    android.util.Base64.NO_PADDING,
            )
        return "hdr.$seg.sig"
    }
}