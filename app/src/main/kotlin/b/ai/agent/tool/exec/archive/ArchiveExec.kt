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

package b.ai.agent.tool.exec.archive

import b.ai.agent.tool.ToolOutcome
import b.ai.core.model.chat.Route
import b.ai.core.misc.state.ToolProgress
import b.ai.device.fs.Workspace
import b.ai.native.archive.SevenZip
import java.io.File
import org.json.JSONObject

// Archive creation and extraction backed by the bundled 7-Zip binary, which covers rar, rar5, 7z,
// zip, tar, xz, bz2 and gz including every encrypted variant. Both directions accept a password so
// password protected packages open and get created without any terminal tool installed

// Extensions the binary can open, the list drives the archive name strip when guessing output dirs
internal val ARCHIVE_EXT =
    listOf(
        ".tar.gz",
        ".tar.bz2",
        ".tar.xz",
        ".tgz",
        ".tbz2",
        ".txz",
        ".zip",
        ".rar",
        ".7z",
        ".tar",
        ".gz",
        ".bz2",
        ".xz",
        ".iso",
    )

// Maps an output extension to the 7-Zip format switch, empty means let the extension decide
internal fun formatOf(out: String): String {
    val n = out.lowercase()
    return when {
        n.endsWith(".tar.gz") || n.endsWith(".tgz") -> "gzip"
        n.endsWith(".tar.bz2") || n.endsWith(".tbz2") -> "bzip2"
        n.endsWith(".tar.xz") || n.endsWith(".txz") -> "xz"
        n.endsWith(".7z") -> "7z"
        n.endsWith(".zip") -> "zip"
        n.endsWith(".tar") -> "tar"
        else -> ""
    }
}

// Strips a known archive extension so the default extract folder sits next to the archive
internal fun stripExt(path: String): String {
    val low = path.lowercase()
    val hit = ARCHIVE_EXT.firstOrNull { low.endsWith(it) } ?: return path
    return path.dropLast(hit.length)
}

// Archive tool: action=list inspects an archive, extract unpacks it, create packs the given paths
internal fun archiveOp(args: JSONObject): ToolOutcome {
    val act = args.optString("action", "extract").trim().lowercase().ifEmpty { "extract" }
    val password = args.optString("password")
    if (!SevenZip.available()) {
        return ToolOutcome(
            false,
            "内置 7-Zip 不可用：安装包里没有解出 lib7zz.so，重装一次 APK 后再试。",
            Route.SANDBOX,
        )
    }
    return when (act) {
        "list" -> archiveList(args, password)
        "create", "zip", "compress" -> archiveCreate(args, password)
        else -> archiveExtract(args, password)
    }
}

private fun archiveList(args: JSONObject, password: String): ToolOutcome {
    val raw = args.optString("path").trim()
    if (raw.isEmpty()) return ToolOutcome(false, "list 需要 path（压缩包路径）", Route.SANDBOX)
    val f = File(Workspace.resolve(raw))
    if (!f.isFile) return ToolOutcome(false, "找不到压缩包：${f.absolutePath}", Route.SANDBOX)
    val r = SevenZip.list(f, password)
    if (!r.ok) {
        return ToolOutcome(false, "读取压缩包失败：${SevenZip.describe(r)}", Route.SANDBOX)
    }
    val names =
        r.out.lineSequence()
            .filter { it.startsWith("Path = ") }
            .map { it.removePrefix("Path = ").trim() }
            .filter { it.isNotEmpty() }
            .toList()
    val head =
        buildString {
            append("压缩包：").append(f.absolutePath).append('\n')
            append("体积：").append(f.length()).append(" 字节\n")
            append("条目：").append(names.size).append(" 个")
        }
    if (names.isEmpty()) return ToolOutcome(true, head + "\n（包内没有可见条目，可能需要密码）", Route.SANDBOX)
    val shown = names.take(60).joinToString("\n")
    val tail = if (names.size > 60) "\n… 还有 ${names.size - 60} 个条目" else ""
    return ToolOutcome(true, head + "\n" + shown + tail, Route.SANDBOX)
}

private fun archiveExtract(args: JSONObject, password: String): ToolOutcome {
    val raw = args.optString("path").trim()
    if (raw.isEmpty()) return ToolOutcome(false, "extract 需要 path（压缩包路径）", Route.SANDBOX)
    val src = File(Workspace.resolve(raw))
    if (!src.isFile) return ToolOutcome(false, "找不到压缩包：${src.absolutePath}", Route.SANDBOX)
    val toRaw = args.optString("to").trim().ifEmpty { stripExt(raw) + "_unzip" }
    val dst = File(Workspace.resolve(toRaw))
    val before = dst.list()?.size ?: 0
    val r = SevenZip.extract(src, dst, password)
    if (!r.ok) {
        val hint = if (r.out.contains("Wrong password", true)) "密码不对，或该压缩包没有加密" else SevenZip.describe(r)
        return ToolOutcome(false, "解压失败：$hint", Route.SANDBOX)
    }
    ToolProgress.emit(ToolProgress.Snap(100, 0L))
    val after = dst.list()?.size ?: 0
    val grew = (after - before).coerceAtLeast(0)
    val text =
        buildString {
            append("已解压：").append(src.absolutePath).append('\n')
            append("到：").append(dst.absolutePath).append('\n')
            append("顶层新增 ").append(grew).append(" 项")
            if (password.isNotEmpty()) append("，已使用提供密码")
        }
    return ToolOutcome(true, text, Route.SANDBOX)
}

private fun archiveCreate(args: JSONObject, password: String): ToolOutcome {
    val rawPaths = args.optString("paths").trim()
    if (rawPaths.isEmpty()) return ToolOutcome(false, "create 需要 paths（要打包的路径，英文逗号分隔）", Route.SANDBOX)
    val sources =
        rawPaths.split(Regex("[,，]"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { File(Workspace.resolve(it)) }
    val missing = sources.filterNot { it.exists() }
    if (missing.isNotEmpty()) {
        return ToolOutcome(false, "路径不存在：" + missing.joinToString("、") { it.absolutePath }, Route.SANDBOX)
    }
    val outRaw = args.optString("out").trim().ifEmpty { stripExt(sources.first().absolutePath) + ".zip" }
    val out = File(Workspace.resolve(outRaw))
    val fmt = formatOf(out.absolutePath)
    val r = SevenZip.create(out, sources, password, fmt)
    if (!r.ok) return ToolOutcome(false, "压缩失败：${SevenZip.describe(r)}", Route.SANDBOX)
    ToolProgress.emit(ToolProgress.Snap(100, 0L))
    val text =
        buildString {
            append("已打包 ").append(sources.size).append(" 个路径 → ").append(out.absolutePath).append('\n')
            append("体积：").append(out.length()).append(" 字节")
            if (fmt.isNotEmpty()) append("，格式 ").append(fmt)
            if (password.isNotEmpty()) append("，已加密码")
        }
    return ToolOutcome(true, text, Route.SANDBOX)
}