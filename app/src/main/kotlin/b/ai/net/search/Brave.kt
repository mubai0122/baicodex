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
 * 作用：Brave Search API 客户端（GET /res/v1/web/search，Header 带 X-Subscription-Token）。
 */

package b.ai.net.search
import b.ai.net.api.llm.text

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Brave 网页搜索：结果在 web.results[]，每项有 title / url / description */
object Brave {
    private const val ENDPOINT = "https://api.search.brave.com/res/v1/web/search"

    fun search(key: String, query: String, maxResults: Int = 5): String {
        if (key.isBlank()) return "未配置 Brave API Key：请到 设置 → 扩展 → 搜索平台 里填写后再试。"
        if (query.isBlank()) return "搜索词为空。"
        val n = maxResults.coerceIn(1, 20)
        val url = "$ENDPOINT?q=" + URLEncoder.encode(query, "UTF-8") +
            "&count=$n&text_decorations=false&safesearch=moderate"
        val raw = runCatching { get(url, key) }.getOrElse { return "搜索失败：${it.message}" }
        return render(raw, query)
    } //执行一次搜索

    private fun get(url: String, key: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 30_000
        c.requestMethod = "GET"
        c.setRequestProperty("Accept", "application/json")
        c.setRequestProperty("Accept-Encoding", "gzip")
        c.setRequestProperty("X-Subscription-Token", key)
        return try {
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val gz = c.contentEncoding?.contains("gzip", ignoreCase = true) == true
            val text = stream?.let { s ->
                if (gz) java.util.zip.GZIPInputStream(s).bufferedReader().use { it.readText() }
                else s.bufferedReader().use { it.readText() }
            } ?: ""
            if (code !in 200..299) throw IOException("HTTP $code: ${text.take(300)}")
            text
        } finally {
            c.disconnect()
        }
    } //GET 并统一错误文本

    private fun render(raw: String, query: String): String {
        val o = runCatching { JSONObject(raw) }.getOrElse { return "响应不是 JSON：${raw.take(300)}" }
        val arr = o.optJSONObject("web")?.optJSONArray("results")
        if (arr == null || arr.length() == 0) return "没搜到结果：$query"
        val sb = StringBuilder("结果（$query）：\n")
        for (i in 0 until arr.length()) {
            val r = arr.optJSONObject(i) ?: continue
            sb.append("\n[${i + 1}] ").append(r.optString("title").ifBlank { "(无标题)" }).append("\n")
            sb.append(r.optString("url")).append("\n")
            val desc = r.optString("description").replace("\n", " ").trim()
            if (desc.isNotBlank()) sb.append(desc.take(600)).append("\n")
        }
        return sb.toString().trim()
    } //整理成可读文本
} //Brave 搜索客户端
