/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-21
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
import b.ai.device.model.Model3dConf
import b.ai.device.model.Model3dEnv
import b.ai.device.shell.local.Linux
import b.ai.native.model.ModelKernel
import java.io.File
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject
import b.ai.agent.tool.ToolOutcome

internal fun modelEngine(raw: String): String? {
    val s = raw.trim().lowercase(Locale.ROOT)
    return if (s in Model3dEnv.IDS) s else null
}

internal fun modelFormat(raw: String, engine: String): String? {
    val s = raw.trim().lowercase(Locale.ROOT)
    val allowed = Model3dEnv.engine(engine)?.formats ?: return null
    if (s.isEmpty()) return allowed.first()
    return if (s in allowed) s else null
}

internal fun model3d(args: JSONObject): ToolOutcome {
    if (!Model3dConf.ready()) {
        return ToolOutcome(false, "建模工具已在设置里关闭：设置 → 扩展 → 工具集 → 建模", Route.SANDBOX)
    }
    val action = args.optString("action").trim().lowercase(Locale.ROOT).ifEmpty { "engines" }
    return when (action) {
        "engines" -> modelEngines()
        "install" -> modelInstall(args)
        "run" -> modelRun(args)
        else -> ToolOutcome(false, "不认识的 action：$action（engines / install / run）", Route.SANDBOX)
    }
}

private fun modelEngines(): ToolOutcome {
    val cfg = Model3dConf.load()
    val sb = StringBuilder("建模引擎状态：\n")
    for (e in Model3dEnv.ENGINES) {
        val ok = e.present()
        sb.append(if (ok) "✔ " else "✘ ").append(e.id).append(" · ").append(e.name)
        if (e.id != Model3dEnv.MESH) sb.append("（").append(e.sizeText).append("）")
        sb.append("：").append(e.hint).append('\n')
    }
    val carap = if (Linux.installed()) "" else "\n注意：Ubuntu 环境还没装，外部引擎装不上：设置 → 扩展 → Linux 环境 里先点安装。"
    sb.append("\n默认引擎：").append(cfg.defaultEngine)
    sb.append("\n装引擎用 action=install + engine；建模用 action=run + engine + script。")
    sb.append(carap)
    return ToolOutcome(true, sb.toString(), Route.SANDBOX)
}

private fun modelInstall(args: JSONObject): ToolOutcome {
    val raw = args.optString("engine").trim()
    if (raw.isEmpty()) {
        return ToolOutcome(
            false,
            "install 需要 engine：${Model3dEnv.OPTIONAL.joinToString(" / ")}",
            Route.SANDBOX,
        )
    }
    val id =
        modelEngine(raw)
            ?: return ToolOutcome(
                false,
                "不认识的引擎：$raw（可选 ${Model3dEnv.IDS.joinToString(" / ")}）",
                Route.SANDBOX,
            )
    val e = Model3dEnv.engine(id)!!
    if (id == Model3dEnv.MESH) {
        return ToolOutcome(true, "内建网格引擎不需要安装，直接用 action=run + engine=mesh。", Route.SANDBOX)
    }
    if (!Linux.installed()) {
        return ToolOutcome(false, "Ubuntu 环境还没装：设置 → 扩展 → Linux 环境 里先点安装，再回来装 $id。", Route.SANDBOX)
    }
    if (e.present()) {
        return ToolOutcome(true, "${e.name} 已装好，可以直接 action=run + engine=$id。", Route.SANDBOX)
    }
    val r = Model3dEnv.install(id)
    val tail = r.out.trim().lines().takeLast(12).joinToString("\n")
    if (!r.ok) {
        return ToolOutcome(false, "${e.name} 安装失败（退出码 ${r.code}）：\n$tail", Route.SANDBOX)
    }
    if (!e.present()) {
        return ToolOutcome(false, "${e.name} 安装命令返回了 0，但探针还是没找到它：\n$tail", Route.SANDBOX)
    }
    return ToolOutcome(
        true,
        "${e.name} 安装完成：\n$tail\n可用格式：${e.formats.joinToString(" / ")}",
        Route.SANDBOX,
    )
}

private fun modelRun(args: JSONObject): ToolOutcome {
    val raw = args.optString("engine").trim()
    val id =
        if (raw.isEmpty()) Model3dEnv.pickDefault(Model3dConf.load().defaultEngine)
        else
            modelEngine(raw)
                ?: return ToolOutcome(
                    false,
                    "不认识的引擎：$raw（可选 ${Model3dEnv.IDS.joinToString(" / ")}）",
                    Route.SANDBOX,
                )
    val e = Model3dEnv.engine(id)!!
    if (!e.present()) {
        return ToolOutcome(
            false,
            "$id 引擎还没装：先 action=install + engine=$id（${e.sizeText}），或改用已装好的引擎。",
            Route.SANDBOX,
        )
    }
    val fmtWanted = args.optString("format").trim()
    val fmt =
        modelFormat(fmtWanted, id)
            ?: return ToolOutcome(
                false,
                "格式不支持：$fmtWanted（$id 可用 ${e.formats.joinToString(" / ")}）",
                Route.SANDBOX,
            )
    val out = modelOutPath(args.optString("out").trim(), fmt)
    // An existing source model can be imported, a missing one is reported before any engine boots
    val inPath = modelInPath(args.optString("path"))
    if (inPath is Import.Missing) {
        return ToolOutcome(false, "要导入的源模型不存在：${inPath.path}", Route.SANDBOX)
    }
    val src = (inPath as? Import.Found)?.path
    return when (id) {
        Model3dEnv.MESH -> runMesh(args, fmt, out)
        Model3dEnv.BLENDER -> runBlender(args, out, src)
        Model3dEnv.OPENSCAD -> runOpenscad(args, fmt, out, src)
        Model3dEnv.CADQUERY -> runCadquery(args, out, src)
        else -> ToolOutcome(false, "引擎 $id 没有执行器", Route.SANDBOX)
    }
}

// Outcome of reading the optional path argument, only blender, cadquery and openscad import
private sealed interface Import {
    data object None : Import

    data class Found(val path: String) : Import

    data class Missing(val path: String) : Import
}

// Resolves the optional path argument against the current workspace, blank means no import
private fun modelInPath(raw: String): Import {
    val t = raw.trim().trim('"').trim('\'')
    if (t.isEmpty()) return Import.None
    val p = Workspace.resolve(t)
    return if (File(p).isFile) Import.Found(p) else Import.Missing(p)
}

private fun runMesh(args: JSONObject, fmt: String, out: String): ToolOutcome {
    if (!ModelKernel.available) {
        return ToolOutcome(false, "建模内核没编进这个 ABI（只支持 arm64-v8a），换个 64 位设备或装通用包。", Route.SANDBOX)
    }
    val ops =
        modelOps(args)
            ?: return ToolOutcome(false, "mesh 需要 ops（建模指令数组）或 script（JSON 指令数组）", Route.SANDBOX)
    val session = ModelKernel.open()
    if (!session.opened) return ToolOutcome(false, "建模会话开不起来（内存不够？）", Route.SANDBOX)
    return session.use {
        val reply = session.run(ops)
        if (!reply.optBoolean("ok", false)) {
            return@use ToolOutcome(
                false,
                "建模指令失败：${reply.optString("err").ifBlank { "内核拒绝了这个 op 列表" }}",
                Route.SANDBOX,
            )
        }
        val bytes =
            session.export(fmt)
                ?: return@use ToolOutcome(false, "导出 $fmt 失败：网格是空的，先来一条 box 之类的指令", Route.SANDBOX)
        val target = File(out)
        target.parentFile?.mkdirs()
        runCatching { target.writeBytes(bytes) }
            .getOrElse {
                return@use ToolOutcome(false, "写文件失败：${it.message}", Route.SANDBOX)
            }
        val tris = reply.optInt("tris", 0)
        ToolOutcome(
            true,
            "已用内建网格引擎生成 $fmt：$tris 个三角形，${humanSize(bytes.size.toLong())}\n${target.absolutePath}",
            Route.SANDBOX,
        )
    }
}

private fun runBlender(args: JSONObject, out: String, inPath: String?): ToolOutcome {
    val src = args.optString("script")
    if (src.isBlank())
        return ToolOutcome(false, "blender 需要 script（Python 脚本，用 bpy）", Route.SANDBOX)
    val run = writeRunner(src)
    if (!run.ok) return ToolOutcome(false, "脚本写不进去：${run.out.take(300)}", Route.SANDBOX)
    val cmd =
        "BAI_OUT='${out.replace("'", "'\\''")}' BAI_SRC='${run.outFile}' BAI_IN='${inPath.orEmpty().replace("'", "'\\''")}' " +
            "blender -b --python '${run.wrapperFile}' 2>&1 | tail -40"
    val r = Linux.run(cmd, 1_200_000L)
    return finishEngine("Blender", out, r.ok, r.out)
}

private fun runOpenscad(args: JSONObject, fmt: String, out: String, inPath: String?): ToolOutcome {
    val src = args.optString("script")
    if (src.isBlank()) return ToolOutcome(false, "openscad 需要 script（.scad 源码）", Route.SANDBOX)
    val name = "model-" + System.currentTimeMillis()
    // OpenSCAD has no variable for an imported file, so the import is prepended to the source
    val body = if (inPath == null) src else "import(\"$inPath\");\n$src"
    val w = Linux.writeGuest("root/bai-model/$name.scad", body)
    if (!w.ok) return ToolOutcome(false, "脚本写不进去：${w.out.take(300)}", Route.SANDBOX)
    val cmd = "openscad -o '$out' '/root/bai-model/$name.scad' 2>&1 | tail -20"
    val r = Linux.run(cmd, 900_000L)
    return finishEngine("OpenSCAD", out, r.ok, r.out)
}

private fun runCadquery(args: JSONObject, out: String, inPath: String?): ToolOutcome {
    val src = args.optString("script")
    if (src.isBlank())
        return ToolOutcome(false, "cadquery 需要 script（Python 脚本，用 cadquery）", Route.SANDBOX)
    val run = writeRunner(src)
    if (!run.ok) return ToolOutcome(false, "脚本写不进去：${run.out.take(300)}", Route.SANDBOX)
    val cmd =
        "BAI_OUT='${out.replace("'", "'\\''")}' BAI_SRC='${run.outFile}' BAI_IN='${inPath.orEmpty().replace("'", "'\\''")}' " +
            "/root/cqenv/bin/python '${run.wrapperFile}' 2>&1 | tail -40"
    val r = Linux.run(cmd, 1_200_000L)
    return finishEngine("CadQuery", out, r.ok, r.out)
}

private fun finishEngine(name: String, out: String, ok: Boolean, log: String): ToolOutcome {
    val tail = log.trim().lines().takeLast(8).joinToString("\n")
    val f = File(out)
    if (!ok || !f.isFile || f.length() == 0L) {
        val why = if (ok) "进程正常退出但产物没落盘（脚本里要把结果写到 out_path）" else "脚本执行失败"
        return ToolOutcome(false, "$name $why：\n$tail", Route.SANDBOX)
    }
    return ToolOutcome(
        true,
        "$name 已生成 ${f.length().let { humanSize(it) }}\n${f.absolutePath}\n$tail",
        Route.SANDBOX,
    )
}

private data class Runner(
    val ok: Boolean,
    val out: String,
    val wrapperFile: String,
    val outFile: String,
)

private fun writeRunner(src: String): Runner {
    val id = "model-" + System.currentTimeMillis()
    val user = "/root/bai-model/$id.py"
    val wrap = "/root/bai-model/$id-run.py"
    val w1 = Linux.writeGuest("root/bai-model/$id.py", src)
    if (!w1.ok) return Runner(false, w1.out, wrap, user)
    val body =
        """
        |import os
        |out_path = os.environ.get("BAI_OUT", "")
        |in_path = os.environ.get("BAI_IN", "")
        |src_path = os.environ.get("BAI_SRC", "")
        |with open(src_path, "r", encoding="utf-8") as fh:
        |    code = fh.read()
        |exec(compile(code, "user_script.py", "exec"), {"__name__": "__main__", "__file__": src_path, "out_path": out_path, "in_path": in_path})
        |"""
            .trimMargin()
    val w2 = Linux.writeGuest("root/bai-model/$id-run.py", body)
    return Runner(w2.ok, w2.out, wrap, user)
}

private fun modelOps(args: JSONObject): List<JSONObject>? {
    val raw: Any? = args.opt("ops")
    val arr: JSONArray? =
        when (raw) {
            is JSONArray -> raw
            is String -> runCatching { JSONArray(raw.trim()) }.getOrNull()
            else -> null
        }
            ?: run {
                val s = args.optString("script").trim()
                if (s.startsWith("[")) runCatching { JSONArray(s) }.getOrNull() else null
            }
    if (arr == null || arr.length() == 0) return null
    val list = ArrayList<JSONObject>(arr.length())
    for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: return null
        list.add(o)
    }
    return list
}

private fun modelOutPath(wanted: String, ext: String): String {
    val name = "model-" + System.currentTimeMillis() + "." + ext
    if (wanted.isNotBlank()) {
        val f = File(wanted)

        if (f.isAbsolute && (wanted.startsWith("/storage/") || wanted.startsWith("/sdcard/"))) {
            return if (f.isDirectory || wanted.endsWith("/")) File(f, name).absolutePath
            else f.absolutePath
        }
        val dir = File(wsRoot()).also { it.mkdirs() }
        return File(dir, f.name.ifBlank { name }).absolutePath
    }
    val dir = File(wsRoot()).also { it.mkdirs() }
    return File(dir, name).absolutePath
}

private fun wsRoot(): String {
    val base = runCatching {
        Workspace.path()
    }
        .getOrDefault("")
        .ifBlank {
            File(Paths.ensure(), "model").absolutePath
        }
    return File(base, "model").absolutePath
}

private fun humanSize(bytes: Long): String =
    when {
        bytes >= 1_048_576 -> String.format("%.1f MB", bytes / 1_048_576.0)
        bytes >= 1024 -> String.format("%.1f KB", bytes / 1024.0)
        else -> "$bytes B"
    }