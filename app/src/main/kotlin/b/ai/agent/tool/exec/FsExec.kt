/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-15
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * File reading, writing, archive and scaffolding tools.
 *
 * These are the implementations behind the tool names. Every function is top level
 * internal so the facade can dispatch to them and helpers stay reachable across the
 * exec files without routing everything through the Tools object.
 */

package b.ai.agent.tool

import b.ai.core.dev.proj.AndroidProject
import b.ai.core.dev.proj.ProjMode
import b.ai.core.dev.proj.ProjVersions
import b.ai.core.model.chat.Route
import b.ai.device.fs.FileOps
import b.ai.net.api.llm.text
import org.json.JSONObject

/** 重构四件套分发：ws 留空就用当前工作区，结果里带着 .docs 落地文件说明 */
internal fun refactorTool(name: String, args: JSONObject): ToolOutcome {
    val ws = args.optString("ws").trim()
    val r = when (name) {
        Tools.REF_SCAN -> b.ai.core.misc.refactor.Refactor.scan(ws)
        Tools.REF_REFS -> b.ai.core.misc.refactor.Refactor.refs(ws, args.optString("target"))
        Tools.REF_DEPS -> b.ai.core.misc.refactor.Refactor.deps(ws, args.optString("file"))
        else -> b.ai.core.misc.refactor.Refactor.plan(ws, args.optString("mode"), args.optString("note"))
    }
    return ToolOutcome(r.ok, r.text, Route.SANDBOX)
} //重构四件套

// Backup snapshots: list / show / restore, all implemented in Extra.
internal fun backup(a: JSONObject): ToolOutcome {
    val r = Extra.backup(
        a.optString("action", "list"), a.optString("id"),
        a.optString("path"), a.optString("kind"), a.optInt("limit", 20)
    )
    return ToolOutcome(r.ok, r.text, Route.SANDBOX)
} //backup tool

/**
 * Scaffold a standard Android project.
 *
 * Mode falls back to Kotlin when the caller sends an unknown value; an occupied target
 * directory is refused so a real project is never overwritten by a scaffold.
 */
internal fun proj(a: JSONObject): ToolOutcome {
    val path = a.optString("path").trim()
    if (path.isBlank()) return ToolOutcome(false, "需要 path：项目建在哪个目录", Route.SANDBOX)
    val rawMode = a.optString("mode", ProjMode.KOTLIN.id).trim()
    val mode = ProjMode.of(rawMode) ?: ProjMode.KOTLIN
    val versions = ProjVersions().withOverrides(a.optString("versions"))
    if (AndroidProject.occupied(path)) {
        return ToolOutcome(
            false,
            "目标目录已经有 Android 工程（app/build.gradle.kts 存在）：$path\n" +
                "换一个空目录，或先自己清掉旧工程再生成。",
            Route.SANDBOX
        )
    }
    val r = AndroidProject.create(path, a.optString("name"), a.optString("package"), mode, versions)
    val head = if (ProjMode.of(rawMode) == null) "mode=$rawMode 不认识，已按 kotlin 处理\n" else ""
    return ToolOutcome(r.ok, head + r.text, FileOps.info(r.root).route)
} //scaffold tool

/** 压缩 / 解压：action 分流，未给输出路径就按源路径推导 */
internal fun zipOp(a: JSONObject): ToolOutcome {
    val act = a.optString("action", "zip").lowercase()
    if (act == "unzip") {
        val z = a.optString("path").trim()
        if (z.isEmpty()) return ToolOutcome(false, "unzip 需要 path（zip 文件路径）", Route.SANDBOX)
        val to = a.optString("to").trim()
            .ifEmpty { z.removeSuffix(".zip").removeSuffix(".ZIP") + "_unzip" }
        return FileOps.unzip(z, to).toOutcome()
    }
    val paths = a.optString("paths").trim()
    if (paths.isEmpty()) return ToolOutcome(false, "zip 需要 paths（要打包的路径，逗号分隔）", Route.SANDBOX)
    val out = a.optString("out").trim().ifEmpty {
        paths.split(',').first().trim().trimEnd('/') + ".zip"
    }
    return FileOps.zip(paths, out).toOutcome()
} //压缩解压
