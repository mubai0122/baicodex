/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-15
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Network fetch, search and multimodal generation tools.
 *
 * These are the implementations behind the tool names. Every function is top level
 * internal so the facade can dispatch to them and helpers stay reachable across the
 * exec files without routing everything through the Tools object.
 */

package b.ai.agent.tool

import b.ai.core.cfg.app.Cfg
import b.ai.core.misc.apk.Apk
import b.ai.core.model.chat.Route
import b.ai.device.fs.Workspace
import b.ai.device.shell.local.Linux
import b.ai.native.net.Net
import b.ai.net.api.llm.text
import b.ai.net.mm.ImageGen
import b.ai.net.mm.VideoGen
import b.ai.net.mm.VoiceGen
import b.ai.net.search.Bing
import b.ai.net.search.Bocha
import b.ai.net.search.Brave
import b.ai.net.search.GoogleCse
import b.ai.net.search.HtmlEngines
import b.ai.net.search.Rail
import b.ai.net.search.Search
import b.ai.net.search.SearchAgg
import b.ai.net.search.SearchArgs
import b.ai.net.search.SearchHit
import b.ai.net.search.SearchProvider
import b.ai.net.search.Searxng
import b.ai.net.search.Serper
import b.ai.net.search.Tavily
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

/** http 技能：报文照约定拆成 方法 / URL / header / body，不额外引 HTTP 库 */
internal fun httpRaw(text: String): ToolOutcome {
    val nl = text.indexOf('\n')
    val first = (if (nl < 0) text else text.substring(0, nl)).trim()
    val seg = first.split(" ", limit = 2)
    if (seg.size < 2) return ToolOutcome(false, "http 报文首行不合法", Route.SANDBOX)
    val method = seg[0].trim().uppercase()
    val url = seg[1].trim()
    val headers = ArrayList<Pair<String, String>>()
    var i = if (nl < 0) text.length else nl + 1
    var bodyStart = text.length
    while (i < text.length) {
        val e = text.indexOf('\n', i)
        val row = text.substring(i, if (e < 0) text.length else e).trim()
        if (row.isEmpty()) {
            bodyStart = if (e < 0) text.length else e + 1
            break
        }
        val c = row.indexOf(':')
        if (c > 0) headers.add(row.substring(0, c).trim() to row.substring(c + 1).trim())
        i = if (e < 0) text.length else e + 1
    }
    val body = if (bodyStart < text.length) text.substring(bodyStart) else ""
    return runCatching {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = 20_000
        conn.readTimeout = 40_000
        conn.instanceFollowRedirects = true
        headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
        if (body.isNotEmpty() && method != "GET" && method != "HEAD") {
            conn.doOutput = true
            conn.outputStream.use { it.write(body.toByteArray()) }
        }
        val code = conn.responseCode
        val stream = if (code in 200..399) conn.inputStream else conn.errorStream
        val txt = runCatching { stream?.bufferedReader()?.use { it.readText() }.orEmpty() }
            .getOrDefault("")
        conn.disconnect()
        ToolOutcome(code in 200..299, "HTTP $code\n" + txt.take(6000), Route.SANDBOX)
    }.getOrElse { ToolOutcome(false, "请求失败：" + (it.message ?: it.javaClass.simpleName), Route.SANDBOX) }
} //发 http 技能请求

/** Run one provider query with a given max result count; returns raw provider text */
private fun runProvider(
    p: SearchProvider,
    query: String,
    n: Int,
    depth: String = "basic",
    topic: String = "general",
    days: Int? = null,
    includeDomains: List<String> = emptyList(),
    excludeDomains: List<String> = emptyList(),
    timeRange: String = ""
): String = when (p.id) {
    "tavily" -> Tavily.search(
        key = Cfg.searchCfg("tavily", "key"),
        query = query,
        maxResults = n,
        depth = depth,
        topic = topic,
        days = days,
        includeDomains = includeDomains,
        excludeDomains = excludeDomains,
        timeRange = timeRange
    )
    "bing" -> Bing.search(query, n)
    "google" -> GoogleCse.search(
        key = Cfg.searchCfg("google", "key"),
        cx = Cfg.searchCfg("google", "cx"),
        query = query,
        maxResults = n
    )
    "serper" -> Serper.search(Cfg.searchCfg("serper", "key"), query, n)
    "brave" -> Brave.search(Cfg.searchCfg("brave", "key"), query, n)
    "bocha" -> Bocha.search(Cfg.searchCfg("bocha", "key"), query, n)
    "searxng" -> Searxng.search(
        baseUrl = Cfg.searchCfg("searxng", "base"),
        key = Cfg.searchCfg("searxng", "key"),
        query = query,
        maxResults = n
    )
    "baidu" -> HtmlEngines.baidu(query, n)
    "sogou" -> HtmlEngines.sogou(query, n)
    "so360" -> HtmlEngines.so360(query, n)
    "ddg" -> HtmlEngines.ddg(query, n)
    "jina" -> HtmlEngines.jina(Cfg.searchCfg("jina", "key"), query)
    "exa" -> HtmlEngines.exa(Cfg.searchCfg("exa", "key"), query, n)
    //新增平台在这里加分支，同时在 net/search/Search.kt 的 providers 里登记
    else -> "搜索失败：平台 ${p.id} 还没接入"
} //single provider run

/**
 * Multi provider search: query every enabled provider in parallel, merge into one numbered list.
 *
 * Providers run concurrently so N platforms cost one network round trip; the default provider is
 * placed first so its hits win the deduplication pass and keep the top citation numbers.
 */
private fun multiSearch(
    query: String,
    n: Int,
    only: String,
    depth: String = "basic",
    topic: String = "general",
    days: Int? = null,
    includeDomains: List<String> = emptyList(),
    excludeDomains: List<String> = emptyList(),
    timeRange: String = ""
): ToolOutcome {
    val actives = Search.runnable
    if (actives.isEmpty()) {
        val miss = Search.missing()?.label
        return ToolOutcome(
            false,
            if (miss != null) "未启用联网搜索：平台 ${Search.selected?.label.orEmpty()} 缺 $miss，" +
                "请到 设置 → 模型 → 多模态 → 联网检索 填好配置。"
            else "未启用联网搜索：请到 设置 → 模型 → 多模态 → 联网检索 里勾选一个平台并填好 Key。",
            Route.SANDBOX
        )
    }
    // Explicit provider pick (from an @mention) narrows the fan out to only that one
    val picked = if (only.isBlank()) actives else actives.filter { it.id == only }.ifEmpty { actives }
    val pool = java.util.concurrent.Executors.newFixedThreadPool(picked.size.coerceAtMost(4))
    val texts = try {
        picked.map { p ->
            pool.submit(java.util.concurrent.Callable { p to runCatching { runProvider(p, query, n, depth, topic, days, includeDomains, excludeDomains, timeRange) } })
        }.map { it.get() }
    } finally {
        pool.shutdown()
    }
    val hits = ArrayList<SearchHit>()
    val used = ArrayList<String>()
    val errors = ArrayList<String>()
    for ((p, res) in texts) {
        val text = res.getOrElse { e -> "搜索失败：${e.message}" }
        if (text.startsWith("没搜到结果") || text.startsWith("搜索失败") || text.startsWith("未配置")) {
            errors += "${p.label}：${text.take(120)}"
            continue
        }
        val parsed = SearchAgg.parse(text, p.id, p.label)
        if (parsed.isNotEmpty()) {
            used += p.label
            hits += parsed
        }
    }
    // Degrade to free engines when every configured provider failed: keep the agent usable
    if (hits.isEmpty()) {
        val backup = listOf(
            "bing" to { HtmlEngines.bingWeb(query, n) },
            "baidu" to { HtmlEngines.baidu(query, n) },
            "so360" to { HtmlEngines.so360(query, n) },
            "ddg" to { HtmlEngines.ddg(query, n) }
        )
        for ((id, run) in backup) {
            val alt = runCatching(run).getOrElse { continue }
            if (alt.startsWith("没搜到结果") || alt.startsWith("搜索失败")) continue
            val label = Search.byId(id)?.label.orEmpty()
            val parsed = SearchAgg.parse(alt, id, label)
            if (parsed.isEmpty()) continue
            val rendered = SearchAgg.render(query, SearchAgg.merge(parsed, n), listOf(label))
            return ToolOutcome(
                true,
                rendered + "\n\n（以上结果来自备用引擎 $label；" +
                    errors.joinToString("；").take(200) + "）",
                Route.SANDBOX
            )
        }
        return ToolOutcome(false, errors.firstOrNull() ?: "搜索失败：$query", Route.SANDBOX)
    }
    val merged = SearchAgg.merge(hits, n)
    return ToolOutcome(true, SearchAgg.render(query, merged, used), Route.SANDBOX)
} //multi provider fan out

/** 搜索技能：action 分发到 搜索 / 提取正文 / 爬站 / 下载文件；平台表以后往里加分支即可 */
internal fun search(args: JSONObject): ToolOutcome {
    val provider = Search.selected
        ?: return ToolOutcome(
            false,
            "未启用联网搜索：请到 设置 → 模型 → 多模态 → 联网检索 里勾选一个平台并填好 Key。",
            Route.SANDBOX
        )
    val action = args.optString("action", "search").trim().lowercase().ifEmpty { "search" }
    //下载纯本地网络行为，不吃搜索平台的额度，也不要求平台支持
    if (action == "download") return downloadTo(args)
    if (action == "extract" || action == "crawl") {
        //正文提取与爬站目前只有 Tavily 提供
        if (provider.id != "tavily" && Search.byId("tavily")?.let { Search.ready(it) } != true) {
            return ToolOutcome(
                false,
                "提取正文/爬站只支持 Tavily 平台（当前默认是 ${provider.label}）：" +
                    "请到 设置 → 模型 → 多模态 → 联网检索 里勾选 Tavily 并填好 Key。",
                Route.SANDBOX
            )
        }
        val key = Cfg.searchCfg("tavily", "key")
        val depth = args.optString("search_depth", "basic")
        val cap = args.optInt("max_chars", 0).let { if (it > 0) it else 4000 }
        val text = if (action == "extract") {
            val urls = args.optString("urls").split(Regex("[\\s,，]+"))
                .map { it.trim() }.filter { it.startsWith("http") }
            if (urls.isEmpty()) {
                return ToolOutcome(false, "extract 需要 urls：给一个或多个 http(s) 网址", Route.SANDBOX)
            }
            Tavily.extract(key, urls, depth, cap)
        } else {
            val url = args.optString("url").trim()
            if (url.isEmpty()) {
                return ToolOutcome(false, "crawl 需要 url：给起始网址", Route.SANDBOX)
            }
            Tavily.crawl(key, url, args.optInt("max_depth", 1), args.optInt("max_results", 10), depth, cap)
        }
        val ok = !text.startsWith("未配置") && !text.startsWith("提取失败") && !text.startsWith("爬取失败")
        return ToolOutcome(ok, text, Route.SANDBOX)
    }
    val query = args.optString("query").trim()
    if (query.isEmpty()) return ToolOutcome(false, "搜索词为空（action=search 需要 query）", Route.SANDBOX)
    val n = SearchArgs.resultCount(args.optInt("max_results", 5))
    // provider 参数可选：指定后只查这一个平台，留空走全部已启用平台的综合结果
    val only = args.optString("provider").trim().lowercase()
    val depth = args.optString("search_depth", "basic").trim().lowercase().ifEmpty { "basic" }
    val topic = args.optString("topic", "general").trim().lowercase().ifEmpty { "general" }
    val days = args.optInt("days", 0).takeIf { it > 0 }
    // Domain filters and time range only reach Tavily: the other providers ignore them
    val inc = SearchArgs.domains(args.optString("include_domains"))
    val exc = SearchArgs.domains(args.optString("exclude_domains"))
    val range = SearchArgs.timeRange(args.optString("time_range"))
    return multiSearch(query, n, only, depth, topic, days, inc, exc, range)
} //联网搜索 / 抓取 / 下载

/** 把多模态生成丢到 IO 线程跑：视频要轮询几分钟，不能占调用方线程 */
internal fun mmRun(block: () -> b.ai.net.mm.MmResult): ToolOutcome {
    val r = runCatching {
        kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) { block() }
    }.getOrElse { b.ai.net.mm.MmResult.fail("生成失败：${it.message}") }
    return ToolOutcome(r.ok, r.message, Route.SANDBOX)
} //多模态执行包装

/** 文生图 */
internal fun genImage(args: JSONObject): ToolOutcome {
    val prompt = args.optString("prompt").trim()
    if (prompt.isEmpty()) return ToolOutcome(false, "生图需要 prompt。", Route.SANDBOX)
    return mmRun {
        ImageGen.generate(
            prompt = prompt,
            size = args.optString("size").trim(),
            n = args.optInt("n", 1)
        )
    }
} //文生图

/** 文生视频 */
internal fun genVideo(args: JSONObject): ToolOutcome {
    val prompt = args.optString("prompt").trim()
    if (prompt.isEmpty()) return ToolOutcome(false, "生视频需要 prompt。", Route.SANDBOX)
    return mmRun {
        VideoGen.generate(
            prompt = prompt,
            size = args.optString("size").trim(),
            seconds = args.optInt("seconds", 0)
        )
    }
} //文生视频

/** 文本转语音 */
internal fun genSpeech(args: JSONObject): ToolOutcome {
    val text = args.optString("text").trim()
    if (text.isEmpty()) return ToolOutcome(false, "生语音需要 text。", Route.SANDBOX)
    return mmRun {
        VoiceGen.generate(
            text = text,
            voice = args.optString("voice").trim(),
            format = args.optString("format").trim()
        )
    }
} //文本转语音

/** 把 URL 指向的文件下载到本机：out 留空就落到工作区 downloads/ 下 */
internal fun downloadTo(args: JSONObject): ToolOutcome {
    val url = args.optString("url").trim()
    if (!url.startsWith("http")) return ToolOutcome(false, "download 需要 url：http(s) 地址", Route.SANDBOX)
    val name = url.substringAfterLast('/').substringBefore('?').substringBefore('#')
        .ifBlank { "download-${System.currentTimeMillis()}" }
    val raw = args.optString("out").trim().ifBlank {
        val base = runCatching { Workspace.path() }.getOrDefault("").ifBlank { "/sdcard/Download" }
        "$base/downloads/$name"
    }
    val f = java.io.File(Workspace.resolve(raw))
    val msg = runCatching {
        f.parentFile?.mkdirs()
        val c = java.net.URL(url).openConnection() as java.net.HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 60_000
        c.instanceFollowRedirects = true
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) Baicodex")
        val code = c.responseCode
        if (code !in 200..299) return@runCatching "下载失败：HTTP $code $url"
        c.inputStream.use { ins -> f.outputStream().use { outs -> ins.copyTo(outs) } }
        "已下载：$url\n保存到：${f.absolutePath}\n体积：${f.length()} 字节"
    }.getOrElse { "下载失败：${it.message}" }
    return ToolOutcome(!msg.startsWith("下载失败"), msg, routeNow())
} //下载文件到本机

/** 12306 查询：只读网络请求，走应用身份，不需要 root / Shizuku */
internal fun rail(a: JSONObject): ToolOutcome {
    val text = runCatching {
        Rail.run(
            action = a.optString("action", "tickets"),
            from = a.optString("from"),
            to = a.optString("to"),
            date = a.optString("date"),
            middle = a.optString("middle").takeIf { it.isNotBlank() },
            trainType = a.optString("type").takeIf { it.isNotBlank() },
            sort = a.optString("sort").takeIf { it.isNotBlank() },
            limit = a.optInt("limit", 10),
            trainNo = a.optString("train_no").takeIf { it.isNotBlank() }
        )
    }.getOrElse { return ToolOutcome(false, "查询失败：${it.message}", Route.SANDBOX) }
    val ok = !FAIL_HEADS.any { text.startsWith(it) }
    return ToolOutcome(ok, text, Route.SANDBOX)
} //火车票查询

private val FAIL_HEADS = listOf(
    "查询失败", "找不到", "日期格式不对", "中转要指定", "没查到经停站", "第一段", "第二段"
)

/** net_ping：native TCP 建连计时，普通权限可跑 */
internal fun netPing(a: JSONObject): ToolOutcome {
    val host = a.optString("host").trim()
    if (host.isEmpty()) return ToolOutcome(false, "缺少 host", Route.SANDBOX)
    val port = a.optInt("port", 443).coerceIn(1, 65535)
    val count = a.optInt("count", 3).coerceIn(1, 10)
    val ms = a.optInt("timeout", 3000).coerceIn(500, 30_000)
    val r = Net.ping(host, port, count, ms)
    return ToolOutcome(!r.startsWith("失败"), r, Route.SANDBOX)
} //测延迟

/** net_curl：任意方法 + 自定义头，回状态码、原始响应头与正文 */
internal fun netCurl(a: JSONObject): ToolOutcome {
    val url = a.optString("url").trim()
    if (url.isEmpty()) return ToolOutcome(false, "缺少 url", Route.SANDBOX)
    val method = a.optString("method", "GET").trim().uppercase().ifEmpty { "GET" }
    val ms = a.optInt("timeout", 15_000).coerceIn(1_000, 120_000)
    val max = a.optInt("max", 20_000).coerceIn(200, 1_000_000)
    //save_to：要存二进制（apk / zip / 图片）就走原生流拷贝，不能先转文本
    val save = a.optString("save_to").trim()
    if (save.isNotEmpty() && method == "GET") return saveUrl(url, a.optString("headers"), save)
    val r = Net.curl(method, url, a.optString("headers"), a.optString("body"), ms, max)
    val code = r.removePrefix("HTTP ").substringBefore('\n').trim().toIntOrNull()
    return ToolOutcome(code != null && code < 400, r, Route.SANDBOX)
} //发 curl

/** 把 URL 的内容原样存到本机文件（二进制安全，跟 30x 跳转）；返回路径与大小 */
internal fun saveUrl(url: String, headers: String, out: String): ToolOutcome = runCatching {
    val conn = URL(url).openConnection() as HttpURLConnection
    conn.instanceFollowRedirects = true
    conn.connectTimeout = 20_000
    conn.readTimeout = 120_000
    headers.lines().forEach { line ->
        val i = line.indexOf(':')
        if (i > 0) conn.setRequestProperty(line.substring(0, i).trim(), line.substring(i + 1).trim())
    }
    val f = java.io.File(Workspace.resolve(out))
    f.parentFile?.mkdirs()
    val code = conn.responseCode
    val stream = if (code in 200..399) conn.inputStream else conn.errorStream
    if (code !in 200..299) {
        conn.disconnect()
        return ToolOutcome(false, "HTTP $code，没有保存", Route.SANDBOX)
    }
    val n = stream?.use { ins -> java.io.FileOutputStream(f).use { outs -> ins.copyTo(outs) } } ?: 0L
    conn.disconnect()
    ToolOutcome(true, "已保存 $code → ${f.absolutePath}（$n 字节）", Route.SANDBOX)
}.getOrElse {
    ToolOutcome(false, "下载失败：" + (it.message ?: it.javaClass.simpleName), Route.SANDBOX)
} //保存到本机

/** net_page：native 抓 HTML 后转纯文本 */
internal fun netPage(a: JSONObject): ToolOutcome {
    val url = a.optString("url").trim()
    if (url.isEmpty()) return ToolOutcome(false, "缺少 url", Route.SANDBOX)
    val ms = a.optInt("timeout", 15_000).coerceIn(1_000, 120_000)
    val max = a.optInt("max", 20_000).coerceIn(200, 200_000)
    val r = Net.page(url, ms, max)
    return ToolOutcome(!r.startsWith("失败"), r, Route.SANDBOX)
} //抓正文

/** 直发 HTTP：不依赖 curl，headers 每行一个「名: 值」，返回状态码与正文前 8000 字 */
internal fun httpFetch(a: JSONObject): ToolOutcome {
    val url = a.optString("url").trim()
    if (url.isEmpty()) return ToolOutcome(false, "缺少 url", Route.SANDBOX)
    val method = a.optString("method", "GET").trim().uppercase().ifEmpty { "GET" }
    val body = a.optString("body")
    val heads = ArrayList<Pair<String, String>>()
    a.optString("headers").lines().forEach { line ->
        val i = line.indexOf(':')
        if (i > 0) heads.add(line.substring(0, i).trim() to line.substring(i + 1).trim())
    }
    //save_to：GET 直接流式落盘，保证二进制不被当文本糟蹋
    val save = a.optString("save_to").trim()
    if (save.isNotEmpty() && method == "GET") {
        return saveUrl(url, a.optString("headers"), save)
    }
    return runCatching {
        val conn = URL(url).openConnection() as java.net.HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = 20_000
        conn.readTimeout = 45_000
        conn.instanceFollowRedirects = true
        heads.forEach { (k, v) -> conn.setRequestProperty(k, v) }
        if (body.isNotEmpty() && method != "GET" && method != "HEAD") {
            conn.doOutput = true
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        }
        val code = conn.responseCode
        val stream = if (code in 200..399) conn.inputStream else conn.errorStream
        val text = runCatching { stream?.bufferedReader()?.use { it.readText() }.orEmpty() }.getOrDefault("")
        val ctype = conn.contentType.orEmpty()
        conn.disconnect()
        val head = "HTTP $code" + if (ctype.isNotEmpty()) "（$ctype）" else ""
        val cut = if (text.length > 8000) text.take(8000) + "\n…已截断（共 ${text.length} 字符）" else text
        ToolOutcome(code in 200..299, "$head\n$cut", Route.SANDBOX)
    }.getOrElse {
        ToolOutcome(false, "请求失败：" + (it.message ?: it.javaClass.simpleName), Route.SANDBOX)
    }
} //直发 HTTP

internal fun apk(a: JSONObject): ToolOutcome {
    val r = Apk.run(
        a.optString("action", "info"), a.optString("path"),
        a.optString("keyword"), a.optInt("limit", 60),
        a.optString("out"),   //jadx / apktool 产物目录，留空则用 apk 同级「包名-jadx」
        a.optString("symbol") //disasm 要反汇编的函数名，留空列函数表
    )
    return ToolOutcome(r.ok, r.text, Route.SANDBOX)
} //看安装包

internal fun browse(a: JSONObject): ToolOutcome {
    val t = b.ai.device.web.Browser.run(
        a.optString("action", "open"), a.optString("url"), a.optString("text"),
        a.optString("target"), a.optString("script"), a.optInt("limit", 4000)
    )
    return ToolOutcome(!t.startsWith("失败"), t, Route.SANDBOX)
} //浏览网页