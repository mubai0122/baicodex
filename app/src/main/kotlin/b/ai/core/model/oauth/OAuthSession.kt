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
 * Session storage and token plumbing for the PKCE vendors.
 *
 * The tokens live in the secret vault, one entry per vendor, so a login survives restarts and a
 * second profile on the same vendor shares the same subscription. All network calls happen here
 * because the callers run them on an io dispatcher.
 */

package b.ai.core.model.oauth

import b.ai.core.cfg.secret.Secret
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

class OAuthError(message: String) : Exception(message)

object OAuthSession {

    private const val KEY_PREFIX = "oauth_"

    private const val CONNECT_MS = 15_000

    private const val READ_MS = 30_000

    // One login attempt: the verifier and state the app generated before the browser opens
    data class Attempt(val vendor: OAuthVendor, val verifier: String, val state: String, val url: String)

    fun start(vendor: OAuthVendor): Attempt {
        val verifier = OAuthVendors.verifier()
        val state = OAuthVendors.state()
        val url = OAuthVendors.authorizeUrl(vendor, OAuthVendors.challenge(verifier), state)
        return Attempt(vendor, verifier, state, url)
    }

    fun load(vendorId: String): OAuthTokens? {
        val raw = Secret.get(key(vendorId))
        if (raw.isBlank()) return null
        val o = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val access = o.optString("access")
        if (access.isBlank()) return null
        return OAuthTokens(
            access = access,
            refresh = o.optString("refresh"),
            expiresAt = o.optLong("expiresAt", 0L),
            accountId = o.optString("accountId"),
        )
    }

    fun save(vendorId: String, tokens: OAuthTokens) {
        val o =
            JSONObject()
                .put("access", tokens.access)
                .put("refresh", tokens.refresh)
                .put("expiresAt", tokens.expiresAt)
                .put("accountId", tokens.accountId)
        Secret.put(key(vendorId), o.toString())
    }

    fun clear(vendorId: String) {
        Secret.put(key(vendorId), "")
    }

    // Reads the pasted callback, exchanges the code and persists the resulting tokens
    fun finish(attempt: Attempt, pasted: String): OAuthTokens {
        val pair =
            OAuthVendors.parseCallback(pasted, attempt.state)
                ?: throw OAuthError("回调地址或授权码无效，state 校验未通过")
        val body = OAuthVendors.exchangeBody(attempt.vendor, pair.first, attempt.verifier, pair.second)
        val raw = post(attempt.vendor.tokenUrl, body, attempt.vendor.jsonExchange)
        val tokens =
            OAuthVendors.parseTokens(raw) ?: throw OAuthError("令牌响应解析失败: ${raw.take(200)}")
        save(attempt.vendor.id, tokens)
        return tokens
    }

    // Returns a usable access token, refreshing it once when it is about to expire
    fun access(vendorId: String, fallback: String): String {
        val vendor = OAuthVendors.byId(vendorId) ?: return fallback
        val tokens = runCatching { load(vendorId) }.getOrNull() ?: return fallback
        if (!OAuthVendors.needsRefresh(tokens.expiresAt)) return tokens.access.ifBlank { fallback }
        val fresh = runCatching { refresh(vendor, tokens) }.getOrNull()
        return fresh?.access ?: tokens.access.ifBlank { fallback }
    }

    fun refresh(vendor: OAuthVendor, tokens: OAuthTokens): OAuthTokens {
        if (tokens.refresh.isBlank()) throw OAuthError("没有 refresh_token，请重新登录")
        val body = OAuthVendors.refreshBody(vendor, tokens.refresh)
        val raw = post(vendor.tokenUrl, body, vendor.jsonExchange)
        val fresh =
            OAuthVendors.parseTokens(raw) ?: throw OAuthError("刷新响应解析失败: ${raw.take(200)}")
        // A refresh reply may omit the refresh token, the previous one stays valid then
        val kept =
            fresh.copy(
                refresh = fresh.refresh.ifBlank { tokens.refresh },
                accountId = fresh.accountId.ifBlank { tokens.accountId },
            )
        save(vendor.id, kept)
        return kept
    }

    fun accountIdOf(vendorId: String): String {
        val tokens = load(vendorId) ?: return ""
        return tokens.accountId.ifBlank { OAuthVendors.accountIdOf(tokens.access) }
    }

    private fun key(vendorId: String): String = KEY_PREFIX + vendorId

    private fun post(url: String, body: String, json: Boolean): String {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = CONNECT_MS
            c.readTimeout = READ_MS
            c.requestMethod = "POST"
            c.doOutput = true
            c.setRequestProperty(
                "Content-Type",
                if (json) "application/json; charset=utf-8"
                else "application/x-www-form-urlencoded",
            )
            c.setRequestProperty("Accept", "application/json")
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) Baicodex")
            c.outputStream.use { it.write(body.toByteArray()) }
            val code = c.responseCode
            val text =
                (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use {
                    it.readText()
                } ?: ""
            if (code !in 200..299) throw OAuthError("HTTP $code: ${text.take(300)}")
            return text
        } catch (e: OAuthError) {
            throw e
        } catch (e: IOException) {
            throw OAuthError("网络错误: ${e.message ?: e.javaClass.simpleName}")
        } finally {
            c.disconnect()
        }
    }
}