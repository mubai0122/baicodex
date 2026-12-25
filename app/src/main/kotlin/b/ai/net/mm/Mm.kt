/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-02 07:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.mm

import b.ai.core.cfg.app.Cfg
import b.ai.core.misc.time.Dates
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

enum class MmKind(val slug: String, val dir: String, val label: String) {
    IMAGE("image", "images", "生图"),
    VIDEO("video", "videos", "生视频"),
    VOICE("voice", "voices", "生语音"),
}

data class MmConn(
    val baseUrl: String,
    val apiKey: String,
    val model: String,
    val proto: MmProto,
) {
    val ready: Boolean
        get() = baseUrl.startsWith("http") && model.isNotBlank()
}

data class MmChatConn(
    val baseUrl: String,
    val apiKey: String,
    val model: String,
    val proto: String,
    val auth: String,
)

data class MmResult(val ok: Boolean, val message: String, val file: File? = null) {
    companion object {
        fun fail(msg: String) = MmResult(false, msg)

        fun ok(file: File, msg: String) = MmResult(true, msg, file)
    }
}

enum class MmProto(val id: String) {
    OPENAI("openai"),
    GEMINI("gemini"),
    DASHSCOPE("dashscope"),
    VOLC("volc"),
    MINIMAX("minimax"),
}

object Mm {
    fun conn(kind: MmKind): MmConn? {
        val base = Cfg.mmCfg(kind.slug, "base").trim()
        val model = Cfg.mmCfg(kind.slug, "model").trim()
        if (!base.startsWith("http") || model.isBlank()) return null
        val proto = protoOf(Cfg.mmCfg(kind.slug, "proto"), "$base $model")
        return MmConn(base.trimEnd('/'), Cfg.mmCfg(kind.slug, "key").trim(), model, proto)
    }

    private fun protoOf(cfg: String, hint: String): MmProto =
        when (cfg) {
            "openai" -> MmProto.OPENAI
            "gemini" -> MmProto.GEMINI
            "dashscope" -> MmProto.DASHSCOPE
            "volc" -> MmProto.VOLC
            "minimax" -> MmProto.MINIMAX
            else -> guessProto(hint)
        }

    private fun guessProto(hint: String): MmProto {
        val s = hint.lowercase()
        return when {
            s.contains("gemini") || s.contains("generativelanguage") || s.contains("googleapis") ->
                MmProto.GEMINI
            s.contains("dashscope") ||
                s.contains("aliyun") ||
                s.contains("qwen") ||
                s.contains("wanx") -> MmProto.DASHSCOPE
            s.contains("volc") ||
                s.contains("ark") ||
                s.contains("doubao") ||
                s.contains("seedance") -> MmProto.VOLC
            s.contains("minimax") -> MmProto.MINIMAX
            else -> MmProto.OPENAI
        }
    }

    fun notReady(kind: MmKind): String =
        "未配置${kind.label}：请到 设置 → 模型 → 多模态 → ${kind.label} 里填写接口地址、密钥与模型名。"

    fun chat(): MmChatConn? {
        val base = Cfg.mmCfg("decision", "base").trim()
        val model = Cfg.mmCfg("decision", "model").trim()
        if (!base.startsWith("http") || model.isBlank()) return null
        val proto =
            if (Cfg.mmCfg("decision", "proto").trim() == "responses") "responses" else "chat"
        val auth =
            Cfg.mmCfg("decision", "auth").trim().let {
                if (it == "x-api-key" || it == "none") it else "bearer"
            }
        return MmChatConn(
            base.trimEnd('/'),
            Cfg.mmCfg("decision", "key").trim(),
            model,
            proto,
            auth,
        )
    }

    fun ratio(aspect: String): Pair<Float, Float> {
        val p = aspect.split(":")
        val w = p.getOrNull(0)?.toFloatOrNull() ?: 1f
        val h = p.getOrNull(1)?.toFloatOrNull() ?: 1f
        return if (w <= 0f || h <= 0f) (1f to 1f) else (w to h)
    }

    private fun Int.align8(): Int = (this / 8) * 8

    fun imagePx(aspect: String, quality: String): Pair<Int, Int> {
        val long =
            when (quality.lowercase()) {
                "2k" -> 2048
                "4k" -> 4096
                else -> 1024
            }
        val (w, h) = ratio(aspect)
        val m = maxOf(w, h)
        return (long * w / m).toInt().coerceAtLeast(8).align8() to
            (long * h / m).toInt().coerceAtLeast(8).align8()
    }

    fun videoPx(res: String, aspect: String): Pair<Int, Int> {
        val short =
            when (res.lowercase()) {
                "480p" -> 480
                "1080p" -> 1080
                "1440p" -> 1440
                else -> 720
            }
        val (w, h) = ratio(aspect)
        val m = minOf(w, h)
        return (short * w / m).toInt().coerceAtLeast(8).align8() to
            (short * h / m).toInt().coerceAtLeast(8).align8()
    }

    fun join(base: String, path: String): String = base.trimEnd('/') + "/" + path.trimStart('/')

    fun postJson(
        url: String,
        key: String,
        body: String,
        timeoutMs: Int = 120_000,
        extraHeaders: Map<String, String> = emptyMap(),
    ): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = timeoutMs
        c.requestMethod = "POST"
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        if (key.isNotBlank()) c.setRequestProperty("Authorization", "Bearer $key")
        extraHeaders.forEach { (k, v) -> c.setRequestProperty(k, v) }
        return try {
            c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            readAll(c)
        } finally {
            c.disconnect()
        }
    }

    fun postRaw(
        url: String,
        key: String,
        body: ByteArray,
        contentType: String,
        timeoutMs: Int = 120_000,
    ): ByteArray {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = timeoutMs
        c.requestMethod = "POST"
        c.doOutput = true
        c.setRequestProperty("Content-Type", contentType)
        if (key.isNotBlank()) c.setRequestProperty("Authorization", "Bearer $key")
        return try {
            c.outputStream.use { it.write(body) }
            val code = c.responseCode
            if (code !in 200..299) {
                val err = c.errorStream?.readBytes()?.toString(Charsets.UTF_8).orEmpty()
                throw IOException("HTTP $code: ${err.take(300)}")
            }
            c.inputStream.readBytes()
        } finally {
            c.disconnect()
        }
    }

    fun getText(url: String, key: String, extraHeaders: Map<String, String> = emptyMap()): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 60_000
        c.requestMethod = "GET"
        if (key.isNotBlank()) c.setRequestProperty("Authorization", "Bearer $key")
        extraHeaders.forEach { (k, v) -> c.setRequestProperty(k, v) }
        return try {
            readAll(c)
        } finally {
            c.disconnect()
        }
    }

    private fun readAll(c: HttpURLConnection): String {
        val code = c.responseCode
        val stream = if (code in 200..299) c.inputStream else c.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (code !in 200..299) throw IOException("HTTP $code: ${text.take(300)}")
        return text
    }

    fun fetch(url: String): ByteArray {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 300_000
        c.instanceFollowRedirects = true
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) Baicodex")
        return try {
            val code = c.responseCode
            if (code !in 200..299) throw IOException("下载失败：HTTP $code")
            c.inputStream.readBytes()
        } finally {
            c.disconnect()
        }
    }

    fun save(kind: MmKind, bytes: ByteArray, ext: String): File {
        val stamp = Dates.of("yyyyMMdd-HHmmss", java.util.Locale.US).format(java.util.Date())
        val name = "${kind.dir}-$stamp-${(1000..9999).random()}.$ext"
        val base = runCatching {
            b.ai.device.fs.Workspace.path()
        }
            .getOrDefault("")
            .ifBlank { "/sdcard/Download" }
        val dir = File(File(base, "gen"), kind.dir)
        dir.mkdirs()
        val f = File(dir, name)
        f.writeBytes(bytes)
        return f
    }

    fun poll(
        url: String,
        key: String,
        pollSeconds: Int,
        done: (String) -> Boolean,
    ): Pair<Boolean, String> {
        var last = ""
        val deadline = System.currentTimeMillis() + pollSeconds * 1000L
        while (System.currentTimeMillis() < deadline) {
            last =
                runCatching { getText(url, key) }
                    .getOrElse {
                        return false to "轮询失败：${it.message}"
                    }
            if (done(last)) return true to last
            Thread.sleep(2_000L)
        }
        return false to ("超时未完成（${pollSeconds}s），最后一次状态：${last.take(300)}")
    }
}
