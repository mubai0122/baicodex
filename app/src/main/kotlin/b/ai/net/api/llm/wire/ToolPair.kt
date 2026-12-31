/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-28 23:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.api.llm.wire

import org.json.JSONArray
import org.json.JSONObject
import b.ai.net.api.llm.text

object ToolPair {

    private fun stubText(name: String): String {
        val who = if (name.isBlank()) "该工具" else "工具 $name"
        return "工具结果缺失：$who 未返回执行结果（可能是中途中断、执行异常或结果未落库）。" + "这不是用户取消，也不要臆测它的返回值；如需该结果请重新调用。"
    }

    fun fixChat(messages: JSONArray): Boolean {
        var changed = false
        val out = JSONArray()
        var i = 0
        while (i < messages.length()) {
            val m = messages.optJSONObject(i)
            if (m == null) {
                i++
                continue
            }
            val role = m.optString("role")
            if (role == "assistant" && !m.isNull("tool_calls")) {
                val calls = m.optJSONArray("tool_calls")
                if (calls == null || calls.length() == 0) {
                    m.remove("tool_calls")
                    out.put(m)
                    changed = true
                    i++
                    continue
                }
                val ids = LinkedHashMap<String, String>()
                var auto = 0
                for (k in 0 until calls.length()) {
                    val c = calls.optJSONObject(k) ?: continue
                    val fn = c.optJSONObject("function")
                    val name = fn?.optString("name").orEmpty()
                    var id = c.optString("id").trim()
                    if (id.isEmpty() || ids.containsKey(id)) {
                        id = "call_auto_${System.nanoTime() % 100000}_$auto"
                        c.put("id", id)
                        changed = true
                    }
                    auto++
                    ids[id] = name
                }
                out.put(m)
                var j = i + 1
                val kept = ArrayList<JSONObject>()
                while (j < messages.length()) {
                    val t = messages.optJSONObject(j) ?: break
                    if (t.optString("role") != "tool") break
                    val tid = t.optString("tool_call_id").trim()
                    val dup = kept.any { it.optString("tool_call_id").trim() == tid }
                    if (ids.containsKey(tid) && !dup) {
                        kept.add(t)
                    } else {
                        changed = true
                    }
                    j++
                }
                kept.forEach { out.put(it) }
                ids.forEach { (id, name) ->
                    if (kept.none { it.optString("tool_call_id").trim() == id }) {
                        out.put(
                            JSONObject()
                                .put("role", "tool")
                                .put("tool_call_id", id)
                                .put("content", stubText(name)),
                        )
                        changed = true
                    }
                }
                i = j
                continue
            }
            if (role == "tool") {
                changed = true
                i++
                continue
            }
            out.put(m)
            i++
        }
        if (changed) {
            while (messages.length() > 0) messages.remove(0)
            for (k in 0 until out.length()) messages.put(out.opt(k))
        }
        return changed
    }

    fun fixResponses(input: JSONArray): Boolean {
        var changed = false
        val blankCalls = ArrayList<JSONObject>()
        val blankOuts = ArrayList<JSONObject>()
        val callIds = HashSet<String>()
        var seq = 0
        for (k in 0 until input.length()) {
            val o = input.optJSONObject(k) ?: continue
            when (o.optString("type")) {
                "function_call" -> {
                    var cid = o.optString("call_id").trim()
                    if (cid.isEmpty()) {
                        cid = "call_auto_${System.nanoTime() % 100000}_$seq"
                        o.put("call_id", cid)
                        blankCalls.add(o)
                        changed = true
                        seq++
                    }
                    callIds.add(cid)
                }
                "function_call_output" ->
                    if (o.optString("call_id").trim().isEmpty()) blankOuts.add(o)
            }
        }
        blankOuts.forEachIndexed { idx, o ->
            val cid = blankCalls.getOrNull(idx)?.optString("call_id").orEmpty()
            if (cid.isNotEmpty()) {
                o.put("call_id", cid)
                changed = true
            }
        }
        val outCount = HashMap<String, Int>()
        for (k in 0 until input.length()) {
            val o = input.optJSONObject(k) ?: continue
            if (o.optString("type") != "function_call_output") continue
            val cid = o.optString("call_id").trim()
            outCount[cid] = (outCount[cid] ?: 0) + 1
        }
        val known = outCount.keys
        val out = JSONArray()
        val seenOut = HashSet<String>()
        val stubDone = HashSet<String>()
        for (k in 0 until input.length()) {
            val o = input.optJSONObject(k) ?: continue
            when (o.optString("type")) {
                "function_call_output" -> {
                    val cid = o.optString("call_id").trim()
                    when {
                        cid !in callIds -> changed = true
                        !seenOut.add(cid) -> changed = true
                        else -> out.put(o)
                    }
                }
                "function_call" -> {
                    out.put(o)
                    val cid = o.optString("call_id").trim()
                    if (cid !in known && stubDone.add(cid)) {
                        out.put(
                            JSONObject()
                                .put("type", "function_call_output")
                                .put("call_id", cid)
                                .put("output", stubText(o.optString("name"))),
                        )
                        changed = true
                    }
                }
                else -> out.put(o)
            }
        }
        if (changed) {
            while (input.length() > 0) input.remove(0)
            for (k in 0 until out.length()) input.put(out.opt(k))
        }
        return changed
    }

    fun isPairError(text: String): Boolean {
        val s = text.lowercase()
        return s.contains("tool_call_id") ||
            s.contains("tool_calls") ||
            s.contains("function_call_output") ||
            s.contains("tool messages")
    }
}
