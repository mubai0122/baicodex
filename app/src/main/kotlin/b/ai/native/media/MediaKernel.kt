/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.native.media

import org.json.JSONArray
import org.json.JSONObject

object MediaKernel {

    private val loaded: Boolean by lazy { runCatching { System.loadLibrary("baicodex") }.isSuccess }

    val available: Boolean by lazy {
        loaded && runCatching { nativeVersion().isNotEmpty() }.getOrDefault(false)
    }

    val version: String by lazy {
        if (available) runCatching { nativeVersion() }.getOrDefault("") else ""
    }

    class Session(val width: Int, val height: Int) : AutoCloseable {

        private var handle: Long = if (available) nativeOpen(width, height) else 0L

        val opened: Boolean
            get() = handle != 0L

        val nativeHandle: Long
            get() = handle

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

        fun op(op: JSONObject): JSONObject = this.op(op.toString())

        fun run(ops: List<JSONObject>): JSONObject {
            val arr = JSONArray()
            ops.forEach { arr.put(it) }
            return op(arr.toString())
        }

        fun one(op: String, vararg kv: Pair<String, Any?>): JSONObject {
            val o = JSONObject().put("op", op)
            kv.forEach { (k, v) -> if (v != null) o.put(k, v) }
            return o
        }

        fun notes(): String =
            if (handle == 0L) "" else runCatching { nativeNotes(handle) }.getOrNull() ?: ""

        fun export(format: String, delayCs: Int = 4): ByteArray? {
            if (handle == 0L) return null
            val bytes = runCatching { nativeExport(handle, format, delayCs) }.getOrNull()
            return if (bytes == null || bytes.isEmpty()) null else bytes
        }

        fun exportError(format: String): String =
            if (handle == 0L) "会话不可用"
            else runCatching { nativeExportError(handle, format) }.getOrNull() ?: ""

        fun hasFont(): Boolean = op(one("info")).optBoolean("font", false)

        fun frameCount(): Int = op(one("info")).optInt("frames", 0)

        override fun close() {
            if (handle != 0L) {
                runCatching { nativeClose(handle) }
                handle = 0L
            }
        }
    }

    fun open(width: Int = 0, height: Int = 0): Session = Session(width, height)

    private external fun nativeVersion(): String

    private external fun nativeOpen(w: Int, h: Int): Long

    private external fun nativeClose(handle: Long)

    private external fun nativeOp(handle: Long, op: String): String?

    private external fun nativeNotes(handle: Long): String?

    private external fun nativeExport(handle: Long, format: String, delayCs: Int): ByteArray?

    private external fun nativeExportError(handle: Long, format: String): String?
}
