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

/**
 * File: ViewExec.kt
 * Purpose: Executor of the svg_view tool, turns one SVG or HTML source into a PNG the model can see.
 *
 * The tool only decides where the source comes from and where the picture lands. The actual
 * rasterising lives in the device layer so both halves stay testable: SvgRender draws with
 * androidsvg off screen, PageShot paints through a private WebView host for HTML.
 */

package b.ai.agent.tool.exec.view

import b.ai.App
import b.ai.agent.tool.ToolOutcome
import b.ai.core.data.io.store.Layout
import b.ai.core.model.chat.Route
import b.ai.device.fs.Workspace
import b.ai.device.view.PageShot
import b.ai.device.view.SvgRender
import java.io.File
import java.util.Locale
import org.json.JSONObject

// Actions the tool understands, an unknown one is reported back instead of guessed
internal val VIEW_ACTIONS = listOf("svg", "html")

// Viewport modes of the HTML path, phone keeps the device width, pc asks for a desktop layout
internal val VIEW_MODES = listOf("phone", "pc")

/** Picks the action from the explicit argument first, then from the file extension */
internal fun viewActionOf(raw: String, path: String): String? {
    val t = raw.trim().lowercase(Locale.ROOT)
    if (t.isNotEmpty()) return if (t in VIEW_ACTIONS) t else null
    val ext = path.substringAfterLast('.', "").lowercase(Locale.ROOT)
    return when (ext) {
        "svg" -> "svg"
        "html", "htm", "xhtml" -> "html"
        else -> null
    }
}

/** Normalises the mode argument, a blank one means the phone viewport */
internal fun viewModeOf(raw: String): String {
    val t = raw.trim().lowercase(Locale.ROOT)
    return if (t in VIEW_MODES) t else "phone"
}

/** Where a rendered PNG goes, an explicit absolute path wins and the shot folder is the fallback */
internal fun viewOutPath(wanted: String, stamp: Long = System.currentTimeMillis()): String {
    val name = "view-" + stamp + ".png"
    val t = wanted.trim()
    if (t.isNotEmpty() && t.startsWith("/")) {
        val f = File(t)
        return if (f.isDirectory || t.endsWith("/")) File(f, name).absolutePath else f.absolutePath
    }
    val dir = Layout.dir(App.self, Layout.SHOT).also { runCatching { it.mkdirs() } }
    return File(dir, if (t.isEmpty()) name else t.substringAfterLast('/')).absolutePath
}

internal fun viewTool(args: JSONObject): ToolOutcome {
    val raw = args.optString("path").trim().trim('"').trim('\'')
    if (raw.isEmpty()) {
        return ToolOutcome(false, "path 必填：给一个 .svg 或 .html 文件的路径", Route.SANDBOX)
    }
    val path = Workspace.resolve(raw)
    val src = File(path)
    if (!src.isFile) {
        return ToolOutcome(false, "文件不存在：$path（先写文件，再渲染）", Route.SANDBOX)
    }
    val action =
        viewActionOf(args.optString("action"), path)
            ?: return ToolOutcome(
                false,
                "认不出要渲染什么：$path。用 action=svg 或 action=html 指明，或者把扩展名写对",
                Route.SANDBOX,
            )
    val out = File(viewOutPath(args.optString("out")))
    return when (action) {
        "svg" -> renderSvg(src, out, args)
        else -> renderHtml(src, out, args)
    }
}

// SVG path, androidsvg handles the whole document off screen, no WebView in the loop
private fun renderSvg(src: File, out: File, args: JSONObject): ToolOutcome {
    val bytes =
        runCatching { src.readBytes() }.getOrNull()
            ?: return ToolOutcome(false, "读不到源文件：${src.absolutePath}", Route.SANDBOX)
    val maxSide = args.optInt("max_side", SvgRender.MAX_SIDE).coerceIn(64, SvgRender.MAX_SIDE)
    val r = SvgRender.render(bytes, out, maxSide)
    if (!r.ok) return ToolOutcome(false, r.text, Route.SANDBOX)
    return ToolOutcome(true, r.text + "\n源文件: " + src.absolutePath, Route.SANDBOX)
}

// HTML path, the private WebView host paints one page and hands back a bitmap
private fun renderHtml(src: File, out: File, args: JSONObject): ToolOutcome {
    val html =
        runCatching { src.readText(Charsets.UTF_8) }.getOrNull()
            ?: return ToolOutcome(false, "读不到源文件：${src.absolutePath}", Route.SANDBOX)
    if (html.isBlank()) {
        return ToolOutcome(false, "文件是空的：${src.absolutePath}", Route.SANDBOX)
    }
    val mode = viewModeOf(args.optString("mode"))
    val waitMs = args.optInt("wait_ms", 8000).toLong().coerceIn(500L, 30_000L)
    val tall = args.optBoolean("tall", true)
    val r = PageShot.render(html, out, mode == "pc", waitMs, tall)
    if (!r.ok) return ToolOutcome(false, r.text, Route.SANDBOX)
    return ToolOutcome(true, r.text + "\n源文件: " + src.absolutePath, Route.SANDBOX)
}

// Turns a byte count into the short form the reply shows, same phrasing as the media tool
internal fun viewSizeText(bytes: Long): String =
    when {
        bytes >= 1_048_576 -> String.format(Locale.ROOT, "%.1f MB", bytes / 1_048_576.0)
        bytes >= 1024 -> String.format(Locale.ROOT, "%.1f KB", bytes / 1024.0)
        else -> "$bytes B"
    }