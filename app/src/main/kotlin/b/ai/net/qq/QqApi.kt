/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-21
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.qq

import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

object QqApi {
    private const val TOKEN_URL = "https://bots.qq.com/app/getAppAccessToken"
    private const val API_BASE = "https://api.sgroup.qq.com"
    private const val SANDBOX_BASE = "https://sandbox.api.sgroup.qq.com"

    private class Token(val value: String, val expiresAt: Long)

    @Volatile private var token: Token? = null

    data class Res(val ok: Boolean, val text: String, val code: Int = 0)

    fun base(sandbox: Boolean): String = if (sandbox) SANDBOX_BASE else API_BASE

    @Synchronized
    fun token(c: QqConf.Cfg, force: Boolean = false): Res {
        val now = System.currentTimeMillis()
        val cached = token
        if (!force && cached != null && now < cached.expiresAt) return Res(true, cached.value)
        val body = JSONObject().put("appId", c.appId).put("clientSecret", c.appSecret).toString()
        val r = http("POST", TOKEN_URL, body, null, c.timeoutMs)
        if (!r.ok) return r
        val o =
            runCatching { JSONObject(r.text) }.getOrNull()
                ?: return Res(false, "换 token 返回看不懂的内容：${r.text.take(200)}", r.code)
        val t = o.optString("access_token").trim()
        if (t.isEmpty()) {
            val msg =
                o.optString("message").ifBlank { o.optString("msg") }.ifBlank { r.text.take(200) }
            return Res(false, "换 token 失败：$msg", r.code)
        }
        val ttl = o.optString("expires_in").toLongOrNull() ?: o.optLong("expires_in", 7200L)
        val remain = (ttl * 1000L - 60_000L).coerceAtLeast(5_000L)
        token = Token(t, now + remain)
        return Res(true, t)
    }

    fun clearToken() {
        token = null
    }

    fun gateway(c: QqConf.Cfg): Res = authed(c, "GET", "/gateway", null)

    fun send(
        c: QqConf.Cfg,
        kind: String,
        target: String,
        content: String,
        markdown: Boolean,
        msgId: String = "",
        msgSeq: Int = 1,
    ): Res {
        val type = if (markdown) 2 else 0
        val body = JSONObject().put("content", content).put("msg_type", type)
        if (msgId.isNotBlank()) body.put("msg_id", msgId).put("msg_seq", msgSeq.coerceIn(1, 5))
        val path =
            when (kind) {
                "c2c" -> "/v2/users/$target/messages"
                "group" -> "/v2/groups/$target/messages"
                "channel" -> "/channels/$target/messages"
                "dms" -> "/dms/$target/messages"
                else -> return Res(false, "不认识的通道：$kind（c2c / group / channel / dms）")
            }
        return authed(c, "POST", path, body.toString())
    }

    private fun authed(c: QqConf.Cfg, method: String, path: String, body: String?): Res {
        for (attempt in 0..1) {
            val t = token(c, force = attempt == 1)
            if (!t.ok) return t
            val r = http(method, base(c.sandbox) + path, body, t.text, c.timeoutMs, c.appId)

            if (r.code == 401 && attempt == 0) {
                clearToken()
                continue
            }
            return r
        }
        return Res(false, "鉴权失败：换了 token 仍然被拒绝")
    }

    private fun http(
        method: String,
        url: String,
        body: String?,
        token: String?,
        timeoutMs: Int,
        appId: String = "",
    ): Res {
        val c = runCatching {
            URL(url).openConnection() as HttpURLConnection
        }
            .getOrElse {
                return Res(false, "地址不合法：$url")
            }
        c.requestMethod = method
        c.connectTimeout = timeoutMs.coerceIn(3_000, 60_000)
        c.readTimeout = timeoutMs.coerceIn(3_000, 60_000)
        c.instanceFollowRedirects = true
        c.setRequestProperty("Accept", "application/json")
        c.setRequestProperty("User-Agent", "Baicodex/QQBot")
        if (token != null) {
            c.setRequestProperty("Authorization", "QQBot $token")
            if (appId.isNotBlank()) c.setRequestProperty("X-Union-Appid", appId)
        }
        if (body != null) {
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        return try {
            if (body != null) c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = c.responseCode
            val text =
                (if (code in 200..299) c.inputStream else c.errorStream)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                    .orEmpty()
            if (code in 200..299) Res(true, text, code)
            else Res(false, "HTTP $code：${explain(text, code)}", code)
        } catch (e: Exception) {
            Res(false, "请求失败：" + (e.message ?: e.javaClass.simpleName))
        } finally {
            c.disconnect()
        }
    }

    private fun explain(text: String, code: Int): String {
        val o = runCatching { JSONObject(text) }.getOrNull()
        val msg = o?.optString("message").orEmpty().ifBlank { o?.optString("msg").orEmpty() }
        val ec = o?.optInt("code", 0) ?: 0
        return when {
            msg.isNotBlank() && ec != 0 -> "$msg（code=$ec）"
            msg.isNotBlank() -> msg
            text.isNotBlank() -> text.take(200)
            else -> if (code == 401 || code == 403) "鉴权没过，检查 appId 与 appSecret" else "服务器没有返回内容"
        }
    }
}
