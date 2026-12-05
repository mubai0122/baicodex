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

/** 一个平台需要的配置项；bing 这种免 Key 的平台就是空表 */
data class KeyField(val id: String, val label: String, val hint: String)

/**
 * 一个搜索平台。id 与 net 层实现一一对应（tavily / bing / google），
 * 表里有平台、且用户选了、且该填的配置都填了，web_search 才会下发给模型。
 */
data class SearchProvider(
    val id: String,
    val label: String,
    val hint: String,
    val fields: List<KeyField>
)

/**
 * 搜索平台注册表。
 * 平台清单由用户后续提供，往 [providers] 里加一行、再在 Tools.search 里加一个分支即可。
 */
object Search {
    //平台清单：加平台在这里加一行，再在 Tools.search 里加一个分支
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

    /** 用户选中的平台；null 表示搜索技能没启用 */
    val selected: SearchProvider? get() = byId(Cfg.searchProvider)

    /** 平台 + 该填的配置都齐了才真正可用 */
    val ready: Boolean
        get() {
            val p = selected ?: return false
            return p.fields.all { Cfg.searchCfg(p.id, it.id).isNotBlank() }
        }

    /** 第一个没填的配置项，用来拼提示 */
    fun missing(): KeyField? {
        val p = selected ?: return null
        return p.fields.firstOrNull { Cfg.searchCfg(p.id, it.id).isBlank() }
    }

    val key: String get() = if (Cfg.searchProvider.isBlank()) "" else Cfg.searchCfg(Cfg.searchProvider, "key")
} //搜索平台注册表