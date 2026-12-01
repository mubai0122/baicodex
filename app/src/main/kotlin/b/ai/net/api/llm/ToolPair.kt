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

/**
 * 本文件作用：请求体最后的「工具调用配对硬校验」，把 messages / input 修成上游一定接受的结构。
 *
 * 背景（线上偶现 400）：
 *   An assistant message with 'tool_calls' must be followed by tool messages
 *   responding to each 'tool_call_id'. (insufficient tool messages following tool_calls message)
 *
 * 这条错误只说明一件事：assistant 里的 N 个 tool_call，后面跟的 tool 消息不足 N 条。
 * 能造成它的路径很多，而且会随运行环境变化（不影响业务逻辑，纯协议层）：
 *   · 并行工具里有几条结果没落库（取消 / 崩溃 / superseded）；
 *   · 历史被编辑、重生成、切分支，兄弟 tool 消息没进当前路径；
 *   · 上下文压缩的切点落在 assistant 与它的 tool 消息之间；
 *   · 模型返回的 tool_call.id 为空或重复，配对键对不上；
 *   · 中断后继续对话，上一轮的 tool 结果永远等不到。
 *
 * 与其逐条堵路径，不如在**唯一出口**（LlmClient 组请求体时）做一次幂等修补：
 * 缺的补桩、孤儿丢弃、空 id 规范化。修完再发，上游永远拿不到不自洽的对话。
 * 修补只作用于「这一次的请求体」，库里的历史一个字节都不动。
 */
package b.ai.net.api.llm

import org.json.JSONArray
import org.json.JSONObject

object ToolPair {

    /** 补桩正文：明确告诉模型「没拿到结果」，别让它臆测 */
    private fun stubText(name: String): String {
        val who = if (name.isBlank()) "该工具" else "工具 $name"
        return "工具结果缺失：$who 未返回执行结果（可能是中途中断、执行异常或结果未落库）。" +
            "这不是用户取消，也不要臆测它的返回值；如需该结果请重新调用。"
    } //补桩正文

    /**
     * Chat Completions 的配对修补（原地改 [messages]，返回是否改动过）。
     * 规则：
     *  1. assistant 的 tool_calls 里 id 为空或重复 → 生成稳定的 `call_auto_<序号>` 并写回；
     *  2. assistant 之后必须紧跟它每一个 id 对应的 tool 消息，缺的立刻补桩；
     *  3. 没有对应 tool_calls 的孤儿 tool 消息一律丢弃（上游同样会 400）；
     *  4. 顺序不动：已配对的 tool 消息保持原有先后。
     */
    fun fixChat(messages: JSONArray): Boolean {
        var changed = false
        val out = JSONArray()
        var i = 0
        while (i < messages.length()) {
            val m = messages.optJSONObject(i)
            if (m == null) {
                i++
                continue
            } //非对象跳过
            val role = m.optString("role")
            if (role == "assistant" && !m.isNull("tool_calls")) {
                val calls = m.optJSONArray("tool_calls")
                if (calls == null || calls.length() == 0) {
                    //tool_calls 存在但是空数组：一些上游也会判非法，直接摘掉
                    m.remove("tool_calls")
                    out.put(m)
                    changed = true
                    i++
                    continue
                } //空的话直接去掉
                //① 规范化 id：空值 / 同一条内重复都换掉，键必须能对上
                val ids = LinkedHashMap<String, String>() //id → 工具名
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
                    } //补 id
                    auto++
                    ids[id] = name
                } //规范化 id
                out.put(m)
                //② 收集紧随其后的 tool 段：只留匹配且不重复的，其余丢弃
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
                        changed = true //孤儿 / 重复结果，丢弃
                    }
                    j++
                } //收集 tool 段
                kept.forEach { out.put(it) }
                //③ 没等到的调用就地补桩，位置紧跟已到的结果
                ids.forEach { (id, name) ->
                    if (kept.none { it.optString("tool_call_id").trim() == id }) {
                        out.put(
                            JSONObject().put("role", "tool").put("tool_call_id", id)
                                .put("content", stubText(name))
                        )
                        changed = true
                    } //补桩
                }
                i = j
                continue
            } //assistant + tool_calls
            if (role == "tool") {
                //走到这里说明前面没有等待中的 tool_calls，属于孤儿结果
                changed = true
                i++
                continue
            } //孤儿 tool
            out.put(m)
            i++
        } //逐条重排
        if (changed) {
            while (messages.length() > 0) messages.remove(0)
            for (k in 0 until out.length()) messages.put(out.opt(k))
        } //改动才回写，避免无谓重建
        return changed
    } //Chat 配对修补

    /**
     * Responses 的配对修补：function_call 与 function_call_output 是平级 item。
     *
     * 关键约束（线上 400 真凶）：
     *   Duplicate tool output for call_id: call_xxx
     * 并行工具调用时 responsesInput 产出的顺序是
     *   [function_call A][function_call B][output A][output B]
     * 旧实现在「A 后面不是 output」时就给 A 补桩，紧接着真结果又出现 → 同一个 call_id 两条 output。
     *
     * 现在分三遍：
     *  1. 空 call_id 按出现顺序配对（第 k 个空调用的 id 给第 k 个空结果），不再让空键互相顶死；
     *  2. 统计每个 call_id 的结果条数，用于判断「谁真的缺结果」；
     *  3. 重排：重复结果只留第一条、孤儿结果丢弃、确实没有结果的调用才补桩（且每个 id 只补一次）。
     */
    fun fixResponses(input: JSONArray): Boolean {
        var changed = false
        //① 先修空 call_id：调用与结果按历史顺序一一配对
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
                    } //补 id
                    callIds.add(cid)
                }
                "function_call_output" -> if (o.optString("call_id").trim().isEmpty()) blankOuts.add(o)
            } //按类型收集
        } //扫一遍拿空键
        blankOuts.forEachIndexed { idx, o ->
            val cid = blankCalls.getOrNull(idx)?.optString("call_id").orEmpty()
            if (cid.isNotEmpty()) {
                o.put("call_id", cid)
                changed = true
            } //空结果对上空调用
        } //空 id 配对
        //② 统计每个 call_id 有几条结果（空键已修完，这里的键都是真键）
        val outCount = HashMap<String, Int>()
        for (k in 0 until input.length()) {
            val o = input.optJSONObject(k) ?: continue
            if (o.optString("type") != "function_call_output") continue
            val cid = o.optString("call_id").trim()
            outCount[cid] = (outCount[cid] ?: 0) + 1
        } //统计结果条数
        val known = outCount.keys
        //③ 重排：重复结果只留第一条、孤儿结果丢弃、缺结果的调用就地补桩
        val out = JSONArray()
        val seenOut = HashSet<String>()
        val stubDone = HashSet<String>()
        for (k in 0 until input.length()) {
            val o = input.optJSONObject(k) ?: continue
            when (o.optString("type")) {
                "function_call_output" -> {
                    val cid = o.optString("call_id").trim()
                    when {
                        cid !in callIds -> changed = true //孤儿结果：没有对应调用
                        !seenOut.add(cid) -> changed = true //重复结果：上游会报 Duplicate tool output
                        else -> out.put(o)
                    } //结果取舍
                }
                "function_call" -> {
                    out.put(o)
                    val cid = o.optString("call_id").trim()
                    //完全没有结果的调用：紧跟其后补一条桩，保证紧邻且同一 id 只补一次
                    if (cid !in known && stubDone.add(cid)) {
                        out.put(
                            JSONObject().put("type", "function_call_output").put("call_id", cid)
                                .put("output", stubText(o.optString("name")))
                        )
                        changed = true
                    } //补 output
                }
                else -> out.put(o)
            } //按类型重排
        } //逐条重排
        if (changed) {
            while (input.length() > 0) input.remove(0)
            for (k in 0 until out.length()) input.put(out.opt(k))
        } //改动才回写
        return changed
    } //Responses 配对修补

    /** 是否为「工具配对不完整」类错误：命中时上层可以给出可操作的提示 */
    fun isPairError(text: String): Boolean {
        val s = text.lowercase()
        return s.contains("tool_call_id") || s.contains("tool_calls") ||
            s.contains("function_call_output") || s.contains("tool messages")
    } //配对错误判定
} //工具调用配对修补