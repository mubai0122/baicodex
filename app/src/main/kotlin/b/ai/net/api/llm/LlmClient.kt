/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-21 17:02:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.api.llm

import b.ai.agent.tool.Tools
import b.ai.core.cfg.app.Cfg
import b.ai.core.llm.LocalEngine
import b.ai.core.model.chat.AuthStyle
import b.ai.native.llm.Llama
import java.io.BufferedReader
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject
import b.ai.net.api.llm.call.CallGuard
import b.ai.net.api.llm.call.FastTier
import b.ai.net.api.llm.call.MaxTok
import b.ai.net.api.llm.think.ThinkCaps
import b.ai.net.api.llm.think.ThinkWire
import b.ai.net.api.llm.wire.AnthropicStream
import b.ai.net.api.llm.wire.AnthropicWire
import b.ai.net.api.llm.wire.ReplyDiag
import b.ai.net.api.llm.wire.ToolPair
import b.ai.net.api.llm.wire.VendorAuth

// kind marks a failure the diagnostic log cares about, it stays empty for every other error
class LlmException(message: String, val kind: String = "") : Exception(message)

internal fun JSONObject.text(name: String, def: String = ""): String =
    if (isNull(name)) def else optString(name, def)

class LlmClient(
    baseUrl: String,
    private val apiKey: String,
    private val auth: AuthStyle,
    private val forceRemote: Boolean = false,
    protocol: String = "",
    private val sessionId: String = "",
) {
    companion object {
        const val PROTO_CHAT = "chat"

        const val PROTO_RESPONSES = "responses"

        // Anthropic messages, used by the claude code subscription vendor
        const val PROTO_ANTHROPIC = "anthropic"

        private val THINK_KEYS =
            setOf(
                "thinking",
                "enable_thinking",
                "reasoning",
                "reasoning_effort",
                "thinking_budget",
                "include_thoughts",
            )

        fun protocolOf(v: String): String {
            val s = v.trim().lowercase()
            return when {
                s.startsWith("resp") -> PROTO_RESPONSES
                s.startsWith("anth") || s.startsWith("claude") || s.startsWith("messages") ->
                    PROTO_ANTHROPIC
                else -> PROTO_CHAT
            }
        }
    }

    private val base = normalize(baseUrl)

    private val proto = protocolOf(if (protocol.isBlank()) Cfg.modelProtocol else protocol)

    private val isResp: Boolean
        get() = proto == PROTO_RESPONSES

    // Anthropic messages shape, its own body and stream readers live in AnthropicWire
    private val isAnth: Boolean
        get() = proto == PROTO_ANTHROPIC

    // The codex vendor keeps no key in the profile, the vault token is resolved per request
    private val liveKey: String
        get() = VendorAuth.keyFor(base, apiKey)

    private val isOpenRouter: Boolean
        get() = ThinkCaps.isOpenRouter(base)

    // Set once a venue refuses the anthropic ceiling guessed from the model name
    @Volatile private var ceilBlocked: Boolean = false

    private val CACHE_BREAK_MODELS = listOf("anthropic/", "claude", "gemini", "google/")

    private fun normalize(u: String): String {
        var b = u.trim().trimEnd('/')
        if (b.endsWith("/chat/completions")) b = b.removeSuffix("/chat/completions").trimEnd('/')
        if (b.endsWith("/responses")) b = b.removeSuffix("/responses").trimEnd('/')
        if (b.endsWith("/messages")) b = b.removeSuffix("/messages").trimEnd('/')
        return b
    }

    private fun noBase(): Nothing {
        if (Cfg.llmLocal && !Llama.available()) {
            throw LlmException("本地推理库不可用：这个安装包没带当前 CPU 架构的 so，请换官方 arm64 包")
        }
        throw LlmException("base_url 未配置")
    }

    private fun conn(path: String): HttpURLConnection {
        val c = URL(VendorAuth.urlFor(base, path)).openConnection() as HttpURLConnection
        c.connectTimeout = 20_000
        c.readTimeout = 300_000
        c.requestMethod = "POST"
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        val key = liveKey
        if (VendorAuth.isAnthropic(base) && !VendorAuth.isClaudeOAuth(base, key)) {
            // A plain anthropic api key only authenticates on its own header, never on bearer
            c.setRequestProperty("x-api-key", key)
        } else {
            when (auth) {
                AuthStyle.BEARER -> c.setRequestProperty("Authorization", "Bearer $key")
                AuthStyle.X_API_KEY -> c.setRequestProperty("api-key", key)
                AuthStyle.NONE -> Unit
            }
        }
        VendorAuth.apply(c, base, key)
        return c
    }

    private fun exec(c: HttpURLConnection, body: String?): String {
        return try {
            if (body != null) c.outputStream.use { it.write(body.toByteArray()) }
            val code = c.responseCode
            val text =
                (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use {
                    it.readText()
                } ?: ""
            if (code !in 200..299) throw LlmException(pairHint("HTTP $code: ${text.take(600)}"))
            text
        } catch (e: LlmException) {
            throw e
        } catch (e: IOException) {
            throw LlmException("网络错误: ${e.message ?: e.javaClass.simpleName}")
        } finally {
            c.disconnect()
        }
    }

    private fun pairHint(msg: String): String =
        if (!ToolPair.isPairError(msg)) msg
        else msg + "\n（提示：本轮请求已自动修补工具调用配对，仍被拒多半是上游的新变体；点「重发」即可，不要清空会话。）"

    private fun bodyOf(
        model: String,
        messages: JSONArray,
        temperature: Double?,
        think: Boolean,
        thinkEffort: String,
        extraParams: String?,
        tools: JSONArray? = null,
        strip: Boolean = false,
    ): JSONObject {
        val body = JSONObject().put("model", model).put("messages", messages)
        if (Cfg.modelToolCall) {
            val defs = tools ?: b.ai.agent.tool.Tools.definitions()
            if (defs.length() > 0) body.put("tools", defs).put("tool_choice", "auto")
        }
        NativeSearch.inject(
            body,
            Cfg.providerId,
            Cfg.baseUrl,
            model,
            NativeSearch.CHAT,
        )
        if (Cfg.modelCreative) temperature?.let { body.put("temperature", it) }
        // An unset cap stays out of the body, the upstream model then decides its own length
        val maxTok = MaxTok.effective(Cfg.maxTokens, Cfg.maxMode)
        if (maxTok > 0) body.put("max_tokens", maxTok)
        val searchOn =
            NativeSearch.on(
                Cfg.providerId,
                Cfg.baseUrl,
                model,
                NativeSearch.CHAT,
            )

        if (!strip && !searchOn) {
            val tbl =
                b.ai.core.model.chat.opt.Effort.table(
                    Cfg.providerId,
                    model,
                    Cfg.profThinkLevels,
                    Cfg.profThinkLevelsJson,
                )

            val lowest =
                tbl.levels
                    .firstOrNull()
                    ?.let { b.ai.core.model.chat.opt.Effort.sendValue(tbl, it.label) }
                    .orEmpty()
                    .ifBlank { ThinkWire.NONE }
            ThinkWire.applyChat(
                body,
                model,
                think,
                Cfg.thinkLevel,
                b.ai.core.model.chat.opt.Effort.sendValue(tbl, thinkEffort),
                Cfg.modelReasoning,
                ThinkWire.forced(Cfg.baseUrl, model),
                lowest,
                isOpenRouter,
                ThinkCaps.resolved(Cfg.baseUrl, model),
                Cfg.thinkPersistent,
            )
        }
        if (Cfg.modelCreative) {
            if (Cfg.topP >= 0f) body.put("top_p", Cfg.topP.toDouble())
            if (Cfg.topK > 0) body.put("top_k", Cfg.topK)
        }
        if (Cfg.modelRepeat) {
            if (Cfg.presencePenalty > -9f) {
                body.put("presence_penalty", Cfg.presencePenalty.toDouble())
            }
            if (Cfg.frequencyPenalty > -9f) {
                body.put("frequency_penalty", Cfg.frequencyPenalty.toDouble())
            }
            if (Cfg.repeatPenalty > 0f) {
                body.put("repeat_penalty", Cfg.repeatPenalty.toDouble())
            }
        }
        if (!extraParams.isNullOrBlank()) {
            runCatching { JSONObject(extraParams) }
                .getOrNull()
                ?.let { extra ->
                    extra.keys().forEach { k ->
                        // Persistent mode also refuses a tier injected by hand, the body stays clean
                        val drop = !think || strip || Cfg.thinkPersistent
                        if (drop && THINK_KEYS.contains(k)) return@forEach
                        body.put(k, extra.get(k))
                    }
                }
        }
        runCatching { body.optJSONArray("messages")?.let { ToolPair.fixChat(it) } }
        orExtras(body, model)
        FastTier.apply(body, model)
        return body
    }

    private fun orExtras(body: JSONObject, model: String) {
        if (!isOpenRouter) return
        if (sessionId.isNotBlank()) body.put("session_id", sessionId)
        val m = model.lowercase()
        if (CACHE_BREAK_MODELS.any { m.contains(it) }) {
            body.put("cache_control", JSONObject().put("type", "ephemeral"))
        }
    }

    private fun messageOf(raw: String): JSONObject {
        val obj = runCatching {
            JSONObject(raw)
        }
            .getOrElse { throw LlmException("响应不是 JSON: ${raw.take(300)}") }
        val choices =
            obj.optJSONArray("choices") ?: throw LlmException("响应缺失 choices: ${raw.take(300)}")
        val choice =
            choices.optJSONObject(0) ?: throw LlmException("响应缺失 choices[0]: ${raw.take(300)}")
        val msg =
            choice.optJSONObject("message") ?: throw LlmException("响应缺失 message: ${raw.take(300)}")
        val fin = choice.text("finish_reason")
        val calls = msg.optJSONArray("tool_calls")
        checkCalls(calls, fin == "length", "finish_reason=length")
        // Same empty turn rule as the stream reader, a spent budget is a failure not a reply
        val rz =
            msg.optString("reasoning_content", "").ifBlank { msg.optString("reasoning", "") }
        ReplyDiag.emptyOrNull(
            msg.optString("content", ""),
            rz,
            calls?.length() ?: 0,
            "finish_reason",
            fin,
        )?.let { throw LlmException(it, ReplyDiag.KIND_LIMIT) }
        UsageParse.map(obj.optJSONObject("usage"))?.let { msg.put("usage", it) }
        return msg
    }

    private fun checkCalls(calls: JSONArray?, truncated: Boolean, why: String = "") {
        CallGuard.check(calls, truncated, why)?.let {
            throw LlmException(it, ReplyDiag.KIND_LIMIT)
        }
    }

    // One diagnostic line for a limit type failure, the fields tell truncation from an empty body
    private fun noteFail(
        e: LlmException,
        model: String,
        body: JSONObject,
        think: Boolean,
        thinkEffort: String,
    ) {
        val msg = e.message.orEmpty()
        if (e.kind.isEmpty() && !ReplyDiag.isLimit(msg)) return
        val cap = body.optInt("max_tokens", body.optInt("max_output_tokens", 0))
        val state =
            "on=" + think +
                " lv=" + Cfg.thinkLevel +
                " effort=" + thinkEffort +
                " persist=" + Cfg.thinkPersistent
        ReplyDiag.warn(
            ReplyDiag.line(
                proto,
                model,
                base,
                if (cap > 0) cap.toString() else "none",
                state,
                msg,
            ),
        )
    }

    private fun responsesInput(messages: JSONArray): Pair<JSONArray, String> {
        val input = JSONArray()
        val sysText = StringBuilder()
        for (i in 0 until messages.length()) {
            val m = messages.optJSONObject(i) ?: continue
            when (m.text("role")) {
                "system",
                "developer" -> {
                    val t = plainText(m.opt("content"))
                    if (t.isNotBlank()) {
                        if (sysText.isNotEmpty()) sysText.append("\n\n")
                        sysText.append(t)
                    }
                }
                "assistant" -> {
                    val txt = plainText(m.opt("content"))
                    if (txt.isNotBlank()) {
                        input.put(
                            JSONObject()
                                .put("type", "message")
                                .put("role", "assistant")
                                .put(
                                    "content",
                                    JSONArray()
                                        .put(
                                            JSONObject()
                                                .put("type", "output_text")
                                                .put("text", txt),
                                        ),
                                ),
                        )
                    }
                    val calls = m.optJSONArray("tool_calls")
                    for (j in 0 until (calls?.length() ?: 0)) {
                        val c = calls!!.optJSONObject(j) ?: continue
                        val fn = c.optJSONObject("function") ?: continue
                        input.put(
                            JSONObject()
                                .put("type", "function_call")
                                .put("call_id", c.text("id"))
                                .put("name", fn.text("name"))
                                .put("arguments", fn.text("arguments").ifBlank { "{}" }),
                        )
                    }
                }
                "tool" ->
                    input.put(
                        JSONObject()
                            .put("type", "function_call_output")
                            .put("call_id", m.text("tool_call_id"))
                            .put("output", plainText(m.opt("content"))),
                    )
                else ->
                    input.put(
                        JSONObject()
                            .put("type", "message")
                            .put("role", "user")
                            .put("content", responsesParts(m.opt("content"))),
                    )
            }
        }
        return input to sysText.toString()
    }

    private fun plainText(v: Any?): String {
        return when (v) {
            null,
            JSONObject.NULL -> ""
            is String -> v
            is JSONArray ->
                buildString {
                    for (i in 0 until v.length()) {
                        val p = v.optJSONObject(i) ?: continue
                        append(p.text("text"))
                    }
                }
            else -> v.toString()
        }
    }

    private fun responsesParts(v: Any?): JSONArray {
        val parts = JSONArray()
        when (v) {
            is JSONArray -> {
                for (i in 0 until v.length()) {
                    val p = v.optJSONObject(i) ?: continue
                    when (p.text("type")) {
                        "text" ->
                            parts.put(
                                JSONObject().put("type", "input_text").put("text", p.text("text")),
                            )
                        "image_url" -> {
                            val iu = p.opt("image_url")
                            val url =
                                if (iu is JSONObject) iu.text("url") else iu?.toString().orEmpty()
                            if (url.isNotBlank()) {
                                parts.put(
                                    JSONObject().put("type", "input_image").put("image_url", url),
                                )
                            }
                        }
                    }
                }
            }
            else -> {
                val t = plainText(v)
                parts.put(JSONObject().put("type", "input_text").put("text", t.ifBlank { "[空]" }))
            }
        }
        if (parts.length() == 0) {
            parts.put(JSONObject().put("type", "input_text").put("text", "[空]"))
        }
        return parts
    }

    private fun flatTools(defs: JSONArray?): JSONArray {
        val out = JSONArray()
        val src = defs ?: return out
        for (i in 0 until src.length()) {
            val o = src.optJSONObject(i) ?: continue
            val fn = o.optJSONObject("function") ?: o
            val name = fn.text("name")
            if (name.isBlank()) continue
            out.put(
                JSONObject()
                    .put("type", "function")
                    .put("name", name)
                    .put("description", fn.text("description"))
                    .put(
                        "parameters",
                        fn.optJSONObject("parameters") ?: JSONObject().put("type", "object"),
                    ),
            )
        }
        return out
    }

    private fun mapUsage(u: JSONObject?): JSONObject? = UsageParse.map(u)

    // Anthropic body: system blocks first, then the translated turn array, then the tool set
    private fun anthropicBody(
        model: String,
        messages: JSONArray,
        temperature: Double?,
        think: Boolean,
        extraParams: String?,
        tools: JSONArray?,
        stream: Boolean,
    ): JSONObject {
        val (msgs, sysText) = AnthropicWire.messages(messages)
        val oauth = VendorAuth.isClaudeOAuth(base, liveKey)
        val body = JSONObject().put("model", model).put("messages", msgs)
        val sys = AnthropicWire.system(sysText, oauth)
        if (sys.length() > 0) body.put("system", sys)
        // This api rejects a body without max_tokens, so an unset cap becomes the model ceiling
        val maxTok = MaxTok.anthropic(Cfg.maxTokens, Cfg.maxMode, model, ceilBlocked)
        body.put("max_tokens", maxTok)
        if (Cfg.modelToolCall) {
            val defs = AnthropicWire.tools(tools ?: Tools.definitions())
            if (defs.length() > 0) {
                body.put("tools", defs)
                body.put("tool_choice", JSONObject().put("type", "auto"))
            }
        }
        if (Cfg.modelCreative) temperature?.let { body.put("temperature", it) }
        // Extended thinking needs a budget and forbids a custom temperature on this api
        if (think && Cfg.modelReasoning) {
            body.remove("temperature")
            if (Cfg.topP >= 0f) body.put("top_p", Cfg.topP.toDouble())
            body.put(
                "thinking",
                JSONObject()
                    .put("type", "enabled")
                    .put("budget_tokens", MaxTok.budget(body.optInt("max_tokens", 0))),
            )
        }
        if (!extraParams.isNullOrBlank()) {
            runCatching { JSONObject(extraParams) }
                .getOrNull()
                ?.let { extra ->
                    extra.keys().forEach { k -> body.put(k, extra.get(k)) }
                }
        }
        if (stream) body.put("stream", true)
        return body
    }

    private fun responsesBody(
        model: String,
        messages: JSONArray,
        temperature: Double?,
        think: Boolean,
        thinkEffort: String,
        extraParams: String?,
        tools: JSONArray?,
        stream: Boolean,
        strip: Boolean = false,
    ): JSONObject {
        val (input, instructions) = responsesInput(messages)
        runCatching { ToolPair.fixResponses(input) }
        val body = JSONObject().put("model", model).put("input", input)
        if (instructions.isNotBlank()) body.put("instructions", instructions)
        if (Cfg.modelToolCall) {
            val defs = flatTools(tools ?: Tools.definitions())
            if (defs.length() > 0) body.put("tools", defs).put("tool_choice", "auto")
        }
        // Search on the responses shape is a flat server side tool appended to the same array
        NativeSearch.inject(
            body,
            Cfg.providerId,
            Cfg.baseUrl,
            model,
            NativeSearch.RESPONSES,
        )
        if (Cfg.modelCreative) temperature?.let { body.put("temperature", it) }
        // Same as the chat shape, no cap means the field is not sent at all
        val maxTok = MaxTok.effective(Cfg.maxTokens, Cfg.maxMode)
        if (maxTok > 0) body.put("max_output_tokens", maxTok)
        if (!strip && Cfg.modelReasoning) {
            val tbl =
                b.ai.core.model.chat.opt.Effort.table(
                    Cfg.providerId,
                    model,
                    Cfg.profThinkLevels,
                    Cfg.profThinkLevelsJson,
                )
            val lowest =
                tbl.levels
                    .firstOrNull()
                    ?.let { b.ai.core.model.chat.opt.Effort.sendValue(tbl, it.label) }
                    .orEmpty()
                    .ifBlank { ThinkWire.NONE }

            ThinkWire.applyResponses(
                body,
                think,
                b.ai.core.model.chat.opt.Effort.sendValue(tbl, thinkEffort),
                ThinkWire.forced(Cfg.baseUrl, model),
                lowest,
                isOpenRouter,
                ThinkCaps.resolved(Cfg.baseUrl, model),
                Cfg.thinkPersistent,
            )
        }
        if (Cfg.modelCreative && Cfg.topP >= 0f) body.put("top_p", Cfg.topP.toDouble())
        if (stream) body.put("stream", true)
        if (!extraParams.isNullOrBlank()) {
            runCatching { JSONObject(extraParams) }
                .getOrNull()
                ?.let { extra ->
                    extra.keys().forEach { k ->
                        // Persistent mode also refuses a tier injected by hand, the body stays clean
                        val drop = !think || strip || Cfg.thinkPersistent
                        if (drop && THINK_KEYS.contains(k)) return@forEach
                        body.put(k, extra.get(k))
                    }
                }
        }
        orExtras(body, model)
        FastTier.apply(body, model)
        if (VendorAuth.isCodex(base)) codexShape(body)
        return body
    }

    // The codex backend is streaming only, refuses stored replies and rejects sampling limits
    private fun codexShape(body: JSONObject) {
        body.put("store", false)
        body.put("stream", true)
        body.remove("temperature")
        body.remove("top_p")
        body.remove("max_output_tokens")
        body.remove("max_tokens")
        if (body.text("instructions").isBlank()) body.put("instructions", "You are a helpful assistant.")
    }

    private fun respMessage(raw: String): JSONObject {
        val obj = runCatching {
            JSONObject(raw)
        }
            .getOrElse { throw LlmException("响应不是 JSON: ${raw.take(300)}") }
        obj.optJSONObject("error")?.let { e ->
            throw LlmException("接口报错: " + e.text("message").ifBlank { e.toString().take(300) })
        }
        val content = StringBuilder()
        val reason = StringBuilder()
        val calls = JSONArray()
        val out = obj.optJSONArray("output") ?: JSONArray()
        for (i in 0 until out.length()) {
            val item = out.optJSONObject(i) ?: continue
            when (item.text("type")) {
                "message" -> {
                    val arr = item.optJSONArray("content") ?: continue
                    for (j in 0 until arr.length()) {
                        val part = arr.optJSONObject(j) ?: continue
                        when (part.text("type")) {
                            "output_text",
                            "text" -> content.append(part.text("text"))
                            "refusal" -> content.append(part.text("refusal"))
                        }
                    }
                }
                "reasoning" -> {
                    val arr = item.optJSONArray("summary") ?: item.optJSONArray("content")
                    for (j in 0 until (arr?.length() ?: 0)) {
                        reason.append(arr!!.optJSONObject(j)?.text("text").orEmpty())
                    }
                }
                "function_call" ->
                    calls.put(
                        JSONObject()
                            .put("id", item.text("call_id").ifBlank { item.text("id") })
                            .put("type", "function")
                            .put(
                                "function",
                                JSONObject()
                                    .put("name", item.text("name"))
                                    .put("arguments", item.text("arguments").ifBlank { "{}" }),
                            ),
                    )
            }
        }
        val text = content.toString()
        val st = obj.text("status")
        val why = obj.optJSONObject("incomplete_details")?.text("reason").orEmpty()
        // The field name is added by ReplyDiag, so this value stays free of the status prefix
        val brief = st.ifBlank { "?" } + if (why.isNotBlank()) " reason=$why" else ""
        val truncated = st == "incomplete" || why.isNotBlank()
        checkCalls(calls, truncated, "status=$brief")
        // Reasoning can eat the whole output budget, so name that in the failure text
        ReplyDiag.emptyOrNull(text, reason.toString(), calls.length(), "status", brief)
            ?.let { throw LlmException(it, ReplyDiag.KIND_LIMIT) }
        val msg =
            JSONObject()
                .put("role", "assistant")
                .put("content", text)
                .put("reasoning_content", reason.toString())
        if (calls.length() > 0) msg.put("tool_calls", calls)
        mapUsage(obj.optJSONObject("usage"))?.let { msg.put("usage", it) }
        return msg
    }

    fun chat(
        model: String,
        messages: JSONArray,
        temperature: Double? = null,
        think: Boolean = false,
        thinkEffort: String = "medium",
        extraParams: String? = null,
        tools: JSONArray? = null,
    ): JSONObject {
        if (!forceRemote && LocalEngine.route()) return LocalEngine.chat(messages, temperature)
        if (base.isBlank()) noBase()
        capsFor(model)
        val key = ThinkWire.key(base, model)
        var strip = ThinkWire.skip(key)
        while (true) {
            val body =
                when {
                    isAnth ->
                        anthropicBody(
                            model,
                            messages,
                            temperature,
                            think,
                            extraParams,
                            tools,
                            false,
                        )
                    isResp ->
                        responsesBody(
                            model,
                            messages,
                            temperature,
                            think,
                            thinkEffort,
                            extraParams,
                            tools,
                            false,
                            strip,
                        )
                    else ->
                        bodyOf(
                            model,
                            messages,
                            temperature,
                            think,
                            thinkEffort,
                            extraParams,
                            tools,
                            strip,
                        )
                }
            val path =
                when {
                    isAnth -> "/messages"
                    isResp -> "/responses"
                    else -> "/chat/completions"
                }
            try {
                val raw = exec(conn(path), body.toString())
                // The codex backend is streaming only, so a plain call folds the stream back
                val msg =
                    when {
                        isAnth -> AnthropicWire.read(raw)
                        isResp && VendorAuth.isCodex(base) && raw.contains("event:") ->
                            respStreamOf(
                                java.io.BufferedReader(java.io.StringReader(raw)),
                                { false },
                                { _, _ -> },
                            )
                        isResp -> respMessage(raw)
                        else -> messageOf(raw)
                    }

                ThinkWire.observe(base, model, think, msg)
                noteTier(model, body)
                return msg
            } catch (e: LlmException) {
                noteFail(e, model, body, think, thinkEffort)
                // A venue that refuses the fast tier is retried once with a clean body
                if (FastTier.noteReject(e.message.orEmpty(), body, model)) continue
                // A venue that refuses the guessed anthropic ceiling is retried on the safe one
                if (isAnth && !ceilBlocked && MaxTok.anthropicRejected(e.message.orEmpty())) {
                    ceilBlocked = true
                    continue
                }
                if (strip || !ThinkWire.rejectedBy(e.message.orEmpty(), body)) throw e
                ThinkWire.reject(key)
                strip = true
            }
        }
    }

    fun chatStream(
        model: String,
        messages: JSONArray,
        temperature: Double? = null,
        think: Boolean = false,
        thinkEffort: String = "medium",
        extraParams: String? = null,
        tools: JSONArray? = null,
        shouldStop: () -> Boolean = { false },
        onDelta: (String, String) -> Unit,
        onTool: ((String, String) -> Unit)? = null,
        onToolArgs: ((String, Int) -> Unit)? = null,
    ): JSONObject {
        if (!forceRemote && LocalEngine.route())
            return LocalEngine.stream(messages, temperature, shouldStop, onDelta)
        if (base.isBlank()) noBase()
        capsFor(model)
        val path =
            when {
                isAnth -> "/messages"
                isResp -> "/responses"
                else -> "/chat/completions"
            }
        val key = ThinkWire.key(base, model)
        var strip = ThinkWire.skip(key)
        while (true) {
            val c =
                conn(path).apply {
                    setRequestProperty("Accept", "text/event-stream")
                    setRequestProperty("Cache-Control", "no-cache")
                }
            val body =
                when {
                    isAnth ->
                        anthropicBody(
                            model,
                            messages,
                            temperature,
                            think,
                            extraParams,
                            tools,
                            true,
                        )
                    isResp ->
                        responsesBody(
                            model,
                            messages,
                            temperature,
                            think,
                            thinkEffort,
                            extraParams,
                            tools,
                            true,
                            strip,
                        )
                    else ->
                        bodyOf(
                                model,
                                messages,
                                temperature,
                                think,
                                thinkEffort,
                                extraParams,
                                tools,
                                strip,
                            )
                            .put("stream", true)
                }

            if (!isResp && !isAnth && !isOpenRouter && Cfg.providerId == "openai") {
                body.put("stream_options", JSONObject().put("include_usage", true))
            }
            try {
                c.outputStream.use { it.write(body.toString().toByteArray()) }
                val code = c.responseCode
                if (code !in 200..299) {
                    val err = c.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
                    throw LlmException(pairHint("HTTP $code: ${err.take(600)}"))
                }
                val ctype = c.contentType ?: ""
                val out =
                    if (!ctype.contains("event-stream", true)) {
                        val raw = c.inputStream.bufferedReader().use { it.readText() }
                        when {
                            isAnth -> AnthropicWire.read(raw)
                            isResp -> respMessage(raw)
                            else -> messageOf(raw)
                        }
                    } else {
                        when {
                            isAnth ->
                                AnthropicStream.read(
                                    c.inputStream.bufferedReader(),
                                    shouldStop,
                                    onDelta,
                                    onTool,
                                    onToolArgs,
                                )
                            isResp -> respStream(c, shouldStop, onDelta, onTool, onToolArgs)
                            else -> chatStreamOf(c, shouldStop, onDelta, onTool, onToolArgs)
                        }
                    }
                ThinkWire.observe(base, model, think, out)
                noteTier(model, body)
                return out
            } catch (e: LlmException) {
                noteFail(e, model, body, think, thinkEffort)
                // A venue that refuses the fast tier is retried once with a clean body
                if (FastTier.noteReject(e.message.orEmpty(), body, model)) continue
                // A venue that refuses the guessed anthropic ceiling is retried on the safe one
                if (isAnth && !ceilBlocked && MaxTok.anthropicRejected(e.message.orEmpty())) {
                    ceilBlocked = true
                    continue
                }
                if (strip || !ThinkWire.rejectedBy(e.message.orEmpty(), body)) throw e
                ThinkWire.reject(key)
                strip = true
            } catch (e: IOException) {
                throw LlmException("网络错误: ${e.message ?: e.javaClass.simpleName}")
            } finally {
                c.disconnect()
            }
        }
    }

    private fun chatStreamOf(
        c: HttpURLConnection,
        shouldStop: () -> Boolean,
        onDelta: (String, String) -> Unit,
        onTool: ((String, String) -> Unit)? = null,
        onToolArgs: ((String, Int) -> Unit)? = null,
    ): JSONObject {
        val content = StringBuilder()
        val reason = StringBuilder()
        val calls = LinkedHashMap<Int, JSONObject>()
        var usage: JSONObject? = null
        var lastFin = ""
        c.inputStream.bufferedReader().use { r ->
            while (true) {
                if (shouldStop()) throw CancellationException("已停止")
                val line = r.readLine() ?: break
                if (!line.startsWith("data:")) continue
                val data = line.removePrefix("data:").trim()
                if (data.isEmpty()) continue
                if (data == "[DONE]") break
                val o = runCatching { JSONObject(data) }.getOrNull() ?: continue
                o.optJSONObject("usage")?.let { usage = it }
                val choice = o.optJSONArray("choices")?.optJSONObject(0)
                choice?.text("finish_reason")?.takeIf { it.isNotBlank() }?.let { lastFin = it }
                val delta = choice?.optJSONObject("delta") ?: continue
                val t = delta.text("content")
                val rz = delta.text("reasoning_content").ifBlank { delta.text("reasoning") }
                if (t.isNotEmpty()) {
                    content.append(t)
                    onDelta(t, "")
                }
                if (rz.isNotEmpty()) {
                    reason.append(rz)
                    onDelta("", rz)
                }
                val tc = delta.optJSONArray("tool_calls") ?: continue
                for (i in 0 until tc.length()) {
                    val part = tc.optJSONObject(i) ?: continue
                    val idx = part.optInt("index", i)
                    val cur =
                        calls.getOrPut(idx) {
                            JSONObject().put("id", "").put("name", "").put("arguments", "")
                        }
                    val pid = part.text("id")
                    if (pid.isNotEmpty()) cur.put("id", pid)
                    val fn = part.optJSONObject("function") ?: continue
                    val fnName = fn.text("name")
                    if (fnName.isNotEmpty() && cur.optString("name").isEmpty()) {
                        cur.put("name", fnName)
                        runCatching { onTool?.invoke(cur.optString("id"), fnName) }
                    }
                    val frag = fn.text("arguments")
                    if (frag.isNotEmpty()) {
                        val merged = cur.optString("arguments", "") + frag
                        cur.put("arguments", merged)
                        runCatching { onToolArgs?.invoke(cur.optString("id"), merged.length) }
                    }
                }
            }
        }
        val arr = JSONArray()
        calls.entries
            .sortedBy { it.key }
            .forEach { (_, v) ->
                val args = v.optString("arguments", "").ifBlank { "{}" }
                arr.put(
                    JSONObject()
                        .put("id", v.optString("id"))
                        .put("type", "function")
                        .put(
                            "function",
                            JSONObject().put("name", v.optString("name")).put("arguments", args),
                        ),
                )
            }
        checkCalls(arr, lastFin == "length", "finish_reason=length")
        // A reasoning model can spend the whole budget on thinking and return no answer
        ReplyDiag.emptyOrNull(
            content.toString(),
            reason.toString(),
            arr.length(),
            "finish_reason",
            lastFin,
        )?.let { throw LlmException(it, ReplyDiag.KIND_LIMIT) }
        return JSONObject()
            .put("content", content.toString())
            .put("reasoning_content", reason.toString())
            .put("tool_calls", arr)
            .also { out -> UsageParse.map(usage)?.let { out.put("usage", it) } }
    }

    private fun respStream(
        c: HttpURLConnection,
        shouldStop: () -> Boolean,
        onDelta: (String, String) -> Unit,
        onTool: ((String, String) -> Unit)? = null,
        onToolArgs: ((String, Int) -> Unit)? = null,
    ): JSONObject =
        respStreamOf(c.inputStream.bufferedReader(), shouldStop, onDelta, onTool, onToolArgs)

    // Same reader over any buffered stream, the codex vendor answers a plain call with sse too
    private fun respStreamOf(
        r: BufferedReader,
        shouldStop: () -> Boolean,
        onDelta: (String, String) -> Unit,
        onTool: ((String, String) -> Unit)? = null,
        onToolArgs: ((String, Int) -> Unit)? = null,
    ): JSONObject {
        val content = StringBuilder()
        val reason = StringBuilder()
        val calls = LinkedHashMap<String, JSONObject>()
        var usage: JSONObject? = null
        var finalObj: JSONObject? = null
        var truncated = false
        var evName = ""
        run {
            while (true) {
                if (shouldStop()) throw CancellationException("已停止")
                val line = r.readLine() ?: break
                if (line.startsWith("event:")) {
                    evName = line.removePrefix("event:").trim()
                    continue
                }
                if (!line.startsWith("data:")) continue
                val data = line.removePrefix("data:").trim()
                if (data.isEmpty()) continue
                if (data == "[DONE]") break
                val o = runCatching { JSONObject(data) }.getOrNull() ?: continue
                val type = o.text("type").ifBlank { evName }
                when (type) {
                    "response.output_text.delta",
                    "response.refusal.delta" -> {
                        val d = o.text("delta")
                        if (d.isNotEmpty()) {
                            content.append(d)
                            onDelta(d, "")
                        }
                    }
                    "response.reasoning_summary_text.delta",
                    "response.reasoning_text.delta" -> {
                        val d = o.text("delta")
                        if (d.isNotEmpty()) {
                            reason.append(d)
                            onDelta("", d)
                        }
                    }
                    "response.output_item.added" -> {
                        val item = o.optJSONObject("item") ?: continue
                        if (item.text("type") == "function_call") {
                            val key = item.text("id").ifBlank { "c" + calls.size }
                            calls[key] =
                                JSONObject()
                                    .put("call_id", item.text("call_id"))
                                    .put("name", item.text("name"))
                                    .put("arguments", "")
                            runCatching { onTool?.invoke(item.text("call_id"), item.text("name")) }
                        }
                    }
                    "response.function_call_arguments.delta" -> {
                        val cur = calls[o.text("item_id")] ?: continue
                        val merged = cur.optString("arguments") + o.text("delta")
                        cur.put("arguments", merged)
                        runCatching { onToolArgs?.invoke(cur.optString("call_id"), merged.length) }
                    }
                    "response.function_call_arguments.done",
                    "response.output_item.done" -> {
                        val item = o.optJSONObject("item")
                        val key = o.text("item_id").ifBlank { item?.text("id").orEmpty() }
                        val cur = calls[key] ?: continue
                        val full = o.text("arguments").ifBlank { item?.text("arguments").orEmpty() }
                        if (full.isNotEmpty()) cur.put("arguments", full)
                        if (item != null) {
                            if (item.text("name").isNotEmpty()) cur.put("name", item.text("name"))
                            if (item.text("call_id").isNotEmpty())
                                cur.put("call_id", item.text("call_id"))
                        }
                    }
                    "response.completed",
                    "response.incomplete" -> {
                        val resp = o.optJSONObject("response")
                        usage = resp?.optJSONObject("usage") ?: usage
                        finalObj = resp
                        if (type == "response.incomplete" || resp?.text("status") == "incomplete") {
                            truncated = true
                        }
                    }
                    "response.failed" -> {
                        val e2 = o.optJSONObject("response")?.optJSONObject("error")
                        throw LlmException("生成失败: " + (e2?.text("message") ?: data.take(300)))
                    }
                    "error" ->
                        throw LlmException(
                            "流式错误: " + o.text("message").ifBlank { data.take(300) },
                        )
                }
            }
        }
        val fin = finalObj
        if (fin != null && (fin.optJSONArray("output")?.length() ?: 0) > 0) {
            return respMessage(fin.toString())
        }
        val arr = JSONArray()
        calls.values.forEach { v ->
            arr.put(
                JSONObject()
                    .put("id", v.text("call_id"))
                    .put("type", "function")
                    .put(
                        "function",
                        JSONObject()
                            .put("name", v.text("name"))
                            .put("arguments", v.text("arguments").ifBlank { "{}" }),
                    ),
            )
        }
        checkCalls(arr, truncated, "response.incomplete")
        // The stream can end on an incomplete response with no visible text at all
        val why =
            fin?.optJSONObject("incomplete_details")?.text("reason").orEmpty().ifBlank {
                fin?.text("status").orEmpty()
            }
        // The stream reader has no status object, so the value spells out what the last frame said
        val brief =
            when {
                truncated && why.isNotBlank() -> "incomplete reason=$why"
                truncated -> "incomplete"
                else -> why.ifBlank { "?" }
            }
        ReplyDiag.emptyOrNull(
            content.toString(),
            reason.toString(),
            arr.length(),
            "status",
            brief,
        )?.let { throw LlmException(it, ReplyDiag.KIND_LIMIT) }
        return JSONObject()
            .put("content", content.toString())
            .put("reasoning_content", reason.toString())
            .put("tool_calls", arr)
            .also { out -> mapUsage(usage)?.let { out.put("usage", it) } }
    }

    // Any venue may publish a model catalog, not only OpenRouter, so the ladder is learned from
    // whichever endpoint is in use; failures stay silent and the request goes out unchanged
    private fun capsFor(model: String) {
        if (ThinkCaps.get(base, model)?.efforts.orEmpty().isNotEmpty()) return
        if (ThinkCaps.isBarren(base)) return
        if (!ThinkCaps.claimFetch(base)) return
        runCatching {
            val raw =
                exec(
                    conn("/models").apply {
                        requestMethod = "GET"
                        doOutput = false
                    },
                    null,
                )
            ThinkCaps.learn(base, ThinkCaps.parse(raw))
        }
    }

    // Remember the tier the venue just accepted so a relay without any catalog metadata still
    // collects a real ladder over time. Only the tiers actually written to the request count.
    private fun noteTier(model: String, body: JSONObject) {
        if (ThinkCaps.published(base, model).isNotEmpty()) return
        val sent =
            body.optString("reasoning_effort").ifBlank {
                body.optJSONObject("reasoning")?.optString("effort").orEmpty()
            }
        if (sent.isBlank() || sent == ThinkWire.NONE) return
        ThinkCaps.noteAccepted(base, model, sent)
    }

    fun listModels(): List<String> {
        if (base.isBlank()) throw LlmException("base_url 未配置")
        val raw =
            exec(
                conn("/models").apply {
                    requestMethod = "GET"
                    doOutput = false
                },
                null,
            )

        runCatching { ThinkCaps.learn(base, ThinkCaps.parse(raw)) }
        val obj = runCatching {
            JSONObject(raw)
        }
            .getOrElse {
                return raw.split('\n')
                    .map { it.trim().trim('"', ',') }
                    .filter { it.contains("/") || it.length > 2 }
            }
        val arr = obj.optJSONArray("data") ?: obj.optJSONArray("models") ?: JSONArray()
        val out = ArrayList<String>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val id =
                item.optString("id").ifBlank {
                    item.optString("slug").ifBlank { item.optString("name") }
                }
            if (id.isNotBlank()) out.add(id)
        }
        return out.distinct()
    }
}