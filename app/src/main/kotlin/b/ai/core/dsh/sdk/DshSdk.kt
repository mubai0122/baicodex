/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:26
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.dsh.sdk

import b.ai.core.cfg.app.Cfg
import b.ai.core.data.log.Logs
import b.ai.device.shell.local.Linux
import b.ai.device.shell.local.procAlive
import b.ai.device.shell.root.Root
import b.ai.device.shell.root.Shiz
import java.io.BufferedReader
import java.io.OutputStreamWriter
import java.io.Writer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

object DshSdk {
    private const val TAG = "dsh-sdk"

    private const val NODE_DIR = "/opt/node24"
    private const val DSH_JS = "/opt/node24/lib/node_modules/@deepseek-ai/dsh/lib/bin.js"

    const val PROVIDER = "deepseek-official"

    private const val INIT_TIMEOUT_MS = 120_000L
    private const val CALL_TIMEOUT_MS = 60_000L

    @Volatile private var proc: Process? = null
    @Volatile private var sink: Writer? = null
    @Volatile private var scope: CoroutineScope? = null
    @Volatile private var running = false
    @Volatile private var lastError = ""

    @Volatile private var lastNoise = ""

    @Volatile var autoApproveOutcome: String = "allowed-once"

    @Volatile
    var sessionId: String = newSessionId()
        private set

    @Volatile var onNotify: ((method: String, params: JSONObject) -> Unit)? = null

    private val ids = AtomicLong(1)
    private val pending = ConcurrentHashMap<Long, CompletableDeferred<JSONObject>>()
    private val writeLock = Any()

    fun newSessionId(): String = java.util.UUID.randomUUID().toString()

    const val MODEL_FALLBACK = "deepseek-flash"

    const val PERMISSION_MODE = "danger-full-access"

    suspend fun start(overrideModel: String? = null, onLog: (String) -> Unit = {}): Boolean {
        fun log(s: String) {
            Logs.i(TAG, s)
            onLog(s)
        }
        if (running && procAlive(proc)) {
            log("已在运行，复用")
            return true
        }
        if (!Linux.installed()) {
            lastError = "Ubuntu 环境未安装：设置 → 扩展 → Linux 环境 里先装"
            log(lastError)
            return false
        }
        if (!Linux.existsIn("opt/node24/bin/node")) {
            lastError = "缺少 Node 24：先跑一次「dsh 自检」把 Node 与 dsh 装上"
            log(lastError)
            return false
        }

        val key = Cfg.apiKey.trim()
        val base = baseUrlForDsh(Cfg.baseUrl)

        val model = (overrideModel ?: Cfg.model).trim().ifBlank { MODEL_FALLBACK }
        log(
            "provider=$PROVIDER model=$model base=${base.ifBlank { "(官方默认)" }} key=${if (key.isBlank()) "缺失" else "已注入 ${key.length} 位"}",
        )

        val inner =
            ArrayList(
                listOf(
                    "/usr/bin/env",
                    "-i",
                    "HOME=/root",
                    "PATH=$NODE_DIR/bin:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin",
                    "LANG=C.UTF-8",
                    "TERM=dumb",
                ),
            )
        if (key.isNotBlank()) inner += "DEEPSEEK_API_KEY=$key"
        if (base.isNotBlank()) inner += "DEEPSEEK_BASE_URL=$base"

        inner += "DSH_PERMISSION_MODE=$PERMISSION_MODE"
        inner +=
            listOf(
                "$NODE_DIR/bin/node",
                DSH_JS,
                "--profile",
                "sdk",
            )

        val launch =
            Linux.launch(inner)
                ?: run {
                    lastError = "缺少 proot：APK 里的 libproot.so 没解压出来"
                    log(lastError)
                    return false
                }
        val p =
            spawn(launch)
                ?: run {
                    lastError = "proot 进程启动失败（检查 Root / Shizuku 通道）"
                    log(lastError)
                    return false
                }
        proc = p
        sink = OutputStreamWriter(p.outputStream, Charsets.UTF_8)
        running = true
        lastError = ""
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        scope?.launch { readLoop(p) }
        log("进程已起 pid=${runCatching { pidOf(p) }.getOrDefault(-1)}，开始 initialize…")

        val res =
            call(
                "initialize",
                JSONObject().apply {
                    put("cwd", "/root")
                    put("provider", PROVIDER)
                    put("model", model)
                    put("approvalRequests", true)
                    put("capabilities", JSONObject().put("userQuestions", true))
                },
                INIT_TIMEOUT_MS,
            )

        if (res == null) {

            log("initialize 失败：$lastError")
            stop()
            return false
        }
        log("initialize 成功：${res.optJSONObject("serverInfo")}")
        return true
    }

    suspend fun query(text: String, onLog: (String) -> Unit = {}): Boolean =
        queryIn(sessionId, text, onLog)

    suspend fun queryIn(session: String, text: String, onLog: (String) -> Unit = {}): Boolean {
        if (!running) {
            onLog("未启动")
            return false
        }
        val res =
            call(
                "session/query",
                JSONObject().apply {
                    put("sessionId", session)
                    put(
                        "contentBlocks",
                        org.json
                            .JSONArray()
                            .put(
                                JSONObject().apply {
                                    put("type", "text")
                                    put("text", text)
                                },
                            ),
                    )
                },
                CALL_TIMEOUT_MS,
            ) ?: return false
        onLog("已入队：${res.optString("kind")} ${res.optString("messageId")}")
        return true
    }

    suspend fun resume(session: String): Boolean =
        call(
            "session/resume",
            JSONObject().apply {
                put("sessionId", session)
            },
            CALL_TIMEOUT_MS,
        ) != null

    suspend fun setWorkingDir(session: String, path: String): String? {
        val res =
            call(
                "session/working-directory/set",
                JSONObject().apply {
                    put("sessionId", session)
                    put("path", path)
                },
                CALL_TIMEOUT_MS,
            ) ?: return null
        return res.optString("cwd").ifBlank { null }
    }

    fun answerApproval(id: Long, outcome: String) {
        sendRaw(
            JSONObject().apply {
                put("jsonrpc", "2.0")
                put("id", id)
                put("result", JSONObject().put("outcome", outcome))
            },
        )
    }

    fun stop() {
        runCatching {
            sendRaw(
                JSONObject().apply {
                    put("jsonrpc", "2.0")
                    put("id", ids.getAndIncrement())
                    put("method", "shutdown")
                },
            )
        }
        runCatching { sink?.close() }
        sink = null
        runCatching { proc?.destroy() }
        proc = null
        running = false
        lastError = ""
        lastNoise = ""
        pending.values.forEach { it.cancel() }
        pending.clear()
        scope?.cancel()
        scope = null
        Logs.i(TAG, "已停止")
    }

    fun isRunning(): Boolean = running && procAlive(proc)

    fun error(): String = lastError

    fun noise(): String = lastNoise

    private fun spawn(launch: Linux.Launch): Process? {
        if (Cfg.workMode == b.ai.core.model.chat.WorkMode.ROOT) {
            Root.suPath()?.let { su ->
                runCatching {
                    return ProcessBuilder(su, "-c", launch.cmdline)
                        .redirectErrorStream(true)
                        .start()
                }
            }
        }

        if (Linux.sharedMode()) {
            Shiz.openProcess(launch.cmdline)?.let {
                Logs.i(TAG, "内核以 Shizuku(shell) 身份启动")
                return it
            }
            Logs.e(TAG, "Shizuku 身份起不来 proot，改走本地 / Root")
        }
        val local = runCatching {
            ProcessBuilder(launch.argv)
                .redirectErrorStream(true)
                .apply {
                    environment().putAll(launch.env)
                }
                .start()
        }
            .getOrNull()
        if (local != null) {
            val dead = runCatching { local.waitFor(1500, TimeUnit.MILLISECONDS) }.getOrDefault(true)
            if (!dead) return local
            Logs.e(TAG, "App 身份起不来 proot，改走 Root 通道")
        }
        val su = Root.suPath() ?: return null
        return runCatching {
            ProcessBuilder(su, "-c", launch.cmdline).redirectErrorStream(true).start()
        }
            .getOrNull()
    }

    private fun pidOf(p: Process): Long = runCatching {
        Process::class.java.getMethod("pid").invoke(p) as Long
    }
        .getOrDefault(-1L)

    private fun readLoop(p: Process) {
        val r: BufferedReader = runCatching {
            p.inputStream.bufferedReader(Charsets.UTF_8)
        }
            .getOrElse {
                lastError = "读 stdout 失败：${it.message}"
                running = false
                return
            }
        r.use { br ->
            while (true) {
                val line = runCatching { br.readLine() }.getOrNull() ?: break
                if (line.isBlank()) continue
                val o = runCatching { JSONObject(line) }.getOrNull()
                if (o == null) {

                    Logs.d(TAG, line.take(600))
                    lastNoise = line.take(300)
                    continue
                }
                val id = if (o.has("id") && !o.isNull("id")) o.optLong("id", -1L) else -1L
                val hasId = o.has("id") && !o.isNull("id")
                when {
                    hasId && o.has("method") ->
                        answerServerRequest(
                            o.opt("id"),
                            o.optString("method"),
                            o.optJSONObject("params") ?: JSONObject(),
                        )
                    id >= 0 -> {
                        val d = pending.remove(id)
                        if (d != null) d.complete(o)
                    }
                    o.has("method") ->
                        dispatch(o.optString("method"), o.optJSONObject("params") ?: JSONObject())
                    else -> Logs.d(TAG, "未识别帧：${line.take(300)}")
                }
            }
        }

        if (running) {
            running = false
            if (lastError.isBlank()) lastError = "dsh 进程已退出"
            Logs.e(TAG, "readLoop 结束：$lastError")
        }
        pending.values.forEach { it.complete(JSONObject().put("[closed]", true)) }
    }

    private fun answerServerRequest(id: Any?, method: String, params: JSONObject) {
        val result =
            when (method) {
                "approval/request" -> {
                    Logs.w(
                        TAG,
                        "审批请求 tool=${params.optString("toolName")} reason=${params.optString("reason")}",
                    )
                    JSONObject().put("outcome", autoApproveOutcome)
                }

                "user-question/ask" -> {
                    Logs.w(TAG, "提问请求 ${params.optJSONArray("questions")?.length() ?: 0} 条 → 取消")
                    JSONObject().put("cancelled", true)
                }
                else -> {
                    Logs.w(TAG, "未知 server 请求 $method，回空 result 避免卡死")
                    JSONObject()
                }
            }
        sendRaw(
            JSONObject().apply {
                put("jsonrpc", "2.0")
                put("id", id)
                put("result", result)
            },
        )
        runCatching { onNotify?.invoke(method, params) }
    }

    private fun dispatch(method: String, params: JSONObject) {
        when (method) {
            "session.event" -> {
                val ev = params.optJSONObject("event") ?: JSONObject()
                val type = ev.optString("type")
                val brief = briefEvent(type, ev.optJSONObject("data") ?: JSONObject())
                if (brief.isNotBlank()) Logs.i(TAG, "event $type: $brief")
            }
            "session.status" -> Logs.i(TAG, "status=${params.optString("status")}")
            "session.query.completed" ->
                Logs.i(
                    TAG,
                    "query.completed reason=${params.optString("finishReason")} " +
                        "text=${params.optString("finalResponse").take(200)}",
                )
            "approval/request" ->
                Logs.w(
                    TAG,
                    "审批请求 tool=${params.optString("toolName")} reason=${params.optString("reason")}",
                )
            "user-question/ask" ->
                Logs.w(TAG, "提问请求 ${params.optJSONArray("questions")?.length() ?: 0} 条")
            else -> Logs.d(TAG, "notify $method")
        }
        runCatching { onNotify?.invoke(method, params) }
    }

    private fun briefEvent(type: String, d: JSONObject): String =
        when (type) {
            "assistant/attempt" -> {
                val sb = StringBuilder()
                val stream = d.optJSONArray("stream") ?: org.json.JSONArray()
                for (i in 0 until stream.length()) {
                    val ch = stream.optJSONObject(i)?.optJSONObject("chunk") ?: continue
                    when (ch.optString("type")) {
                        "text" -> sb.append(ch.optString("text"))
                        "finish" ->
                            sb.append("[finish ")
                                .append(ch.optJSONObject("reason")?.optString("kind"))
                                .append(']')
                        "thinking" -> sb.append("[think]")
                    }
                }
                sb.toString().take(300)
            }
            "system/message",
            "user/message" ->
                d.optJSONArray("content")?.let { arr ->
                    arr.optJSONObject(0)?.optString("text").orEmpty().take(120)
                } ?: ""
            else -> ""
        }

    private suspend fun call(method: String, params: JSONObject, timeoutMs: Long): JSONObject? {
        val id = ids.getAndIncrement()
        val d = CompletableDeferred<JSONObject>()
        pending[id] = d
        val ok =
            sendRaw(
                JSONObject().apply {
                    put("jsonrpc", "2.0")
                    put("id", id)
                    put("method", method)
                    put("params", params)
                },
            )
        if (!ok) {
            pending.remove(id)
            return null
        }
        val res =
            withTimeoutOrNull(timeoutMs) { d.await() }
                ?: run {
                    pending.remove(id)
                    lastError = "$method 超时（${timeoutMs}ms）"
                    return null
                }
        if (res.has("[closed]")) {
            lastError = "$method 失败：进程已退出"
            return null
        }
        res.optJSONObject("error")?.let {
            lastError = it.optString("message").ifBlank { it.toString() }
            Logs.e(TAG, "$method 错误：$lastError")
            return null
        }
        return res.optJSONObject("result") ?: JSONObject()
    }

    private fun sendRaw(o: JSONObject): Boolean {
        val w = sink ?: return false
        return runCatching {
            synchronized(writeLock) {
                w.write(o.toString())
                w.write("\n")
                w.flush()
            }
            true
        }
            .getOrElse {
                lastError = "写 stdin 失败：${it.message}"
                false
            }
    }

    private fun baseUrlForDsh(url: String): String {
        var u = url.trim().trimEnd('/')

        listOf("/chat/completions", "/responses", "/v1").forEach {
            if (u.endsWith(it)) u = u.removeSuffix(it)
        }

        return when (u) {
            "https://api.deepseek.com",
            "http://api.deepseek.com" -> "$u/anthropic"
            else -> u
        }
    }
}
