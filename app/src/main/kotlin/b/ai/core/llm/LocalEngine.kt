/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:07
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.llm

import b.ai.core.cfg.app.Cfg
import b.ai.native.llm.Llama
import b.ai.net.api.llm.LlmException
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

object LocalEngine {
    private const val MAX_TOK_MIN = 64

    private fun maxTok(): Int = Cfg.llmMaxTok.coerceAtLeast(MAX_TOK_MIN)

    private var handle = 0L
    private var sess = 0L
    private var path = ""

    fun route(): Boolean =
        Cfg.llmLocal && Llama.available() && ModelHub.resolve(Cfg.llmModel) != null

    fun modelFile(): File? = ModelHub.resolve(Cfg.llmModel)

    fun status(): String =
        when {
            !Llama.available() -> "推理库不可用（当前 ABI 没编进来）"
            Cfg.llmModel.isBlank() -> "未选择模型"
            modelFile() == null -> "模型文件不存在"
            sess != 0L -> "已加载 " + File(path).name
            else -> "未加载（首次对话会加载）"
        }

    fun modelHandle(): Long = handle

    fun session(): Long = sess

    fun meta(): Map<String, String> = if (handle != 0L) Llama.meta(handle) else emptyMap()

    fun applySampling(temp: Float) {
        if (sess != 0L) Llama.setSampling(sess, temp, Cfg.llmTopP, 40, Cfg.llmRep, -1)
    }

    fun release() {
        if (sess != 0L) Llama.ctxFree(sess)
        if (handle != 0L) Llama.free(handle)
        sess = 0L
        handle = 0L
        path = ""
    }

    fun ensure(): String {

        val f = modelFile() ?: return "本地模型文件不见了（可能被删或挪走）：重新导入一个 GGUF，再在「模型配置」里选它。"
        val want = f.absolutePath
        if (handle != 0L && sess != 0L && path == want) return ""

        runCatching {
            if (DevMem.risk(DevMem.ratio(b.ai.App.self, f.length())) >= 2) {
                return "模型太大（占本机内存 90% 以上），本地推理已拒绝加载：换更小的量化，或先在设置里把「对话后端」切回云端"
            }
        }
        release()
        val h = Llama.load(want, Cfg.llmThreads, Cfg.llmGpu)
        if (h == 0L) return "本地模型加载失败：" + Llama.lastErr().ifBlank { "未知原因" }
        val c = Llama.ctxNew(h, Cfg.llmCtx)
        if (c == 0L) {
            Llama.free(h)
            return "本地模型建上下文失败：" + Llama.lastErr().ifBlank { "内存不足或上下文过大" }
        }
        Llama.setSampling(c, Cfg.llmTemp, Cfg.llmTopP, 40, Cfg.llmRep, -1)
        handle = h
        sess = c
        path = want
        return ""
    }

    fun chat(messages: JSONArray, temperature: Double?): JSONObject =
        stream(messages, temperature, { false }) { _, _ -> }

    @Synchronized
    fun stream(
        messages: JSONArray,
        temperature: Double?,
        shouldStop: () -> Boolean,
        onDelta: (String, String) -> Unit,
    ): JSONObject {
        val why = ensure()
        if (why.isNotEmpty()) throw LlmException(why)
        val c = sess
        val msgs = buildPrompt(messages)
        val prompt =
            Llama.chat(handle, msgs, true)
                ?: msgs.joinToString("\n") { "${it.first}: ${it.second}" } + "\nassistant:"
        if (temperature != null) {
            Llama.setSampling(c, temperature.toFloat(), Cfg.llmTopP, 40, Cfg.llmRep, -1)
        }
        val sb = StringBuilder()
        val t0 = System.currentTimeMillis()
        val rc =
            Llama.run(c, prompt, maxTok()) { t ->
                sb.append(t)
                onDelta(t, "")

                if (shouldStop()) Llama.cancel(c)
            }
        val ms = System.currentTimeMillis() - t0
        if (rc < 0) {
            val reason =
                when (rc) {
                    -2 -> "提示超出上下文（调小上下文长度或减少历史）"
                    -3 -> throw LlmException("已停止")
                    -5 -> "模型输出回调不可用（release 混淆导致），请升级到修复后的版本"
                    else -> Llama.lastErr().ifBlank { "推理失败($rc)" }
                }
            throw LlmException(reason)
        }
        val pTok = (prompt.length / 1.8).toInt()
        return JSONObject()
            .put("role", "assistant")
            .put("content", sb.toString())
            .put(
                "usage",
                JSONObject()
                    .put("prompt_tokens", pTok)
                    .put("completion_tokens", rc)
                    .put("total_tokens", pTok + rc)
                    .put("local_ms", ms),
            )
    }

    internal fun buildPrompt(messages: JSONArray): List<Pair<String, String>> {

        val budget = ((Cfg.llmCtx - maxTok() - 64).coerceAtLeast(256)) * 2
        val rows = ArrayList<Pair<String, String>>()
        for (i in 0 until messages.length()) {
            val o = messages.optJSONObject(i) ?: continue
            val role = o.optString("role", "user")
            if (role == "tool") continue
            val body = textOf(o.opt("content"))
            if (body.isBlank()) continue
            val r =
                when (role) {
                    "system" -> "system"
                    "assistant" -> "assistant"
                    else -> "user"
                }
            rows.add(r to body)
        }

        val sys = rows.firstOrNull { it.first == "system" }?.second.orEmpty()
        val rest = rows.filter { it.first != "system" }
        val picked = ArrayList<Pair<String, String>>()
        var used = if (sys.length > budget) 0 else sys.length
        for (r in rest.asReversed()) {
            if (used + r.second.length > budget) break
            picked.add(0, r)
            used += r.second.length
        }

        if (picked.isEmpty()) picked.add(rest.lastOrNull() ?: ("user" to "你好"))

        val sysOut =
            if (sys.length <= budget) sys
            else sys.take(budget / 2) + "\n…\n" + sys.takeLast(budget / 2)
        val out = ArrayList<Pair<String, String>>(picked.size + 1)
        if (sysOut.isNotBlank()) out.add("system" to sysOut)
        out.addAll(picked)
        return out
    }

    private fun textOf(v: Any?): String =
        when (v) {
            null,
            JSONObject.NULL -> ""
            is String -> v
            is JSONArray ->
                (0 until v.length())
                    .mapNotNull { i ->
                        val p = v.optJSONObject(i) ?: return@mapNotNull null
                        if (p.optString("type") == "text") p.optString("text") else null
                    }
                    .joinToString(" ")
            else -> v.toString()
        }
}
