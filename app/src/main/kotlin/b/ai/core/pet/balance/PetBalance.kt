/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-02 09:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.pet.balance

import android.os.Handler
import android.os.Looper
import b.ai.core.cfg.app.Cfg
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import org.json.JSONObject

data class Bal(val num: Double?, val text: String, val cny: Boolean) {

    fun below(cnyThreshold: Double) = cny && num != null && num < cnyThreshold
}

data class QuotaRead(val ok: Boolean, val text: String, val value: VendorQuotaValue?)

object PetBalance {

    private const val DS_URL = "https://api.deepseek.com/user/balance"

    private const val TIMEOUT_MS = 8000

    private val MONEY_KEYS =
        listOf(
            "balance",
            "personal_balance",
            "total_balance",
            "total_available",
            "available",
            "remaining",
            "remain",
            "credit",
            "quota",
            "amount",
        )

    private val main = Handler(Looper.getMainLooper())

    fun creds(): Pair<String, String> {
        if (Cfg.apiKey.isNotBlank()) return Cfg.baseUrl to Cfg.apiKey
        val k = runCatching { b.ai.net.vbai.VbaiAuth.key() }.getOrDefault("")
        return if (k.isNotBlank()) b.ai.net.vbai.VbaiAuth.base() to k else "" to ""
    }

    fun endpoint(baseUrl: String): String {
        val base = baseUrl.trim().trimEnd('/')
        if (base.isEmpty()) return DS_URL
        val vbai = base.contains("baiccb.cn") || base.contains("vbai", true)
        if (!vbai) return DS_URL
        return if (base.endsWith("/v1")) "$base/user/balance" else "$base/v1/user/balance"
    }

    fun fetchAsync(baseUrl: String, apiKey: String, cb: (String) -> Unit) {
        fetchNumAsync(baseUrl, apiKey) { cb(it.text) }
    }

    fun fetchNumAsync(baseUrl: String, apiKey: String, cb: (Bal) -> Unit) {
        if (apiKey.isBlank()) {
            main.post { cb(Bal(null, "", true)) }
            return
        }
        Thread {
            val r = runCatching { fetch(baseUrl, apiKey) }.getOrDefault(Bal(null, "", true))
            main.post { cb(r) }
        }
            .apply { isDaemon = true }
            .start()
    }

    fun vendor(baseUrl: String): Vendor? = petVendorFor(baseUrl)

    private fun get(url: String, headers: Map<String, String>): Pair<Int, String> {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        for ((k, v) in headers) conn.setRequestProperty(k, v)
        conn.setRequestProperty("Accept", "application/json")
        conn.connectTimeout = TIMEOUT_MS
        conn.readTimeout = TIMEOUT_MS
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            return code to text
        } finally {
            conn.disconnect()
        }
    }

    private fun bizError(body: String): String {
        val o = runCatching { JSONObject(body) }.getOrNull() ?: return ""
        if (!o.optBoolean("success", true) || !o.optBoolean("ok", true)) {
            return o.optString("msg").ifBlank { o.optString("message") }.ifBlank { "success=false" }
        }
        val code = o.optInt("code", 0)
        if (code != 0 && code != 200 && o.optString("msg").isNotBlank()) return o.optString("msg")
        o.optJSONObject("error")
            ?.optString("message")
            ?.takeIf { it.isNotBlank() }
            ?.let {
                return it
            }
        return ""
    }

    private fun fetch(baseUrl: String, apiKey: String): Bal {

        val v = petVendorFor(baseUrl)
        if (v != null) {
            if (v.kind == "quota") return fetchQuotaBal(v, baseUrl, apiKey)
            if (v.noBalanceApi) return Bal(null, v.apiNote, true)
            val b = v.balance
            if (b != null && b.url.isNotBlank()) {
                runCatching { fetchTemplate(v, b, baseUrl, apiKey) }
                    .getOrNull()
                    ?.let {
                        return it
                    }
            }
        }
        val conn = URL(endpoint(baseUrl)).openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.setRequestProperty("Authorization", "Bearer $apiKey")
        conn.setRequestProperty("Accept", "application/json")
        conn.connectTimeout = TIMEOUT_MS
        conn.readTimeout = TIMEOUT_MS
        try {
            val code = conn.responseCode
            if (code != 200) {

                val err = runCatching {
                    (conn.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
                }
                    .getOrDefault("")
                val msg = runCatching {
                    JSONObject(err).optJSONObject("error")?.optString("message").orEmpty()
                }
                    .getOrDefault("")
                return Bal(null, msg.ifBlank { "HTTP $code" }, true)
            }
            val body =
                BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use {
                    it.readText()
                }
            return parse(body)
        } finally {
            conn.disconnect()
        }
    }

    private fun fetchTemplate(v: Vendor, b: VendorBalance, base: String, key: String): Bal {
        val (code, body) = get(vendorUrl(b.url, base, key), vendorHeaders(b.auth, key))
        if (code !in 200..299) return Bal(null, bizError(body).ifBlank { "HTTP $code" }, true)
        var usageBody: String? = null
        val u = b.usage
        if (u != null) {
            val (uc, ub) = get(vendorUrl(u.url, base, key), vendorHeaders(b.auth, key))
            if (uc in 200..299) usageBody = ub
        }
        val m = vendorParseBalance(v, body, usageBody) ?: return Bal(null, bizError(body), true)
        val cny = v.currency.equals("CNY", true)
        val unit = if (cny) "元" else " ${v.currency}"
        return Bal(m.remaining, String.format(Locale.ROOT, "%.2f", m.remaining) + unit, cny)
    }

    private fun fetchQuotaBal(v: Vendor, base: String, key: String): Bal {
        val q = v.quota ?: return Bal(null, "", true)
        runCatching {
            val (code, body) = get(vendorUrl(q.url, base, key), vendorHeaders(q.auth, key))
            if (code !in 200..299) return Bal(null, bizError(body).ifBlank { "HTTP $code" }, true)
            bizError(body)
                .takeIf { it.isNotBlank() }
                ?.let {
                    return Bal(null, it, true)
                }
            val parsed = vendorParseQuota(v, body) ?: return Bal(null, "", true)
            return Bal(null, vendorQuotaText(parsed), true)
        }
            .getOrNull()
            ?.let {
                return it
            }
        return Bal(null, "", true)
    }

    fun fetchQuotaAsync(baseUrl: String, apiKey: String, cb: (QuotaRead) -> Unit) {
        val v = petVendorFor(baseUrl)
        if (v == null || v.quota == null || apiKey.isBlank()) {
            main.post { cb(QuotaRead(false, "", null)) }
            return
        }
        Thread {
            val out = runCatching {
                val q = v.quota
                val (code, body) =
                    get(vendorUrl(q.url, baseUrl, apiKey), vendorHeaders(q.auth, apiKey))
                if (code !in 200..299)
                    return@runCatching QuotaRead(
                        false,
                        bizError(body).ifBlank { "HTTP $code" },
                        null,
                    )
                val biz = bizError(body)
                if (biz.isNotBlank()) return@runCatching QuotaRead(false, biz, null)
                val parsed = vendorParseQuota(v, body)
                if (parsed == null) QuotaRead(false, "", null)
                else QuotaRead(true, vendorQuotaText(parsed), parsed)
            }
                .getOrDefault(QuotaRead(false, "", null))
            main.post { cb(out) }
        }
            .apply { isDaemon = true }
            .start()
    }

    private fun parse(body: String): Bal {
        val o = runCatching { JSONObject(body) }.getOrNull() ?: return Bal(null, "", true)
        o.optJSONObject("error")
            ?.optString("message")
            ?.takeIf { it.isNotBlank() }
            ?.let {
                return Bal(null, it, true)
            }

        o.optJSONArray("balance_infos")?.optJSONObject(0)?.let { info ->
            val b = money(info, "total_balance")
            if (b.num != null) return b
        }

        val scope = o.optJSONObject("data") ?: o
        for (k in MONEY_KEYS) {
            if (!scope.has(k) || scope.isNull(k)) continue
            val b = money(scope, k)
            if (b.num != null) return b
        }

        for (k in scope.keys()) {
            if (!k.lowercase().contains("balance")) continue
            if (scope.isNull(k)) continue
            val b = money(scope, k)
            if (b.num != null) return b
        }
        return Bal(null, "", true)
    }

    private fun money(scope: JSONObject, key: String): Bal {
        val raw = if (!scope.has(key) || scope.isNull(key)) "" else scope.optString(key)
        val num = raw.toDoubleOrNull()
        val cur = scope.optString("currency").ifBlank { "CNY" }
        val cny = cur.equals("CNY", true)
        if (num == null) return Bal(null, raw, cny)
        val unit = if (cny) "元" else " $cur"
        return Bal(num, String.format(Locale.ROOT, "%.2f", num) + unit, cny)
    }
}
