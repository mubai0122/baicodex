/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:17
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.mcp

import android.content.Context
import b.ai.core.cfg.io.Prefs
import b.ai.core.misc.state.MainState
import b.ai.native.security.Vault
import b.ai.net.api.llm.text
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

data class McpServer(
    val id: String,
    val name: String,
    val url: String,
    val token: String = "",
    val kind: String = KIND_MCP,
    val on: Boolean = true,
) {
    companion object {
        const val KIND_MCP = "mcp"
        const val KIND_REST = "rest"
    }
}

data class McpTool(
    val serverId: String,
    val server: String,
    val name: String,
    val desc: String,
    val schema: String,
) {
    private val prefix: String
        get() = server.replace(Regex("[^A-Za-z0-9_]"), "_").trim('_').ifBlank { serverId }

    private val safeName: String
        get() = name.replace(Regex("[^A-Za-z0-9_-]"), "_")

    val full: String
        get() = "mcp_" + prefix + "_" + safeName
}

object Mcp {
    private const val KEY = "mcp_servers"
    private const val TKEY = "mcp_tools"

    private val cache = MainState<List<McpServer>>(emptyList())
    private val toolsCache = MainState<List<McpTool>>(emptyList())
    private var sp: Prefs? = null
    private val sessions = HashMap<String, String>()
    private var seq = 1
    @Volatile var lastError: String = ""

    val list: List<McpServer>
        get() = cache.value

    val tools: List<McpTool>
        get() {
            val onIds = cache.value.filter { it.on }.map { it.id }.toSet()
            return toolsCache.value.filter { it.serverId in onIds }
        }

    fun init(c: Context) {
        if (sp != null) return
        val p = Prefs.get(c)
        sp = p
        cache.value = runCatching { parse(p.getString(KEY, null)) }.getOrDefault(emptyList())
        toolsCache.value =
            runCatching { parseTools(p.getString(TKEY, null)) }.getOrDefault(emptyList())
        runCatching {
            var dirty = false
            cache.value.forEach { s ->
                if (s.token.isNotBlank() && Vault.get("mcp_token_${s.id}").isBlank()) {
                    Vault.put("mcp_token_${s.id}", s.token)
                    dirty = true
                }
            }
            if (dirty) save()
        }
    }

    fun add(name: String, url: String, token: String, kind: String): McpServer {
        val s =
            McpServer(
                UUID.randomUUID().toString().take(8),
                name.trim(),
                url.trim(),
                token.trim(),
                kind,
                true,
            )
        upsert(s)
        return s
    }

    fun upsert(s: McpServer) {
        Vault.put("mcp_token_${s.id}", s.token)
        val exists = cache.value.any { it.id == s.id }
        cache.value =
            if (exists) cache.value.map { if (it.id == s.id) s else it } else cache.value + s
        save()
    }

    fun remove(id: String) {
        Vault.put("mcp_token_$id", "")
        cache.value = cache.value.filterNot { it.id == id }
        toolsCache.value = toolsCache.value.filterNot { it.serverId == id }
        sessions.remove(id)
        save()
        saveTools()
    }

    fun toggle(id: String, on: Boolean) {
        cache.value = cache.value.map { if (it.id == id) it.copy(on = on) else it }
        save()
    }

    private fun save() {
        val arr = JSONArray()
        cache.value.forEach { s ->
            arr.put(
                JSONObject()
                    .put("id", s.id)
                    .put("name", s.name)
                    .put("url", s.url)
                    .put("token", "")
                    .put("kind", s.kind)
                    .put("on", s.on),
            )
        }
        sp?.edit()?.putString(KEY, arr.toString())?.apply()
    }

    private fun parse(raw: String?): List<McpServer> {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { i ->
            val o = arr.optJSONObject(i) ?: JSONObject()
            McpServer(
                o.optString("id"),
                o.optString("name"),
                o.optString("url"),
                Vault.get("mcp_token_" + o.optString("id")).ifBlank { o.optString("token") },
                o.optString("kind").ifBlank { McpServer.KIND_MCP },
                o.optBoolean("on", true),
            )
        }
    }

    private fun saveTools() {
        val arr = JSONArray()
        toolsCache.value.forEach { t ->
            arr.put(
                JSONObject()
                    .put("sid", t.serverId)
                    .put("srv", t.server)
                    .put("name", t.name)
                    .put("desc", t.desc)
                    .put("schema", t.schema),
            )
        }
        sp?.edit()?.putString(TKEY, arr.toString())?.apply()
    }

    private fun parseTools(raw: String?): List<McpTool> {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { i ->
            val o = arr.optJSONObject(i) ?: JSONObject()
            McpTool(
                o.optString("sid"),
                o.optString("srv"),
                o.optString("name"),
                o.optString("desc"),
                o.optString("schema").ifBlank { "{\"type\":\"object\",\"properties\":{}}" },
            )
        }
    }

    fun listTools(s: McpServer): List<McpTool> {
        lastError = ""
        return runCatching {
                if (s.kind == McpServer.KIND_REST) restTools(s) else mcpTools(s)
            }
            .onFailure { lastError = it.message.orEmpty() }
            .getOrDefault(emptyList())
    }

    fun callTool(s: McpServer, tool: String, args: JSONObject): String {
        lastError = ""
        return runCatching {
                if (s.kind == McpServer.KIND_REST) restCall(s, tool, args)
                else mcpCall(s, tool, args)
            }
            .onFailure { lastError = it.message.orEmpty() }
            .getOrDefault("")
    }

    fun ping(s: McpServer): Boolean = listTools(s).isNotEmpty()

    fun refresh(s: McpServer): Int {
        val got = listTools(s)
        toolsCache.value = toolsCache.value.filterNot { it.serverId == s.id } + got
        saveTools()
        return got.size
    }

    fun refreshAll(): Int = cache.value.filter { it.on }.sumOf { refresh(it) }

    fun findTool(full: String): McpTool? = toolsCache.value.firstOrNull { it.full == full }

    fun serverOf(t: McpTool): McpServer? = cache.value.firstOrNull { it.id == t.serverId }

    private fun mcpTools(s: McpServer): List<McpTool> {
        ensureSession(s)
        val r = rpc(s, "tools/list", JSONObject())
        val arr = r.optJSONObject("result")?.optJSONArray("tools") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            McpTool(
                s.id,
                s.name,
                o.optString("name"),
                o.optString("description"),
                o.optJSONObject("inputSchema")?.toString()
                    ?: "{\"type\":\"object\",\"properties\":{}}",
            )
        }
    }

    private fun mcpCall(s: McpServer, tool: String, args: JSONObject): String {
        ensureSession(s)
        val p = JSONObject().put("name", tool).put("arguments", args)
        val r = rpc(s, "tools/call", p)
        r.optJSONObject("error")?.let {
            return "调用失败：" + it.optString("message")
        }
        val res = r.optJSONObject("result") ?: return ""
        val content = res.optJSONArray("content")
        if (content != null) {
            val sb = StringBuilder()
            for (i in 0 until content.length()) {
                val c = content.optJSONObject(i) ?: continue
                if (c.optString("type") == "text") sb.append(c.optString("text")).append('\n')
            }
            if (sb.isNotBlank()) return sb.toString().trimEnd()
        }
        return res.toString()
    }

    private fun ensureSession(s: McpServer) {
        if (sessions.containsKey(s.id)) return
        val p =
            JSONObject()
                .put("protocolVersion", "2025-06-18")
                .put("capabilities", JSONObject())
                .put("clientInfo", JSONObject().put("name", "BaiAgent").put("version", "1.1.0"))
        rpc(s, "initialize", p)
        val sid = sessions[s.id]
        val n = JSONObject().put("jsonrpc", "2.0").put("method", "notifications/initialized")
        post(s, n.toString(), sid.orEmpty(), null)
    }

    private fun rpc(s: McpServer, method: String, params: JSONObject): JSONObject {
        val id = seq++
        val body =
            JSONObject()
                .put("jsonrpc", "2.0")
                .put("id", id)
                .put("method", method)
                .put("params", params)
        val text = post(s, body.toString(), sessions[s.id].orEmpty(), id)
        return pickReply(text, id)
    }

    private fun pickReply(text: String, id: Int): JSONObject {
        if (text.isBlank()) throw IllegalStateException("服务没有返回内容")
        val direct = runCatching { JSONObject(text) }.getOrNull()
        if (direct != null) return direct
        text.lineSequence().forEach { line ->
            val t = line.trim()
            if (!t.startsWith("data:")) return@forEach
            val o =
                runCatching { JSONObject(t.removePrefix("data:").trim()) }.getOrNull()
                    ?: return@forEach
            if (o.optInt("id", -1) == id) return o
        }
        throw IllegalStateException("响应里没有 id=$id 的结果")
    }

    private fun post(s: McpServer, body: String, sid: String, expectId: Int?): String {
        val conn =
            (URL(s.url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 120_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json, text/event-stream")
                if (sid.isNotEmpty()) setRequestProperty("Mcp-Session-Id", sid)
                if (s.token.isNotEmpty()) setRequestProperty("Authorization", "Bearer " + s.token)
            }
        conn.outputStream.use { it.write(body.toByteArray()) }
        val newSid =
            conn.headerFields.entries
                .firstOrNull { it.key.equals("Mcp-Session-Id", true) }
                ?.value
                ?.firstOrNull()
                .orEmpty()
        if (newSid.isNotEmpty()) sessions[s.id] = newSid
        val code = conn.responseCode
        if (code !in 200..299) {
            val err = conn.errorStream?.let { readAll(it) }.orEmpty()
            throw IllegalStateException("HTTP $code " + err.take(200))
        }
        if (expectId == null) return ""
        if (conn.contentType.orEmpty().contains("text/event-stream", true)) {
            return readSse(conn.inputStream, expectId)
        }
        return readAll(conn.inputStream)
    }

    private fun readSse(input: java.io.InputStream, id: Int): String {
        val sb = StringBuilder()
        BufferedReader(InputStreamReader(input, "UTF-8")).use { r ->
            while (true) {
                val line = r.readLine() ?: break
                sb.append(line).append('\n')
                val t = line.trim()
                if (!t.startsWith("data:")) continue
                val o =
                    runCatching { JSONObject(t.removePrefix("data:").trim()) }.getOrNull()
                        ?: continue
                if (o.optInt("id", -1) == id) break
            }
        }
        return sb.toString()
    }

    private fun readAll(input: java.io.InputStream): String =
        BufferedReader(InputStreamReader(input, "UTF-8")).use { r -> r.readText() }

    private fun base(s: McpServer) = s.url.trimEnd('/')

    private fun restTools(s: McpServer): List<McpTool> {
        val text = get(s, base(s) + "/tools")
        val arr = JSONObject(text).optJSONArray("tools") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val f = arr.optJSONObject(i)?.optJSONObject("function") ?: return@mapNotNull null
            McpTool(
                s.id,
                s.name,
                f.optString("name"),
                f.optString("description"),
                f.optJSONObject("parameters")?.toString()
                    ?: "{\"type\":\"object\",\"properties\":{}}",
            )
        }
    }

    private fun restCall(s: McpServer, tool: String, args: JSONObject): String {
        if (tool != "run") return "该服务只有 run 能直接调用，" + tool + " 请当作技能清单使用"
        val cmd = args.optString("cmd").ifBlank { args.optString("command") }
        if (cmd.isBlank()) return "缺少 cmd 参数"
        val body = JSONObject().put("cmd", cmd).put("timeout", args.optInt("timeout", 120))
        return postPlain(s, base(s) + "/run", body.toString())
    }

    private fun get(s: McpServer, url: String): String {
        val conn =
            (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 30_000
                if (s.token.isNotEmpty()) setRequestProperty("Authorization", "Bearer " + s.token)
            }
        val code = conn.responseCode
        if (code !in 200..299) throw IllegalStateException("HTTP $code")
        return readAll(conn.inputStream)
    }

    private fun postPlain(s: McpServer, url: String, body: String): String {
        val conn =
            (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 6000
                readTimeout = 120_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                if (s.token.isNotEmpty()) setRequestProperty("Authorization", "Bearer " + s.token)
            }
        conn.outputStream.use { it.write(body.toByteArray()) }
        val code = conn.responseCode
        if (code !in 200..299) throw IllegalStateException("HTTP $code")
        return readAll(conn.inputStream)
    }
}
