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
 * PKCE login for the coding tool vendors that sign in with a subscription.
 *
 * Android cannot host the CLIs localhost callback on the port they register, so the flow is the
 * copy paste one the CLIs ship as their headless mode: build the authorize url, let the browser
 * show the callback address, and paste that address back. Everything here is pure so the url and
 * token plumbing stays testable without a browser.
 */

package b.ai.core.model.oauth

import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import org.json.JSONObject

data class OAuthVendor(
    val id: String,
    val label: String,
    val clientId: String,
    val authorizeUrl: String,
    val tokenUrl: String,
    val redirectUri: String,
    val scope: String,
    // Extra query parameters the vendor expects on the authorize call
    val extra: Map<String, String> = emptyMap(),
    // Claude exchanges with a JSON body, Codex with a form body
    val jsonExchange: Boolean = false,
    // Header carrying the account id, only Codex needs one
    val accountHeader: String = "",
)

data class OAuthTokens(
    val access: String,
    val refresh: String,
    val expiresAt: Long,
    val accountId: String,
)

object OAuthVendors {

    const val CODEX = "codex"

    const val CLAUDE_CODE = "claudecode"

    private const val CODEX_AUTH = "https://auth.openai.com"

    private const val CLAUDE_AUTH = "https://claude.ai/oauth/authorize"

    private const val CLAUDE_TOKEN = "https://console.anthropic.com/v1/oauth/token"

    // Codex client id published by the CLI, the callback lives on the loopback port the CLI uses
    val CODEX_VENDOR =
        OAuthVendor(
            id = CODEX,
            label = "ChatGPT",
            clientId = "app_EMoamEEZ73f0CkXaXp7hrann",
            authorizeUrl = "$CODEX_AUTH/oauth/authorize",
            tokenUrl = "$CODEX_AUTH/oauth/token",
            redirectUri = "http://localhost:1455/auth/callback",
            scope = "openid profile email offline_access",
            extra =
                mapOf(
                    "id_token_add_organizations" to "true",
                    "codex_cli_simplified_flow" to "true",
                    "originator" to "codex_cli_rs",
                ),
            jsonExchange = false,
            accountHeader = "chatgpt-account-id",
        )

    // Claude Code client id, the callback page shows the code for the user to copy
    val CLAUDE_VENDOR =
        OAuthVendor(
            id = CLAUDE_CODE,
            label = "Claude Code",
            clientId = "9d1c250a-e61b-44d9-88ed-5944d1962f5e",
            authorizeUrl = CLAUDE_AUTH,
            tokenUrl = CLAUDE_TOKEN,
            redirectUri = "https://console.anthropic.com/oauth/code/callback",
            scope = "org:create_api_key user:profile user:inference",
            extra = mapOf("code" to "true"),
            jsonExchange = true,
        )

    val all: List<OAuthVendor> = listOf(CODEX_VENDOR, CLAUDE_VENDOR)

    fun byId(id: String): OAuthVendor? = all.firstOrNull { it.id == id }

    // A fresh verifier is 64 random bytes in base64url without padding
    fun verifier(rnd: SecureRandom = SecureRandom()): String {
        val bytes = ByteArray(64)
        rnd.nextBytes(bytes)
        return b64(bytes)
    }

    // The challenge is the base64url sha256 of the verifier, the S256 method
    fun challenge(verifier: String): String =
        b64(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))

    fun state(rnd: SecureRandom = SecureRandom()): String {
        val bytes = ByteArray(32)
        rnd.nextBytes(bytes)
        return b64(bytes)
    }

    fun authorizeUrl(vendor: OAuthVendor, challenge: String, state: String): String {
        val params = LinkedHashMap<String, String>()
        params["response_type"] = "code"
        params["client_id"] = vendor.clientId
        params["redirect_uri"] = vendor.redirectUri
        params["scope"] = vendor.scope
        params["code_challenge"] = challenge
        params["code_challenge_method"] = "S256"
        params["state"] = state
        vendor.extra.forEach { (k, v) -> params[k] = v }
        val query = params.entries.joinToString("&") { (k, v) -> "$k=" + urlEnc(v) }
        return vendor.authorizeUrl + "?" + query
    }

    // The pasted text can be the whole callback url or just the code, both are accepted
    fun parseCallback(pasted: String, expectState: String): Pair<String, String>? {
        val raw = pasted.trim()
        if (raw.isEmpty()) return null
        val query =
            raw.substringAfter('?', "").ifBlank { raw }
        var code = ""
        var state = ""
        query
            .split('&')
            .forEach { part ->
                val k = part.substringBefore('=', "")
                val v = part.substringAfter('=', "")
                if (k == "code") code = urlDec(v).trim()
                if (k == "state") state = urlDec(v).trim()
            }
        // Claude shows "#code=..&state=.." in the address bar, the state sits behind the hash
        if (code.isEmpty() && raw.contains("code=")) {
            code = raw.substringAfter("code=", "").substringBefore('&').trim()
            if (raw.contains("state=")) {
                state = raw.substringAfter("state=", "").substringBefore('&').substringBefore('#').trim()
            }
        }
        if (code.isEmpty()) {
            // A bare code was pasted, there is no state to check in that case
            return if (raw.contains("=") || raw.contains(" ")) null else raw to ""
        }
        if (state.isNotEmpty() && expectState.isNotEmpty() && state != expectState) return null
        return code to state
    }

    // Builds the body of the authorization code exchange, form or json per vendor
    fun exchangeBody(
        vendor: OAuthVendor,
        code: String,
        verifier: String,
        state: String = "",
    ): String {
        val fields = LinkedHashMap<String, String>()
        fields["grant_type"] = "authorization_code"
        fields["code"] = code
        fields["client_id"] = vendor.clientId
        fields["redirect_uri"] = vendor.redirectUri
        fields["code_verifier"] = verifier
        if (vendor.jsonExchange && state.isNotEmpty()) fields["state"] = state
        return if (vendor.jsonExchange) JSONObject(fields as Map<*, *>).toString()
        else fields.entries.joinToString("&") { (k, v) -> "$k=" + urlEnc(v) }
    }

    fun refreshBody(vendor: OAuthVendor, refresh: String): String {
        val fields = LinkedHashMap<String, String>()
        fields["grant_type"] = "refresh_token"
        fields["refresh_token"] = refresh
        fields["client_id"] = vendor.clientId
        if (!vendor.jsonExchange) fields["scope"] = vendor.scope
        return if (vendor.jsonExchange) JSONObject(fields as Map<*, *>).toString()
        else fields.entries.joinToString("&") { (k, v) -> "$k=" + urlEnc(v) }
    }

    // Reads the token payload, the account id rides inside the id_token for Codex
    fun parseTokens(raw: String, now: Long = System.currentTimeMillis()): OAuthTokens? {
        val o = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val access = o.optString("access_token")
        if (access.isBlank()) return null
        val refresh = o.optString("refresh_token")
        val expires = o.optLong("expires_in", 0L)
        val idToken = o.optString("id_token")
        val account = accountIdOf(idToken).ifBlank { accountIdOf(access) }
        return OAuthTokens(
            access = access,
            refresh = refresh,
            expiresAt = if (expires > 0) now + expires * 1000 else 0L,
            accountId = account,
        )
    }

    // The chatgpt account id is a claim of the id token, nested under the auth namespace
    fun accountIdOf(jwt: String): String {
        val body = jwtPart(jwt) ?: return ""
        val o = runCatching { JSONObject(body) }.getOrNull() ?: return ""
        o.optString("chatgpt_account_id").takeIf { it.isNotBlank() }?.let {
            return it
        }
        val auth = o.optJSONObject("https://api.openai.com/auth")
        return auth?.optString("chatgpt_account_id").orEmpty()
    }

    // Decodes the middle segment of a jwt, padded back so the json parser accepts it
    fun jwtPart(jwt: String): String? {
        val parts = jwt.split('.')
        if (parts.size < 2) return null
        val seg = parts[1]
        val pad = (4 - seg.length % 4) % 4
        return runCatching {
                String(
                    android.util.Base64.decode(
                        seg + "=".repeat(pad),
                        android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP,
                    ),
                )
            }
            .getOrNull()
    }

    // True when the stored access token is missing or about to expire
    fun needsRefresh(expiresAt: Long, now: Long = System.currentTimeMillis()): Boolean {
        if (expiresAt <= 0L) return false
        return now >= expiresAt - 60_000
    }

    private fun b64(bytes: ByteArray): String =
        android.util.Base64.encodeToString(
            bytes,
            android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING,
        )

    private fun urlEnc(v: String): String = URLEncoder.encode(v, "UTF-8")

    private fun urlDec(v: String): String = runCatching { java.net.URLDecoder.decode(v, "UTF-8") }.getOrDefault(v)
}