/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-21
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.native.model

import org.json.JSONArray
import org.json.JSONObject

object ModelKernel {

    private val loaded: Boolean by lazy { runCatching { System.loadLibrary("baicodex") }.isSuccess }

    val available: Boolean by lazy {
        loaded && runCatching { nativeVersion().isNotEmpty() }.getOrDefault(false)
    }

    val version: String by lazy {
        if (available) runCatching { nativeVersion() }.getOrDefault("") else ""
    }

    class Session : AutoCloseable {

        private var handle: Long = if (available) nativeOpen() else 0L

        val opened: Boolean
            get() = handle != 0L

        fun op(json: String): JSONObject {
            if (handle == 0L) return JSONObject().put("ok", false).put("err", "会话不可用")
            val raw =
                runCatching { nativeOp(handle, json) }.getOrNull()
                    ?: return JSONObject().put("ok", false).put("err", "内核调用失败")
            return runCatching { JSONObject(raw) }
                .getOrElse {
                    JSONObject().put("ok", false).put("err", "内核返回非法 JSON")
                }
        }

        fun op(op: JSONObject): JSONObject = op(op.toString())

        fun run(ops: List<JSONObject>): JSONObject {
            val arr = JSONArray()
            ops.forEach { arr.put(it) }
            return op(arr.toString())
        }

        fun export(format: String): ByteArray? {
            if (handle == 0L) return null
            val bytes = runCatching { nativeExport(handle, format) }.getOrNull()
            return if (bytes == null || bytes.isEmpty()) null else bytes
        }

        fun notes(): String =
            if (handle == 0L) "" else runCatching { nativeNotes(handle) }.getOrNull() ?: ""

        override fun close() {
            if (handle != 0L) {
                runCatching { nativeClose(handle) }
                handle = 0L
            }
        }
    }

    fun open(): Session = Session()
    // Native render engine registry of the previewer, an empty answer means the shell is
    // unavailable and the caller has to fall back to its own table
    fun engineProbe(id: String): Int =
        if (!loaded) 0 else runCatching { nativeEngineProbe(id) }.getOrDefault(0)

    fun engineList(): String =
        if (!loaded) "" else runCatching { nativeEngineList() }.getOrDefault("")

    private external fun nativeVersion(): String

    private external fun nativeEngineProbe(id: String): Int

    private external fun nativeEngineList(): String

    private external fun nativeOpen(): Long

    private external fun nativeClose(handle: Long)

    private external fun nativeOp(handle: Long, op: String): String?

    private external fun nativeNotes(handle: Long): String?

    private external fun nativeExport(handle: Long, fmt: String): ByteArray?
}