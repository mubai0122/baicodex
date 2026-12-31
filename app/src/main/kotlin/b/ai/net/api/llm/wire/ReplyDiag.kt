/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Diagnostic text for an empty or truncated model reply.
 *
 * The failure users hit most is a reasoning model spending the whole output budget on hidden
 * thinking: the turn comes back with no visible text and an incomplete status. The request
 * carries no cap when the user left it unset, so the only way to explain such a turn is one
 * line in the app log holding every field the reader managed to collect.
 */

package b.ai.net.api.llm.wire

import b.ai.core.data.log.Logs
import b.ai.net.api.llm.text

internal object ReplyDiag {

    const val TAG = "Llm"

    // Exception kind marking a failure produced by an output limit or a spent budget
    const val KIND_LIMIT = "limit"

    // Longest detail copied into one log line, the log file caps a line at 8k anyway
    private const val DETAIL_MAX = 1200

    // Reasons the three readers put into their failure text, they stay locale independent
    private val LIMIT_WHY =
        listOf(
            "响应为空",
            "finish_reason=length",
            "stop_reason=max_tokens",
            "response.incomplete",
            "max_output_tokens",
        )

    // Guard text worth a diagnostic line, ordinary transport errors stay out of the log
    fun isLimit(msg: String): Boolean = LIMIT_WHY.any { msg.contains(it) }

    // Words a reader writes into the value when the turn really stopped on an output limit
    private val LIMIT_SIGN = listOf("length", "max_tokens", "max_output_tokens", "incomplete")

    // A blank value tells nothing about why the turn ended, so the budget claim stays out of it
    internal fun limitSignalled(value: String): Boolean {
        val v = value.lowercase()
        return LIMIT_SIGN.any { v.contains(it) }
    }

    // A reply that only carried hidden thinking means the reasoning ate the output budget, but only
    // a turn that actually reported a limit may be blamed on the budget
    fun reasonHint(reason: String, limited: Boolean = true): String =
        when {
            reason.isBlank() -> ""
            limited -> "（思考 ${reason.length} 字已占满输出，正文 0 字；请降低思考强度或调高最大输出）"
            else -> "（模型只返回了 ${reason.length} 字思考内容，没有正文；可重试或降低思考强度）"
        }

    // Shared failure text for a turn that carried no visible answer and no tool call.
    // A caller that already spelled the field name into the value must not double it.
    fun emptyError(field: String, value: String, reason: String): String {
        val head = field + "="
        val v = value.trim().removePrefix(head).ifBlank { "?" }
        return "响应为空：$head$v" + reasonHint(reason, limitSignalled(v))
    }

    // An empty reply is an error, it used to slip through and land in the chat as a blank turn
    fun emptyOrNull(
        content: String,
        reason: String,
        calls: Int,
        field: String,
        value: String,
    ): String? =
        if (content.isNotBlank() || calls > 0) null else emptyError(field, value, reason)

    // One line holding every field needed to tell truncation from a genuinely empty body
    fun line(
        proto: String,
        model: String,
        base: String,
        cap: String,
        think: String,
        detail: String,
    ): String =
        buildString {
            append("reply-fail proto=").append(proto)
            append(" model=").append(model)
            append(" base=").append(base)
            append(" cap=").append(cap)
            append(" think=").append(think)
            append(" detail=").append(oneLine(detail).take(DETAIL_MAX))
        }

    // Writes the diagnostic line, the log switch itself lives inside Logs
    fun warn(text: String) {
        runCatching { Logs.w(TAG, text) }
    }

    // Multi line error text collapses so one failure stays one log record
    private fun oneLine(s: String): String =
        s.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ').trim()
}