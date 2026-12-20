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

package b.ai.core.data.io

import java.net.HttpURLConnection
import java.net.URL

/**
 * Tiny HTTP helper shared by the share link importers.
 *
 * Every board answers the same way for the failures that matter, so the status code mapping
 * lives here once: a dead link is a normal thing for a user to hit and must come back as
 * readable text, never as an exception.
 */
internal object ShareNet {
    /** Desktop UA: several boards answer a bare client with an HTML shell or an empty body */
    const val UA: String = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

    /**
     * GET a URL and return the body plus an optional readable error.
     *
     * Redirects are followed by the platform itself; when the final address lands on a sign in
     * page the caller learns that instead of getting an empty HTML body handed to the parser.
     */
    fun get(url: String, headers: Map<String, String> = emptyMap(), timeoutMs: Int = 20000): Pair<String, String?> {
        val conn = runCatching { URL(url).openConnection() as HttpURLConnection }.getOrNull()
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
    } //get text

    /** POST a JSON body and return the response text plus an optional readable error */
    fun postJson(
        url: String,
        body: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 20000
    ): Pair<String, String?> {
        val conn = runCatching { URL(url).openConnection() as HttpURLConnection }.getOrNull()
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
    } //post json

    /** POST a raw (already encoded) body with a caller supplied content type */
    fun postRaw(
        url: String,
        body: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 20000
    ): Pair<String, String?> {
        val conn = runCatching { URL(url).openConnection() as HttpURLConnection }.getOrNull()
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
    } //post raw body

    /** Map a failing status code to text a user can act on */
    fun statusText(code: Int): String = when (code) {
        400 -> "链接格式不对，检查链接是否被截断"
        401, 403 -> "对方没有公开这条对话，或者需要登录才能查看"
        404 -> "这个分享已失效（对方可能删除了对话）"
        429 -> "请求太频繁，稍后再试"
        else -> "服务器返回 $code"
    } //status text

    /** Read a string out of a JSON array slot, tolerating objects, numbers and nulls */
    fun str(v: Any?): String = if (v is String) v else ""

    /** Navigate an array slot as an array, or null when the slot holds anything else */
    fun arr(v: Any?): org.json.JSONArray? = v as? org.json.JSONArray

    /** Navigate an array slot as an object, or null when the slot holds anything else */
    fun obj(v: Any?): org.json.JSONObject? = v as? org.json.JSONObject
} //share http helper