/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2027-01-01
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.speed

import b.ai.core.misc.state.ToolProgress
import java.net.HttpURLConnection
import java.net.URL

// Network speed test: latency probing through plain TCP connects and a sustained download over a
// fixed number of seconds. Both phases publish into the shared progress channel so the running
// tool card can show a live bar, the result is a short human readable report
object SpeedTest {

    private const val UA = "Mozilla/5.0 (Linux; Android) Baicodex"

    // Public files used when the caller does not name one, each is a plain HTTP byte stream
    val DEFAULT_URLS: List<String> =
        listOf(
            "https://speed.cloudflare.com/__down?bytes=50000000",
            "https://mirrors.aliyun.com/ubuntu/ls-lR.gz",
        )

    data class Latency(val count: Int, val avgMs: Long, val minMs: Long, val maxMs: Long, val loss: Int)

    data class Speed(
        val bytes: Long,
        val ms: Long,
        val bps: Long,
        val peakBps: Long,
        val url: String,
    )

    // Measures the round trip cost of opening a TCP connection to host:port a few times
    fun latency(host: String, port: Int, count: Int = 4, timeoutMs: Int = 3000): Latency {
        val n = count.coerceIn(1, 10)
        val tried = ArrayList<Long>(n)
        var loss = 0
        for (i in 0 until n) {
            val t0 = System.nanoTime()
            val ok =
                runCatching {
                    java.net.Socket().use { s ->
                        s.connect(java.net.InetSocketAddress(host, port), timeoutMs)
                        true
                    }
                }
                    .getOrDefault(false)
            if (!ok) {
                loss++
                continue
            }
            tried.add((System.nanoTime() - t0) / 1_000_000L)
        }
        if (tried.isEmpty()) return Latency(0, 0L, 0L, 0L, loss)
        return Latency(tried.size, tried.sum() / tried.size, tried.min(), tried.max(), loss)
    }

    // Downloads for at most windowMs seconds and reports the sustained throughput
    fun download(
        url: URL,
        windowMs: Long = 10_000L,
        maxBytes: Long = 200L * 1024 * 1024,
        onStep: ((Int, Long) -> Unit)? = null,
    ): Speed {
        val t0 = System.currentTimeMillis()
        var total = 0L
        var peak = 0L
        var sample = 0L
        var sampleAt = t0
        val c = url.openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 15_000
            c.readTimeout = 30_000
            c.instanceFollowRedirects = true
            c.setRequestProperty("User-Agent", UA)
            val code = c.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            val expected = c.contentLengthLong.coerceAtLeast(0L)
            c.inputStream.use { ins ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = ins.read(buf)
                    if (n <= 0) break
                    total += n
                    if (total >= maxBytes) break
                    val now = System.currentTimeMillis()
                    if (now - sampleAt >= 250L) {
                        val inst = (total - sample) * 1000L / (now - sampleAt).coerceAtLeast(1L)
                        if (inst > peak) peak = inst
                        val pct = if (expected > 0) ((total * 100L) / expected).toInt().coerceIn(0, 100) else 0
                        onStep?.invoke(pct, inst)
                        ToolProgress.emit(ToolProgress.Snap(pct, inst))
                        sample = total
                        sampleAt = now
                    }
                    if (now - t0 >= windowMs) break
                }
            }
        } finally {
            c.disconnect()
        }
        val ms = (System.currentTimeMillis() - t0).coerceAtLeast(1L)
        val bps = total * 1000L / ms
        return Speed(total, ms, bps, maxOf(peak, bps), url.toString())
    }

    // Picks the first default endpoint that answers, returns null when all of them fail
    fun pickUrl(preferred: String): URL? {
        val list = if (preferred.isNotBlank()) listOf(preferred) else DEFAULT_URLS
        list.forEach { raw ->
            val u = runCatching { URL(raw) }.getOrNull() ?: return@forEach
            if (reachable(u)) return u
        }
        return null
    }

    private fun reachable(url: URL): Boolean =
        runCatching {
            val c = url.openConnection() as HttpURLConnection
            c.connectTimeout = 8_000
            c.readTimeout = 8_000
            c.instanceFollowRedirects = true
            c.requestMethod = "HEAD"
            c.setRequestProperty("User-Agent", UA)
            val code = c.responseCode
            c.disconnect()
            code in 200..399
        }
            .getOrDefault(false)

    // Formats a throughput value into the unit that keeps the number readable
    fun rate(bps: Long): String =
        when {
            bps >= 1024L * 1024L -> String.format(java.util.Locale.US, "%.2f MB/s", bps / (1024.0 * 1024.0))
            bps >= 1024L -> String.format(java.util.Locale.US, "%.0f KB/s", bps / 1024.0)
            else -> "$bps B/s"
        }

    // Formats a byte count the same way the rate formatter does
    fun size(bytes: Long): String =
        when {
            bytes >= 1024L * 1024L -> String.format(java.util.Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
            bytes >= 1024L -> String.format(java.util.Locale.US, "%.1f KB", bytes / 1024.0)
            else -> "$bytes B"
        }
}