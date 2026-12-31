/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23 08:52:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Executor of the PLC drawing tool.
 *
 * The argument parsing is split from the rendering so both halves stay testable: [plcParseOps]
 * turns the loose shapes the model sends into op objects, [plcRender] builds the SVG text from
 * fully read parameters, and the entry point only decides where the file lands.
 */

package b.ai.agent.tool.exec.device

import b.ai.core.cfg.io.Paths
import b.ai.core.model.chat.Route
import b.ai.device.draw.PlcSheet
import b.ai.device.draw.PlcSvg
import b.ai.device.fs.Workspace
import java.io.File
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject
import b.ai.agent.tool.ToolOutcome
import b.ai.agent.tool.exec.net.rail

/** Sheet defaults of one call, everything optional apart from the op list */
internal fun plcSheetOf(args: JSONObject): PlcSheet =
    PlcSheet(
        width = args.optDouble("width", 297.0).toFloat(),
        height = args.optDouble("height", 210.0).toFloat(),
        title = args.optString("title").trim(),
        code = args.optString("code").trim(),
        author = args.optString("author").trim(),
        date = args.optString("date").trim(),
        grid = args.optBoolean("grid", false),
    )

/**
 * Read the op list from either a JSON array or a JSON string. A blank argument yields an empty
 * list, which is still a valid empty drawing, while unparsable text yields null so the caller can
 * report the syntax problem instead of drawing a blank sheet.
 */
internal fun plcParseOps(args: JSONObject): List<JSONObject>? {
    val raw: Any? = args.opt("ops")
    val arr: JSONArray? =
        when (raw) {
            is JSONArray -> raw
            is JSONObject -> JSONArray().put(raw)
            is String -> {
                val t = raw.trim()
                if (t.isEmpty()) return emptyList()
                runCatching { JSONArray(t) }.getOrNull()
                    ?: runCatching { JSONArray().put(JSONObject(t)) }.getOrNull()
            }
            else -> null
        }
    if (arr == null) return null
    val list = ArrayList<JSONObject>(arr.length())
    for (i in 0 until arr.length()) {
        list.add(arr.optJSONObject(i) ?: JSONObject())
    }
    return list
}

/** Render one sheet from the parsed ops, the pure half of the tool */
internal fun plcRender(sheet: PlcSheet, ops: List<JSONObject>): b.ai.device.draw.PlcOut =
    PlcSvg.render(sheet, ops)

/** Where an SVG goes: an explicit absolute path wins, otherwise the workspace draw folder */
internal fun plcOutPath(wanted: String, stamp: Long = System.currentTimeMillis()): String {
    val name = "plc-" + stamp + ".svg"
    val t = wanted.trim()
    if (t.isNotEmpty() && t.startsWith("/") && (t.startsWith("/storage/") || t.startsWith("/sdcard/"))) {
        val f = File(t)
        return if (f.isDirectory || t.endsWith("/")) File(f, name).absolutePath else f.absolutePath
    }
    val base = runCatching { Workspace.path() }.getOrDefault("")
    val root = File(if (base.isBlank()) Paths.ensure().absolutePath else base, "draw")
    root.mkdirs()
    return File(root, if (t.isNotEmpty()) t.substringAfterLast('/') else name).absolutePath
}

internal fun plcDraw(args: JSONObject): ToolOutcome {
    val ops =
        plcParseOps(args)
            ?: return ToolOutcome(
                false,
                "ops 解析失败：要 JSON 数组，例如 [{\"op\":\"contact\",\"x\":40,\"y\":60,\"kind\":\"no\",\"tag\":\"KM1\"}]",
                Route.SANDBOX,
            )
    if (ops.isEmpty()) {
        return ToolOutcome(
            false,
            "ops 为空：至少给一条元素，例如 rail / wire / contact / coil / box / terminal / label",
            Route.SANDBOX,
        )
    }
    val sheet = plcSheetOf(args)
    val out = plcRender(sheet, ops)
    if (out.drawn == 0) {
        val unknown = ops.joinToString("、") { op ->
            val n = PlcSvg.opName(op).ifEmpty { "?" }
            if (n in PlcSvg.OPS) n else "$n（不认识）"
        }
        return ToolOutcome(
            false,
            "没有一条 op 能画：$unknown。可用 op：${PlcSvg.OPS.joinToString(" / ")}",
            Route.SANDBOX,
        )
    }
    val path = plcOutPath(args.optString("out"))
    val f = File(path)
    runCatching { f.parentFile?.mkdirs() }
        .getOrNull()
    val wrote =
        runCatching { f.writeText(out.svg, Charsets.UTF_8) }
            .fold(onSuccess = { true }, onFailure = { false })
    if (!wrote) {
        return ToolOutcome(false, "写 SVG 失败：$path（检查目录是否可写）", Route.SANDBOX)
    }
    val skipped =
        if (out.skipped > 0) "，${out.skipped} 条 op 被忽略（字段不全或 op 不认识）" else ""
    return ToolOutcome(
        true,
        "已生成 PLC 图纸 SVG：" +
            "${out.drawn} 个元素$skipped，${String.format(Locale.ROOT, "%.1f KB", f.length() / 1024.0)}\n" +
            f.absolutePath +
            "\n预览：点上面的文件卡片，或用 path/preview 打开该路径。",
        Route.SANDBOX,
    )
}