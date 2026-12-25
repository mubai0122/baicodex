/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:18
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.music

import android.util.Base64
import android.util.Log
import b.ai.core.cfg.seed.Seeds
import b.ai.core.media.music.MusicCfg
import b.ai.native.security.MiCrypto
import java.math.BigInteger
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.SecureRandom
import org.json.JSONObject

object NeteaseLogin {
    private const val TAG = "bai.music.login"
    private const val BASE = "https://music.163.com"
    private const val UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
    private const val BASE62 = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"

    private val iv: String = Seeds.neteaseIv()
    private val preset: String = Seeds.neteasePreset()
    private val rand = SecureRandom()
    private val exponent: BigInteger by lazy { BigInteger(Seeds.neteaseRsaE(), 16) }
    private val modulus: BigInteger by lazy { BigInteger(Seeds.neteaseRsaN(), 16) }

    private class Resp(val code: Int, val text: String, val cookies: List<String>)

    private fun cookieOf(): String = MusicCfg.cookie("netease")

    private fun csrfOf(): String =
        pairsOf(cookieOf()).firstOrNull { it.first == "__csrf" }?.second.orEmpty()

    private fun pairsOf(raw: String): List<Pair<String, String>> {
        var text = raw.trim()
        if (text.startsWith("Cookie:", ignoreCase = true)) text = text.substring(7).trim()
        if (text.isEmpty()) return emptyList()
        if (!text.contains('=')) return listOf("MUSIC_U" to text)
        val out = ArrayList<Pair<String, String>>()
        text.split(';', '\n', ',').forEach { part ->
            val chunk = part.trim()
            val i = chunk.indexOf('=')
            if (i <= 0) return@forEach
            val k = chunk.substring(0, i).trim()
            val v = chunk.substring(i + 1).trim()
            if (k.isNotEmpty() && v.isNotEmpty() && k.matches(Regex("^[A-Za-z0-9_\\-]+$")))
                out.add(k to v)
        }
        return out
    }

    private fun postForm(path: String, form: String): Resp? {
        val c =
            runCatching {
                (URL(BASE + path).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 12_000
                    readTimeout = 20_000
                    doOutput = true
                    setRequestProperty(
                        "Content-Type",
                        "application/x-www-form-urlencoded; charset=utf-8",
                    )
                    setRequestProperty("User-Agent", UA)
                    setRequestProperty("Referer", "$BASE/")
                    setRequestProperty("Origin", BASE)
                    val ck = cookieOf()
                    if (ck.isNotEmpty()) setRequestProperty("Cookie", ck)
                    outputStream.use { it.write(form.toByteArray(Charsets.UTF_8)) }
                }
            }
                .getOrNull() ?: return null
        return try {
            val code = c.responseCode
            val text = runCatching {
                (if (code in 200..299) c.inputStream else c.errorStream)
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    .orEmpty()
            }
                .getOrDefault("")
            val cookies = runCatching {
                c.headerFields["Set-Cookie"].orEmpty()
            }
                .getOrDefault(emptyList())
            c.disconnect()
            Resp(code, text, cookies)
        } catch (e: Exception) {
            Log.w(TAG, "请求失败: ${e.message}")
            runCatching { c.disconnect() }
            null
        }
    }

    private fun aes(text: String, key: String): String? {
        val out =
            MiCrypto.aes128Cbc(
                key.toByteArray(Charsets.UTF_8),
                iv.toByteArray(Charsets.UTF_8),
                text.toByteArray(Charsets.UTF_8),
                true,
            ) ?: return null
        return Base64.encodeToString(out, Base64.NO_WRAP)
    }

    private fun encrypt(json: String): Pair<String, String>? {
        val secret = buildString(16) { repeat(16) { append(BASE62[rand.nextInt(BASE62.length)]) } }
        val inner = aes(json, preset) ?: return null
        val params = aes(inner, secret) ?: return null
        val reversed = secret.reversed().toByteArray(Charsets.UTF_8)
        val encSecKey =
            BigInteger(1, reversed).modPow(exponent, modulus).toString(16).padStart(256, '0')
        return params to encSecKey
    }

    private fun mergeCookies(lines: List<String>) {
        if (lines.isEmpty()) return
        val cur = LinkedHashMap<String, String>()
        pairsOf(cookieOf()).forEach { (k, v) -> cur[k] = v }
        var dirty = false
        lines.forEach { line ->
            val first = line.substringBefore(';').trim()
            val i = first.indexOf('=')
            if (i <= 0) return@forEach
            val k = first.substring(0, i).trim()
            val v = first.substring(i + 1).trim()
            if (k.isEmpty() || v.isEmpty() || !k.matches(Regex("^[A-Za-z0-9_\\-]+$")))
                return@forEach
            cur[k] = v
            dirty = true
        }
        if (!dirty) return
        MusicCfg.setCookie("netease", cur.entries.joinToString("; ") { "${it.key}=${it.value}" })
    }

    private fun weapi(path: String, params: JSONObject = JSONObject()): JSONObject? {
        val payload = JSONObject(params.toString())
        val csrf = csrfOf()
        if (csrf.isNotEmpty()) payload.put("csrf_token", csrf)
        val enc = encrypt(payload.toString()) ?: return null
        val body =
            "params=" +
                URLEncoder.encode(enc.first, "UTF-8") +
                "&encSecKey=" +
                URLEncoder.encode(enc.second, "UTF-8")
        val r = postForm(path, body) ?: return null
        mergeCookies(r.cookies)
        if (r.text.isBlank()) return null
        return runCatching { JSONObject(r.text) }.getOrNull()
    }

    private fun errText(code: Int, msg: String): String =
        when (code) {
            400 -> "手机号格式不对"
            501 -> "这个手机号还没注册网易云"
            502,
            503 -> "验证码错误，请重新输入"
            504 -> "验证码已过期，请重新获取"
            508,
            509 -> "操作太频繁，歇一会儿再试"
            250 -> "触发了安全验证，过几分钟再试，或改用粘贴 cookie"
            else -> msg.ifBlank { "登录失败（$code）" }
        }

    fun me(): String {
        val j = weapi("/weapi/nuser/account/get") ?: return "网络异常，稍后再试"
        val p = j.optJSONObject("profile") ?: return "未登录（cookie 无效或已过期）"
        val uid = p.optLong("userId")
        if (uid <= 0L) return "未登录（cookie 无效或已过期）"
        val nick = p.optString("nickname").ifBlank { "网易云用户" }
        return nick
    }

    fun sendCaptcha(phone: String, area: String = "86"): String {
        val p = phone.trim()
        if (p.length < 6) return "手机号太短"
        val j =
            weapi(
                "/weapi/sms/captcha/sent",
                JSONObject().put("cellphone", p).put("ctcode", area.trim().ifEmpty { "86" }),
            ) ?: return "网络异常，稍后再试"
        val code = j.optInt("code", -1)
        if (code == 200) return ""
        return errText(code, j.optString("message").ifEmpty { j.optString("msg") })
    }

    fun loginByCaptcha(phone: String, captcha: String, area: String = "86"): String {
        val p = phone.trim()
        val c = captcha.trim()
        if (p.isEmpty() || c.isEmpty()) return "手机号和验证码都要填"
        val j =
            weapi(
                "/weapi/login/cellphone",
                JSONObject()
                    .put("phone", p)
                    .put("countrycode", area.trim().ifEmpty { "86" })
                    .put("captcha", c)
                    .put("rememberLogin", "true"),
            ) ?: return "网络异常，稍后再试"
        val code = j.optInt("code", -1)
        if (code != 200) return errText(code, j.optString("message").ifEmpty { j.optString("msg") })
        val name = me()
        if (name.startsWith("未登录") || name.startsWith("网络")) return "登录已通过，但账号信息没取到，重试一次"
        return "登录成功：$name"
    }

    fun loginByCookie(raw: String): String {
        val pairs = pairsOf(raw)
        if (pairs.isEmpty()) return "没有识别到有效的 cookie"
        val text = pairs.joinToString("; ") { "${it.first}=${it.second}" }
        if (pairs.none { it.first == "MUSIC_U" }) return "cookie 里没有 MUSIC_U，请重新复制完整 cookie"
        val err = MusicCfg.setCookie("netease", text)
        if (err.isNotEmpty()) return err
        val name = me()
        if (name.startsWith("未登录") || name.startsWith("网络")) {
            MusicCfg.clearCookie("netease")
            return "cookie 无效或已过期，请重新获取"
        }
        return "登录成功：$name"
    }

    fun logout() {
        MusicCfg.clearCookie("netease")
    }
}
