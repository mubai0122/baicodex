/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:15
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.native.script
import b.ai.core.data.io.Layout
import b.ai.core.cfg.io.Paths
import b.ai.net.api.llm.text

import android.util.Log
import b.ai.App
import b.ai.agent.tool.Tools
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object Js {
    private const val TAG = "Js"

    @Volatile
    private var loaded = false

    init {
        loaded = runCatching { System.loadLibrary("baicodex") }.isSuccess
    }

    val ready: Boolean get() = loaded

        data class Def(val name: String, val description: String, val parameters: String)

    @Volatile
    private var defs: List<Def> = emptyList()
    private val io = Any()
    private var handle = 0L
    private var bridge: Bridge? = null

    val tools: List<Def> get() = defs

    fun has(name: String): Boolean = defs.any { it.name == name }

        fun run(code: String, timeoutMs: Int = 15_000): Pair<Boolean, String> = guard { h ->
        val r = nativeEval(h, code, "bai.js", timeoutMs)
        unpack(r)
    }

        fun call(name: String, args: JSONObject, timeoutMs: Int = 60_000): Pair<Boolean, String> = guard { h ->
        val r = nativeCallTool(h, name, args.toString(), timeoutMs)
        unpack(r)
    }

    /**
     * Run [code] with a media session bound as the `media` global.
     *
     * The session is borrowed for the duration of the call and unbound afterwards, even
     * when the script throws, so a later script cannot draw into a closed session.
     */
    fun runWithMedia(code: String, session: Long, timeoutMs: Int = 60_000): Pair<Boolean, String> =
        guard { h ->
            nativeBindMedia(h, session)
            try {
                unpack(nativeEval(h, code, "media.js", timeoutMs))
            } finally {
                nativeBindMedia(h, 0L)
            }
        }

    /** Handle of the long lived engine, for callers that need to bind their own session. */
    fun handle(): Long = if (!loaded) 0L else synchronized(io) { ensure() ?: 0L }

        private fun dirs(): List<File> =
        listOf(Layout.dir(App.self, Layout.USER + "/js"), File(Paths.ensure(), "js"))

        fun loadScripts() {
        if (!loaded) return
        var ok = 0
        var bad = 0
        for (d in dirs()) {
            val files = d.listFiles { f -> f.isFile && f.name.endsWith(".js") }?.sortedBy { it.name } ?: continue
            for (f in files) {
                val code = runCatching { f.readText() }.getOrElse {
                    bad++
                    continue
                }
                val r = run(code, 15_000)
                if (r.first) {
                    ok++
                } else {
                    bad++
                    Log.w(TAG, "${f.name} 加载失败：${r.second}")
                }
            }
        }
        Log.i(TAG, "JS 脚本加载：成功 $ok / 失败 $bad，注册工具 ${defs.size} 个")
    }

    private fun guard(block: (Long) -> Pair<Boolean, String>): Pair<Boolean, String> {
        if (!loaded) return false to "JS 引擎未加载（libbaicodex.so 没起来）"
        synchronized(io) {
            val h = ensure() ?: return false to "JS 运行时建不起来（内存不够？）"
            val out = block(h)
            if (out.first) refresh()
            return out
        }
    }

    private fun ensure(): Long? {
        if (handle != 0L) return handle
        val h = nativeOpen(32, 1024)
        if (h == 0L) return null
        val b = Bridge()
        nativeSetBridge(h, b)
        bridge = b
        handle = h
        return h
    }

    private fun refresh() {
        val raw = runCatching { nativeTools(handle) }.getOrElse { return }
        defs = runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Def(
                    o.optString("name"),
                    o.optString("description"),
                    o.optString("parameters", "{\"type\":\"object\",\"properties\":{}}")
                )
            }
        }.getOrElse { emptyList() }
    }

    private fun unpack(r: String): Pair<Boolean, String> =
        if (r.startsWith("OK\n")) true to r.substring(3) else false to r.removePrefix("ERR\n")

        class Bridge {
        fun call(name: String, argsJson: String): String {
            if (name == Tools.JS) return "ERR\n脚本里不能再调 js 工具本身"
            val args = runCatching { JSONObject(argsJson.ifBlank { "{}" }) }.getOrElse { JSONObject() }
            val out = runCatching { Tools.execute(name, args) }.getOrElse {
                return "ERR\n工具 $name 执行抛异常：${it.message}"
            }
            return (if (out.ok) "OK\n" else "ERR\n") + out.text
        }
    }

    private external fun nativeOpen(memMb: Int, stackKb: Int): Long
    private external fun nativeSetBridge(h: Long, bridge: Bridge)
    private external fun nativeEval(h: Long, code: String, name: String, timeoutMs: Int): String
    private external fun nativeTools(h: Long): String
    private external fun nativeCallTool(h: Long, name: String, args: String, timeoutMs: Int): String
    private external fun nativeBindMedia(h: Long, session: Long)
}