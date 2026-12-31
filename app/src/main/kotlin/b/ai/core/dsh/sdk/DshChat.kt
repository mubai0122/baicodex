/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-25
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.dsh.sdk

import android.content.Context
import b.ai.App
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

data class DshCall(val id: String, val name: String, val args: String)

sealed class DshEv {

    data class Delta(val text: String) : DshEv()

    data class Msg(val text: String, val calls: List<DshCall>) : DshEv()

    data class ToolBegin(val callId: String, val name: String, val args: String) : DshEv()

    data class ToolDone(val callId: String, val name: String, val text: String, val ok: Boolean) :
        DshEv()

    data class State(val text: String) : DshEv()

    data class Fail(val text: String) : DshEv()

    data object Done : DshEv()
}

object DshChat {
    private const val PREF = "dsh_chat"
    private const val PREFIX = "sid_"

    private const val TURN_TIMEOUT_MS = 20 * 60 * 1000L

    private val resumed = HashSet<String>()

    private fun prefs(): android.content.SharedPreferences =
        App.self.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun sidOf(uid: String): String {
        val p = prefs()
        val key = PREFIX + uid
        val old = p.getString(key, null)
        if (!old.isNullOrBlank()) return old
        val v = DshSdk.newSessionId()
        p.edit().putString(key, v).apply()
        return v
    }

    fun reset(uid: String) {
        runCatching { prefs().edit().remove(PREFIX + uid).apply() }
    }

    suspend fun run(
        uid: String,
        prompt: String,
        cwd: String = "",
        onLog: (String) -> Unit = {},
        emit: suspend (DshEv) -> Unit,
    ): String? {

        if (!DshSdk.isRunning()) {
            emit(DshEv.State("启动 dsh 内核…"))
            if (!DshSdk.start(onLog = onLog)) {
                return "dsh 内核启动失败：" + DshSdk.error().ifBlank { "未知原因" }
            }
        }

        val dsid = sidOf(uid)

        if (resumed.add(dsid)) runCatching { DshSdk.resume(dsid) }
        if (cwd.isNotBlank()) runCatching { DshSdk.setWorkingDir(dsid, cwd) }

        val ch = Channel<DshEv>(Channel.UNLIMITED)

        var sawRunning = false

        DshSdk.onNotify = { method, params ->
            val sid = params.optString("sessionId")
            when (method) {
                "session.event" -> {
                    if (sid.isEmpty() || sid == dsid) parseEvent(params.optJSONObject("event"), ch)
                }
                "session.status" -> {
                    if (sid == dsid) {
                        when (params.optString("status")) {
                            "running" -> sawRunning = true
                            "idle" -> if (sawRunning) ch.trySend(DshEv.Done)
                        }
                    }
                }
                "subagent.started" -> if (sid == dsid) ch.trySend(DshEv.State("分智能体启动"))
                "subagent.finished" -> if (sid == dsid) ch.trySend(DshEv.State("分智能体收工"))
                else -> Unit
            }
        }

        try {

            if (!DshSdk.queryIn(dsid, prompt, onLog)) {
                return "下发失败：" + DshSdk.error().ifBlank { "dsh 没有接收这条消息" }
            }

            val deadline = System.currentTimeMillis() + TURN_TIMEOUT_MS
            while (true) {
                val left = deadline - System.currentTimeMillis()
                if (left <= 0) return "dsh 超时：${TURN_TIMEOUT_MS / 60_000} 分钟内没有收工"
                val ev = withTimeoutOrNull(left) { ch.receive() } ?: return "dsh 超时：没有收到收工信号"
                emit(ev)
                if (ev is DshEv.Done || ev is DshEv.Fail) break
            }
        } finally {
            DshSdk.onNotify = null
            ch.close()
        }
        return null
    }

    private fun parseEvent(ev: JSONObject?, ch: Channel<DshEv>) {
        if (ev == null) return
        val type = ev.optString("type")
        val data = ev.optJSONObject("data") ?: JSONObject()
        when (type) {
            "assistant/attempt" -> {
                val sb = StringBuilder()
                val stream = data.optJSONArray("stream") ?: JSONArray()
                for (i in 0 until stream.length()) {
                    val chunk = stream.optJSONObject(i)?.optJSONObject("chunk") ?: continue
                    when (chunk.optString("type")) {
                        "text" -> sb.append(chunk.optString("text"))
                        "finish" -> {
                            val kind = chunk.optJSONObject("reason")?.optString("kind").orEmpty()
                            if (kind == "error") ch.trySend(DshEv.Fail("模型请求失败（dsh 报 error）"))
                        }
                    }
                }
                if (sb.isNotEmpty()) ch.trySend(DshEv.Delta(sb.toString()))
            }

            "assistant/message" -> {
                val msg = data.optJSONObject("message") ?: data
                ch.trySend(parseMessage(msg))
            }

            "tool/call" -> {
                val callId = data.optString("callId").ifBlank { data.optString("id") }
                val name = data.optString("name")
                if (name.isNotBlank()) {
                    ch.trySend(
                        DshEv.ToolBegin(
                            callId.ifBlank { name },
                            name,
                            argText(data.opt("arguments")),
                        ),
                    )
                }
            }

            "tool/result" -> {
                val msg = data.optJSONObject("message") ?: data
                val callId =
                    msg.optString("toolCallId")
                        .ifBlank { msg.optJSONObject("source")?.optString("callId").orEmpty() }
                        .ifBlank { data.optString("callId") }
                val name = msg.optString("toolName").ifBlank { data.optString("name") }
                val ok = !msg.has("error") && !data.has("error")
                ch.trySend(
                    DshEv.ToolDone(callId, name, blocksText(msg.optJSONArray("content")), ok),
                )
            }

            "turn/end" -> {
                val kind = data.optJSONObject("reason")?.optString("kind").orEmpty()
                if (kind == "error") ch.trySend(DshEv.Fail("dsh 本轮失败（turn/end reason=error）"))
                else ch.trySend(DshEv.Done)
            }

            "compaction/start" -> ch.trySend(DshEv.State("压缩上下文…"))
            else -> Unit
        }
    }

    private fun parseMessage(msg: JSONObject): DshEv.Msg {
        val text = StringBuilder()
        val calls = ArrayList<DshCall>()
        val arr = msg.optJSONArray("content") ?: JSONArray()
        for (i in 0 until arr.length()) {
            val b = arr.optJSONObject(i) ?: continue
            when (b.optString("type")) {
                "text" -> text.append(b.optString("text"))
                "tool-call" -> {
                    val name = b.optString("name")
                    if (name.isBlank()) continue
                    calls.add(
                        DshCall(
                            id = b.optString("id").ifBlank { "$name-$i" },
                            name = name,
                            args = argText(b.opt("arguments")),
                        ),
                    )
                }

                else -> Unit
            }
        }
        return DshEv.Msg(text.toString(), calls)
    }

    private fun blocksText(arr: JSONArray?): String {
        if (arr == null) return ""
        val sb = StringBuilder()
        for (i in 0 until arr.length()) {
            val b = arr.optJSONObject(i) ?: continue
            when (b.optString("type")) {
                "text" -> sb.append(b.optString("text"))
                else -> {

                    val t = b.optString("type")
                    if (t.isNotBlank()) sb.append("[$t]")
                }
            }
        }
        return sb.toString()
    }

    private fun argText(v: Any?): String =
        when (v) {
            null -> "{}"
            is String -> v
            is JSONObject -> v.toString()
            is JSONArray -> v.toString()
            else -> v.toString()
        }
}
