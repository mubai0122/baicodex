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

/**
 * Kotlin facade over the baimodel Rust mesh kernel.
 *
 * The mesh lives on the native side; this object never copies geometry. A caller
 * opens one [Session], sends an op list, asks for STL / OBJ bytes, closes it.
 * Every failure path returns a reason string instead of throwing, because the
 * caller is a tool invocation that has to report the problem to the model.
 */
object ModelKernel {

    /** Load the shared library carrying the Rust kernel; failure leaves every call inert. */
    private val loaded: Boolean by lazy { runCatching { System.loadLibrary("baicodex") }.isSuccess }

    /** Set once the library answered a version query, so later calls skip the probe. */
    val available: Boolean by lazy { loaded && runCatching { nativeVersion().isNotEmpty() }.getOrDefault(false) }

    /** Kernel revision, empty when the Rust layer is not linked for this ABI. */
    val version: String by lazy { if (available) runCatching { nativeVersion() }.getOrDefault("") else "" }

    /** A live modelling session; must be closed or the mesh buffers leak. */
    class Session : AutoCloseable {

        private var handle: Long = if (available) nativeOpen() else 0L

        val opened: Boolean get() = handle != 0L

        /** Run one op object or a whole op array; returns the kernel's JSON reply. */
        fun op(json: String): JSONObject {
            if (handle == 0L) return JSONObject().put("ok", false).put("err", "会话不可用")
            val raw = runCatching { nativeOp(handle, json) }.getOrNull()
                ?: return JSONObject().put("ok", false).put("err", "内核调用失败")
            return runCatching { JSONObject(raw) }.getOrElse {
                JSONObject().put("ok", false).put("err", "内核返回非法 JSON")
            }
        }

        /** Same as the string overload, taking an already built object. */
        fun op(op: JSONObject): JSONObject = op(op.toString())

        /** Run a list of op objects as one batch, stopping at the first hard error. */
        fun run(ops: List<JSONObject>): JSONObject {
            val arr = JSONArray()
            ops.forEach { arr.put(it) }
            return op(arr.toString())
        }

        /** Export the mesh as stl (binary) or obj (text); null when nothing to write. */
        fun export(format: String): ByteArray? {
            if (handle == 0L) return null
            val bytes = runCatching { nativeExport(handle, format) }.getOrNull()
            return if (bytes == null || bytes.isEmpty()) null else bytes
        }

        /** Accumulated kernel notes, already joined for display. */
        fun notes(): String =
            if (handle == 0L) "" else runCatching { nativeNotes(handle) }.getOrNull() ?: ""

        override fun close() {
            if (handle != 0L) {
                runCatching { nativeClose(handle) }
                handle = 0L
            }
        }
    }

    /** Open a session; a non-arm64 build returns a closed one. */
    fun open(): Session = Session()

    private external fun nativeVersion(): String
    private external fun nativeOpen(): Long
    private external fun nativeClose(handle: Long)
    private external fun nativeOp(handle: Long, op: String): String?
    private external fun nativeNotes(handle: Long): String?
    private external fun nativeExport(handle: Long, fmt: String): ByteArray?
}