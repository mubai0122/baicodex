package b.ai.net.search

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

object Keenable {
    private const val ENDPOINT = "https://api.keenable.ai/v1/search"

    fun search(
        key: String,
        query: String,
        maxResults: Int = 5,
        includeDomains: List<String> = emptyList(),
        excludeDomains: List<String> = emptyList(),
        timeRange: String = ""
    ): String {
        if (key.isBlank()) return "未配置 Keenable API Key：请到 设置 → 功能专区 里填写后再试。"
        if (query.isBlank()) return "搜索词为空。"

        val fullQuery = if (includeDomains.size > 1) {
            query + includeDomains.joinToString("") { " site:$it" }
        } else {
            query
        }
        val body = JSONObject()
            .put("query", fullQuery)
            .put("max_results", maxResults.coerceIn(1, 50))
        if (includeDomains.size == 1) body.put("site", includeDomains[0])
        if (excludeDomains.isNotEmpty()) body.put("exclude_domains", JSONArray(excludeDomains))
        val publishedAfter = mapTimeRange(timeRange)
        if (publishedAfter.isNotEmpty()) body.put("published_after", publishedAfter)

        val raw = runCatching { post(ENDPOINT, key, body.toString()) }
            .getOrElse { return "搜索失败：${it.message}" }
        return render(raw, query)
    }

    private fun mapTimeRange(timeRange: String): String = when (SearchArgs.timeRange(timeRange)) {
        "day" -> "1d"
        "week" -> "7d"
        "month" -> "30d"
        "year" -> "365d"
        else -> ""
    }

    private fun post(endpoint: String, key: String, body: String): String {
        val c = URL(endpoint).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 45_000
        c.requestMethod = "POST"
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        c.setRequestProperty("Accept", "application/json")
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
    }

    private fun render(raw: String, query: String): String {
        val o = runCatching { JSONObject(raw) }.getOrElse { return "响应不是 JSON：${raw.take(300)}" }
        val arr = o.optJSONArray("results")
        if (arr == null || arr.length() == 0) return "没搜到结果：$query"
        val sb = StringBuilder("结果（$query）：\n")
        for (i in 0 until arr.length()) {
            val r = arr.optJSONObject(i) ?: continue
            val title = r.optString("title").ifBlank { "(无标题)" }
            val url = r.optString("url")
            val snippet = r.optString("snippet").replace("\s+".toRegex(), " ").take(400)
            sb.append(i + 1).append(". ").append(title).append('\n')
            if (url.isNotBlank()) sb.append("   ").append(url).append('\n')
            if (snippet.isNotBlank()) sb.append("   ").append(snippet).append('\n')
        }
        return sb.toString().trim()
    }
}
