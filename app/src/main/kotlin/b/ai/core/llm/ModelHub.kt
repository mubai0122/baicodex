/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:07
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.llm

import android.content.Context
import android.os.StatFs
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.io.Paths
import java.io.File
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class DlState(
    val file: String = "",
    val have: Long = 0L,
    val total: Long = -1L,
    val running: Boolean = false,
    val msg: String = "",
)

data class RecModel(val label: String, val repo: String, val file: String, val note: String) {
    val url: String
        get() = "https://modelscope.cn/models/$repo/resolve/master/$file"

    val mirror: String
        get() = "https://hf-mirror.com/$repo/resolve/main/$file"
}

object ModelHub {

    const val SUB = "models"

    val recs =
        listOf(
            RecModel(
                "Qwen2.5-0.5B-Instruct · Q4_K_M",
                "Qwen/Qwen2.5-0.5B-Instruct-GGUF",
                "qwen2.5-0.5b-instruct-q4_k_m.gguf",
                "约 400MB，内存占用最小，老机首选",
            ),
            RecModel(
                "Qwen2.5-1.5B-Instruct · Q4_K_M",
                "Qwen/Qwen2.5-1.5B-Instruct-GGUF",
                "qwen2.5-1.5b-instruct-q4_k_m.gguf",
                "约 1.1GB，效果与速度平衡，推荐",
            ),
            RecModel(
                "Qwen2.5-3B-Instruct · Q4_K_M",
                "Qwen/Qwen2.5-3B-Instruct-GGUF",
                "qwen2.5-3b-instruct-q4_k_m.gguf",
                "约 1.9GB，8GB 内存机型上限，质量明显更好",
            ),
            RecModel(
                "Qwen3-4B · Q4_K_M",
                "Qwen/Qwen3-4B-GGUF",
                "Qwen3-4B-Q4_K_M.gguf",
                "约 2.5GB，带推理模式，8GB 以上机型可试，速度偏慢",
            ),
            RecModel(
                "Qwen2.5-Coder-7B-Instruct · Q4_K_M",
                "Qwen/Qwen2.5-Coder-7B-Instruct-GGUF",
                "qwen2.5-coder-7b-instruct-q4_k_m.gguf",
                "约 4.4GB，写代码最强，12GB 内存机型才建议，纯 CPU 很慢",
            ),
        )

    fun isPublic(): Boolean = Paths.externalOk() && Paths.ensure() == Paths.base()

    fun dir(): File = Paths.dir(SUB)

    fun legacyDir(ctx: Context): File = File(ctx.filesDir, SUB)

    fun migrate(ctx: Context): List<String> {
        val from = legacyDir(ctx)
        if (!from.isDirectory) return emptyList()
        val to = dir()
        if (from.absolutePath == to.absolutePath) return emptyList()
        val moved = mutableListOf<String>()
        from
            .listFiles { f -> f.isFile && f.name.endsWith(".gguf", true) }
            ?.forEach { src ->
                val dst = File(to, src.name)
                if (dst.exists()) return@forEach
                if (
                    src.renameTo(dst) ||
                        (src.copyTo(dst, overwrite = false).length() == src.length() &&
                            src.delete())
                ) {
                    moved += src.name
                }
            }

        val sel = Cfg.llmModel
        if (sel.startsWith(from.absolutePath + "/")) {
            val name = File(sel).name
            val dst = File(to, name)
            if (dst.isFile) Cfg.llmModel = dst.absolutePath
        }
        return moved
    }

    fun freeBytes(): Long = runCatching {
        StatFs(dir().absolutePath).availableBytes
    }
        .getOrDefault(0L)

    private val pool = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _dl = MutableStateFlow(DlState())
    val dl: StateFlow<DlState> = _dl
    @Volatile private var stopFlag = false

    fun cancelDownload() {
        stopFlag = true
    }

    fun startDownload(url: String, mirror: String?, file: String, label: String) {
        if (_dl.value.running) return
        stopFlag = false
        _dl.value = DlState(file = file, running = true, msg = "开始下载 $label")
        pool.launch {
            val dst = File(dir(), file)
            fun prog(h: Long, t: Long) {
                _dl.value = _dl.value.copy(have = h, total = t)
            }
            var ok = download(url, dst, ::prog) { stopFlag }
            if (!ok && !stopFlag && mirror != null) ok = download(mirror, dst, ::prog) { stopFlag }
            _dl.value =
                _dl.value.copy(
                    running = false,
                    msg =
                        when {
                            ok -> "下载完成：$file"
                            stopFlag -> "已取消下载（已下部分保留，再点下载会接着下）"
                            else -> "下载失败：" + (if (mirror != null) "主源与镜像都没成功" else "链接不是直链或已失效")
                        },
                )
        }
    }

    fun list(): List<File> =
        dir()
            .listFiles { f -> f.isFile && f.name.endsWith(".gguf", true) }
            ?.sortedBy { it.name.lowercase() } ?: emptyList()

    fun installed(m: RecModel): Boolean = File(dir(), m.file).let { it.isFile && it.length() > 0 }

    fun resolve(nameOrPath: String): File? {
        if (nameOrPath.isBlank()) return null
        val direct = File(nameOrPath)
        if (direct.isFile && direct.length() > 0) return direct
        val byName = File(dir(), direct.name)
        return if (byName.isFile && byName.length() > 0) byName else null
    }

    fun nameOf(url: String): String {
        val p = url.substringBefore('?').substringBefore('#').trimEnd('/')
        val raw = p.substringAfterLast('/').ifBlank { "model.gguf" }
        return if (raw.endsWith(".gguf", true)) raw else "$raw.gguf"
    }

    fun download(
        url: String,
        dst: File,
        onProg: (have: Long, total: Long) -> Unit,
        cancelled: () -> Boolean,
    ): Boolean {
        val part = File(dst.parentFile, dst.name + ".part")
        var have = if (part.exists()) part.length() else 0L
        return runCatching {
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 15000
                conn.readTimeout = 30000
                conn.instanceFollowRedirects = true
                conn.setRequestProperty("User-Agent", "BaiAgent/1.17 (Android)")
                if (have > 0L) conn.setRequestProperty("Range", "bytes=$have-")
                val code = conn.responseCode
                if (code != 200 && code != 206) {
                    conn.disconnect()
                    return@runCatching false
                }
                if (code == 200) have = 0L
                val len = conn.contentLengthLong
                val total =
                    when {
                        len <= 0L -> -1L
                        code == 206 -> have + len
                        else -> len
                    }
                val raf = RandomAccessFile(part, "rw")
                if (have == 0L) raf.setLength(0L)
                raf.seek(have)
                var last = 0L
                conn.inputStream.use { input ->
                    val buf = ByteArray(1 shl 16)
                    while (true) {
                        if (cancelled()) {
                            raf.close()
                            conn.disconnect()
                            return@runCatching false
                        }
                        val n = input.read(buf)
                        if (n <= 0) break
                        raf.write(buf, 0, n)
                        have += n
                        val now = System.currentTimeMillis()
                        if (now - last > 300L) {
                            last = now
                            onProg(have, total)
                        }
                    }
                }
                raf.close()
                conn.disconnect()
                onProg(have, if (total > 0L) total else have)
                if (total > 0L && have < total) return@runCatching false
                if (dst.exists()) dst.delete()
                part.renameTo(dst)
            }
            .getOrDefault(false)
    }
}
