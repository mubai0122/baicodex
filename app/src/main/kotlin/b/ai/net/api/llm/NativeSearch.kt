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

package b.ai.net.api.llm

import org.json.JSONArray
import org.json.JSONObject

object NativeSearch {
    internal class Rule(
        val id: String,
        val keys: List<String>,
        // Protocol the rule writes for, empty when it works on both chat and responses
        val protocol: String = "",
        val apply: (JSONObject) -> Unit,
    )

    const val CHAT = "chat"

    const val RESPONSES = "responses"

    internal val RULES: List<Rule> =
        listOf(
            Rule("deepseek", listOf("deepseek")) { b ->
                addTool(b, JSONObject().put("type", "deepseek_web_search"))
                addTool(b, JSONObject().put("type", "deepseek_read_url"))
            },
            Rule("moonshot", listOf("moonshot", "kimi")) { b ->
                addTool(
                    b,
                    JSONObject()
                        .put("type", "builtin_function")
                        .put("function", JSONObject().put("name", "\$web_search")),
                )
            },
            Rule("qwen", listOf("dashscope", "aliyuncs", "qwen")) { b ->
                b.put("enable_search", true)
            },
            Rule("zhipu", listOf("zhipu", "bigmodel")) { b ->
                addTool(
                    b,
                    JSONObject()
                        .put("type", "web_search")
                        .put(
                            "web_search",
                            JSONObject().put("enable", true).put("search_result", true),
                        ),
                )
            },
            Rule("mimo", listOf("mimo", "xiaomimimo")) { b ->
                addTool(
                    b,
                    JSONObject()
                        .put("type", "web_search")
                        .put("force_search", false)
                        .put("max_keyword", 3)
                        .put("limit", 5),
                )
                b.put("tool_choice", "auto")
            },
// OpenAI takes web search on chat through a top level options object
            Rule("openai", listOf("openai"), CHAT) { b ->
                b.put("web_search_options", JSONObject().put("search_context_size", "medium"))
            },
            // On responses the same capability is a flat server side tool
            Rule("openai-responses", listOf("openai"), RESPONSES) { b ->
                addTool(b, JSONObject().put("type", "web_search"))
            },
            // Volcengine Ark exposes doubao search on both shapes with different field names
            Rule("doubao", listOf("doubao", "volces", "volcengine"), CHAT) { b ->
                b.put("web_search_options", JSONObject())
            },
            Rule("doubao-responses", listOf("doubao", "volces", "volcengine"), RESPONSES) { b ->
                addTool(b, JSONObject().put("type", "web_search"))
            },
            // xAI moved web search to a tool on the responses endpoint, chat has no live search
            Rule("xai", listOf("x.ai", "xai", "grok"), RESPONSES) { b ->
                addTool(b, JSONObject().put("type", "web_search"))
            },
        )

    private val GATEWAYS = listOf("vbai", "baiccb.cn")

    private fun isGateway(providerId: String, baseUrl: String): Boolean = GATEWAYS.any {
        providerId.contains(it, true) || baseUrl.contains(it, true)
    }

// Rules that claim this venue, gateway traffic matches on the model name instead of the host
    private fun candidates(providerId: String, baseUrl: String, model: String): List<Rule> {
        if (isGateway(providerId, baseUrl)) {
            val byModel = RULES.filter { r -> r.keys.any { model.contains(it, true) } }
            if (byModel.isNotEmpty()) return byModel
            return RULES.filter { it.id.startsWith("openai") }
        }
        return RULES.filter { r ->
            r.keys.any { k -> providerId.contains(k, true) || baseUrl.contains(k, true) }
        }
    }

    // A rule without a protocol works everywhere, otherwise it only serves its own shape
    private fun holds(r: Rule, protocol: String): Boolean =
        r.protocol.isBlank() || r.protocol == protocol

    internal fun ruleOf(
        providerId: String,
        baseUrl: String,
        model: String = "",
        protocol: String = CHAT,
    ): Rule? = candidates(providerId, baseUrl, model).firstOrNull { holds(it, protocol) }

    // Capability check: a venue counts as searchable when either protocol has a rule for it
    fun supported(providerId: String, baseUrl: String, model: String = ""): Boolean =
        isGateway(providerId, baseUrl) ||
            ruleOf(providerId, baseUrl, model, CHAT) != null ||
            ruleOf(providerId, baseUrl, model, RESPONSES) != null ||
            customDeclared()

    fun on(
        providerId: String,
        baseUrl: String,
        model: String = "",
        protocol: String = CHAT,
    ): Boolean {
        if (!b.ai.core.cfg.app.Cfg.nativeSearchOn) return false
        if (!supportByProfile()) return false
        return ruleOf(providerId, baseUrl, model, protocol) != null || customDeclared()
    }

    private fun supportByProfile(): Boolean =
        b.ai.core.data.profile.Profiles.list
            .firstOrNull { it.id == b.ai.core.cfg.app.Cfg.profileId }
            ?.nativeSearch == true

    private fun customDeclared(): Boolean = b.ai.core.cfg.app.Cfg.nativeSearchTool.isNotBlank()

    fun inject(
        body: JSONObject,
        providerId: String,
        baseUrl: String,
        model: String = "",
        protocol: String = CHAT,
    ) {
        if (!on(providerId, baseUrl, model, protocol)) return
        if (applyCustom(body)) return
        ruleOf(providerId, baseUrl, model, protocol)?.apply?.invoke(body)
    }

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
        o.optString("tool_choice")
            .takeIf { it.isNotBlank() }
            ?.let {
                body.put("tool_choice", it)
                touched = true
            }
        return touched
    }

    private fun addTool(body: JSONObject, tool: JSONObject) {
        val arr = body.optJSONArray("tools") ?: JSONArray().also { body.put("tools", it) }
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.toString() == tool.toString()) return
            val same =
                o.optString("type") == tool.optString("type") &&
                    o.optJSONObject("function")?.optString("name").orEmpty() ==
                        tool.optJSONObject("function")?.optString("name").orEmpty()
            if (
                same &&
                    o.optJSONObject("web_search") == null &&
                    tool.optJSONObject("web_search") == null
            )
                return
        }
        arr.put(tool)
    }

    fun withSources(content: String, msg: JSONObject): String {
        val out = LinkedHashMap<String, String>()
        collectAny(msg, out, 0)
        if (out.isEmpty()) return content
        val sb = StringBuilder(content.trimEnd())
        sb.append("\n\n**参考来源**\n")
        out.entries.take(8).forEach { (url, title) ->
            sb.append("- [").append(title).append("](").append(url).append(")\n")
        }
        return sb.toString()
    }

    private fun collectAny(o: Any?, out: MutableMap<String, String>, depth: Int) {
        if (o == null || depth > 6) return
        when (o) {
            is JSONArray -> for (i in 0 until o.length()) collectAny(o.opt(i), out, depth + 1)
            is JSONObject -> {
                val url = o.optString("url").ifBlank { o.optString("link") }
                if (url.startsWith("http")) {
                    val title =
                        o.optString("title")
                            .ifBlank { o.optString("site_name") }
                            .ifBlank { o.optString("source") }
                            .ifBlank { url }
                    if (!out.containsKey(url)) out[url] = title
                }
                o.keys().forEach { k ->
                    if (
                        k == "content" ||
                            k == "text" ||
                            k == "reasoning_content" ||
                            k == "reasoning"
                    )
                        return@forEach
                    collectAny(o.opt(k), out, depth + 1)
                }
            }
        }
    }
}