/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:17
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.mi

import android.util.Log
import b.ai.core.cfg.secret.Secret
import b.ai.native.security.MiCrypto
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID
import org.json.JSONObject

object MiAuth {
    private const val TAG = "bai.mi.auth"

    const val AUTH_URL = "https://account.xiaomi.com/oauth2/authorize"
    private const val API_HOST = "ha.api.io.mi.com"
    private const val TOKEN_PATH = "/app/v2/ha/oauth/get_token"

    private const val K_UUID = "miot_uuid"
    private const val K_ACCESS = "miot_access"
    private const val K_REFRESH = "miot_refresh"
    private const val K_EXPIRES = "miot_expires"

    data class Token(val access: String, val refresh: String, val expiresTs: Long)

    fun deviceId(): String {
        var u = Secret.get(K_UUID)
        if (u.isEmpty()) {
            u = UUID.randomUUID().toString()
            Secret.put(K_UUID, u)
        }
        return "ha.$u"
    }

    fun state(): String {
        val d = "d=" + deviceId()
        return MiCrypto.sha1Hex(d.toByteArray(Charsets.UTF_8))
    }

    fun authUrl(redirect: String = MiConf.redirect(), skipConfirm: Boolean = true): String {
        val cid = MiConf.clientId()
        if (cid.isEmpty()) return ""
        val q =
            listOf(
                    "redirect_uri" to redirect,
                    "client_id" to cid,
                    "response_type" to "code",
                    "device_id" to deviceId(),
                    "state" to state(),
                    "skip_confirm" to skipConfirm.toString(),
                )
                .joinToString("&") { (k, v) -> "$k=" + URLEncoder.encode(v, "UTF-8") }
        return "$AUTH_URL?$q"
    }

    private fun host(region: String): String =
        if (region.isEmpty() || region == "cn") API_HOST else "$region.$API_HOST"

    private fun call(data: JSONObject, region: String): Token? {
        val conn =
            runCatching {
                (URL(
                            "https://${host(region)}$TOKEN_PATH?data=" +
                                URLEncoder.encode(data.toString(), "UTF-8"),
                        )
                        .openConnection() as HttpURLConnection)
                    .apply {
                        requestMethod = "GET"
                        connectTimeout = 15000
                        readTimeout = 15000
                        setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                        setRequestProperty("User-Agent", "BaiAgent/${deviceId()}")
                    }
            }
                .getOrNull() ?: return null
        try {
            if (conn.responseCode != 200) {
                Log.w(TAG, "换 token 失败，HTTP ${conn.responseCode}")
                return null
            }
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(text)
            if (root.optInt("code", -1) != 0) {
                Log.w(TAG, "换 token 被拒: ${root.optString("message")}")
                return null
            }
            val r = root.optJSONObject("result") ?: return null
            val access = r.optString("access_token")
            val refresh = r.optString("refresh_token")
            if (access.isEmpty() || refresh.isEmpty()) return null
            val ttl = r.optLong("expires_in", 0L)
            return Token(access, refresh, System.currentTimeMillis() + ttl * 800L)
        } catch (e: Exception) {
            Log.w(TAG, "换 token 异常: ${e.message}")
            return null
        } finally {
            conn.disconnect()
        }
    }

    fun login(
        code: String,
        redirect: String = MiConf.redirect(),
        region: String = MiConf.region(),
    ): Token? {
        val cid = MiConf.clientId()
        if (cid.isEmpty()) {
            Log.w(TAG, "没注入 client_id，换 token 无从谈起")
            return null
        }
        val data =
            JSONObject()
                .put("client_id", cid)
                .put("redirect_uri", redirect)
                .put("code", code)
                .put("device_id", deviceId())
        val t = call(data, region) ?: return null
        save(t)
        return t
    }

    fun refresh(region: String = MiConf.region()): Token? {
        val cid = MiConf.clientId()
        if (cid.isEmpty()) return null
        val rt = Secret.get(K_REFRESH)
        if (rt.isEmpty()) return null
        val data =
            JSONObject()
                .put("client_id", cid)
                .put("redirect_uri", MiConf.redirect())
                .put("refresh_token", rt)
        val t = call(data, region) ?: return null
        save(t)
        return t
    }

    fun access(region: String = MiConf.region()): String? {
        val a = Secret.get(K_ACCESS)
        if (a.isEmpty()) return null
        val exp = Secret.get(K_EXPIRES).toLongOrNull() ?: 0L
        if (System.currentTimeMillis() < exp) return a
        return refresh(region)?.access
    }

    fun save(t: Token) {
        Secret.put(K_ACCESS, t.access)
        Secret.put(K_REFRESH, t.refresh)
        Secret.put(K_EXPIRES, t.expiresTs.toString())
    }

    fun logout() {
        Secret.put(K_ACCESS, "")
        Secret.put(K_REFRESH, "")
        Secret.put(K_EXPIRES, "")
    }

    fun logged(): Boolean = Secret.get(K_ACCESS).isNotEmpty() || Secret.get(K_REFRESH).isNotEmpty()

    const val SOURCE = "miot_conf.json"
}
