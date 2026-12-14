/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-02
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * 作用：博查（Bocha AI）搜索客户端（POST api.bochaai.com/v1/web-search，Bearer 鉴权）。
 * 中文网页覆盖好，适合国内查询；结果在 data.webPages.value[]。
 */

package b.ai.net.search

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** 博查搜索：body 里 count 控制条数，summary=true 让服务端给摘要 */
object Bocha {
    private const val ENDPOINT = "https://api.bochaai.com/v1/web-search"

    fun search(key: String, query: String, maxResults: Int = 5): String {
        if (key.isBlank()) return "未配置博查 API Key：请到 设置 → 扩展 → 搜索平台 里填写后再试。"
        if (query.isBlank()) return "搜索词为空。"
        val n = maxResults.coerceIn(1, 20)
        val body = JSONObject()
            .put("query", query)
            .put("count", n)
            .put("summary", true)
            .toString()
        val raw = runCatching { post(body, key) }.getOrElse { return "搜索失败：${it.message}" }
        return render(raw, query)
    } //执行一次搜索

    private fun post(body: String, key: String): String {
        val c = URL(ENDPOINT).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 30_000
        c.requestMethod = "POST"
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        c.setRequestProperty("Authorization", "Bearer $key")
        return try {
            c.outputStream.use { it.write(body.toByteArray()) }
            val code = c.responseCode
            val text = (if (code in 200..299) c.inputStream else c.errorStream)
                ?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) throw IOException("HTTP $code: ${text.take(300)}")
            text
        } finally {
            c.disconnect()
        }
    } //POST 并统一错误文本

    private fun render(raw: String, query: String): String {
        val o = runCatching { JSONObject(raw) }.getOrElse { return "响应不是 JSON：${raw.take(300)}" }
        val code = o.optInt("code", 200)
        if (code != 200) return "搜索失败：${o.optString("msg").ifBlank { "错误码 $code" }}"
        val arr = o.optJSONObject("data")?.optJSONObject("webPages")?.optJSONArray("value")
        if (arr == null || arr.length() == 0) return "没搜到结果：$query"
        val sb = StringBuilder("结果（$query）：\n")
        for (i in 0 until arr.length()) {
            val r = arr.optJSONObject(i) ?: continue
            sb.append("\n[${i + 1}] ").append(r.optString("name").ifBlank { "(无标题)" }).append("\n")
            sb.append(r.optString("url")).append("\n")
            val snippet = r.optString("summary").ifBlank { r.optString("snippet") }
                .replace("\n", " ").trim()
            if (snippet.isNotBlank()) sb.append(snippet.take(600)).append("\n")
        }
        return sb.toString().trim()
    } //整理成可读文本
} //博查搜索客户端