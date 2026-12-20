/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-20
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.data.io

import b.ai.core.cfg.app.Cfg
import b.ai.core.model.chat.ChatMsg

/**
 * Single entry point for every share link importer.
 *
 * A user pastes one or more links without saying which board they came from. [detect] works that
 * out from the host, [scan] turns every link into a readable title plus messages, and [write]
 * stores the picked entries as new sessions. Splitting scan from write is what makes the
 * "import all / pick some" dialog possible without fetching anything twice.
 */
object ShareImport {
    /** One parsed share link, ready to be written or shown in the picker */
    data class Entry(
        val link: String,
        val platform: SharePlatform,
        val title: String,
        val lines: List<ShareLine>
    ) //one parsed link

    /** Result of writing a batch of entries */
    data class Batch(
        val sessions: Int = 0,
        val msgs: Int = 0,
        val thinks: Int = 0,
        val images: Int = 0,
        val skipped: Int = 0,
        val err: String? = null
    ) //write result

    /** Pick the links the user wants to import; a null set means "import all" */
    fun pick(all: List<Entry>, only: Set<String>?): List<Entry> =
        if (only == null) all else all.filter { it.link in only }

    /**
     * Split a pasted blob into links.
     *
     * One link per line is the normal shape, but a chat app often joins them with spaces or puts
     * them on one line, so the blob is split on whitespace as well.
     */
    fun splitLinks(text: String): List<String> =
        text.split('\n', ' ', '\t', '\r')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

    /** Work out which board a link points at, or null when no importer claims it */
    fun detect(link: String): SharePlatform? {
        if (ChatGptImport.shareId(link).isNotEmpty()) return SharePlatform.CHATGPT
        if (GeminiImport.shareId(link).isNotEmpty()) return SharePlatform.GEMINI
        if (DoubaoImport.shareId(link).isNotEmpty()) return SharePlatform.DOUBAO
        if (DeepSeekShareImport.shareId(link).isNotEmpty()) return SharePlatform.DEEPSEEK
        return null
    } //link host

    /** Share id of a link for its own platform, empty when the link is not recognised */
    fun idOf(link: String, platform: SharePlatform): String = when (platform) {
        SharePlatform.CHATGPT -> ChatGptImport.shareId(link)
        SharePlatform.GEMINI -> GeminiImport.shareId(link)
        SharePlatform.DOUBAO -> DoubaoImport.shareId(link)
        SharePlatform.DEEPSEEK -> DeepSeekShareImport.shareId(link)
    } //share id

    /**
     * Fetch and parse every pasted link.
     *
     * Returns the entries that parsed plus one readable error line per link that did not, so the
     * caller can show "3 ok, 1 failed" instead of losing the whole batch to one dead link.
     */
    fun scan(links: List<String>, onStep: (String) -> Unit): Pair<List<Entry>, List<String>> {
        val entries = ArrayList<Entry>()
        val errors = ArrayList<String>()
        links.forEachIndexed { i, link ->
            val platform = detect(link)
            if (platform == null) {
                errors.add("${short(link)}：不是支持的分享链接")
                return@forEachIndexed
            }
            onStep("正在读取 ${i + 1}/${links.size}：${platform.tag}")
            val id = idOf(link, platform)
            val (parsed, err) = load(platform, id)
            if (err != null) {
                errors.add("${platform.tag}：$err")
                return@forEachIndexed
            }
            val (title, lines) = parsed
            if (lines.isEmpty()) {
                errors.add("${platform.tag}：分享内容里没有可导入的消息")
                return@forEachIndexed
            }
            val fallback = platform.tag + " 对话"
            entries.add(Entry(link = link, platform = platform, title = title.ifBlank { fallback }, lines = lines))
        }
        return entries to errors
    } //scan links

    /**
     * Write the picked entries as new sessions.
     *
     * The title suffix follows [Cfg.importSuffix] so every board marks its imported sessions the
     * same way the DeepSeek archive importer does.
     */
    fun write(
        entries: List<Entry>,
        wsPath: String,
        onStep: (String) -> Unit,
        sink: DeepSeekImport.Sink = DeepSeekImport.RepoSink
    ): Batch {
        var msgs = 0
        var thinks = 0
        var images = 0
        return runCatching {
            entries.forEachIndexed { i, e ->
                val name = if (Cfg.importSuffix) "${e.title}（${e.platform.tag}）" else e.title
                onStep("正在写入 ${i + 1}/${entries.size}：$name")
                val sid = sink.newSession(name, "默认")
                if (wsPath.isNotBlank()) runCatching { sink.setWorkspace(sid, wsPath) }
                e.lines.forEach { l ->
                    val msg = if (l.user) {
                        ChatMsg(role = "user", content = l.text, images = l.images, files = l.files)
                    } else {
                        ChatMsg(role = "assistant", content = l.text, reasoning = l.think)
                    }
                    sink.append(sid, msg)
                    msgs++
                    if (l.think.isNotEmpty()) thinks++
                    images += l.images.size
                }
            }
            Batch(sessions = entries.size, msgs = msgs, thinks = thinks, images = images)
        }.getOrElse { Batch(err = it.message ?: "写入失败") }
    } //write entries

    /** Trim a link for an error line so a long url does not swallow the dialog */
    private fun short(link: String): String = if (link.length <= 42) link else link.take(39) + "…"

    /**
     * Fetch one share id and map it into a title plus messages.
     *
     * Doubao is the odd one out: its share page may carry only a lazy shell, in which case the
     * snapshot has to come from the JSON endpoint instead. That decision is made here so the
     * parsers themselves stay pure.
     */
    private fun load(
        platform: SharePlatform,
        id: String
    ): Pair<Pair<String, List<ShareLine>>, String?> {
        when (platform) {
            SharePlatform.CHATGPT -> {
                val (body, err) = ChatGptImport.fetch(id)
                if (err != null) return ("" to emptyList<ShareLine>()) to err
                return ChatGptImport.parse(body) to null
            }
            SharePlatform.GEMINI -> {
                val (body, err) = GeminiImport.fetch(id)
                if (err != null) return ("" to emptyList<ShareLine>()) to err
                return GeminiImport.parse(body) to null
            }
            SharePlatform.DEEPSEEK -> {
                val (body, err) = DeepSeekShareImport.fetch(id)
                if (err != null) return ("" to emptyList<ShareLine>()) to err
                val (title, lines, perr) = DeepSeekShareImport.parse(body)
                if (perr != null) return ("" to emptyList<ShareLine>()) to perr
                return (title to lines) to null
            }
            SharePlatform.DOUBAO -> return loadDoubao(id)
        }
    } //load one link

    /** Doubao: server rendered snapshot first, JSON endpoint when the page is a lazy shell */
    private fun loadDoubao(id: String): Pair<Pair<String, List<ShareLine>>, String?> {
        val (html, perr) = ShareNet.get(DoubaoImport.pageUrl(id))
        if (perr == null) {
            val page = DoubaoImport.parsePage(html)
            if (page.second.isNotEmpty()) return page to null
            if (!DoubaoImport.isLazyPage(html)) return ("" to emptyList<ShareLine>()) to "分享内容里没有可导入的消息"
        }
        val ep = DoubaoImport.api(id)
            ?: return ("" to emptyList<ShareLine>()) to (perr ?: "这个豆包分享链接需要登录才能查看")
        val (body, err) = ShareNet.postJson(ep.first, ep.second)
        if (err != null) return ("" to emptyList<ShareLine>()) to (perr ?: err)
        val api = DoubaoImport.parseApi(body)
        if (api.second.isEmpty()) return ("" to emptyList<ShareLine>()) to "分享内容里没有可导入的消息"
        return api to null
    } //doubao payload
} //share link import
