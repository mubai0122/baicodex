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

/**
 * 作用：多模态（生图 / 生视频 / 生语音）公共层。
 * 统一负责「能力 → 模型档案」解析、HTTP 收发、二进制落盘；
 * 各协议族（OpenAI 兼容 / Gemini / DashScope / 火山方舟 / MiniMax）各自一个文件。
 */

package b.ai.net.mm

import b.ai.core.cfg.app.Cfg
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** 多模态能力种类：决定读哪一组配置、落盘到哪个子目录 */
enum class MmKind(val slug: String, val dir: String, val label: String) {
    IMAGE("image", "images", "生图"),
    VIDEO("video", "videos", "生视频"),
    VOICE("voice", "voices", "生语音")
} //能力种类

/** 一条自填的多模态连接：接口地址 + 密钥 + 模型名 + 协议族（不依赖模型档案） */
data class MmConn(
    val baseUrl: String,
    val apiKey: String,
    val model: String,
    val proto: MmProto
) {
    /** 地址与模型名都填了才算配置完成 */
    val ready: Boolean get() = baseUrl.startsWith("http") && model.isNotBlank()
} //自填连接

/** 一条自填的决策模型连接：它只是个对话模型，协议只有 chat / responses 两档 */
data class MmChatConn(
    val baseUrl: String,
    val apiKey: String,
    val model: String,
    /** "chat" = Chat Completions；"responses" = Responses API */
    val proto: String,
    /** 鉴权方式：bearer / x-api-key / none */
    val auth: String
) //决策模型连接

/** 一次生成的结果：成功则 file 非空，失败看 message */
data class MmResult(val ok: Boolean, val message: String, val file: File? = null) {
    companion object {
        fun fail(msg: String) = MmResult(false, msg)
        fun ok(file: File, msg: String) = MmResult(true, msg, file)
    } //快捷构造
}

/** 支持的协议族 */
enum class MmProto(val id: String) {
    OPENAI("openai"),
    GEMINI("gemini"),
    DASHSCOPE("dashscope"),
    VOLC("volc"),
    MINIMAX("minimax")
} //协议族

object Mm {
    /** 取某能力的自填连接；地址或模型名没填就返回 null（工具随之不下发） */
    fun conn(kind: MmKind): MmConn? {
        val base = Cfg.mmCfg(kind.slug, "base").trim()
        val model = Cfg.mmCfg(kind.slug, "model").trim()
        if (!base.startsWith("http") || model.isBlank()) return null
        val proto = protoOf(Cfg.mmCfg(kind.slug, "proto"), "$base $model")
        return MmConn(base.trimEnd('/'), Cfg.mmCfg(kind.slug, "key").trim(), model, proto)
    } //取连接

    /** 协议判定：用户显式选定的优先，auto 时按地址与模型名关键字猜 */
    private fun protoOf(cfg: String, hint: String): MmProto = when (cfg) {
        "openai" -> MmProto.OPENAI
        "gemini" -> MmProto.GEMINI
        "dashscope" -> MmProto.DASHSCOPE
        "volc" -> MmProto.VOLC
        "minimax" -> MmProto.MINIMAX
        else -> guessProto(hint)
    } //协议判定

    /** 按地址与模型名关键字推断协议，用户不必每条都手动选 */
    private fun guessProto(hint: String): MmProto {
        val s = hint.lowercase()
        return when {
            s.contains("gemini") || s.contains("generativelanguage") || s.contains("googleapis") -> MmProto.GEMINI
            s.contains("dashscope") || s.contains("aliyun") || s.contains("qwen") || s.contains("wanx") -> MmProto.DASHSCOPE
            s.contains("volc") || s.contains("ark") || s.contains("doubao") || s.contains("seedance") -> MmProto.VOLC
            s.contains("minimax") -> MmProto.MINIMAX
            else -> MmProto.OPENAI
        }
    } //厂商推断

    /** 未配置时的统一提示 */
    fun notReady(kind: MmKind): String =
        "未配置${kind.label}：请到 设置 → 模型 → 多模态 → ${kind.label} 里填写接口地址、密钥与模型名。"

    /**
     * 取决策模型连接（设置 → 模型 → 多模态 → 决策模型）。
     * 决策模型是「决定下一步做什么」的那个模型（选工具、判断该不该继续），
     * 常与主对话模型不同（专用小模型 / 便宜快模型 / 工具调用更稳的模型），所以也走自填。
     * 地址或模型名没填就返回 null，调用方回退到主模型。
     */
    fun chat(): MmChatConn? {
        val base = Cfg.mmCfg("decision", "base").trim()
        val model = Cfg.mmCfg("decision", "model").trim()
        if (!base.startsWith("http") || model.isBlank()) return null
        //协议与鉴权都做归一化：不在白名单里的一律回默认值
        val proto = if (Cfg.mmCfg("decision", "proto").trim() == "responses") "responses" else "chat"
        val auth = Cfg.mmCfg("decision", "auth").trim()
            .let { if (it == "x-api-key" || it == "none") it else "bearer" }
        return MmChatConn(base.trimEnd('/'), Cfg.mmCfg("decision", "key").trim(), model, proto, auth)
    } //取决策模型连接

    /** 比例字符串（如 "16:9"）→ 宽高比；非法一律按 1:1 */
    fun ratio(aspect: String): Pair<Float, Float> {
        val p = aspect.split(":")
        val w = p.getOrNull(0)?.toFloatOrNull() ?: 1f
        val h = p.getOrNull(1)?.toFloatOrNull() ?: 1f
        return if (w <= 0f || h <= 0f) (1f to 1f) else (w to h)
    } //解析比例

    /** 像素对齐到 8 的倍数，避免部分接口因非整倍数直接拒绝 */
    private fun Int.align8(): Int = (this / 8) * 8

    /** 生图：比例 + 清晰度档（1K/2K/4K）→ 像素尺寸，长边取档位 */
    fun imagePx(aspect: String, quality: String): Pair<Int, Int> {
        val long = when (quality.lowercase()) {
            "2k" -> 2048
            "4k" -> 4096
            else -> 1024
        }
        val (w, h) = ratio(aspect)
        val m = maxOf(w, h)
        return (long * w / m).toInt().coerceAtLeast(8).align8() to
            (long * h / m).toInt().coerceAtLeast(8).align8()
    } //生图像素

    /** 生视频：分辨率档（480p/720p/1080p）+ 比例 → 像素尺寸，短边取档位 */
    fun videoPx(res: String, aspect: String): Pair<Int, Int> {
        val short = when (res.lowercase()) {
            "480p" -> 480
            "1080p" -> 1080
            "1440p" -> 1440
            else -> 720
        }
        val (w, h) = ratio(aspect)
        val m = minOf(w, h)
        return (short * w / m).toInt().coerceAtLeast(8).align8() to
            (short * h / m).toInt().coerceAtLeast(8).align8()
    } //生视频像素

    /** 拼地址：base 末尾与 path 开头的斜杠只保留一个 */
    fun join(base: String, path: String): String =
        base.trimEnd('/') + "/" + path.trimStart('/')

    /**
     * POST JSON 并返回响应文本。
     * 非 2xx 直接抛 IOException，附带响应体前 300 字方便定位。
     */
    fun postJson(
        url: String,
        key: String,
        body: String,
        timeoutMs: Int = 120_000,
        extraHeaders: Map<String, String> = emptyMap()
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
    } //POST JSON

    /** POST 二进制请求体：语音接口个别厂商要 raw 文本，这里保留能力 */
    fun postRaw(
        url: String,
        key: String,
        body: ByteArray,
        contentType: String,
        timeoutMs: Int = 120_000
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
    } //POST 二进制

    /** GET 文本（轮询异步任务状态用） */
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
    } //GET 文本

    private fun readAll(c: HttpURLConnection): String {
        val code = c.responseCode
        val stream = if (code in 200..299) c.inputStream else c.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (code !in 200..299) throw IOException("HTTP $code: ${text.take(300)}")
        return text
    } //统一读取与错误抛出

    /** 下载远端媒体（异步任务产出的是 url） */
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
    } //下载字节

    /** 落盘到工作区 gen/<dir>/，文件名带时间戳；返回文件对象 */
    fun save(kind: MmKind, bytes: ByteArray, ext: String): File {
        val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US)
            .format(java.util.Date())
        val name = "${kind.dir}-$stamp-${(1000..9999).random()}.$ext"
        val base = runCatching { b.ai.device.fs.Workspace.path() }.getOrDefault("")
            .ifBlank { "/sdcard/Download" }
        val dir = File(File(base, "gen"), kind.dir)
        dir.mkdirs()
        val f = File(dir, name)
        f.writeBytes(bytes)
        return f
    } //落盘

    /** 异步任务轮询：每 2 秒问一次，最多 pollSeconds 秒；返回最后一次响应文本 */
    fun poll(url: String, key: String, pollSeconds: Int, done: (String) -> Boolean): Pair<Boolean, String> {
        var last = ""
        val deadline = System.currentTimeMillis() + pollSeconds * 1000L
        while (System.currentTimeMillis() < deadline) {
            last = runCatching { getText(url, key) }.getOrElse { return false to "轮询失败：${it.message}" }
            if (done(last)) return true to last
            Thread.sleep(2_000L)
        }
        return false to ("超时未完成（${pollSeconds}s），最后一次状态：${last.take(300)}")
    } //轮询
} //多模态公共层