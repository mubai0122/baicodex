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
 * Shared HTTP / HTML plumbing for the web search engines: one GET/POST helper with a browser-ish
 * UA, plus the common "结果（q）：[n] 标题 链接 摘要" renderer used by every免 Key HTML engine.
 */

package b.ai.net.search

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder

/** 抓取公共层：免 Key 的 HTML 引擎（百度 / 搜狗 / 360 / DDG / 必应网页）全走这里 */
object Web {
    /** 桌面 Chrome 的 UA：多数引擎对 Android UA 会直接跳移动端或要验证码 */
    const val UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"

    /** 一条搜索结果的统一形状 */
    data class Item(val title: String, val link: String, val desc: String)

    fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    /** GET / POST 一个地址并返回正文；非 2xx 一律抛 IOException（上层统一转成「搜索失败」） */
    fun fetch(
        url: String,
        headers: Map<String, String> = emptyMap(),
        body: String? = null,
        contentType: String? = null,
        timeoutMs: Int = 20_000
    ): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = timeoutMs
        c.readTimeout = timeoutMs
        c.instanceFollowRedirects = true
        c.setRequestProperty("User-Agent", UA)
        c.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
        c.setRequestProperty(
            "Accept",
            "text/html,application/xhtml+xml,application/xml;q=0.9,application/json;q=0.9,*/*;q=0.8"
        )
        //手动压 gzip 容易解不开：直接要明文，反正在手机上流量差不了多少
        c.setRequestProperty("Accept-Encoding", "identity")
        headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
        if (body != null) {
            c.requestMethod = "POST"
            c.doOutput = true
            c.setRequestProperty("Content-Type", contentType ?: "application/x-www-form-urlencoded")
            c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        }
        return try {
            val code = c.responseCode
            val text = (if (code in 200..299) c.inputStream else c.errorStream)
                ?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) throw IOException("HTTP $code: " + text.take(200))
            text
        } finally {
            c.disconnect()
        }
    } //fetch one url

    /** POST 一段 JSON（Exa 这类 REST 接口用） */
    fun postJson(url: String, json: String, headers: Map<String, String> = emptyMap()): String =
        fetch(url, headers, json, "application/json") //post json

    fun doc(html: String): Document = Jsoup.parse(html) //parse html

    /** 相对链接补全：百度 / 搜狗的结果链接都是站内跳转地址 */
    fun abs(base: String, href: String): String =
        when {
            href.isBlank() -> ""
            href.startsWith("http://") || href.startsWith("https://") -> href
            href.startsWith("//") -> "https:" + href
            href.startsWith("/") -> base.trimEnd('/') + href
            else -> base.trimEnd('/') + "/" + href
        } //absolute link

    /** DuckDuckGo 的结果都包在 /l/?uddg=<真实地址> 里，取出来才点得开 */
    fun unwrapDdg(href: String): String {
        val i = href.indexOf("uddg=")
        if (i < 0) return href
        val raw = href.substring(i + 5).substringBefore('&')
        return runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrDefault(href)
    } //unwrap ddg link

    /** 统一渲染成模型能读的文本；items 为空时由各引擎自己给「没搜到结果」 */
    fun render(query: String, items: List<Item>): String {
        if (items.isEmpty()) return "没搜到结果：$query"
        val sb = StringBuilder("结果（").append(query).append("）：\n")
        items.forEachIndexed { i, it ->
            sb.append("\n[").append(i + 1).append("] ").append(it.title.ifBlank { "(无标题)" }).append("\n")
            if (it.link.isNotBlank()) sb.append(it.link).append("\n")
            if (it.desc.isNotBlank()) sb.append(it.desc.take(500)).append("\n")
        }
        return sb.toString().trim()
    } //render items
} //web fetcher