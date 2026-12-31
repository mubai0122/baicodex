/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-12
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.dsh.pack

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import org.json.JSONObject

data class MarketItem(
    val name: String,
    val version: String,
    val title: String,
    val desc: String,
    val author: String,
    val source: String,
    val keywords: List<String> = emptyList(),
)

object DshMarket {

    const val PREF = "dsh_market"
    const val KEY_INDEXES = "indexes"

    private const val NPM_SEARCH = "https://registry.npmjs.org/-/v1/search?text=%s&size=%d"

    const val DEFAULT_QUERY = "keywords:dsh-plugin"

    fun searchNpm(query: String = DEFAULT_QUERY, size: Int = 20): Result<List<MarketItem>> =
        runCatching {
            val q = query.trim().ifBlank { DEFAULT_QUERY }
            val url =
                NPM_SEARCH.format(
                    URLEncoder.encode(q, "UTF-8").replace("%3A", ":"),
                    size.coerceIn(1, 50),
                )
            val text = getText(url)
            val root = JSONObject(text)
            val objs =
                root.optJSONArray("objects") ?: throw IllegalStateException("npm 返回里没有 objects")
            val out = ArrayList<MarketItem>(objs.length())
            for (i in 0 until objs.length()) {
                val pkg = objs.optJSONObject(i)?.optJSONObject("package") ?: continue
                val name = pkg.optString("name").trim()
                if (name.isBlank()) continue
                out.add(
                    MarketItem(
                        name = name,
                        version = pkg.optString("version"),
                        title = name,
                        desc = pkg.optString("description").trim(),
                        author = pkg.optJSONObject("publisher")?.optString("username").orEmpty(),
                        source = "npm",
                        keywords =
                            pkg.optJSONArray("keywords")?.let { arr ->
                                (0 until arr.length())
                                    .map { arr.optString(it) }
                                    .filter { it.isNotBlank() }
                            } ?: emptyList(),
                    ),
                )
            }
            out
        }

    fun fetchIndex(indexUrl: String): Result<List<MarketItem>> = runCatching {
        val u = indexUrl.trim()
        if (u.isBlank()) throw IllegalArgumentException("索引地址为空")
        val root = JSONObject(getText(u))

        val format = root.optInt("format", -1)
        if (format != 1) throw IllegalStateException("不是 format 1 索引（format=$format）")
        val plugins =
            root.optJSONArray("plugins") ?: throw IllegalStateException("索引里没有 plugins 数组")
        val host = runCatching { URL(u).host }.getOrDefault(u)
        val out = ArrayList<MarketItem>(plugins.length())
        for (i in 0 until plugins.length()) {
            val p = plugins.optJSONObject(i) ?: continue
            val name = p.optString("name").trim()
            if (name.isBlank()) continue

            val versions = p.optJSONArray("versions")
            var best: JSONObject? = null
            var bestTs = Long.MIN_VALUE
            if (versions != null) {
                for (j in 0 until versions.length()) {
                    val v = versions.optJSONObject(j) ?: continue
                    val ts = v.optLong("publishTimestamp", 0L)
                    if (best == null || ts > bestTs) {
                        best = v
                        bestTs = ts
                    }
                }
            }
            out.add(
                MarketItem(
                    name = name,
                    version = best?.optString("version").orEmpty(),
                    title = localized(p.opt("title")) ?: name,
                    desc = localized(p.opt("description")).orEmpty(),
                    author = p.optString("author").orEmpty(),
                    source = "index:$host",
                ),
            )
        }
        out
    }

    private val indexCache =
        java.util.concurrent.ConcurrentHashMap<String, Pair<Long, List<MarketItem>>>()
    private const val INDEX_TTL_MS = 10 * 60 * 1000L

    fun fetchIndexCached(indexUrl: String): Result<List<MarketItem>> {
        val key = indexUrl.trim()
        val now = System.currentTimeMillis()
        indexCache[key]?.let { (at, list) ->
            if (now - at < INDEX_TTL_MS) return Result.success(list)
        }
        return fetchIndex(key).onSuccess { indexCache[key] = now to it }
    }

    private const val MAX_INDEX_BYTES = 24 * 1024 * 1024

    fun page(items: List<MarketItem>, page: Int, size: Int = 20): List<MarketItem> {
        if (items.isEmpty()) return emptyList()
        val from = (page.coerceAtLeast(0)) * size
        if (from >= items.size) return emptyList()
        return items.subList(from, (from + size).coerceAtMost(items.size))
    }

    private fun localized(v: Any?): String? =
        when (v) {
            is String -> v
            is JSONObject -> v.optString("zh").ifBlank { v.optString("en") }.ifBlank { null }
            else -> null
        }

    private fun getText(url: String, maxBytes: Int = MAX_INDEX_BYTES): String {
        val conn =
            (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 60_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "Baicodex-PluginMarket/1.0")
            }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream

            val text =
                stream
                    ?.let { ins ->
                        val buf = java.io.ByteArrayOutputStream()
                        val chunk = ByteArray(64 * 1024)
                        var total = 0
                        ins.use { s ->
                            while (true) {
                                val n = s.read(chunk)
                                if (n <= 0) break
                                total += n
                                if (total > maxBytes)
                                    throw IllegalStateException(
                                        "索引过大（超过 ${maxBytes / 1024 / 1024} MB），拒绝解析",
                                    )
                                buf.write(chunk, 0, n)
                            }
                        }
                        buf.toString("UTF-8")
                    }
                    .orEmpty()
            if (code !in 200..299) throw IllegalStateException("HTTP $code：${text.take(160)}")
            return text
        } finally {
            conn.disconnect()
        }
    }
}
