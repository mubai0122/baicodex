/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-01 14:05:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * 本文件作用：模型工具调用的「硬失败」判定（截断 / 参数非法一律报失败）。
 *
 * 背景：参数在输出上限处被切断后是残缺 JSON，旧逻辑解析失败会静默退化成空对象，
 * 等于拿错误参数去改用户数据（write_file 写空内容、delete_file 落默认路径）。
 *
 * 判定拆成纯函数，方便开发者工具直接自检；协议层（LlmClient）与执行层（Agent）共用同一套标准。
 */
package b.ai.net.api.llm

import org.json.JSONArray
import org.json.JSONObject

object CallGuard {
    /**
     * 校验一轮模型返回的工具调用。
     * @param calls 归一化后的 tool_calls（每项 function.arguments 是 JSON 字符串）
     * @param truncated 上游明确表示本次生成被截断（finish_reason=length / status=incomplete）
     * @param why 截断原因，拼进文案便于用户判断该调哪个上限
     * @return null 表示全部合法；非空字符串表示失败原因（调用方直接报失败，不执行任何工具）
     */
    fun check(calls: JSONArray?, truncated: Boolean, why: String = ""): String? {
        val n = calls?.length() ?: 0
        //只对本轮确实有工具调用的截断报错：纯文本被截断属于正常现象，不该整轮失败
        if (truncated && n > 0) {
            return "工具调用被截断：本轮输出在上限处中断" +
                (if (why.isNotBlank()) "（$why）" else "") +
                "，共 $n 个工具调用，参数不完整。已强制失败，未执行任何工具。\n" +
                "处理建议：调高「最大输出」，让模型把任务拆小，或换个更短的描述再试。"
        } //截断
        if (calls == null) return null
        for (i in 0 until calls.length()) {
            val fn = calls.optJSONObject(i)?.optJSONObject("function") ?: continue
            val name = fn.optString("name").ifBlank { "?" }
            val a = fn.optString("arguments", "").trim()
            if (a.isEmpty()) continue //无参工具：空串合法
            if (runCatching { JSONObject(a) }.isFailure) {
                return "工具调用参数非法：模型给「$name」的 arguments 不是合法 JSON" +
                    "（疑似被截断或拼装出错）。已强制失败，未执行。参数片段：${a.take(300)}"
            } //参数坏
        } //逐条校验
        return null
    } //工具调用硬校验

    /** 单个 arguments 字符串是否可安全执行（Agent 侧执行前也走这条标准） */
    fun argsOk(args: String): Boolean = runCatching { JSONObject(args) }.isSuccess

    /** 单条调用参数非法时的回灌文案：带原始片段，模型下一轮能自己修 */
    fun badArgsText(name: String, args: String): String =
        "工具调用失败：参数非法或不完整（模型输出疑似被截断/拼装出错），本次没有执行「$name」。\n" +
            "原始参数片段：" + args.take(300)
} //工具调用硬失败判定
