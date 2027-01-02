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

package b.ai.agent.tool.exec

import b.ai.App
import b.ai.agent.memory.Memory
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.secret.Secret
import b.ai.core.data.io.store.Layout
import b.ai.core.model.chat.Route
import b.ai.core.model.chat.WorkMode
import b.ai.core.plugin.skill.SkillFn
import b.ai.core.plugin.skill.SkillPacks
import b.ai.native.script.Dsl
import b.ai.native.script.Js
import b.ai.net.api.llm.text
import b.ai.ui.widget.base.tap
import org.json.JSONObject
import b.ai.agent.tool.ToolOutcome
import b.ai.agent.tool.Tools
import b.ai.agent.tool.exec.device.execShell
import b.ai.agent.tool.exec.net.httpRaw

internal fun jsRun(args: JSONObject): ToolOutcome {
    val code = args.optString("script")
    if (code.isBlank()) return ToolOutcome(false, "js 需要 script 参数", Route.SANDBOX)
    val ms = args.optInt("timeout", 15_000).coerceIn(1_000, 300_000)
    val r = Js.run(code, ms)
    return ToolOutcome(r.first, r.second, Route.SANDBOX)
}

internal fun jsTool(name: String, args: JSONObject): ToolOutcome? {
    if (!Js.has(name)) return null
    val r = Js.call(name, args)
    return ToolOutcome(r.first, r.second, Route.SANDBOX)
}

internal fun skillRead(key: String): ToolOutcome {
    val p = SkillPacks.pack(key) ?: return ToolOutcome(false, "没有这个技能：$key", Route.SANDBOX)
    val fns =
        p.funcs.joinToString("\n") { f ->
            " - ${f.name}(${f.params.keys.joinToString(", ")})" +
                if (f.bad.isEmpty()) "" else " ←包有问题：${f.bad}"
        }
    val sb = StringBuilder()
    sb.append("# ").append(p.name.ifBlank { p.id }).append("（").append(p.id).append("）\n")
    if (p.desc.isNotBlank()) sb.append(p.desc).append('\n')
    if (fns.isNotBlank()) sb.append("函数：\n").append(fns).append('\n')
    if (p.dir.isNotBlank()) sb.append("目录：").append(p.dir).append('\n')
    sb.append('\n').append(p.readme.take(6000))
    return ToolOutcome(true, sb.toString().trim(), Route.SANDBOX)
}

internal fun skillExec(f: SkillFn, args: JSONObject): ToolOutcome {
    if (f.bad.isNotEmpty()) return ToolOutcome(false, "技能包校验没过：${f.bad}", Route.SANDBOX)
    val vals = LinkedHashMap<String, String>()
    f.params.forEach { (k, _) ->
        val v = args.optString(k, "")
        if (v.isEmpty()) return ToolOutcome(false, "缺少参数 $k（${f.name}）", Route.SANDBOX)
        vals[k] = v
    }
    val (ok, out) = Dsl.render(f.body, f.kind, f.params, Secret.all(), vals)
    if (!ok) return ToolOutcome(false, "技能模板校验失败：$out", Route.SANDBOX)
    if (f.kind == "http") return httpRaw(out)
    val lines = out.lines().map { it.trim() }.filter { it.isNotEmpty() }
    if (lines.isEmpty()) return ToolOutcome(false, "插值后没有可执行命令", Route.SANDBOX)
    val sb = StringBuilder()
    var route = Route.SANDBOX
    for (l in lines) {
        val o = execShell(l)
        route = o.route
        sb.append(o.text).append('\n')
        if (!o.ok) return ToolOutcome(false, sb.toString().trim(), route)
    }
    return ToolOutcome(true, sb.toString().trim(), route)
}

internal fun memorySave(args: JSONObject): ToolOutcome {
    val t = args.optString("text").trim()
    if (t.isEmpty()) return ToolOutcome(false, "memory_save 需要 text 参数", Route.SANDBOX)
    val ok = Memory.add(t, "")
    return if (ok) ToolOutcome(true, "已记住：$t", Route.SANDBOX)
    else ToolOutcome(true, "这条已经记过了：$t", Route.SANDBOX)
}

internal fun memorySearch(args: JSONObject): ToolOutcome {
    val q = args.optString("query").trim()
    if (q.isEmpty()) return ToolOutcome(false, "memory_search 需要 query 参数", Route.SANDBOX)
    val total = Memory.rows.size
    if (total == 0) return ToolOutcome(true, "永久记忆是空的，没有可查的内容。", Route.SANDBOX)
    val limit = args.optInt("limit", 20)
    val hit = Memory.search(q, limit)
    if (hit.isEmpty()) {
        return ToolOutcome(
            true,
            "没有匹配「$q」的记忆（共 $total 条）。换个说法或拆成更短的关键词再试；确实没记过就说明该问用户了。",
            Route.SANDBOX,
        )
    }
    val sb = StringBuilder("命中 ${hit.size} 条（共 $total 条记忆，按相关度排序）：\n")
    hit.forEach { sb.append("[id=").append(it.id).append("] ").append(it.text).append('\n') }
    return ToolOutcome(true, sb.toString().trimEnd(), Route.SANDBOX)
}

internal fun memoryDelete(args: JSONObject): ToolOutcome {
    val id = args.optLong("id", 0L)
    if (id > 0L) {
        val hit =
            Memory.rows.firstOrNull { it.id == id }
                ?: return ToolOutcome(false, "没有 id=$id 的记忆，先用 memory_search 查一下 id", Route.SANDBOX)
        Memory.delete(id)
        return ToolOutcome(
            true,
            "已删除 [id=$id] ${hit.text}（还剩 ${Memory.rows.size} 条）",
            Route.SANDBOX,
        )
    }
    val q = args.optString("query").trim()
    if (q.isEmpty()) return ToolOutcome(false, "memory_delete 需要 id 或 query 参数", Route.SANDBOX)
    val total = Memory.rows.size
    if (total == 0) return ToolOutcome(true, "永久记忆是空的，没有可删的内容。", Route.SANDBOX)
    val hit = Memory.search(q, 50)
    if (hit.isEmpty()) return ToolOutcome(true, "没有匹配「$q」的记忆（共 $total 条），无需删除。", Route.SANDBOX)
    if (hit.size > 1) {
        val sb = StringBuilder("「$q」命中 ${hit.size} 条，没有直接删，避免误删。确认删哪几条后按 id 逐条调用：\n")
        hit.forEach { sb.append("[id=").append(it.id).append("] ").append(it.text).append('\n') }
        return ToolOutcome(true, sb.toString().trimEnd(), Route.SANDBOX)
    }
    Memory.delete(hit[0].id)
    return ToolOutcome(
        true,
        "已删除 [id=${hit[0].id}] ${hit[0].text}（还剩 ${Memory.rows.size} 条）",
        Route.SANDBOX,
    )
}

internal fun screen(a: JSONObject): ToolOutcome {
    val act = a.optString("action", "see").lowercase()
    if (act == "start" || act == "begin") {
        val given = a.optString("text").trim()
        val t = given.ifEmpty {
            b.ai.App.self.getString(b.ai.R.string.ag_capsule_fmt, Tools.label(Tools.SCREEN))
        }
        b.ai.device.sys.a11y.A11y.quietReset()
        // The pinned capsule follows the same preference as the transient running capsule
        if (Cfg.toolCapsule) {
            b.ai.device.sys.host.Capsule.begin(t)
        }
        return ToolOutcome(
            true,
            if (Cfg.toolCapsule) "胶囊已常驻：「$t」。接着一步步操作，全部做完再调 screen action=quiet 收起。"
            else "悬浮胶囊已在设置里关闭，本次不常驻显示。接着一步步操作，全部做完再调 screen action=quiet 收尾。",
            Route.SANDBOX,
        )
    }
    if (act == "quiet" || act == "stop" || act == "end") {
        b.ai.device.sys.a11y.A11y.quietReset()
        b.ai.device.sys.host.Capsule.end()
        return ToolOutcome(true, "胶囊已收起。", Route.SANDBOX)
    }
    if (!b.ai.device.sys.a11y.A11y.ready()) {
        b.ai.device.sys.a11y.A11y.askPerm()
        return ToolOutcome(
            false,
            "无障碍服务没开，屏幕操作跑不通。已经给用户弹了引导弹窗，等用户开启后再试。" +
                "现在也可以改用 exec_shell（uiautomator dump / input tap / screencap），但那需要 Shizuku 或 Root。",
            Route.SANDBOX,
        )
    }
    val t =
        when (act) {
            "see",
            "shot2" ->
                b.ai.device.sys.a11y.A11y.dump(400, a.optBoolean("all", false)) +
                    "\n截图: " +
                    b.ai.device.sys.a11y.A11y.shot(shotFile())
            "tree",
            "dump" -> b.ai.device.sys.a11y.A11y.dump(400, a.optBoolean("all", false))
            "shot",
            "screenshot" -> "截图: " + b.ai.device.sys.a11y.A11y.shot(shotFile())
            "tap",
            "click" -> b.ai.device.sys.a11y.A11y.tap(a.optInt("x", -1), a.optInt("y", -1))
            "long",
            "longpress" ->
                b.ai.device.sys.a11y.A11y.longPress(
                    a.optInt("x", -1),
                    a.optInt("y", -1),
                    a.optInt("dur", 800).toLong(),
                )
            "swipe" ->
                b.ai.device.sys.a11y.A11y.swipe(
                    a.optInt("x", -1),
                    a.optInt("y", -1),
                    a.optInt("x2", -1),
                    a.optInt("y2", -1),
                    a.optInt("dur", 300).toLong(),
                )
            "text",
            "input" -> b.ai.device.sys.a11y.A11y.input(a.optString("text"))
            "key" -> b.ai.device.sys.a11y.A11y.global(a.optString("key", "back"))
            "launch",
            "open" -> launchApp(a.optString("app"))
            "apps",
            "list" -> apps(a.optString("app"))
            else ->
                "不支持的 action：$act（可用 see / tree / shot / tap / long / swipe / text / key / launch / apps / start / quiet）"
        }
    val bad = listOf("未开启", "失败", "不支持", "拿不到", "无效", "熄的", "锁屏", "超出屏幕").any { t.contains(it) }
    return ToolOutcome(!bad, t, Route.SANDBOX)
}

internal fun shotFile(): java.io.File =
    java.io.File(
        Layout.dir(b.ai.App.self, Layout.SHOT),
        "shot-" + System.currentTimeMillis() + ".jpg",
    )

internal fun launchApp(key: String): String {
    val c = b.ai.App.self
    val k = key.trim()
    if (k.isEmpty()) return "缺少 app 参数：给包名（如 com.tencent.mm），不确定就先 action=apps"
    val pm = c.packageManager
    var i =
        if (k.contains('.')) runCatching { pm.getLaunchIntentForPackage(k) }.getOrNull() else null
    if (i == null) {
        val hit = runCatching {
            pm.getInstalledApplications(0).firstOrNull { app ->
                val label = runCatching { pm.getApplicationLabel(app).toString() }.getOrDefault("")
                label.contains(k, true) || app.packageName.contains(k, true)
            }
        }
            .getOrNull()
        i = hit?.let { runCatching { pm.getLaunchIntentForPackage(it.packageName) }.getOrNull() }
    }
    val intent = i ?: return "没找到这个应用：$k（用 action=apps 看能启动哪些）"
    val err = runCatching {
        c.startActivity(intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
    }
        .exceptionOrNull()
    if (err != null) return "启动失败：${err.message}"
    return "已启动 " + (intent.component?.packageName ?: k)
}

internal fun apps(filter: String): String {
    val pm = b.ai.App.self.packageManager
    val kw = filter.trim()
    val rows = runCatching {
        pm.getInstalledApplications(0)
            .mapNotNull { app ->
                runCatching { pm.getLaunchIntentForPackage(app.packageName) }.getOrNull()
                    ?: return@mapNotNull null
                val label = runCatching {
                    pm.getApplicationLabel(app).toString()
                }
                    .getOrDefault(app.packageName)
                if (
                    kw.isNotBlank() &&
                        !label.contains(kw, true) &&
                        !app.packageName.contains(kw, true)
                ) {
                    return@mapNotNull null
                }
                "$label → ${app.packageName}"
            }
            .sorted()
    }
        .getOrDefault(emptyList())
    if (rows.isEmpty()) return "没有匹配的可启动应用"
    val head = rows.take(120).joinToString("\n")
    return if (rows.size > 120) head + "\n（共 ${rows.size} 个，只列前 120）" else head
}

internal fun clip(a: JSONObject): ToolOutcome {
    val act = a.optString("action", "get").lowercase()
    val t =
        if (act == "set") b.ai.device.sys.probe.Device.clipSet(a.optString("text"))
        else b.ai.device.sys.probe.Device.clipGet()
    return ToolOutcome(!t.startsWith("失败"), t, Route.SANDBOX)
}

internal fun device(a: JSONObject): ToolOutcome {
    val act = a.optString("action").trim()
    if (act.isEmpty()) return ToolOutcome(false, "缺少 action（要执行哪个硬件动作）", Route.SANDBOX)
    val r = b.ai.device.sys.hw.Hw.run(act, a)
    val route =
        if (b.ai.device.sys.hw.Hw.appLevel(act)) Route.SANDBOX
        else
            when (Cfg.workMode) {
                WorkMode.ROOT -> Route.ROOT
                WorkMode.SHIZUKU -> Route.SHIZUKU
                WorkMode.NORMAL -> Route.SANDBOX
            }
    return ToolOutcome(r.ok, r.text, route)
}

internal fun mediaControl(a: JSONObject): ToolOutcome {
    val act = a.optString("action").trim()
    if (act.isEmpty())
        return ToolOutcome(
            false,
            "缺少 action（play / pause / stop / next / previous / volume / volume_up / volume_down / state）",
            Route.SANDBOX,
        )
    val r = b.ai.device.sys.hw.media.Media.run(act, a)
    val route =
        if (b.ai.device.sys.hw.media.Media.appLevel(act)) Route.SANDBOX
        else
            when (Cfg.workMode) {
                WorkMode.ROOT -> Route.ROOT
                WorkMode.SHIZUKU -> Route.SHIZUKU
                WorkMode.NORMAL -> Route.SANDBOX
            }
    return ToolOutcome(r.ok, r.text, route)
}

internal fun openLink(a: JSONObject): ToolOutcome {
    val act = a.optString("action", "url").lowercase()
    val t =
        if (act == "share") b.ai.device.sys.probe.Device.shareText(a.optString("text"))
        else b.ai.device.sys.probe.Device.openUrl(a.optString("url"))
    return ToolOutcome(!t.startsWith("失败"), t, Route.SANDBOX)
}

internal fun noti(a: JSONObject): ToolOutcome {
    val act = a.optString("action", "list").lowercase()
    if (act == "send") {
        val t = b.ai.device.sys.probe.Device.sendNoti(a.optString("title"), a.optString("text"))
        return ToolOutcome(!t.startsWith("失败"), t, Route.SANDBOX)
    }
    return ToolOutcome(
        true,
        b.ai.device.sys.probe.Device.notiList(a.optInt("limit", 30), a.optString("app")),
        Route.SANDBOX,
    )
}
