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
 * Server sent event reader for the Anthropic Messages stream.
 *
 * The stream emits content blocks by index, text and thinking arrive as deltas and a tool call
 * arrives as a partial json string that has to be glued back together. The reader rebuilds the
 * same internal message shape the rest of the app uses, so the agent code stays protocol blind.
 */

package b.ai.net.api.llm.wire

import java.io.BufferedReader
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject
import b.ai.net.api.llm.LlmException
import b.ai.net.api.llm.UsageParse
import b.ai.net.api.llm.call.CallGuard
import b.ai.net.api.llm.text

internal object AnthropicStream {

    // Reads the whole event stream and returns the assembled assistant message
    fun read(
        r: BufferedReader,
        shouldStop: () -> Boolean,
        onDelta: (String, String) -> Unit,
        onTool: ((String, String) -> Unit)? = null,
        onToolArgs: ((String, Int) -> Unit)? = null,
    ): JSONObject {
        val content = StringBuilder()
        val reason = StringBuilder()
        // Tool blocks are keyed by their content block index, order is the index order
        val calls = LinkedHashMap<Int, JSONObject>()
        var inTok = 0
        var outTok = 0
        var cacheRead = 0
        var stop = ""
        var curType = ""
        var curIdx = -1
        while (true) {
            if (shouldStop()) throw CancellationException("已停止")
            val line = r.readLine() ?: break
            if (line.startsWith("event:")) {
                curType = line.removePrefix("event:").trim()
                continue
            }
            if (!line.startsWith("data:")) continue
            val data = line.removePrefix("data:").trim()
            if (data.isEmpty()) continue
            val o = runCatching { JSONObject(data) }.getOrNull() ?: continue
            when (o.text("type").ifBlank { curType }) {
                "message_start" -> {
                    val u = o.optJSONObject("message")?.optJSONObject("usage") ?: continue
                    inTok = u.optInt("input_tokens", inTok)
                    outTok = u.optInt("output_tokens", outTok)
                    cacheRead = u.optInt("cache_read_input_tokens", cacheRead)
                }
                "content_block_start" -> {
                    curIdx = o.optInt("index", -1)
                    val b = o.optJSONObject("content_block") ?: continue
                    if (b.text("type") == "tool_use") {
                        val key = curIdx.coerceAtLeast(calls.size)
                        val id = b.text("id")
                        val name = b.text("name")
                        calls[key] =
                            JSONObject().put("id", id).put("name", name).put("arguments", "")
                        runCatching { onTool?.invoke(id, name) }
                    }
                }
                "content_block_delta" -> {
                    val idx = o.optInt("index", curIdx)
                    val d = o.optJSONObject("delta") ?: continue
                    when (d.text("type")) {
                        "text_delta" -> {
                            val t = d.text("text")
                            if (t.isNotEmpty()) {
                                content.append(t)
                                onDelta(t, "")
                            }
                        }
                        "thinking_delta" -> {
                            val t = d.text("thinking")
                            if (t.isNotEmpty()) {
                                reason.append(t)
                                onDelta("", t)
                            }
                        }
                        "input_json_delta" -> {
                            val cur = calls[idx] ?: continue
                            val merged = cur.optString("arguments") + d.text("partial_json")
                            cur.put("arguments", merged)
                            runCatching { onToolArgs?.invoke(cur.optString("id"), merged.length) }
                        }
                    }
                }
                "message_delta" -> {
                    o.optJSONObject("delta")?.text("stop_reason")?.takeIf { it.isNotBlank() }?.let {
                        stop = it
                    }
                    o.optJSONObject("usage")?.let { u ->
                        outTok = u.optInt("output_tokens", outTok)
                        inTok = u.optInt("input_tokens", inTok)
                        cacheRead = u.optInt("cache_read_input_tokens", cacheRead)
                    }
                }
                "error" ->
                    throw LlmException(
                        "流式错误: " +
                            (o.optJSONObject("error")?.text("message")
                                ?: o.text("message").ifBlank { data.take(300) }),
                    )
            }
        }
        val arr = JSONArray()
        calls.toSortedMap().values.forEach { v ->
            arr.put(
                JSONObject()
                    .put("id", v.text("id"))
                    .put("type", "function")
                    .put(
                        "function",
                        JSONObject()
                            .put("name", v.text("name"))
                            .put("arguments", v.text("arguments").ifBlank { "{}" }),
                    ),
            )
        }
        CallGuard.check(arr, stop == "max_tokens", "stop_reason=max_tokens")?.let {
            throw LlmException(it, ReplyDiag.KIND_LIMIT)
        }
        // A stream that ends with thinking only is a spent budget, never a blank reply
        ReplyDiag.emptyOrNull(
            content.toString(),
            reason.toString(),
            arr.length(),
            "stop_reason",
            stop,
        )?.let { throw LlmException(it, ReplyDiag.KIND_LIMIT) }
        val msg =
            JSONObject()
                .put("content", content.toString())
                .put("reasoning_content", reason.toString())
                .put("tool_calls", arr)
        if (inTok + outTok > 0) {
            val u =
                JSONObject()
                    .put("prompt_tokens", inTok)
                    .put("completion_tokens", outTok)
                    .put("total_tokens", inTok + outTok)
            if (cacheRead > 0) {
                u.put("prompt_tokens_details", JSONObject().put("cached_tokens", cacheRead))
            }
            UsageParse.map(u)?.let { msg.put("usage", it) }
        }
        return msg
    }
}