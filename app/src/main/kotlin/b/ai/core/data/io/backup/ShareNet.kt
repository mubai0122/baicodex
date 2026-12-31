/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-20
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.data.io.backup

import java.net.HttpURLConnection
import java.net.URL

internal object ShareNet {

    const val UA: String =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

    fun get(
        url: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 20000,
    ): Pair<String, String?> {
        val conn =
            runCatching { URL(url).openConnection() as HttpURLConnection }.getOrNull()
                ?: return "" to "链接格式不对"
        return try {
            conn.connectTimeout = timeoutMs
            conn.readTimeout = timeoutMs
            conn.requestMethod = "GET"
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("User-Agent", UA)
            conn.setRequestProperty("Accept", "application/json, text/html;q=0.9, */*;q=0.8")
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            val code = conn.responseCode
            val final = runCatching { conn.url.toString() }.getOrDefault(url)
            if (final.contains("accounts.google.com")) return "" to "这个分享页需要登录 Google 账号才能查看"
            if (code != 200) return "" to statusText(code)
            conn.inputStream.use { it.readBytes().toString(Charsets.UTF_8) } to null
        } catch (e: Exception) {
            "" to (e.message ?: "网络请求失败")
        } finally {
            runCatching { conn.disconnect() }
        }
    }

    fun postJson(
        url: String,
        body: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 20000,
    ): Pair<String, String?> {
        val conn =
            runCatching { URL(url).openConnection() as HttpURLConnection }.getOrNull()
                ?: return "" to "链接格式不对"
        return try {
            conn.connectTimeout = timeoutMs
            conn.readTimeout = timeoutMs
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.setRequestProperty("User-Agent", UA)
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("Accept", "application/json")
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            if (code != 200) return "" to statusText(code)
            conn.inputStream.use { it.readBytes().toString(Charsets.UTF_8) } to null
        } catch (e: Exception) {
            "" to (e.message ?: "网络请求失败")
        } finally {
            runCatching { conn.disconnect() }
        }
    }

    fun postRaw(
        url: String,
        body: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 20000,
    ): Pair<String, String?> {
        val conn =
            runCatching { URL(url).openConnection() as HttpURLConnection }.getOrNull()
                ?: return "" to "链接格式不对"
        return try {
            conn.connectTimeout = timeoutMs
            conn.readTimeout = timeoutMs
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("User-Agent", UA)
            conn.setRequestProperty("Accept", "application/json, text/html;q=0.9, */*;q=0.8")
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val final = runCatching { conn.url.toString() }.getOrDefault(url)
            if (final.contains("accounts.google.com")) return "" to "这个分享页需要登录 Google 账号才能查看"
            if (code != 200) return "" to statusText(code)
            conn.inputStream.use { it.readBytes().toString(Charsets.UTF_8) } to null
        } catch (e: Exception) {
            "" to (e.message ?: "网络请求失败")
        } finally {
            runCatching { conn.disconnect() }
        }
    }

    fun statusText(code: Int): String =
        when (code) {
            400 -> "链接格式不对，检查链接是否被截断"
            401,
            403 -> "对方没有公开这条对话，或者需要登录才能查看"
            404 -> "这个分享已失效（对方可能删除了对话）"
            429 -> "请求太频繁，稍后再试"
            else -> "服务器返回 $code"
        }

    fun str(v: Any?): String = if (v is String) v else ""

    fun arr(v: Any?): org.json.JSONArray? = v as? org.json.JSONArray

    fun obj(v: Any?): org.json.JSONObject? = v as? org.json.JSONObject
}
