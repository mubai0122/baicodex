/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:11
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.shell.local

import b.ai.core.cfg.app.Bai
import b.ai.core.cfg.app.Cfg
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.json.JSONObject

object LinuxMirror {

    const val FAST_TTFB_MS = 200L

    @Volatile var fastTtfbMs: Long = FAST_TTFB_MS

    private const val PROBE_BYTES = 256 * 1024

    private const val PROBE_TIMEOUT_MS = 6_000

    private const val DL_CONNECT_TIMEOUT_MS = 10_000
    private const val DL_READ_TIMEOUT_MS = 30_000

    private const val MAX_TRY = 3

    private const val UA = "BaiAgent-Android"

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

    val FALLBACK_NODES: List<Node> =
        listOf(
            Node(
                "gh",
                "GitHub 源",
                "https://raw.githubusercontent.com/mubai0122/baicodex/main/app/src/main/assets/linux/rootfs.tgz",
            ),
            Node(
                "ghfast",
                "ghfast.top",
                "https://ghfast.top/https://raw.githubusercontent.com/mubai0122/baicodex/main/app/src/main/assets/linux/rootfs.tgz",
            ),
        )

    private val FALLBACK_META = Meta("rootfs.tgz", 0L, "")

    @Volatile
    var lastError: String = ""
        private set

    fun fetchManifest(timeoutMs: Int = 6_000): Manifest? {
        var conn: HttpURLConnection? = null
        return try {
            conn =
                (URL(Bai.api("/api/linux/nodes.php")).openConnection() as HttpURLConnection).apply {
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
                    parseManifest(raw)
                }
                    .getOrElse { e ->
                        lastError =
                            "解析异常：${e.message ?: e.javaClass.simpleName}；原文 ${raw.take(120)}"
                        null
                    }
                if (m == null && lastError.isBlank()) lastError = "返回不是合法 JSON：${raw.take(120)}"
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

    internal fun parseManifest(raw: String): Manifest? {
        val o = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val f = o.optJSONObject("file")
        val meta =
            Meta(
                name = f?.optString("name").orEmpty().ifBlank { "rootfs.tgz" },
                size = f?.optLong("size", 0L) ?: 0L,
                sha256 = f?.optString("sha256").orEmpty().lowercase(),
            )
        val thMs = o.optJSONObject("threshold")?.optLong("ttfbMs", FAST_TTFB_MS)
        if (thMs != null && thMs > 0) fastTtfbMs = thMs
        val arr = o.optJSONArray("nodes") ?: return null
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
        onEach: (Probe) -> Unit = {},
    ): List<Probe> {
        if (nodes.isEmpty()) return emptyList()
        val pool = Executors.newFixedThreadPool(nodes.size.coerceAtMost(8))
        val latch = CountDownLatch(nodes.size)
        val results = arrayOfNulls<Probe>(nodes.size)
        nodes.forEachIndexed { i, node ->
            pool.execute {
                val p = probe(node, timeoutMs)
                results[i] = p
                runCatching { onEach(p) }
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
            val input: InputStream = conn.inputStream
            val buf = ByteArray(16 * 1024)
            var total = 0L
            var ttfb = -1L
            input.use { ins ->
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

        if (!inChina()) {
            ok.firstOrNull { it.node.id == DIRECT_ID }
                ?.let {
                    return it
                }
        }
        val fast = ok.filter { it.fast() }
        val pool = if (fast.isNotEmpty()) fast else ok
        return pool.maxByOrNull { it.speedBps } ?: pool.first()
    }

    private const val DIRECT_ID = "gh"

    private fun inChina(): Boolean {
        val sys = runCatching { java.util.Locale.getDefault().country }.getOrNull().orEmpty()
        if (sys.isBlank()) {
            return runCatching {
                    val tm =
                        b.ai.App.self.getSystemService(android.content.Context.TELEPHONY_SERVICE)
                            as? android.telephony.TelephonyManager
                    tm?.networkCountryIso.orEmpty().equals("cn", true)
                }
                .getOrDefault(false)
        }
        return sys.equals("CN", true)
    }

    fun order(probes: List<Probe>): List<Probe> =
        probes.sortedWith(
            compareByDescending<Probe> { it.ok }
                .thenByDescending { it.fast() }
                .thenByDescending { it.speedBps },
        )

    fun fetch(
        dst: File,
        manualId: String = "",
        onLog: (String) -> Unit = {},
        onProgress: (Long, Long) -> Unit = { _, _ -> },
    ): Boolean {
        dst.parentFile?.mkdirs()

        val manifest = fetchManifest()
        val nodes =
            manifest?.nodes
                ?: FALLBACK_NODES.also {
                    onLog("镜像清单拉取失败（${lastError.ifBlank { "未知原因" }}），改用内置节点清单（${it.size} 个）")
                }
        val meta = manifest?.meta ?: FALLBACK_META

        if (dst.isFile && dst.length() > 0) {
            if (meta.size <= 0 || dst.length() == meta.size) {
                onLog("镜像已在本地：${dst.absolutePath}（${dst.length() / 1024 / 1024} MB）")
                return true
            }
            onLog("本地镜像不完整（${dst.length()} / ${meta.size} 字节），删除后重下")
            runCatching { dst.delete() }
        }
        onLog("镜像 ${meta.name}，体积 ${if (meta.size > 0) "${meta.size / 1024 / 1024} MB" else "未知"}")

        onLog("开始测速（并行 ${nodes.size} 个节点）…")
        val probes =
            probeAll(nodes) { p ->
                onLog(
                    "· ${p.node.name}：${if (p.ok) "TTFB ${p.ttfbMs}ms / ${p.speedText()}" else "不可用（${p.err}）"}",
                )
            }
        val best = pick(probes)
        if (best == null) {
            onLog("所有镜像节点都不可用：检查网络后重试，或把镜像放到 ${EXT_HINT} 手动导入")
            return false
        }

        val ordered = order(probes).map { it.node }
        val chosen = ordered.firstOrNull { it.id == manualId.trim() }
        val queue = ArrayList<Node>(MAX_TRY)
        (chosen ?: best.node).let { queue += it }
        ordered.forEach { n -> if (queue.size < MAX_TRY && n.id != queue.first().id) queue += n }
        onLog("选用节点：${queue.first().name}${if (chosen != null) "（手动）" else "（自动择优）"}")

        for ((idx, node) in queue.withIndex()) {
            onLog("下载镜像 [${idx + 1}/${queue.size}] ${node.name}")
            val ok = downloadWithRetry(node, dst, meta.size, onLog, onProgress)
            if (!ok) {
                onLog("节点 ${node.name} 下载失败，换下一个…")
                continue
            }

            if (meta.sha256.isNotBlank()) {
                val sum = sha256(dst)
                if (!sum.equals(meta.sha256, ignoreCase = true)) {
                    onLog("校验不通过：期望 ${meta.sha256.take(12)}…，实际 ${sum.take(12)}…，已删除重试")
                    runCatching { dst.delete() }
                    continue
                }
                onLog("sha256 校验通过")
            }
            onLog("镜像就绪：${dst.length() / 1024 / 1024} MB")
            return true
        }
        runCatching { dst.delete() }
        onLog("镜像下载全部失败")
        return false
    }

    private const val EXT_HINT = "/sdcard/BaiAgent/linux/ubuntu.tar.gz"

    private fun downloadWithRetry(
        node: Node,
        dst: File,
        expectSize: Long,
        onLog: (String) -> Unit,
        onProgress: (Long, Long) -> Unit,
    ): Boolean {
        val part = File(dst.absolutePath + ".part")
        repeat(2) { attempt ->
            var conn: HttpURLConnection? = null
            try {
                val already = if (part.isFile) part.length() else 0L
                conn =
                    (URL(node.url).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = DL_CONNECT_TIMEOUT_MS
                        readTimeout = DL_READ_TIMEOUT_MS
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", UA)
                        if (already > 0) setRequestProperty("Range", "bytes=$already-")
                    }
                val code = conn.responseCode
                if (code !in 200..299) {
                    onLog("HTTP $code")
                    return false
                }
                val append = code == 206 && already > 0

                if (already > 0 && !append) {
                    onLog("节点不支持续传，丢弃已下载的 ${already / 1024} KB 重新开始")
                    runCatching { part.delete() }
                }
                val start = if (append) already else 0L
                val total =
                    when {
                        expectSize > 0 -> expectSize
                        conn.contentLengthLong > 0 -> conn.contentLengthLong + start
                        else -> -1L
                    }
                onLog("开始下载${if (append) "（续传，已有 ${already / 1024} KB）" else ""}")
                var got = start
                var maxGot = got
                conn.inputStream.use { ins ->
                    java.io.FileOutputStream(part, append).use { out ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = ins.read(buf)
                            if (n <= 0) break
                            out.write(buf, 0, n)
                            got += n

                            if (got < maxGot) {
                                throw java.io.IOException("进度回退（$got < $maxGot），下载源异常")
                            }
                            maxGot = got
                            onProgress(got, total)
                        }
                        out.flush()
                    }
                }
                if (expectSize > 0 && got < expectSize) {
                    onLog("下载不完整（$got / $expectSize），重试")
                    return@repeat
                }

                if (part.isFile && !part.renameTo(dst)) {
                    runCatching { dst.delete() }
                    if (part.isFile) {
                        val copied = runCatching {
                            part.copyTo(dst, overwrite = true).isFile
                        }
                            .getOrDefault(false)
                        if (!copied) {
                            onLog("写入目标文件失败")
                            return false
                        }
                    }
                    runCatching { part.delete() }
                }

                if (expectSize > 0 && (!dst.isFile || dst.length() < expectSize)) {
                    onLog("落盘校验不通过（${if (dst.isFile) dst.length() else 0} / $expectSize），重试")
                    runCatching { part.delete() }
                    return@repeat
                }
                return true
            } catch (e: Exception) {
                onLog("下载出错（第 ${attempt + 1} 次）：${e.javaClass.simpleName}: ${e.message ?: "-"}")
                if (e !is java.io.IOException)
                    onLog(e.stackTrace.take(3).joinToString(" <- ") { it.toString() })
            } finally {
                runCatching { conn?.disconnect() }
            }
        }
        return false
    }

    fun sha256(f: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { ins ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = ins.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    fun manualId(): String = Cfg.linuxMirrorNode.trim()
}
