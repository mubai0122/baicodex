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
 * Network layer of the subscription quota bars.
 *
 * The three coding tool vendors publish their rate limit numbers on undocumented endpoints, so
 * every read walks the candidate list until one answers, keeps one cached entry per vendor and
 * never retries right away after a failure. The entry stores failure codes instead of sentences
 * so the settings page owns the wording in all locales, and every call runs off the main thread.
 */

package b.ai.core.model.quota

import b.ai.core.misc.state.MainState
import b.ai.core.model.oauth.OAuthSession
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

// One cached quota read per vendor, the failure code is machine readable and localized by the ui
data class QuotaEntry(
    val snapshot: QuotaSnapshot? = null,
    val fail: String = "",
    val detail: String = "",
    val at: Long = 0L,
    val busy: Boolean = false,
)

object QuotaFetch {

    const val FAIL_LOGIN = "login"

    const val FAIL_RATE = "rate"

    const val FAIL_NONE = "none"

    const val FAIL_NET = "net"

    const val FAIL_HTTP = "http"

    private const val CONNECT_MS = 10_000

    private const val READ_MS = 15_000

    // The codex cli polls its usage endpoint once a minute, a fresh entry lives that long
    private const val FRESH_MS = 60_000L

    // A failed read waits a little longer so opening the page never hammers the endpoint
    private const val RETRY_MS = 20_000L

    // First party codex identity, the backend only answers its own cli originator
    private const val CODEX_ORIGINATOR = "codex_cli_rs"

    private const val CODEX_UA = "codex_cli_rs/0.0.1"

    // The claude usage endpoint answers 401 unless the oauth beta flag is present
    private const val CLAUDE_BETA = "oauth-2025-04-20"

    private const val CLAUDE_VERSION = "2023-06-01"

    private const val CLAUDE_UA = "claude-code/2.0.0"

    private val state = MainState<Map<String, QuotaEntry>>(emptyMap())

    fun entry(providerId: String): QuotaEntry = state.value[providerId] ?: QuotaEntry()

    // Reads once per mount, the cache covers the repeats while the entry is still fresh
    fun ensure(providerId: String, baseUrl: String, key: String) {
        if (!Quota.supports(providerId)) return
        val cur = entry(providerId)
        if (cur.busy) return
        val gap = if (cur.snapshot != null) FRESH_MS else RETRY_MS
        if (cur.at > 0L && System.currentTimeMillis() - cur.at < gap) return
        start(providerId, baseUrl, key)
    }

    // The refresh button always goes out, the caller only has to guard against double taps
    fun refresh(providerId: String, baseUrl: String, key: String) {
        if (!Quota.supports(providerId)) return
        if (entry(providerId).busy) return
        start(providerId, baseUrl, key)
    }

    private fun start(providerId: String, baseUrl: String, key: String) {
        put(providerId, entry(providerId).copy(busy = true))
        Thread {
                val out =
                    runCatching { fetch(providerId, baseUrl, key) }
                        .getOrElse { QuotaEntry(fail = FAIL_NET, detail = it.message.orEmpty(), at = now()) }
                put(providerId, out.copy(busy = false))
            }
            .apply {
                isDaemon = true
                name = "quota-$providerId"
            }
            .start()
    }

    private fun put(providerId: String, e: QuotaEntry) {
        state.value = state.value + (providerId to e)
    }

    private fun now(): Long = System.currentTimeMillis()

    // Walks the candidate endpoints until one answers with a payload the parser understands
    private fun fetch(providerId: String, baseUrl: String, key: String): QuotaEntry {
        val at = now()
        val token = tokenOf(providerId, key)
        if (token.isBlank()) return QuotaEntry(fail = FAIL_LOGIN, at = at)
        var detail = ""
        for (url in Quota.urlCandidates(providerId, baseUrl)) {
            val (code, body) = get(url, headersOf(providerId, token))
            when {
                code in 200..299 -> {
                    val snap = Quota.parse(providerId, body, at)
                    return if (snap == null || snap.windows.isEmpty())
                        QuotaEntry(fail = FAIL_NONE, at = at)
                    else QuotaEntry(snapshot = snap, at = at)
                }
                code == 429 -> return QuotaEntry(fail = FAIL_RATE, detail = "HTTP 429", at = at)
                code <= 0 -> {
                    detail = body
                    return QuotaEntry(fail = FAIL_NET, detail = detail, at = at)
                }
                else -> detail = "HTTP $code"
            }
        }
        return QuotaEntry(fail = FAIL_HTTP, detail = detail, at = at)
    }

    // A codex or claude profile may carry either a vault session or a pasted subscription token
    private fun tokenOf(providerId: String, key: String): String =
        when (providerId) {
            Quota.CODEX -> OAuthSession.access(Quota.CODEX, key).trim()
            Quota.CLAUDE_CODE -> OAuthSession.access(Quota.CLAUDE_CODE, key).trim()
            else -> key.trim()
        }

    private fun headersOf(providerId: String, token: String): Map<String, String> =
        when (providerId) {
            Quota.CODEX -> {
                val h = LinkedHashMap<String, String>()
                h["Authorization"] = "Bearer $token"
                h["Accept"] = "application/json"
                h["originator"] = CODEX_ORIGINATOR
                h["User-Agent"] = CODEX_UA
                val account = runCatching { OAuthSession.accountIdOf(Quota.CODEX) }.getOrDefault("")
                if (account.isNotBlank()) h["ChatGPT-Account-Id"] = account
                h
            }
            Quota.CLAUDE_CODE ->
                mapOf(
                    "Authorization" to "Bearer $token",
                    "Accept" to "application/json",
                    "anthropic-beta" to CLAUDE_BETA,
                    "anthropic-version" to CLAUDE_VERSION,
                    "User-Agent" to CLAUDE_UA,
                )
            else ->
                mapOf("Authorization" to "Bearer $token", "Accept" to "application/json")
        }

    // A transport failure comes back as code minus one so the caller can tell it from http errors
    private fun get(url: String, headers: Map<String, String>): Pair<Int, String> {
        val c =
            runCatching { URL(url).openConnection() as HttpURLConnection }.getOrNull()
                ?: return -1 to url
        return try {
            c.connectTimeout = CONNECT_MS
            c.readTimeout = READ_MS
            c.requestMethod = "GET"
            headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
            val code = c.responseCode
            val text =
                (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use {
                    it.readText()
                } ?: ""
            code to text
        } catch (e: IOException) {
            -1 to (e.message ?: e.javaClass.simpleName)
        } finally {
            runCatching { c.disconnect() }
        }
    }
}
