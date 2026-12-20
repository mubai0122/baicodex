/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-19
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * File: SearchAgg.kt
 * Purpose: Normalises the text every search engine returns into one structured hit list and
 * renders it back in a single numbered format, so multi provider results can be merged and the
 * numbers become citation anchors the chat renderer can turn into chips.
 */

package b.ai.net.search

import java.net.URI

/** One normalised search hit. The index is assigned only when the merged list is rendered. */
data class SearchHit(
    val title: String,
    val url: String,
    val snippet: String,
    val source: String
) {
    /** Host without the www prefix, used as the chip label in the chat body */
    val host: String get() = hostOf(url)

    companion object {
        /** Extract the bare host from a url; falls back to the raw string when it is not a url */
        fun hostOf(url: String): String {
            val raw = url.trim()
            if (raw.isEmpty()) return ""
            val host = runCatching { URI(raw).host }.getOrNull().orEmpty()
            val h = host.ifBlank {
                raw.removePrefix("https://").removePrefix("http://").substringBefore('/')
            }
            return h.removePrefix("www.").ifBlank { raw.take(40) }
        }
    }
}

/**
 * Parser and renderer for the [n] title / url / snippet text layout.
 *
 * Every engine in this package already emits that layout, so parsing is one shared pass instead
 * of per engine hooks, which also means a provider added later needs no aggregation code.
 */
object SearchAgg {

    /** Line that opens a hit block, for example `[3] Some title` */
    private val HEAD = Regex("""^\[\d+]\s*(.*)$""")

    /**
     * Parse one engine result text into hits.
     *
     * @param text raw provider output
     * @param id provider id, kept as the hit source
     * @param label provider display name, shown as the source column
     */
    fun parse(text: String, id: String, label: String): List<SearchHit> {
        val lines = text.replace("\r", "").split('\n')
        val out = ArrayList<SearchHit>()
        var i = 0
        while (i < lines.size) {
            val m = HEAD.matchEntire(lines[i].trim())
            if (m == null) {
                i++
                continue
            }
            val title = m.groupValues[1].trim().ifBlank { "(无标题)" }
            i++
            // The url is whatever http line comes first inside the block
            var url = ""
            val body = ArrayList<String>(4)
            while (i < lines.size && HEAD.matchEntire(lines[i].trim()) == null) {
                val row = lines[i].trim()
                if (row.isNotEmpty()) {
                    if (url.isEmpty() && (row.startsWith("http://") || row.startsWith("https://"))) {
                        url = row
                    } else {
                        body += row
                    }
                }
                i++
            }
            // A hit without a url is a summary block (for example Tavily answer), keep it out
            if (url.isEmpty()) continue
            out += SearchHit(title, url, body.joinToString(" ").take(600), label.ifBlank { id })
        }
        return out
    } //parse one provider text

    /**
     * Merge hits from several providers.
     *
     * Duplicates are dropped by normalised url; the first provider to report a url wins because
     * the caller passes providers in priority order (default first).
     */
    fun merge(hits: List<SearchHit>, limit: Int): List<SearchHit> {
        val seen = HashSet<String>()
        val out = ArrayList<SearchHit>(limit)
        for (h in hits) {
            val key = norm(h.url)
            if (!seen.add(key)) continue
            out += h
            if (out.size >= limit) break
        }
        return out
    } //dedupe and cap

    /** Url key used for deduplication: scheme and trailing slash are not part of identity */
    private fun norm(url: String): String =
        url.trim().removePrefix("https://").removePrefix("http://").removeSuffix("/").lowercase()

    /**
     * Render the merged list in the single numbered format.
     *
     * Each block is exactly `[n] title` / url / snippet / source, so the chat renderer can map a
     * `[n]` citation written by the model back to one url.
     */
    fun render(query: String, hits: List<SearchHit>, platforms: List<String>): String {
        if (hits.isEmpty()) return "没搜到结果：$query"
        val sb = StringBuilder("结果（$query")
        if (platforms.isNotEmpty()) sb.append("｜平台：").append(platforms.joinToString("、"))
        sb.append("）：\n")
        hits.forEachIndexed { i, h ->
            sb.append('\n').append('[').append(i + 1).append("] ").append(h.title).append('\n')
            sb.append(h.url).append('\n')
            if (h.snippet.isNotBlank()) sb.append(h.snippet).append('\n')
            sb.append("来源：").append(h.source).append('\n')
        }
        return sb.toString().trim()
    } //render merged blocks

    /**
     * Resolve `[n]` citations in an assistant reply against one search tool output.
     *
     * Returns nothing for indices that were never produced so a stray bracket never grows a chip.
     */
    fun citeMap(toolOutput: String): Map<Int, SearchHit> {
        val out = LinkedHashMap<Int, SearchHit>()
        // Re-index by original order through the same parser; the n in the text is its position
        val lines = toolOutput.replace("\r", "").split('\n')
        var i = 0
        while (i < lines.size) {
            val head = lines[i].trim()
            val m = HEAD.matchEntire(head)
            if (m == null) { i++; continue }
            val n = Regex("""\[(\d+)]""").find(head)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val title = m.groupValues[1].trim()
            i++
            var url = ""
            val body = ArrayList<String>(4)
            var source = ""
            while (i < lines.size && HEAD.matchEntire(lines[i].trim()) == null) {
                val row = lines[i].trim()
                if (row.isNotEmpty()) {
                    when {
                        url.isEmpty() && (row.startsWith("http://") || row.startsWith("https://")) -> url = row
                        row.startsWith("来源：") -> source = row.removePrefix("来源：").trim()
                        else -> body += row
                    }
                }
                i++
            }
            if (n > 0 && url.isNotEmpty()) {
                out[n] = SearchHit(title.ifBlank { "(无标题)" }, url, body.joinToString(" "), source)
            }
        }
        return out
    } //cite map
}