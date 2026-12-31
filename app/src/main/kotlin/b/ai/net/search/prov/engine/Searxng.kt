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

package b.ai.net.search.prov.engine

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import org.json.JSONObject

object Searxng {
    fun search(baseUrl: String, key: String, query: String, maxResults: Int = 5): String {
        val base =
            baseUrl.trim().trimEnd('/').ifBlank {
                return "未配置 SearXNG 实例地址：请到 设置 → 扩展 → 搜索平台 里填写。"
            }
        if (!base.startsWith("http")) return "SearXNG 实例地址必须以 http(s):// 开头。"
        if (query.isBlank()) return "搜索词为空。"
        val n = maxResults.coerceIn(1, 20)
        val url = "$base/search?format=json&language=auto&q=" + URLEncoder.encode(query, "UTF-8")
        val raw = runCatching {
            get(url, key)
        }
            .getOrElse {
                return "搜索失败：${it.message}"
            }
        return render(raw, query, n)
    }

    private fun get(url: String, key: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 30_000
        c.requestMethod = "GET"
        c.setRequestProperty("Accept", "application/json")
        if (key.isNotBlank()) c.setRequestProperty("Authorization", "Bearer $key")
        return try {
            val code = c.responseCode
            val text =
                (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use {
                    it.readText()
                } ?: ""
            if (code !in 200..299) throw IOException("HTTP $code: ${text.take(300)}")
            text
        } finally {
            c.disconnect()
        }
    }

    private fun render(raw: String, query: String, limit: Int): String {
        val o = runCatching {
            JSONObject(raw)
        }
            .getOrElse {
                return "响应不是 JSON（实例可能没开 json 格式，请在 settings.yml 里允许 json）：${raw.take(200)}"
            }
        val arr = o.optJSONArray("results")
        if (arr == null || arr.length() == 0) return "没搜到结果：$query"
        val sb = StringBuilder("结果（$query）：\n")
        val take = minOf(limit, arr.length())
        for (i in 0 until take) {
            val r = arr.optJSONObject(i) ?: continue
            sb.append("\n[${i + 1}] ").append(r.optString("title").ifBlank { "(无标题)" }).append("\n")
            sb.append(r.optString("url")).append("\n")
            val snippet = r.optString("content").replace("\n", " ").trim()
            if (snippet.isNotBlank()) sb.append(snippet.take(600)).append("\n")
        }
        return sb.toString().trim()
    }
}
