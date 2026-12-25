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

package b.ai.net.api.update

import android.util.Log
import b.ai.core.cfg.app.Bai
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.json.JSONObject

object UpdateMirror {

    private const val TAG = "bai.upmirror"

    const val FAST_TTFB_MS = 200L

    @Volatile var fastTtfbMs: Long = FAST_TTFB_MS

    @Volatile
    var lastError: String = ""
        private set

    private const val PROBE_BYTES = 128 * 1024

    private const val PROBE_TIMEOUT_MS = 6_000

    private const val DL_CONNECT_TIMEOUT_MS = 15_000
    private const val DL_READ_TIMEOUT_MS = 30_000

    private const val UA = "BaiAgent-Update"

    data class Node(val id: String, val name: String, val url: String)

    data class Meta(val name: String, val size: Long, val sha256: String)

    data class Manifest(val meta: Meta, val nodes: List<Node>)

    data class Probe(
        val node: Node,
        val ok: Boolean,
        val ttfbMs: Long = -1,
        val speedBps: Long = 0,
        val err: String = "",
    ) {
        fun speedText(): String =
            when {
                !ok -> "不可用"
                speedBps <= 0 -> "0 KB/s"
                speedBps < 1024 * 1024 -> "${speedBps / 1024} KB/s"
                else -> String.format("%.1f MB/s", speedBps / 1024.0 / 1024.0)
            }

        fun fast(): Boolean = ok && ttfbMs in 0..fastTtfbMs
    }

    fun endpoint(): String = Bai.api("/api/update/nodes.php")

    fun fetchManifest(timeoutMs: Int = 6_000, abi: String? = null): Manifest? {
        var conn: HttpURLConnection? = null
        return try {
            conn =
                (URL(endpoint()).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = timeoutMs
                    readTimeout = timeoutMs
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", UA)
                    setRequestProperty("Accept-Encoding", "identity")
                    setRequestProperty("Accept", "application/json")
                }
            val code = conn.responseCode
            val raw =
                (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    .orEmpty()
            if (code !in 200..299) {
                lastError = "HTTP $code：${raw.take(120)}"
                null
            } else {
                val m = runCatching {
                    parseManifest(raw, abi)
                }
                    .getOrElse { e ->
                        lastError =
                            "解析异常：${e.message ?: e.javaClass.simpleName}；原文 ${raw.take(120)}"
                        null
                    }
                if (m == null && lastError.isBlank()) lastError = "返回不是可用清单：${raw.take(120)}"
                if (m != null) lastError = ""
                m
            }
        } catch (e: Exception) {
            lastError = "${e.javaClass.simpleName}: ${e.message ?: ""}".trim()
            null
        } finally {
            runCatching { conn?.disconnect() }
        }
    }

    internal fun parseManifest(raw: String, abi: String? = null): Manifest? {
        val o = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val root = o.optJSONObject("data") ?: o
        val abiBlock = abi?.let { root.optJSONObject("abis")?.optJSONObject(it) }
        val f = abiBlock?.optJSONObject("file") ?: root.optJSONObject("file")
        val meta =
            Meta(
                name = f?.optString("name").orEmpty().ifBlank { "update.apk" },
                size = f?.optLong("size", 0L) ?: 0L,
                sha256 = f?.optString("sha256").orEmpty().lowercase(),
            )
        val thMs = root.optJSONObject("threshold")?.optLong("ttfbMs", FAST_TTFB_MS) ?: FAST_TTFB_MS
        if (thMs > 0) fastTtfbMs = thMs
        val arr = abiBlock?.optJSONArray("nodes") ?: root.optJSONArray("nodes") ?: return null
        val nodes = ArrayList<Node>(arr.length())
        for (i in 0 until arr.length()) {
            val n = arr.optJSONObject(i) ?: continue
            val url = n.optString("url").trim()
            if (url.isBlank()) continue
            nodes +=
                Node(
                    id = n.optString("id").ifBlank { "n$i" },
                    name = n.optString("name").ifBlank { "节点 $i" },
                    url = url,
                )
        }
        return if (nodes.isEmpty()) null else Manifest(meta, nodes)
    }

    fun probeAll(
        nodes: List<Node>,
        timeoutMs: Int = PROBE_TIMEOUT_MS,
        onEach: (Probe, done: Int, total: Int) -> Unit = { _, _, _ -> },
    ): List<Probe> {
        if (nodes.isEmpty()) return emptyList()
        val pool = Executors.newFixedThreadPool(nodes.size.coerceAtMost(8))
        val latch = CountDownLatch(nodes.size)
        val results = arrayOfNulls<Probe>(nodes.size)
        val done = java.util.concurrent.atomic.AtomicInteger(0)
        nodes.forEachIndexed { i, node ->
            pool.execute {
                val p = probe(node, timeoutMs)
                results[i] = p
                runCatching { onEach(p, done.incrementAndGet(), nodes.size) }
                latch.countDown()
            }
        }
        latch.await(timeoutMs + 4_000L, TimeUnit.MILLISECONDS)
        pool.shutdownNow()
        return results.mapIndexed { i, p -> p ?: Probe(nodes[i], false, err = "超时") }
    }

    fun probe(node: Node, timeoutMs: Int = PROBE_TIMEOUT_MS): Probe {
        var conn: HttpURLConnection? = null
        return try {
            val t0 = System.nanoTime()
            conn =
                (URL(node.url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = timeoutMs
                    readTimeout = timeoutMs
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", UA)
                    setRequestProperty("Range", "bytes=0-${PROBE_BYTES - 1}")
                }
            val code = conn.responseCode
            if (code !in 200..299) return Probe(node, false, err = "HTTP $code")
            val buf = ByteArray(16 * 1024)
            var total = 0L
            var ttfb = -1L
            conn.inputStream.use { ins ->
                while (total < PROBE_BYTES) {
                    val n = ins.read(buf)
                    if (n <= 0) break
                    if (ttfb < 0) ttfb = (System.nanoTime() - t0) / 1_000_000
                    total += n
                }
            }
            val costMs = ((System.nanoTime() - t0) / 1_000_000).coerceAtLeast(1)
            val bodyMs = (costMs - ttfb.coerceAtLeast(0)).coerceAtLeast(1)
            val speed = if (ttfb < 0) 0L else total * 1000 / bodyMs
            Probe(node, ok = ttfb >= 0, ttfbMs = ttfb.coerceAtLeast(0), speedBps = speed)
        } catch (e: Exception) {
            Probe(node, false, err = e.message ?: e.javaClass.simpleName)
        } finally {
            runCatching { conn?.disconnect() }
        }
    }

    fun pick(probes: List<Probe>): Probe? {
        val ok = probes.filter { it.ok }
        if (ok.isEmpty()) return null
        val fast = ok.filter { it.fast() }
        val pool = if (fast.isNotEmpty()) fast else ok
        return pool.maxByOrNull { it.speedBps } ?: pool.first()
    }

    fun order(probes: List<Probe>): List<Probe> =
        probes.sortedWith(
            compareByDescending<Probe> { it.ok }
                .thenByDescending { it.fast() }
                .thenByDescending { it.speedBps },
        )

    fun download(url: String, dst: File, onProgress: (Long, Long) -> Unit): File {
        var current = url
        repeat(5) {
            var conn: HttpURLConnection? = null
            try {
                conn =
                    (URL(current).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = DL_CONNECT_TIMEOUT_MS
                        readTimeout = DL_READ_TIMEOUT_MS
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", UA)
                    }
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location") ?: error("HTTP $code 无跳转地址")
                    current = URL(URL(current), loc).toString()
                    return@repeat
                }
                if (code !in 200..299) error("HTTP $code")
                val total = runCatching { conn.contentLengthLong }.getOrDefault(-1L)
                dst.parentFile?.mkdirs()
                var done = 0L
                val buf = ByteArray(64 * 1024)
                conn.inputStream.use { ins ->
                    dst.outputStream().use { outs ->
                        while (true) {
                            val n = ins.read(buf)
                            if (n <= 0) break
                            outs.write(buf, 0, n)
                            done += n
                            runCatching { onProgress(done, total) }
                        }
                    }
                }
                if (dst.length() <= 0) error("下载到的文件是空的")
                Log.i(TAG, "下载完成 ${dst.absolutePath} ${dst.length()} 字节")
                return dst
            } finally {
                runCatching { conn?.disconnect() }
            }
        }
        error("跳转次数过多")
    }
}
