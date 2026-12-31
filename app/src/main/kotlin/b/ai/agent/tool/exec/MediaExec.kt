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

package b.ai.agent.tool.exec

import b.ai.core.cfg.io.Paths
import b.ai.core.model.chat.Route
import b.ai.device.fs.Workspace
import b.ai.native.media.MediaKernel
import b.ai.native.media.MediaMp4
import b.ai.native.script.Js
import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import b.ai.agent.tool.ToolOutcome
import b.ai.agent.tool.exec.flow.extra

private const val DEF_W = 720
private const val DEF_H = 1280

private val FORMATS =
    mapOf(
        "png" to "单帧图片",
        "gif" to "动图，无需编码器",
        "mp4" to "视频，带可选音轨",
        "wav" to "音轨，无画面",
    )

internal fun renderMedia(args: JSONObject): ToolOutcome {
    if (!MediaKernel.available) {
        return ToolOutcome(false, "媒体内核没编进这个 ABI（只支持 arm64-v8a），换个 64 位设备或装通用包。", Route.SANDBOX)
    }
    val format = args.optString("format").trim().lowercase().ifBlank { "png" }
    if (format !in FORMATS) {
        return ToolOutcome(
            false,
            "不支持的 format：$format（可用 " + FORMATS.keys.joinToString(" / ") + "）",
            Route.SANDBOX,
        )
    }
    val w = args.optInt("width", DEF_W).coerceIn(2, 4096)
    val h = args.optInt("height", DEF_H).coerceIn(2, 4096)

    val session = MediaKernel.open(w, h)
    if (!session.opened) return ToolOutcome(false, "会话开不起来（内存不够？）", Route.SANDBOX)
    return session.use {
        loadFont(session, args.optString("font").trim())

        val ran = runScript(session, args)
        if (ran != null) return@use ran

        writeOut(session, format, args, w, h)
    }
}

private fun loadFont(session: MediaKernel.Session, wanted: String) {
    val path = wanted.ifBlank { DEFAULT_FONT }
    session.op(session.one("font", "path" to path, "index" to 0))
}

private const val DEFAULT_FONT = "/system/fonts/NotoSansCJK-Regular.ttc"

private fun runScript(session: MediaKernel.Session, args: JSONObject): ToolOutcome? {
    val script = args.optString("script")
    val ops = args.optJSONArray("ops")

    if (script.isBlank()) {
        if (ops == null) {
            return ToolOutcome(false, "需要 script（JS 或 JSON）或 ops（对象数组）之一。", Route.SANDBOX)
        }
        return applyOps(session, ops)
    }

    val trimmed = script.trim()
    if (trimmed.startsWith("[")) {
        val parsed = runCatching {
            JSONArray(trimmed)
        }
            .getOrElse {
                return ToolOutcome(false, "script 看着像 JSON 数组但解析失败：${it.message}", Route.SANDBOX)
            }
        return applyOps(session, parsed)
    }

    val (ok, text) = Js.runWithMedia(trimmed, session.nativeHandle, args.optInt("timeout", 60_000))
    val notes = session.notes()
    if (!ok) {
        val tail = if (notes.isBlank()) "" else "\n内核提示：$notes"
        return ToolOutcome(false, "脚本报错：$text$tail", Route.SANDBOX)
    }
    applyReturnedOps(session, text)?.let {
        return it
    }
    return null
}

private fun applyReturnedOps(session: MediaKernel.Session, text: String): ToolOutcome? {
    val tail =
        text.trim().let { if (it.startsWith("[")) it else it.substringAfterLast('\n').trim() }
    if (!tail.startsWith("[")) return null
    val arr = runCatching { JSONArray(tail) }.getOrNull() ?: return null
    if (arr.length() == 0) return null
    for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: return null
        if (!o.has("op")) return null
    }
    return applyOps(session, arr)
}

private fun applyOps(session: MediaKernel.Session, ops: JSONArray): ToolOutcome? {
    if (ops.length() == 0) return ToolOutcome(false, "ops 是空的，没有可执行的操作。", Route.SANDBOX)
    val list = ArrayList<JSONObject>(ops.length())
    for (i in 0 until ops.length()) {
        val o = ops.optJSONObject(i) ?: return ToolOutcome(false, "第 $i 个 op 不是对象。", Route.SANDBOX)
        list.add(o)
    }
    val reply = session.run(list)
    if (!reply.optBoolean("ok", false)) {
        return ToolOutcome(false, reply.optString("err").ifBlank { "内核拒绝了这个 op 列表" }, Route.SANDBOX)
    }
    return null
}

private fun writeOut(
    session: MediaKernel.Session,
    format: String,
    args: JSONObject,
    w: Int,
    h: Int,
): ToolOutcome {
    val fps = args.optInt("fps", 12).coerceIn(1, 60)
    val target = File(outPath(args.optString("out").trim(), format))
    target.parentFile?.mkdirs()

    val saved =
        when (format) {
            "mp4" -> {
                val (bytes, why) = writeMp4(session, target, fps, args)
                if (bytes == null) return ToolOutcome(false, "视频编码失败：$why", Route.SANDBOX)
                bytes
            }
            else -> {
                val bytes =
                    session.export(format, delayCsOf(fps))
                        ?: return ToolOutcome(false, exportFail(session, format), Route.SANDBOX)
                runCatching { target.writeBytes(bytes) }
                    .getOrElse {
                        return ToolOutcome(false, "写文件失败：${it.message}", Route.SANDBOX)
                    }
                bytes.size.toLong()
            }
        }

    val size = humanSize(saved)
    val shape = "${w}x$h"
    val extra = buildString {
        val frames = session.frameCount()
        if (frames > 1) append("，$frames 帧")
        if (format == "mp4" || format == "gif") append("，$fps fps")
    }
    val notes = session.notes()
    val warn = if (notes.isBlank()) "" else "\n注意：$notes"
    val blank = format == "png" && session.op(session.one("info")).optBoolean("blank", false)
    val hint =
        if (blank) {
            "\n这张图是全透明的（看起来一片空白）：先调 clear(\"#ffffff\") 或画一个铺满画布的矩形再导出。"
        } else {
            ""
        }
    return ToolOutcome(
        true,
        "已生成 ${FORMATS[format]}（$shape，$size$extra）\n${target.absolutePath}\n" +
            "可直接预览、发送、转发；路径就是上面的绝对路径。$warn$hint",
        Route.SANDBOX,
    )
}

private fun writeMp4(
    session: MediaKernel.Session,
    out: File,
    fps: Int,
    args: JSONObject,
): Pair<Long?, String> {
    val raw =
        session.export("raw") ?: return null to session.exportError("raw").ifBlank { "内核没能导出帧数据" }
    if (MediaMp4.frameCountOf(raw) <= 0) return null to "内核报告 0 帧，先调 frame() 记录画面"
    val audio = session.export("wav")
    val pcm = if (audio == null) null else runCatching { wavToPcm16(audio) }.getOrNull()
    val r =
        MediaMp4.write(raw, out, fps = fps, audio = pcm, audioRate = args.optInt("rate", 44_100))
    return if (r.ok) r.bytes to "" else null to r.message
}

private fun exportFail(session: MediaKernel.Session, format: String): String {
    val why = session.exportError(format)
    return if (why.isBlank()) "导出 $format 失败（可能是没有对应内容：wav 需要音轨，gif 需要帧）" else "导出 $format 失败：$why"
}

private fun wavToPcm16(wav: ByteArray): ShortArray? {
    if (wav.size < 44) return null
    val n = (wav.size - 44) / 2
    if (n <= 0) return null
    val out = ShortArray(n)
    for (i in 0 until n) {
        val lo = wav[44 + i * 2].toInt() and 0xFF
        val hi = wav[44 + i * 2 + 1].toInt()
        out[i] = ((hi shl 8) or lo).toShort()
    }
    return out
}

private fun delayCsOf(fps: Int): Int = (100.0 / fps.coerceIn(1, 50)).toInt().coerceIn(2, 100)

private fun outPath(wanted: String, format: String): String {
    val ext = if (format == "mp4") "mp4" else format
    val name = "media-" + System.currentTimeMillis() + "." + ext
    if (wanted.isNotBlank()) {
        val f = File(wanted)
        return if (f.isDirectory || wanted.endsWith("/")) File(f, name).absolutePath
        else f.absolutePath
    }
    val base = runCatching {
        Workspace.path()
    }
        .getOrDefault("")
        .ifBlank {
            File(Paths.ensure(), "media").also { it.mkdirs() }.absolutePath
        }
    val dir = File(base, "media").also { it.mkdirs() }
    return File(dir, name).absolutePath
}

private fun humanSize(bytes: Long): String =
    when {
        bytes >= 1_048_576 -> String.format("%.1f MB", bytes / 1_048_576.0)
        bytes >= 1024 -> String.format("%.1f KB", bytes / 1024.0)
        else -> "$bytes B"
    }
