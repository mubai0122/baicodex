/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-05
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * The免 Key HTML search engines (Bing web / 百度 / 搜狗 / 360 / DuckDuckGo) plus the two
 * text-first services (Jina Reader, Exa). Each one returns the same rendered text shape so
 * Tools.search needs no per-engine branching beyond the call itself.
 */

package b.ai.net.search

import org.json.JSONObject

/** 免 Key 的网页抓取引擎；选择器都按桌面版页面写，改版后只需改对应的那一行 */
object HtmlEngines {
    /** 必应网页版：RSS 被限流时的兜底，取 li.b_algo */
    fun bingWeb(query: String, maxResults: Int = 5): String {
        val n = maxResults.coerceIn(1, 20)
        val html = runCatching {
            Web.fetch("https://cn.bing.com/search?q=" + Web.enc(query) + "&count=$n&setlang=zh-CN")
        }.getOrElse { return "搜索失败：" + it.message }
        val doc = Web.doc(html)
        val items = doc.select("li.b_algo").mapNotNull { b ->
            val a = b.selectFirst("h2 a, h3 a, a[href]") ?: return@mapNotNull null
            val title = a.text().trim()
            if (title.isBlank()) return@mapNotNull null
            val desc = b.selectFirst("p, div.b_caption p")?.text()?.trim().orEmpty()
            Web.Item(title, Web.abs("https://cn.bing.com", a.attr("href")), desc)
        }.distinctBy { it.link }.take(n)
        return Web.render(query, items)
    } //bing html

    /** 百度：div.result / div.result-op，链接是 /link?url= 站内跳转 */
    fun baidu(query: String, maxResults: Int = 5): String {
        val n = maxResults.coerceIn(1, 20)
        val html = runCatching {
            Web.fetch("https://www.baidu.com/s?ie=utf-8&rn=" + n.coerceAtLeast(10) + "&wd=" + Web.enc(query))
        }.getOrElse { return "搜索失败：" + it.message }
        val doc = Web.doc(html)
        val items = doc.select("div.result, div.result-op, div.c-container").mapNotNull { b ->
            val a = b.selectFirst("h3 a, a[href]") ?: return@mapNotNull null
            val title = a.text().trim()
            if (title.isBlank()) return@mapNotNull null
            val link = Web.abs("https://www.baidu.com", a.attr("href"))
            val desc = b.text().replace(title, "").trim()
            Web.Item(title, link, desc)
        }.distinctBy { it.link }.take(n)
        if (items.isEmpty() && html.contains("百度安全验证")) return "搜索失败：百度触发安全验证，稍后再试或换平台"
        return Web.render(query, items)
    } //baidu

    /** 搜狗：div.vrwrap（网页）与 div.rb（聚合卡片） */
    fun sogou(query: String, maxResults: Int = 5): String {
        val n = maxResults.coerceIn(1, 20)
        val html = runCatching {
            Web.fetch("https://www.sogou.com/web?query=" + Web.enc(query))
        }.getOrElse { return "搜索失败：" + it.message }
        val doc = Web.doc(html)
        val items = doc.select("div.vrwrap, div.rb").mapNotNull { b ->
            val a = b.selectFirst("h3 a, h4 a, a[href]") ?: return@mapNotNull null
            val title = a.text().trim()
            if (title.isBlank()) return@mapNotNull null
            val link = Web.abs("https://www.sogou.com", a.attr("href"))
            val desc = b.text().replace(title, "").trim()
            Web.Item(title, link, desc)
        }.distinctBy { it.link }.take(n)
        if (items.isEmpty() && (html.contains("验证码") || html.contains("antispider"))) {
            return "搜索失败：搜狗触发验证码，稍后再试或换平台"
        }
        return Web.render(query, items)
    } //sogou

    /** 360 搜索：li.res-list，真实地址在 a 的 href 或 data-mdurl 上 */
    fun so360(query: String, maxResults: Int = 5): String {
        val n = maxResults.coerceIn(1, 20)
        val html = runCatching {
            Web.fetch("https://www.so.com/s?q=" + Web.enc(query) + "&pn=1")
        }.getOrElse { return "搜索失败：" + it.message }
        val doc = Web.doc(html)
        val items = doc.select("li.res-list, div.res-list").mapNotNull { b ->
            val a = b.selectFirst("h3 a, a[data-mdurl]") ?: return@mapNotNull null
            val title = a.text().trim()
            if (title.isBlank()) return@mapNotNull null
            val href = a.attr("data-mdurl").ifBlank { a.attr("href") }
            val desc = b.selectFirst("p.res-desc, p, div.res-rich")?.text()?.trim().orEmpty()
            Web.Item(title, Web.abs("https://www.so.com", href), desc)
        }.distinctBy { it.link }.take(n)
        return Web.render(query, items)
    } //360

    /** DuckDuckGo：POST html 版，链接需要从 uddg 参数里解出来 */
    fun ddg(query: String, maxResults: Int = 5): String {
        val n = maxResults.coerceIn(1, 20)
        val html = runCatching {
            Web.fetch("https://html.duckduckgo.com/html/", body = "q=" + Web.enc(query))
        }.getOrElse { return "搜索失败：" + it.message }
        val doc = Web.doc(html)
        val items = doc.select("div.result").mapNotNull { b ->
            val a = b.selectFirst("a.result__a") ?: return@mapNotNull null
            val title = a.text().trim()
            if (title.isBlank()) return@mapNotNull null
            val link = Web.abs("https://duckduckgo.com", Web.unwrapDdg(a.attr("href")))
            val desc = b.selectFirst(".result__snippet")?.text()?.trim().orEmpty()
            Web.Item(title, link, desc)
        }.distinctBy { it.link }.take(n)
        return Web.render(query, items)
    } //ddg

    /** Jina Reader 的搜索接口：直接给已经清洗过的正文摘要，key 留空也能跑（限流） */
    fun jina(key: String, query: String): String {
        val headers = HashMap<String, String>()
        headers["Accept"] = "text/plain"
        if (key.isNotBlank()) headers["Authorization"] = "Bearer " + key
        val text = runCatching { Web.fetch("https://s.jina.ai/?q=" + Web.enc(query), headers) }
            .getOrElse { return "搜索失败：" + it.message }
        val body = text.trim()
        if (body.isBlank()) return "没搜到结果：$query"
        return "结果（$query）：\n\n" + body.take(4000)
    } //jina reader

    /** Exa：POST /search，返回 title / url / text，语义检索质量较高 */
    fun exa(key: String, query: String, maxResults: Int = 5): String {
        val n = maxResults.coerceIn(1, 20)
        if (key.isBlank()) return "未配置：Exa 需要 API Key"
        val body = JSONObject()
            .put("query", query)
            .put("numResults", n)
            .put("contents", JSONObject().put("text", JSONObject().put("maxCharacters", 800)))
            .toString()
        val raw = runCatching {
            Web.postJson(
                "https://api.exa.ai/search",
                body,
                mapOf("x-api-key" to key, "Accept" to "application/json")
            )
        }.getOrElse { return "搜索失败：" + it.message }
        val arr = runCatching { JSONObject(raw).optJSONArray("results") }.getOrNull()
            ?: return "搜索失败：Exa 返回格式不对"
        val items = (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            Web.Item(
                title = o.optString("title"),
                link = o.optString("url"),
                desc = o.optString("text").replace(Regex("\\s+"), " ")
            )
        }.take(n)
        return Web.render(query, items)
    } //exa
} //html engines