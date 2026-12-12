/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-09 17:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.api.update

import android.util.Log
import b.ai.App
import b.ai.core.data.io.Layout
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Release records pulled straight from the GitHub Releases API.
 *
 * The settings page treats GitHub as the default source: the full release list is fetched once and
 * then cached on disk, and later passes only ask for the newest page. The official endpoint still
 * owns the "is there an update" decision because it carries an integer build code, so the two
 * sources are complementary rather than exclusive.
 */
object UpdateGh {

    private const val TAG = "bai.updgh"

    /** Public repository, no token required. A blank value disables the source. */
    const val REPO = "mubai0122/baicodex"

    private const val CACHE_NAME = "upd_releases.json"

    /** One release entry as shown in the history list. */
    data class Rel(
        val tag: String = "",
        val name: String = "",
        val date: String = "",
        val body: String = "",
        val prerelease: Boolean = false,
        val url: String = "",
        val size: Long = 0L,
        val downloads: Int = 0,
        val apk: String = ""
    )

    /** Aggregate figures used by the overview strip. */
    data class Overview(
        val total: Int = 0,
        val latest: String = "",
        val oldest: String = "",
        val downloads: Int = 0,
        val bytes: Long = 0L
    )

    /** Last failure reason, surfaced by the settings page instead of a silent empty list. */
    @Volatile
    var lastError: String = ""
        private set

    private fun cacheFile(): File = Layout.file(App.self, Layout.CACHE, CACHE_NAME)

    /** Cached list, newest first. Empty when nothing has been fetched yet. */
    fun cached(): List<Rel> = runCatching {
        val f = cacheFile()
        if (!f.isFile || f.length() <= 0) return emptyList()
        parseArray(JSONArray(f.readText()))
    }.getOrDefault(emptyList())

    /**
     * Fetch releases.
     *
     * [full] true pulls the whole list and rewrites the cache; false asks for the newest page only
     * and merges it in front of what is already cached, so repeat visits cost one small request.
     */
    fun fetch(full: Boolean = false): List<Rel> {
        val limit = if (full) 100 else 10
        val url = "https://api.github.com/repos/$REPO/releases?per_page=$limit"
        val body = runCatching { get(url) }
            .onFailure {
                lastError = it.message?.take(120).orEmpty()
                Log.w(TAG, "fetch failed: $lastError")
            }
            .getOrElse { return cached() }
        val fresh = runCatching { parseArray(JSONArray(body)) }
            .onFailure { lastError = it.message?.take(120).orEmpty() }
            .getOrElse { return cached() }
        // Merge by tag so a newer release lands on top without dropping known older entries
        val merged = LinkedHashMap<String, Rel>()
        fresh.forEach { merged[it.tag] = it }
        cached().forEach { if (!merged.containsKey(it.tag)) merged[it.tag] = it }
        val out = merged.values.sortedWith { a, b -> cmpVer(b.tag, a.tag) }
        runCatching { cacheFile().writeText(toJson(out)) }
            .onFailure { Log.w(TAG, "cache write failed: ${it.message}") }
        lastError = ""
        Log.i(TAG, "fetch full=$full fresh=${fresh.size} total=${out.size}")
        return out
    } //fetch releases

    /** Overview computed from a list; kept here so the UI stays free of aggregation logic. */
    fun overview(list: List<Rel>): Overview {
        if (list.isEmpty()) return Overview()
        val sorted = list.sortedWith { a, b -> cmpVer(b.tag, a.tag) }
        return Overview(
            total = list.size,
            latest = sorted.first().tag,
            oldest = sorted.last().tag,
            downloads = list.sumOf { it.downloads },
            bytes = list.sumOf { it.size }
        )
    } //overview

    /** Local keyword filter over tag, name and body. Case insensitive, blank query returns all. */
    fun search(list: List<Rel>, query: String): List<Rel> {
        val q = query.trim()
        if (q.isEmpty()) return list
        return list.filter {
            it.tag.contains(q, true) ||
                it.name.contains(q, true) ||
                it.body.contains(q, true)
        }
    } //search

    /** Numeric key for version ordering: "v3.4.0" becomes [3, 4, 0], trailing zeros trimmed. */
    fun verKey(tag: String): List<Int> {
        val clean = tag.trim().removePrefix("v").removePrefix("V")
        return clean.split('.', '-', '+')
            .mapNotNull { p -> p.takeWhile { it.isDigit() }.toIntOrNull() }
    } //version key

    // Version comparator over numeric segments; missing segments count as zero
    private fun cmpVer(a: String, b: String): Int {
        val x = verKey(a)
        val y = verKey(b)
        for (i in 0 until maxOf(x.size, y.size)) {
            val d = x.getOrElse(i) { 0 }.compareTo(y.getOrElse(i) { 0 })
            if (d != 0) return d
        }
        return 0
    }

    /** True when [tag] is newer than [current], compared segment by segment. */
    fun newerThan(tag: String, current: String): Boolean {
        val a = verKey(tag)
        val b = verKey(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    } //compare versions

    private fun parseArray(arr: JSONArray): List<Rel> {
        val out = ArrayList<Rel>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optBoolean("draft", false)) continue
            val assets = o.optJSONArray("assets")
            var size = 0L
            var downloads = 0
            var apk = ""
            if (assets != null) {
                for (j in 0 until assets.length()) {
                    val a = assets.optJSONObject(j) ?: continue
                    size += a.optLong("size", 0L)
                    downloads += a.optInt("download_count", 0)
                    val n = a.optString("name")
                    // Prefer the 64 bit package; fall back to whatever apk is present
                    if (n.endsWith(".apk", true)) {
                        if (apk.isBlank() || n.contains("v8a", true)) apk = a.optString("browser_download_url")
                    }
                }
            }
            out.add(
                Rel(
                    tag = o.optString("tag_name"),
                    name = o.optString("name"),
                    date = o.optString("published_at").take(10),
                    body = o.optString("body"),
                    prerelease = o.optBoolean("prerelease", false),
                    url = o.optString("html_url"),
                    size = size,
                    downloads = downloads,
                    apk = apk
                )
            )
        }
        return out.sortedWith { a, b -> cmpVer(b.tag, a.tag) }
    } //parse release array

    private fun toJson(list: List<Rel>): String {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject()
                    .put("tag", r.tag)
                    .put("name", r.name)
                    .put("date", r.date)
                    .put("body", r.body)
                    .put("pre", r.prerelease)
                    .put("url", r.url)
                    .put("size", r.size)
                    .put("dl", r.downloads)
                    .put("apk", r.apk)
            )
        }
        return arr.toString()
    } //serialize list

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000
        c.readTimeout = 20_000
        c.requestMethod = "GET"
        // GitHub rejects requests without a user agent
        c.setRequestProperty("User-Agent", "Baicodex-Update")
        c.setRequestProperty("Accept", "application/vnd.github+json")
        return try {
            val http = c.responseCode
            val text = (if (http in 200..299) c.inputStream else c.errorStream)
                ?.bufferedReader()?.use { it.readText() } ?: ""
            if (http !in 200..299) error("HTTP $http: ${text.take(160)}")
            text
        } finally {
            c.disconnect()
        }
    } //GET request
} //github release source