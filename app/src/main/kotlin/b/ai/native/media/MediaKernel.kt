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

/**
 * Kotlin facade over the baimedia Rust kernel.
 *
 * The session owns all pixels, frames and audio samples on the native side; this object
 * never caches them. Callers build an op list, send it, then ask for an encode result.
 * Every failure path returns a reason string instead of throwing, because the caller is a
 * tool invocation that has to report the problem to the model.
 */
object MediaKernel {

    /** Load the shared library carrying the Rust kernel; failure leaves every call inert. */
    private val loaded: Boolean by lazy { runCatching { System.loadLibrary("baicodex") }.isSuccess }

    /** Set once the shared library answered a version query, so later calls skip the probe. */
    val available: Boolean by lazy { loaded && runCatching { nativeVersion().isNotEmpty() }.getOrDefault(false) }

    /** Kernel revision, empty when the Rust layer is not linked for this ABI. */
    val version: String by lazy { if (available) runCatching { nativeVersion() }.getOrDefault("") else "" }

    /**
     * A live render session. Everything is released in [close]; without it the native
     * frame buffers outlive the render.
     */
    class Session(val width: Int, val height: Int) : AutoCloseable {

        private var handle: Long = if (available) nativeOpen(width, height) else 0L

        val opened: Boolean get() = handle != 0L

        /** Raw native pointer, for binding this session into a JS engine. Opaque otherwise. */
        val nativeHandle: Long get() = handle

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
        fun op(op: JSONObject): JSONObject = this.op(op.toString())

        /** Run a list of op objects as one batch, stopping at the first hard error. */
        fun run(ops: List<JSONObject>): JSONObject {
            val arr = JSONArray()
            ops.forEach { arr.put(it) }
            return op(arr.toString())
        }

        /** Convenience for a single op built from key/value pairs. */
        fun one(op: String, vararg kv: Pair<String, Any?>): JSONObject {
            val o = JSONObject().put("op", op)
            kv.forEach { (k, v) -> if (v != null) o.put(k, v) }
            return o
        }

        /** Accumulated kernel warnings, already joined for display. */
        fun notes(): String =
            if (handle == 0L) "" else runCatching { nativeNotes(handle) }.getOrNull() ?: ""

        /**
         * Encode to png / gif / wav / raw.
         *
         * Returns null when the kernel refuses; [exportError] then holds the reason.
         * A zero length result is treated as a failure so callers never write empty files.
         */
        fun export(format: String, delayCs: Int = 4): ByteArray? {
            if (handle == 0L) return null
            val bytes = runCatching { nativeExport(handle, format, delayCs) }.getOrNull()
            return if (bytes == null || bytes.isEmpty()) null else bytes
        }

        /** Why the last [export] failed, empty when it succeeded. */
        fun exportError(format: String): String =
            if (handle == 0L) "会话不可用" else runCatching { nativeExportError(handle, format) }.getOrNull() ?: ""

        /** Whether a font is loaded, via an info op. */
        fun hasFont(): Boolean = op(one("info")).optBoolean("font", false)

        /** Captured frame count, via an info op. */
        fun frameCount(): Int = op(one("info")).optInt("frames", 0)

        override fun close() {
            if (handle != 0L) {
                runCatching { nativeClose(handle) }
                handle = 0L
            }
        }
    }

    /** Open a session; width or height of 0 falls back to the kernel portrait default. */
    fun open(width: Int = 0, height: Int = 0): Session = Session(width, height)

    private external fun nativeVersion(): String
    private external fun nativeOpen(w: Int, h: Int): Long
    private external fun nativeClose(handle: Long)
    private external fun nativeOp(handle: Long, op: String): String?
    private external fun nativeNotes(handle: Long): String?
    private external fun nativeExport(handle: Long, format: String, delayCs: Int): ByteArray?
    private external fun nativeExportError(handle: Long, format: String): String?
}