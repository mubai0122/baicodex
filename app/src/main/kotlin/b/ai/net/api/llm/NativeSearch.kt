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
 * 原生联网注入层：规则表驱动，不再用 when 分支硬编码厂商。
 * 每条 Rule 只是「命中关键词 + 往请求体写什么」，新增厂商加一条数据即可；
 * 用户也能在「模型能力」里填自定义 JSON（Cfg.nativeSearchTool）直接覆盖内置规则。
 * 引用解析也是通用递归扫描：厂商把链接塞在 annotations / sources / citations / 任意嵌套
 * 对象里，只要能找到 http(s) url + title 就会被收集。
 */

package b.ai.net.api.llm

import org.json.JSONArray
import org.json.JSONObject

object NativeSearch {
    /**
     * 一条厂商联网规则。
     * @param id 规则名（自检里显示）
     * @param keys 命中关键词：providerId 或 baseUrl 任一处包含即命中（忽略大小写）
     * @param apply 往请求体写联网声明
     */
    internal class Rule(
        val id: String,
        val keys: List<String>,
        val apply: (JSONObject) -> Unit
    ) //规则

    /** 内置规则表：顺序即优先级，先命中先用 */
    internal val RULES: List<Rule> = listOf(
        Rule("deepseek", listOf("deepseek")) { b ->
            //DeepSeek：两个服务端工具，搜索 + 读链接；必须在思考模式下用（见 Profiles.searchNeedsThink）
            addTool(b, JSONObject().put("type", "deepseek_web_search"))
            addTool(b, JSONObject().put("type", "deepseek_read_url"))
        },
        Rule("moonshot", listOf("moonshot", "kimi")) { b ->
            //Kimi / Moonshot：内置工具函数，名字固定 $web_search，不需要参数说明
            addTool(
                b,
                JSONObject()
                    .put("type", "builtin_function")
                    .put("function", JSONObject().put("name", "\$web_search"))
            )
        },
        Rule("qwen", listOf("dashscope", "aliyuncs", "qwen")) { b ->
            //通义千问（百炼兼容模式）：一个布尔开关，服务端自己检索
            b.put("enable_search", true)
        },
        Rule("zhipu", listOf("zhipu", "bigmodel")) { b ->
            //智谱：web_search 工具对象，enable 打开，结果回填给模型
            addTool(
                b,
                JSONObject()
                    .put("type", "web_search")
                    .put("web_search", JSONObject().put("enable", true).put("search_result", true))
            )
        },
        Rule("mimo", listOf("mimo", "xiaomimimo")) { b ->
            //小米 MiMo：tools 里塞 web_search，参数平铺；结果走 annotations(url_citation)
            addTool(
                b,
                JSONObject()
                    .put("type", "web_search")
                    .put("force_search", false)
                    .put("max_keyword", 3)
                    .put("limit", 5)
            )
            b.put("tool_choice", "auto")
        },
        Rule("openai", listOf("openai")) { b ->
            //OpenAI：Chat Completions 用顶层 web_search_options
            b.put("web_search_options", JSONObject().put("search_context_size", "medium"))
        }
    ) //内置规则表

    /**
     * 聚合网关：请求体里塞什么由「模型」决定，不由 provider 决定。
     * Vbai 中转站（ai.baiccb.cn）下面是各家模型混跑，所以先按模型名分派到对应厂商规则。
     */
    private val GATEWAYS = listOf("vbai", "baiccb.cn")

    private fun isGateway(providerId: String, baseUrl: String): Boolean =
        GATEWAYS.any { providerId.contains(it, true) || baseUrl.contains(it, true) }

    /** 按 providerId / baseUrl（网关再加 model）找命中的规则；没有返回 null（未知一律不发，宁可不下发也不打 400） */
    internal fun ruleOf(providerId: String, baseUrl: String, model: String = ""): Rule? {
        //网关：先按模型名挑厂商规则；模型认不出来再按 OpenAI 兼容的 web_search_options 兜底
        if (isGateway(providerId, baseUrl)) {
            return RULES.firstOrNull { r -> r.keys.any { model.contains(it, true) } }
                ?: RULES.last { it.id == "openai" }
        }
        return RULES.firstOrNull { r ->
            r.keys.any { k -> providerId.contains(k, true) || baseUrl.contains(k, true) }
        }
    } //规则查找

    /** 该厂商是否支持原生 search：内置规则命中 / 聚合网关 / 用户填了自定义声明 */
    fun supported(providerId: String, baseUrl: String, model: String = ""): Boolean =
        isGateway(providerId, baseUrl) || ruleOf(providerId, baseUrl, model) != null || customDeclared()

    /**
     * 本轮是否允许下发原生 search：既要开关开着，也要这条配置在保存时勾了「支持原生联网搜索」。
     * 没勾的那条配置在 UI 里根本没有这一项，这里再兜一层，防止切换配置后把旧开关带过去。
     */
    fun on(providerId: String, baseUrl: String, model: String = ""): Boolean {
        if (!b.ai.core.cfg.app.Cfg.nativeSearchOn) return false
        if (!supportByProfile()) return false
        return supported(providerId, baseUrl, model)
    } //本轮是否可用

    /** 当前选中配置在保存时是否勾了「支持原生联网搜索」 */
    private fun supportByProfile(): Boolean =
        b.ai.core.data.profile.Profiles.list.firstOrNull { it.id == b.ai.core.cfg.app.Cfg.profileId }?.nativeSearch == true

    /** 用户是否填了自定义联网声明 */
    private fun customDeclared(): Boolean = b.ai.core.cfg.app.Cfg.nativeSearchTool.isNotBlank()

    /**
     * 把原生搜索声明塞进请求体。
     * 顺序：自定义 JSON 优先（填了就完全接管），否则走内置规则表。
     * 注意：必须在普通 tools 已经 put 完之后调用，这里只做「追加/合并」，不覆盖已有 tools。
     */
    fun inject(body: JSONObject, providerId: String, baseUrl: String, model: String = "") {
        if (!on(providerId, baseUrl, model)) return
        //自定义声明能用就用它，解析失败再回落到内置规则
        if (applyCustom(body)) return
        ruleOf(providerId, baseUrl, model)?.apply?.invoke(body)
    } //注入原生搜索声明

    /**
     * 解析并应用用户自定义声明。支持三种写法（可叠加）：
     * {"body":{"web_search_options":{...}}}      -> 浅合并进请求体
     * {"tools":[{"type":"web_search",...}]}       -> 追加到 tools
     * {"type":"web_search","force_search":true}   -> 单条工具声明直接追加
     * 另支持顶层 "tool_choice" 覆盖。
     * @return true = 已接管（不再走内置规则）
     */
    private fun applyCustom(body: JSONObject): Boolean {
        val raw = b.ai.core.cfg.app.Cfg.nativeSearchTool.trim()
        if (raw.isBlank()) return false
        val o = runCatching { JSONObject(raw) }.getOrNull() ?: return false
        var touched = false
        o.optJSONObject("body")?.let { b ->
            b.keys().forEach { k -> body.put(k, b.get(k)) }
            touched = true
        }
        o.optJSONArray("tools")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { addTool(body, it) }
            }
            touched = true
        }
        if (o.has("type")) {
            addTool(body, o)
            touched = true
        }
        o.optString("tool_choice").takeIf { it.isNotBlank() }?.let {
            body.put("tool_choice", it)
            touched = true
        }
        return touched
    } //自定义声明

    /** 往 tools 数组里追加一条；没有 tools 就先建一个 */
    private fun addTool(body: JSONObject, tool: JSONObject) {
        val arr = body.optJSONArray("tools") ?: JSONArray().also { body.put("tools", it) }
        //去重：同一轮里工具声明不能重复，有的厂商会直接 400
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.toString() == tool.toString()) return
            val same = o.optString("type") == tool.optString("type") &&
                o.optJSONObject("function")?.optString("name").orEmpty() ==
                tool.optJSONObject("function")?.optString("name").orEmpty()
            //带 web_search 子对象的是智谱那套，和 MiMo 的平铺声明不能当成同一条
            if (same && o.optJSONObject("web_search") == null && tool.optJSONObject("web_search") == null) return
        }
        arr.put(tool)
    } //追加工具

    /**
     * 从响应 message 里解析原生搜索带回来的引用，拼成一段 Markdown 追加到正文末尾。
     * 通用做法：递归扫整棵 message JSON，任何一层出现 http(s) 的 url 就收下；
     * 跳过正文类字段（content / text / reasoning），免得把模型正文里的链接算成"来源"。
     * 解析不到就原样返回，绝不影响正文。
     */
    fun withSources(content: String, msg: JSONObject): String {
        val out = LinkedHashMap<String, String>() //url -> title
        collectAny(msg, out, 0)
        if (out.isEmpty()) return content
        val sb = StringBuilder(content.trimEnd())
        sb.append("\n\n**参考来源**\n")
        out.entries.take(8).forEach { (url, title) ->
            sb.append("- [").append(title).append("](").append(url).append(")\n")
        }
        return sb.toString()
    } //附上引用

    /** 递归收集 url + title；跳过正文类字段，深度上限 6 层 */
    private fun collectAny(o: Any?, out: MutableMap<String, String>, depth: Int) {
        if (o == null || depth > 6) return
        when (o) {
            is JSONArray -> for (i in 0 until o.length()) collectAny(o.opt(i), out, depth + 1)
            is JSONObject -> {
                //只在当前层取 url/title，不跨层合并：避免把整段 content 混进标题
                val url = o.optString("url").ifBlank { o.optString("link") }
                if (url.startsWith("http")) {
                    val title = o.optString("title").ifBlank { o.optString("site_name") }
                        .ifBlank { o.optString("source") }.ifBlank { url }
                    if (!out.containsKey(url)) out[url] = title
                }
                o.keys().forEach { k ->
                    if (k == "content" || k == "text" || k == "reasoning_content" || k == "reasoning") return@forEach
                    collectAny(o.opt(k), out, depth + 1)
                }
            }
        }
    } //通用引用扫描
} //原生 search 注入层