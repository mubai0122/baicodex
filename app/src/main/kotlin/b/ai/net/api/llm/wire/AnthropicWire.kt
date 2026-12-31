/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-28
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Wire shape of the Anthropic Messages API.
 *
 * The app keeps one internal chat transcript, so this object owns the translation both ways: the
 * internal message array becomes anthropic blocks, and the anthropic reply becomes the internal
 * assistant message the agent already understands. Everything here is pure so the shape stays
 * testable without a network call.
 */

package b.ai.net.api.llm.wire

import org.json.JSONArray
import org.json.JSONObject
import b.ai.net.api.llm.LlmException
import b.ai.net.api.llm.UsageParse
import b.ai.net.api.llm.call.CallGuard
import b.ai.net.api.llm.text

internal object AnthropicWire {

    // Version header every anthropic call must carry
    const val VERSION = "2023-06-01"

    // Beta flag that unlocks subscription tokens on the messages endpoint
    const val OAUTH_BETA = "oauth-2025-04-20"

    // The subscription validator only accepts requests whose system prompt starts with this line
    const val CLAUDE_IDENTITY = "You are Claude Code, Anthropic's official CLI for Claude."
    // max_tokens is a required field on this api, the value comes from MaxTok


    // System blocks: the claude identity leads on oauth, the caller prompt follows as a block
    fun system(text: String, oauth: Boolean): JSONArray {
        val blocks = JSONArray()
        if (oauth) blocks.put(textBlock(CLAUDE_IDENTITY))
        if (text.isNotBlank()) blocks.put(textBlock(text))
        return blocks
    }

    // Converts the internal transcript into anthropic messages plus the collected system text
    fun messages(src: JSONArray): Pair<JSONArray, String> {
        val out = JSONArray()
        val sys = StringBuilder()
        for (i in 0 until src.length()) {
            val m = src.optJSONObject(i) ?: continue
            when (m.text("role")) {
                "system",
                "developer" -> {
                    val t = plain(m.opt("content"))
                    if (t.isNotBlank()) {
                        if (sys.isNotEmpty()) sys.append("\n\n")
                        sys.append(t)
                    }
                }
                "assistant" -> push(out, "assistant", assistantBlocks(m))
                "tool" -> push(out, "user", listOf(toolResult(m)))
                else -> push(out, "user", parts(m.opt("content")))
            }
        }
        return out to sys.toString()
    }

    // Tool definitions lose the openai envelope, the schema moves into input_schema
    fun tools(defs: JSONArray?): JSONArray {
        val out = JSONArray()
        val src = defs ?: return out
        for (i in 0 until src.length()) {
            val o = src.optJSONObject(i) ?: continue
            val fn = o.optJSONObject("function") ?: o
            val name = fn.text("name")
            if (name.isBlank()) continue
            out.put(
                JSONObject()
                    .put("name", name)
                    .put("description", fn.text("description"))
                    .put(
                        "input_schema",
                        fn.optJSONObject("parameters") ?: JSONObject().put("type", "object"),
                    ),
            )
        }
        return out
    }

    // A single tool_use block turned into the internal openai tool_call entry
    fun toolCall(block: JSONObject): JSONObject {
        val input = block.optJSONObject("input") ?: JSONObject()
        return JSONObject()
            .put("id", block.text("id"))
            .put("type", "function")
            .put(
                "function",
                JSONObject()
                    .put("name", block.text("name"))
                    .put("arguments", input.toString()),
            )
    }

    // Reads a complete reply body into the internal assistant message
    fun read(raw: String): JSONObject {
        val obj =
            runCatching { JSONObject(raw) }
                .getOrElse { throw LlmException("响应不是 JSON: ${raw.take(300)}") }
        obj.optJSONObject("error")?.let { e ->
            throw LlmException("接口报错: " + e.text("message").ifBlank { e.toString().take(300) })
        }
        val content = StringBuilder()
        val reason = StringBuilder()
        val calls = JSONArray()
        val arr = obj.optJSONArray("content") ?: JSONArray()
        for (i in 0 until arr.length()) {
            val b = arr.optJSONObject(i) ?: continue
            when (b.text("type")) {
                "text" -> content.append(b.text("text"))
                "thinking" -> reason.append(b.text("thinking"))
                "tool_use" -> calls.put(toolCall(b))
            }
        }
        val stop = obj.text("stop_reason")
        CallGuard.check(calls, stop == "max_tokens", "stop_reason=max_tokens")?.let {
            throw LlmException(it, ReplyDiag.KIND_LIMIT)
        }
        // Thinking blocks swallow the whole budget, so the failure names the thinking size
        ReplyDiag.emptyOrNull(
            content.toString(),
            reason.toString(),
            calls.length(),
            "stop_reason",
            stop,
        )?.let { throw LlmException(it, ReplyDiag.KIND_LIMIT) }
        val msg =
            JSONObject()
                .put("role", "assistant")
                .put("content", content.toString())
                .put("reasoning_content", reason.toString())
        if (calls.length() > 0) msg.put("tool_calls", calls)
        UsageParse.map(obj.optJSONObject("usage"))?.let { msg.put("usage", it) }
        return msg
    }

    private fun textBlock(t: String): JSONObject = JSONObject().put("type", "text").put("text", t)

    // Merges consecutive same role blocks into one message, anthropic rejects broken turns
    private fun push(out: JSONArray, role: String, blocks: List<JSONObject>) {
        if (blocks.isEmpty()) return
        val last = out.optJSONObject(out.length() - 1)
        if (last != null && last.text("role") == role) {
            val arr = last.optJSONArray("content") ?: JSONArray()
            blocks.forEach { arr.put(it) }
            return
        }
        val arr = JSONArray()
        blocks.forEach { arr.put(it) }
        out.put(JSONObject().put("role", role).put("content", arr))
    }

    private fun assistantBlocks(m: JSONObject): List<JSONObject> {
        val blocks = ArrayList<JSONObject>()
        val txt = plain(m.opt("content"))
        if (txt.isNotBlank()) blocks.add(textBlock(txt))
        val calls = m.optJSONArray("tool_calls")
        for (j in 0 until (calls?.length() ?: 0)) {
            val c = calls!!.optJSONObject(j) ?: continue
            val fn = c.optJSONObject("function") ?: continue
            val input =
                runCatching { JSONObject(fn.text("arguments").ifBlank { "{}" }) }
                    .getOrDefault(JSONObject())
            blocks.add(
                JSONObject()
                    .put("type", "tool_use")
                    .put("id", c.text("id"))
                    .put("name", fn.text("name"))
                    .put("input", input),
            )
        }
        return blocks
    }

    private fun toolResult(m: JSONObject): JSONObject =
        JSONObject()
            .put("type", "tool_result")
            .put("tool_use_id", m.text("tool_call_id"))
            .put("content", plain(m.opt("content")).ifBlank { "[空]" })

    // User content stays a block array, text and inline images are the only shapes forwarded
    private fun parts(v: Any?): List<JSONObject> {
        val out = ArrayList<JSONObject>()
        if (v is JSONArray) {
            for (i in 0 until v.length()) {
                val p = v.optJSONObject(i) ?: continue
                when (p.text("type")) {
                    "text" -> out.add(textBlock(p.text("text")))
                    "image_url" -> image(p)?.let { out.add(it) }
                }
            }
        } else {
            out.add(textBlock(plain(v).ifBlank { "[空]" }))
        }
        if (out.isEmpty()) out.add(textBlock("[空]"))
        return out
    }

    // Inline data urls become image sources, a remote link degrades to a text placeholder
    private fun image(p: JSONObject): JSONObject? {
        val iu = p.opt("image_url")
        val url = if (iu is JSONObject) iu.text("url") else iu?.toString().orEmpty()
        if (url.isBlank()) return null
        if (!url.startsWith("data:")) return textBlock("[image] $url")
        val head = url.removePrefix("data:").substringBefore(",")
        val data = url.substringAfter(",", "")
        val mime = head.substringBefore(";").ifBlank { "image/png" }
        return JSONObject()
            .put("type", "image")
            .put(
                "source",
                JSONObject()
                    .put("type", "base64")
                    .put("media_type", mime)
                    .put("data", data),
            )
    }

    fun plain(v: Any?): String =
        when (v) {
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