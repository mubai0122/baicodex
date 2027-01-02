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

package b.ai.net.dl

import b.ai.core.misc.state.ToolProgress
import java.io.File
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.concurrent.atomic.AtomicLong

// Multi thread HTTP downloader with URL validation. The file is split into byte ranges that
// several connections fetch in parallel, every chunk reports into one shared counter so the UI
// can show a smooth 0 to 100 percent bar with a live transfer speed
object Downloader {

    private const val UA = "Mozilla/5.0 (Linux; Android) Baicodex"

    // Below this size a parallel split costs more than it saves
    private const val SPLIT_MIN = 512L * 1024L

    // One byte range to fetch, end is inclusive like the HTTP header syntax
    private data class Part(val start: Long, val end: Long)

    data class Result(
        val ok: Boolean,
        val text: String,
        val bytes: Long = 0L,
        val threads: Int = 1,
        val mstime: Long = 0L,
    )

    // Validates an http or https address and returns either the parsed url or an error line
    fun check(raw: String): Pair<URL?, String> {
        val s = raw.trim()
        if (s.isEmpty()) return null to "地址为空"
        val u = runCatching { URI(s) }.getOrNull() ?: return null to "地址不合法：$s"
        val scheme = u.scheme?.lowercase().orEmpty()
        if (scheme != "http" && scheme != "https") return null to "只支持 http 或 https 地址，不支持 $scheme"
        val host = u.host.orEmpty()
        if (host.isEmpty()) return null to "地址缺少主机名：$s"
        if (u.userInfo != null) return null to "地址里不要带账号密码"
        if (u.port != -1 && (u.port < 1 || u.port > 65535)) return null to "端口不合法：${u.port}"
        val url = runCatching { URL(s) }.getOrNull() ?: return null to "地址不合法：$s"
        return url to ""
    }

    // Downloads the url into target, returns a report line set used by the tool layer
    fun fetch(
        url: URL,
        target: File,
        threads: Int = 4,
        onStep: ((Int, Long) -> Unit)? = null,
    ): Result {
        val t0 = System.currentTimeMillis()
        target.parentFile?.mkdirs()
        val probe = probe(url)
        if (probe.code !in 200..299) return Result(false, "下载失败：HTTP ${probe.code} $url", mstime = System.currentTimeMillis() - t0)
        val total = probe.length
        val parts = split(probe, total, threads.coerceIn(1, 8))
        val part = File(target.absolutePath + ".part")
        runCatching { part.delete() }
        val got = AtomicLong(0L)
        val started = System.currentTimeMillis()
        // The receiver is bound on the calling thread, worker threads capture it once here
        val sink = ToolProgress.current()
        val snap: () -> Unit = {
            val done = got.get()
            val sec = ((System.currentTimeMillis() - started).coerceAtLeast(1L)) / 1000.0
            val speed = if (sec > 0) (done / sec).toLong() else 0L
            val pct = if (total > 0) ((done * 100L) / total).toInt().coerceIn(0, 100) else 0
            onStep?.invoke(pct, speed)
            // A failing receiver must never abort the transfer, the sample is best effort
            val sample = ToolProgress.Snap(pct, speed)
            if (sink != null) runCatching { sink.invoke(sample) }
            Unit
        }
        val err = doFetch(url, part, parts, total, got, snap)
        if (err != null) {
            runCatching { part.delete() }
            return Result(false, "下载失败：$err", mstime = System.currentTimeMillis() - t0)
        }
        runCatching { target.delete() }
        if (!part.renameTo(target)) {
            // Some providers keep the temp file busy, fall back to a plain copy
            val ok = runCatching { part.copyTo(target, overwrite = true) }.isSuccess
            runCatching { part.delete() }
            if (!ok) return Result(false, "下载完成但写入失败：${target.absolutePath}", mstime = System.currentTimeMillis() - t0)
        }
        snap()
        return Result(
            ok = true,
            text = "",
            bytes = target.length(),
            threads = parts.size,
            mstime = System.currentTimeMillis() - t0,
        )
    }

    private data class Probe(val code: Int, val length: Long, val ranged: Boolean)

    // Opens the url once to learn its size and whether the server honours range requests
    private fun probe(url: URL): Probe {
        return runCatching {
            val c = url.openConnection() as HttpURLConnection
            c.connectTimeout = 15_000
            c.readTimeout = 30_000
            c.instanceFollowRedirects = true
            c.requestMethod = "HEAD"
            c.setRequestProperty("User-Agent", UA)
            val code = c.responseCode
            val len = c.getHeaderField("Content-Length")?.trim()?.toLongOrNull() ?: -1L
            val ranges = c.getHeaderField("Accept-Ranges")?.contains("bytes", true) == true
            c.disconnect()
            if (code == 405 || code == 403) return@runCatching probeRange(url)
            Probe(code, len, ranges && len > 0)
        }
            .getOrElse { Probe(-1, -1L, false) }
    }

    // Servers that refuse HEAD still answer a one byte range request, that reveals the total size
    private fun probeRange(url: URL): Probe {
        return runCatching {
            val c = url.openConnection() as HttpURLConnection
            c.connectTimeout = 15_000
            c.readTimeout = 30_000
            c.instanceFollowRedirects = true
            c.setRequestProperty("User-Agent", UA)
            c.setRequestProperty("Range", "bytes=0-0")
            val code = c.responseCode
            val range = c.getHeaderField("Content-Range").orEmpty()
            val total = range.substringAfterLast('/').trim().toLongOrNull() ?: -1L
            c.inputStream.use { it.readBytes() }
            c.disconnect()
            Probe(if (code == 206) 200 else code, total, code == 206 && total > 0)
        }
            .getOrElse { Probe(-1, -1L, false) }
    }

    // Builds the byte ranges, one full range when the server cannot serve partial content
    private fun split(probe: Probe, total: Long, threads: Int): List<Part> {
        if (!probe.ranged || total < SPLIT_MIN || threads <= 1) return listOf(Part(0L, total - 1L))
        val n = threads
        val step = total / n
        val list = ArrayList<Part>(n)
        for (i in 0 until n) {
            val start = i * step
            val end = if (i == n - 1) total - 1L else (start + step - 1L)
            list.add(Part(start, end))
        }
        return list
    }

    // Fetches every range in its own connection, returns null on success or the first error
    private fun doFetch(
        url: URL,
        part: File,
        parts: List<Part>,
        total: Long,
        got: AtomicLong,
        snap: () -> Unit,
    ): String? {
        RandomAccessFile(part, "rw").use { raf ->
            if (total > 0) runCatching { raf.setLength(total) }
        }
        val errors = java.util.concurrent.CopyOnWriteArrayList<String>()
        val workers =
            parts.map { p ->
                Thread {
                    runCatching { pull(url, part, p, got, snap) }
                        .onFailure { errors.add(it.message ?: it.javaClass.simpleName) }
                }
                    .apply {
                        isDaemon = true
                        start()
                    }
            }
        workers.forEach { it.join() }
        return errors.firstOrNull()
    }

    // Streams one range straight into its offset inside the shared file
    private fun pull(
        url: URL,
        part: File,
        p: Part,
        got: AtomicLong,
        snap: () -> Unit,
    ) {
        val c = url.openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 15_000
            c.readTimeout = 60_000
            c.instanceFollowRedirects = true
            c.setRequestProperty("User-Agent", UA)
            if (p.end >= p.start) c.setRequestProperty("Range", "bytes=${p.start}-${p.end}")
            val code = c.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            var pos = if (code == 206) p.start else 0L
            RandomAccessFile(part, "rw").use { raf ->
                raf.seek(pos)
                c.inputStream.use { ins ->
                    val buf = ByteArray(64 * 1024)
                    var last = System.currentTimeMillis()
                    while (true) {
                        val n = ins.read(buf)
                        if (n <= 0) break
                        raf.write(buf, 0, n)
                        pos += n
                        got.addAndGet(n.toLong())
                        // Throttle the UI updates, a per read callback would flood the main thread
                        val now = System.currentTimeMillis()
                        if (now - last >= 200L) {
                            last = now
                            snap()
                        }
                    }
                }
            }
        } finally {
            c.disconnect()
        }
    }

    // Human readable transfer speed, the result text repeats it next to the byte count
    fun speedText(bps: Long): String =
        when {
            bps >= 1024L * 1024L -> String.format(java.util.Locale.US, "%.1f MB/s", bps / (1024.0 * 1024.0))
            bps >= 1024L -> String.format(java.util.Locale.US, "%.0f KB/s", bps / 1024.0)
            else -> "$bps B/s"
        }
}