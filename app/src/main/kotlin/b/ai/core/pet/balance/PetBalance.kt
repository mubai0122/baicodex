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

/**
 * 作用：余额查询（预算卡 / 桌宠 / 启动巡检共用）。
 * 按接口地址判定走哪家：
 * · Vbai 中转站（ai.baiccb.cn）→ GET {base}/user/balance，Authorization: Bearer <svb-v1-...>
 * · 其它 → 沿用 DeepSeek 官方 GET /user/balance
 * 响应做了宽容解析：DeepSeek 的 balance_infos[0].total_balance、
 * 常见网关的 balance / total_balance / total_available / remaining … 都能认；
 * 错误体若带 error.message（OpenAI / Vbai 风格）就直接当失败文案。
 */

package b.ai.core.pet.balance

import android.os.Handler
import android.os.Looper
import b.ai.core.cfg.app.Cfg
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/** 余额结果：num 有值才表示成功拿到数字；cny 表示币种是不是人民币（非人民币不做阈值判断） */
data class Bal(val num: Double?, val text: String, val cny: Boolean) {
    /** 低于阈值（只对人民币生效） */
    fun below(cnyThreshold: Double) = cny && num != null && num < cnyThreshold
} //余额结果

object PetBalance {
    /** DeepSeek 官方余额端点（非 Vbai 的配置一律回落到这里，保持老行为） */
    private const val DS_URL = "https://api.deepseek.com/user/balance"

    private const val TIMEOUT_MS = 8000

    /** 宽容解析时依次尝试的金额字段名（越靠前越可信） */
    private val MONEY_KEYS = listOf(
        "balance",
        "personal_balance",
        "total_balance",
        "total_available",
        "available",
        "remaining",
        "remain",
        "credit",
        "quota",
        "amount"
    )

    private val main = Handler(Looper.getMainLooper())

    /**
     * 余额查询用哪条凭据：当前模型配置优先，其次已登录的 Vbai 一键登录 Key。
     * Key 为空表示没有可用来源（调用方直接不查）。
     */
    fun creds(): Pair<String, String> {
        if (Cfg.apiKey.isNotBlank()) return Cfg.baseUrl to Cfg.apiKey
        val k = runCatching { b.ai.net.vbai.VbaiAuth.key() }.getOrDefault("")
        return if (k.isNotBlank()) b.ai.net.vbai.VbaiAuth.base() to k else "" to ""
    } //取查询凭据

    /**
     * 余额接口地址：
     * Vbai 走 {base}/user/balance（base 一般已带 /v1），其它厂商沿用 DeepSeek 官方端点。
     */
    fun endpoint(baseUrl: String): String {
        val base = baseUrl.trim().trimEnd('/')
        if (base.isEmpty()) return DS_URL
        val vbai = base.contains("baiccb.cn") || base.contains("vbai", true)
        if (!vbai) return DS_URL
        return if (base.endsWith("/v1")) "$base/user/balance" else "$base/v1/user/balance"
    } //接口地址

    /** 后台查余额，结果回主线程；失败也给一句能看的文案（老接口，只要字符串） */
    fun fetchAsync(baseUrl: String, apiKey: String, cb: (String) -> Unit) {
        fetchNumAsync(baseUrl, apiKey) { cb(it.text) }
    } //异步查（字符串）

    /** 后台查余额，回调带数值 Bal，方便做阈值判断；失败 num 为 null */
    fun fetchNumAsync(baseUrl: String, apiKey: String, cb: (Bal) -> Unit) {
        if (apiKey.isBlank()) {
            main.post { cb(Bal(null, "", true)) }
            return
        }
        Thread {
            val r = runCatching { fetch(baseUrl, apiKey) }.getOrDefault(Bal(null, "", true))
            main.post { cb(r) }
        }.apply { isDaemon = true }.start()
    } //异步查（数值）

    private fun fetch(baseUrl: String, apiKey: String): Bal {
        val conn = URL(endpoint(baseUrl)).openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.setRequestProperty("Authorization", "Bearer $apiKey")
        conn.setRequestProperty("Accept", "application/json")
        conn.connectTimeout = TIMEOUT_MS
        conn.readTimeout = TIMEOUT_MS
        try {
            val code = conn.responseCode
            if (code != 200) {
                //错误体里若是 {"error":{"message":"API Key 无效"}} 这种，直接把 message 当文案
                val err = runCatching {
                    (conn.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
                }.getOrDefault("")
                val msg = runCatching {
                    JSONObject(err).optJSONObject("error")?.optString("message").orEmpty()
                }.getOrDefault("")
                return Bal(null, msg.ifBlank { "HTTP $code" }, true)
            }
            val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            return parse(body)
        } finally {
            conn.disconnect()
        }
    } //同步查

    /**
     * 宽容解析：
     * ① 错误体 {error:{message}} → 失败；
     * ② DeepSeek 风格 balance_infos[0].total_balance；
     * ③ 顶层或 data 里的常见金额字段。
     * 都认不出来就返回 num=null、text 为空（界面自己退回「点击查询」）。
     */
    private fun parse(body: String): Bal {
        val o = runCatching { JSONObject(body) }.getOrNull() ?: return Bal(null, "", true)
        o.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
            ?.let { return Bal(null, it, true) }
        //DeepSeek：金额在 balance_infos 数组里，可能多币种，取第一个
        o.optJSONArray("balance_infos")?.optJSONObject(0)?.let { info ->
            val b = money(info, "total_balance")
            if (b.num != null) return b
        }
        //Vbai / 其它网关：可能是顶层，也可能包在 data 里
        val scope = o.optJSONObject("data") ?: o
        for (k in MONEY_KEYS) {
            if (!scope.has(k) || scope.isNull(k)) continue
            val b = money(scope, k)
            if (b.num != null) return b
        }
        //兜底：任何名字里带 balance 的数值字段（remain_balance / wallet_balance / personal_balance …）
        for (k in scope.keys()) {
            if (!k.lowercase().contains("balance")) continue
            if (scope.isNull(k)) continue
            val b = money(scope, k)
            if (b.num != null) return b
        }
        return Bal(null, "", true)
    } //解析余额

    /** 单个字段取值：字符串 / 数字两种写法都收，币种默认人民币 */
    private fun money(scope: JSONObject, key: String): Bal {
        val raw = if (!scope.has(key) || scope.isNull(key)) "" else scope.optString(key)
        val num = raw.toDoubleOrNull()
        val cur = scope.optString("currency").ifBlank { "CNY" }
        val cny = cur.equals("CNY", true)
        if (num == null) return Bal(null, raw, cny)
        val unit = if (cny) "元" else " $cur"
        return Bal(num, String.format(Locale.ROOT, "%.2f", num) + unit, cny)
    } //取金额
} //余额查询