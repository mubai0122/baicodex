/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:14
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.native.net

import java.net.HttpURLConnection
import java.net.URL

object Net {
    private val loaded: Boolean by lazy { runCatching { System.loadLibrary("baicodex") }.isSuccess }

    private external fun nativeGet(url: String, timeoutMs: Int): ByteArray?

    private external fun nativeErr(): String

    private external fun nativePing(host: String, port: Int, count: Int, timeoutMs: Int): String

    private external fun nativeCurl(
        method: String,
        url: String,
        headers: String,
        body: String,
        timeoutMs: Int,
        maxBody: Int,
    ): String

    private external fun nativePage(url: String, timeoutMs: Int, maxChars: Int): String

    fun get(url: String, timeoutMs: Int = 6000): ByteArray? {
        if (!loaded) return null
        return runCatching { nativeGet(url, timeoutMs) }.getOrNull()
    }

    fun lastErr(): String =
        if (!loaded) "native not loaded" else runCatching { nativeErr() }.getOrNull().orEmpty()

    fun jvmGet(url: String, timeoutMs: Int = 6000): ByteArray? = runCatching {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = timeoutMs
        c.readTimeout = timeoutMs
        c.instanceFollowRedirects = true
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) BaiAgent")
        c.setRequestProperty("Accept-Encoding", "identity")
        try {
            if (c.responseCode !in 200..299) return@runCatching null
            c.inputStream.use { it.readBytes() }
        } finally {
            c.disconnect()
        }
    }
        .getOrNull()

    fun fetch(url: String, timeoutMs: Int = 6000): ByteArray? =
        get(url, timeoutMs) ?: jvmGet(url, timeoutMs)

    fun ping(host: String, port: Int = 443, count: Int = 3, timeoutMs: Int = 3000): String =
        if (!loaded) "失败：native 没加载"
        else
            runCatching {
                nativePing(host, port, count, timeoutMs)
            }
                .getOrElse { "失败：" + it.message }

    fun curl(
        method: String,
        url: String,
        headers: String = "",
        body: String = "",
        timeoutMs: Int = 15000,
        maxBody: Int = 1024 * 1024,
    ): String =
        if (!loaded) "失败：native 没加载"
        else
            runCatching {
                nativeCurl(method, url, headers, body, timeoutMs, maxBody)
            }
                .getOrElse { "失败：" + it.message }

    fun page(url: String, timeoutMs: Int = 15000, maxChars: Int = 20000): String =
        if (!loaded) "失败：native 没加载"
        else
            runCatching {
                nativePage(url, timeoutMs, maxChars)
            }
                .getOrElse { "失败：" + it.message }
}
