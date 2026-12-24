/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:18
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.search
import b.ai.core.cfg.app.Cfg

data class KeyField(val id: String, val label: String, val hint: String)

data class SearchProvider(
    val id: String,
    val label: String,
    val hint: String,
    val fields: List<KeyField>
)

object Search {
    val providers: List<SearchProvider> = listOf(
        SearchProvider(
            id = "tavily",
            label = "Tavily",
            hint = "官方 API，每月 1000 次免费额度，返回带摘要的结果。",
            fields = listOf(KeyField("key", "API Key", "tvly-..."))
        ),
        SearchProvider(
            id = "bing",
            label = "Bing",
            hint = "免 Key：走必应网页版 RSS 接口。微软官方 Search API 已于 2025-08-11 退役，" +
                "这里按 RSS 聚合读取，可能被限流，适合个人低频使用。",
            fields = emptyList()
        ),
        SearchProvider(
            id = "google",
            label = "Google",
            hint = "Custom Search JSON API：要 API Key + 搜索引擎 ID(cx)。" +
                "注意 Google 已对该 API 关闭新客户注册，存量 Key 可用到 2027-01-01。",
            fields = listOf(
                KeyField("key", "API Key", "AIza..."),
                KeyField("cx", "搜索引擎 ID (cx)", "012345678901234567890:abcdefghij")
            )
        ),
        SearchProvider(
            id = "serper",
            label = "Google（Serper）",
            hint = "Serper.dev：给 Google 结果的第三方代理，免费额度 2500 次，只填一个 Key 就行。" +
                "Google 官方 CSE 已关闭新注册，新账号建议走这一条。",
            fields = listOf(KeyField("key", "API Key", "Serper 控制台的 API Key"))
        ),
        SearchProvider(
            id = "brave",
            label = "Brave",
            hint = "Brave Search API：免费档 2000 次/月，独立索引、不抓 Google，隐私性好。",
            fields = listOf(KeyField("key", "API Key", "BSA..."))
        ),
        SearchProvider(
            id = "bocha",
            label = "博查",
            hint = "博查 AI 搜索：中文网页覆盖好，按月付费，适合国内查询；结果自带摘要。",
            fields = listOf(KeyField("key", "API Key", "sk-..."))
        ),
        SearchProvider(
            id = "baidu",
            label = "百度（免 Key）",
            hint = "直接读百度网页结果，中文和国内站点覆盖最好；高频请求会弹安全验证，建议低频使用。" +
                "结果链接是百度站内跳转地址，模型要看正文请配合 extract。",
            fields = emptyList()
        ),
        SearchProvider(
            id = "sogou",
            label = "搜狗（免 Key）",
            hint = "读搜狗网页结果，微信公号与知乎内容覆盖不错；同样可能触发验证码，低频使用。",
            fields = emptyList()
        ),
        SearchProvider(
            id = "so360",
            label = "360 搜索（免 Key）",
            hint = "读 360 搜索网页结果，国内站点索引较全，作为百度的备份很合适。",
            fields = emptyList()
        ),
        SearchProvider(
            id = "ddg",
            label = "DuckDuckGo（免 Key）",
            hint = "DuckDuckGo 的 html 版：境外站点覆盖好、不需要 Key；国内网络需要自备代理。",
            fields = emptyList()
        ),
        SearchProvider(
            id = "jina",
            label = "Jina Reader（免 Key）",
            hint = "s.jina.ai：返回已清洗过的正文摘要，适合「要内容不要链接」的查询；免 Key 有限流，" +
                "填 Key 可提额（可留空）。",
            fields = emptyList()
        ),
        SearchProvider(
            id = "keenable",
            label = "Keenable",
            hint = "Keenable Web Search API（https://docs.keenable.ai/api-reference/search）：返回带 Markdown 摘要的搜索结果，需填写 API Key。",
            fields = listOf(KeyField("key", "API Key", "kn_..."))
        ),
        SearchProvider(
            id = "exa",
            label = "Exa",
            hint = "Exa API：语义检索，返回段落级正文，适合找论文与技术资料；控制台申请 Key 后填入。",
            fields = listOf(KeyField("key", "API Key", "exa-..."))
        ),
        SearchProvider(
            id = "searxng",
            label = "SearXNG（自建）",
            hint = "自建实例聚合：一个实例同时出 Google / Bing / 百度 / 搜狗 的结果，不需要 Key。" +
                "填实例根地址即可，注意要在 settings.yml 里放开 json 格式。",
            fields = listOf(KeyField("base", "实例地址", "https://searx.example.com"))
        )
    )

    fun byId(id: String): SearchProvider? = providers.firstOrNull { it.id == id }

    /**
     * Ids of every provider the user enabled.
     *
     * The multi select list lives in [Cfg.searchProviders]; when it is empty the legacy single
     * value [Cfg.searchProvider] is used so old installs keep working without a migration step.
     */
    val activeIds: List<String>
        get() {
            val raw = Cfg.searchProviders.split(',').map { it.trim() }.filter { it.isNotEmpty() }
            val list = if (raw.isEmpty()) listOf(Cfg.searchProvider.trim()).filter { it.isNotEmpty() } else raw
            return list.filter { byId(it) != null }.distinct()
        }

    /** Providers enabled by the user, in selection order */
    val actives: List<SearchProvider> get() = activeIds.mapNotNull { byId(it) }

    /** Provider used when one has to be named: the explicit default, else the first active */
    val selected: SearchProvider?
        get() {
            val ids = activeIds
            if (ids.isEmpty()) return byId(Cfg.searchProvider)
            val d = Cfg.searchDefault.trim()
            return byId(if (d.isNotEmpty() && d in ids) d else ids.first())
        }

    val ready: Boolean get() = ready(selected)

    /** Whether every credential field of [p] is filled */
    fun ready(p: SearchProvider?): Boolean =
        p != null && p.fields.all { Cfg.searchCfg(p.id, it.id).isNotBlank() }

    /** Enabled providers that can actually run right now */
    val runnable: List<SearchProvider> get() = actives.filter { ready(it) }

    /** First blank credential field of [p]; null when the provider needs no config */
    fun missing(p: SearchProvider? = selected): KeyField? =
        if (p == null) null else p.fields.firstOrNull { Cfg.searchCfg(p.id, it.id).isBlank() }

    /** Toggle one provider in the multi select list; turning the default off moves it */
    fun setActive(id: String, on: Boolean) {
        if (byId(id) == null) return
        val ids = activeIds.toMutableList()
        if (on && id !in ids) ids.add(id)
        if (!on) ids.remove(id)
        Cfg.searchProviders = ids.joinToString(",")
        val cur = Cfg.searchDefault.trim()
        if (cur.isNotEmpty() && cur !in ids) Cfg.searchDefault = ids.firstOrNull().orEmpty()
        if (cur.isEmpty() && ids.isNotEmpty()) Cfg.searchDefault = ids.first()
    } //toggle provider

    val key: String get() = selected?.let { Cfg.searchCfg(it.id, "key") }.orEmpty()
}