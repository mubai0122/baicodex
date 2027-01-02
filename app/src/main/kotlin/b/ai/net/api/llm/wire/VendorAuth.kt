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
 * Header rules of the two subscription vendors.
 *
 * The codex backend only answers to first party originators and wants the chatgpt account id on
 * every call, while the anthropic messages endpoint wants a bearer token plus a beta flag when the
 * credential is a subscription token. Both rules are decided from the base url and the key alone,
 * so every caller keeps passing a plain key and never learns about vendors.
 */

package b.ai.net.api.llm.wire

import b.ai.core.model.oauth.OAuthSession
import java.net.HttpURLConnection

internal object VendorAuth {

    private const val CODEX_HOST = "chatgpt.com"

    private const val CODEX_PATH = "backend-api/codex"

    private const val ANTHROPIC_HOST = "anthropic.com"

    // Prefix anthropic gives to subscription access tokens, api keys carry a different one
    private const val OAUTH_KEY_PREFIX = "sk-ant-oat"

    // The backend only accepts these first party originators and checks the user agent with them
    private const val ORIGINATOR = "codex_cli_rs"

    // Codex CLI release the wire shape matches, the catalog endpoint validates it as a query param
    const val CLIENT_VERSION = "0.180.0"

    private const val AGENT_UA = "codex_cli_rs/$CLIENT_VERSION"

    fun isCodex(base: String): Boolean =
        base.contains(CODEX_HOST, true) && base.contains(CODEX_PATH, true)

    // The codex model catalog endpoint rejects a request without the client_version query parameter,
    // every other endpoint keeps the plain url
    fun urlFor(base: String, path: String): String {
        val url = base + path
        if (!isCodex(base) || !path.startsWith("/models")) return url
        if (url.contains("client_version=")) return url
        val sep = if (url.contains('?')) "&" else "?"
        return url + sep + "client_version=" + CLIENT_VERSION
    }

    fun isAnthropic(base: String): Boolean = base.contains(ANTHROPIC_HOST, true)

    // A subscription token is recognizable by its prefix, so a pasted api key keeps working
    fun isClaudeOAuth(base: String, key: String): Boolean =
        isAnthropic(base) && key.trim().startsWith(OAUTH_KEY_PREFIX)

    // The codex profile stores no key, the access token comes from the vault and refreshes itself
    fun keyFor(base: String, key: String): String =
        if (isCodex(base)) OAuthSession.access("codex", key) else key

    // Writes every vendor specific header for this request
    fun apply(c: HttpURLConnection, base: String, key: String) {
        if (isCodex(base)) {
            val account = OAuthSession.accountIdOf("codex")
            c.setRequestProperty("originator", ORIGINATOR)
            c.setRequestProperty("User-Agent", AGENT_UA)
            c.setRequestProperty("OpenAI-Beta", "responses=experimental")
            if (account.isNotBlank()) c.setRequestProperty("chatgpt-account-id", account)
            return
        }
        if (isAnthropic(base)) {
            c.setRequestProperty("anthropic-version", AnthropicWire.VERSION)
            if (isClaudeOAuth(base, key)) {
                c.setRequestProperty("anthropic-beta", AnthropicWire.OAUTH_BETA)
            }
        }
    }
}