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

package b.ai.native.security

import b.ai.App
import b.ai.core.data.io.store.Layout
import java.io.File

object BxKernel {
    object Code {
        const val OK = 0
        const val IO = 1
        const val NOT_FOUND = 2
        const val CORRUPT = 3
        const val WRONG_KEY = 4
        const val LOCKED = 5
        const val BAD_KEY = 6
        const val VERSION = 7
        const val ROOT = 8
        const val FAULT = 9
        const val INVALID = 10
        const val UNAVAILABLE = 11
    }

    private val loaded: Boolean by lazy { runCatching { System.loadLibrary("baicodex") }.isSuccess }

    val available: Boolean by lazy {
        if (!loaded) false else runCatching { nativeAvailable() }.getOrDefault(false)
    }

    @Volatile private var handle: Long = 0L

    val isOpen: Boolean
        get() = handle != 0L

    fun root(): File = Layout.dir(App.self, Layout.KERNEL)

    @Synchronized
    fun open(): Int {
        if (!available) return Code.UNAVAILABLE
        if (handle != 0L) return Code.OK
        val h = runCatching { nativeOpenDefault(root().absolutePath) }.getOrDefault(0L)
        if (h == 0L) return lastCode().let { if (it == Code.OK) Code.IO else it }
        handle = h
        return Code.OK
    }

    fun get(bucket: String, name: String): String? {
        val h = openOrThrow()
        val v = nativeGet(h, bucket, name)
        if (v == null) {
            val code = lastCode()
            if (code != Code.OK && code != Code.NOT_FOUND) throw KernelException(code, lastError())
            return null
        }
        return v
    }

    fun put(bucket: String, name: String, value: String) {
        val h = openOrThrow()
        val code = nativePut(h, bucket, name, value)
        if (code != Code.OK) throw KernelException(code, lastError())
    }

    fun remove(bucket: String, name: String) {
        val h = openOrThrow()
        val code = nativeDel(h, bucket, name)
        if (code != Code.OK) throw KernelException(code, lastError())
    }

    fun snapshot(bucket: String): String {
        val h = openOrThrow()
        return nativeSnapshot(h, bucket) ?: throw KernelException(lastCode(), lastError())
    }

    fun buckets(): String {
        val h = openOrThrow()
        return nativeBuckets(h) ?: throw KernelException(lastCode(), lastError())
    }

    fun prefsGet(page: String, key: String): String? {
        val h = openOrThrow()
        return nativePrefsGet(h, page, key)
    }

    fun prefsSet(page: String, key: String, json: String) {
        val h = openOrThrow()
        val code = nativePrefsSet(h, page, key, json)
        if (code != Code.OK) throw KernelException(code, lastError())
    }

    fun prefsPage(page: String): String {
        val h = openOrThrow()
        return nativePrefsPage(h, page) ?: throw KernelException(lastCode(), lastError())
    }

    fun selfcheck(): String =
        if (!available) ""
        else
            runCatching {
                    nativeSelfcheck(root().absolutePath).orEmpty()
                }
                .getOrDefault("")

    fun version(): String =
        if (!loaded) "" else runCatching { nativeVersion().orEmpty() }.getOrDefault("")

    fun lastError(): String =
        if (!loaded) "libbaicodex 没加载起来"
        else runCatching { nativeLastError().orEmpty() }.getOrDefault("")

    fun lastCode(): Int =
        if (!loaded) Code.UNAVAILABLE
        else runCatching { nativeLastCode() }.getOrDefault(Code.UNAVAILABLE)

    @Synchronized
    fun close() {
        val h = handle
        handle = 0L
        if (h != 0L) runCatching { nativeClose(h) }
    }

    private fun openOrThrow(): Long {
        if (handle != 0L) return handle
        val code = open()
        if (code != Code.OK) throw KernelException(code, lastError())
        return handle
    }

    class KernelException(val code: Int, message: String) : Exception(message)

    private external fun nativeAvailable(): Boolean

    private external fun nativeOpenDefault(root: String): Long

    private external fun nativeClose(h: Long)

    private external fun nativeGet(h: Long, bucket: String, name: String): String?

    private external fun nativePut(h: Long, bucket: String, name: String, value: String): Int

    private external fun nativeDel(h: Long, bucket: String, name: String): Int

    private external fun nativeSnapshot(h: Long, bucket: String): String?

    private external fun nativeBuckets(h: Long): String?

    private external fun nativePrefsGet(h: Long, page: String, key: String): String?

    private external fun nativePrefsSet(h: Long, page: String, key: String, json: String): Int

    private external fun nativePrefsPage(h: Long, page: String): String?

    private external fun nativeSelfcheck(root: String): String?

    private external fun nativeVersion(): String?

    private external fun nativeLastError(): String?

    private external fun nativeLastCode(): Int
}
