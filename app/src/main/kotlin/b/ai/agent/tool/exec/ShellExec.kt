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
 * Command execution, terminal session and SSH tools.
 *
 * These are the implementations behind the tool names. Every function is top level
 * internal so the facade can dispatch to them and helpers stay reachable across the
 * exec files without routing everything through the Tools object.
 */

package b.ai.agent.tool

import b.ai.App
import b.ai.core.cfg.app.AgentMode
import b.ai.core.cfg.app.Cfg
import b.ai.core.model.chat.Route
import b.ai.core.model.chat.WorkMode
import b.ai.device.fs.Workspace
import b.ai.device.shell.local.Linux
import b.ai.device.shell.local.Shell
import b.ai.device.shell.root.Root
import b.ai.device.shell.root.Shiz
import b.ai.device.shell.session.Term
import b.ai.device.sys.probe.Router
import b.ai.net.api.llm.text
import org.json.JSONObject

/** SSH 专用工具分发：每个动作一个独立工具名，远端路径转义全在 Ssh 里做 */
internal fun sshTool(name: String, args: JSONObject): ToolOutcome {
    fun need(v: String, what: String): ToolOutcome? =
        if (v.isBlank()) ToolOutcome(false, "$name 需要 $what 参数", Route.SANDBOX) else null
    fun out(r: b.ai.device.shell.local.ShellResult) =
        ToolOutcome(r.ok, r.out.ifBlank { if (r.ok) "完成" else "失败（退出码 ${r.code}）" }, Route.SANDBOX)
    val path = args.optString("path").trim()
    val local = args.optString("local").trim()
    val cmd = args.optString("command")
    val timeout = args.optInt("timeout", 180).coerceIn(10, 1800) * 1000L
    return when (name) {
        Tools.SSH_CONNECT -> {
            val host = args.optString("host").trim()
            val user = args.optString("user").trim()
            val pass = args.optString("pass")
            when {
                host.isBlank() -> ToolOutcome(false, "ssh_connect 需要 host", Route.SANDBOX)
                user.isBlank() -> ToolOutcome(false, "ssh_connect 需要 user", Route.SANDBOX)
                pass.isBlank() -> ToolOutcome(false, "ssh_connect 需要 pass", Route.SANDBOX)
                else -> {
                    val r = b.ai.device.shell.remote.Ssh.save(host, args.optInt("port", 22), user, pass)
                    out(r.copy(out = if (r.ok) "连接已保存并验证通过：$user@$host\n" + r.out else r.out))
                }
            }
        }
        Tools.SSH_LS -> need(path, "path") ?: out(b.ai.device.shell.remote.Ssh.ls(path, args.optInt("depth", 1)))
        Tools.SSH_READ -> need(path, "path") ?: out(b.ai.device.shell.remote.Ssh.read(path, args.optInt("max_lines", 0)))
        Tools.SSH_WRITE -> need(path, "path") ?: run {
            if (!args.has("content")) {
                ToolOutcome(false, "ssh_write 需要 content（写空文件就传空字符串）", Route.SANDBOX)
            } else {
                out(b.ai.device.shell.remote.Ssh.write(path, args.optString("content")))
            }
        }
        Tools.SSH_SUDO -> need(cmd, "command") ?: out(b.ai.device.shell.remote.Ssh.sudo(cmd, timeout))
        Tools.SSH_EXEC -> need(cmd, "command") ?: out(b.ai.device.shell.remote.Ssh.exec(cmd, timeout))
        Tools.SSH_GET -> need(path, "path") ?: need(local, "local") ?: out(b.ai.device.shell.remote.Ssh.pull(path, local))
        Tools.SSH_PUT -> need(local, "local") ?: need(path, "path") ?: out(b.ai.device.shell.remote.Ssh.push(local, path))
        else -> ToolOutcome(false, "未知 SSH 工具：$name", Route.SANDBOX)
    }
} //ssh 分发

/**
 * 查看终端会话最近的回显：命令卡住 / 看不到进度时先调它。
 * 只读，不改状态，所以计划模式下也允许。
 */
internal fun termView(a: JSONObject): ToolOutcome {
    val r = Term.view(a.optString("session"), a.optInt("tail", 80))
    return ToolOutcome(r.ok, r.out, routeNow())
} //查看终端内容

/**
 * 向终端会话 stdin 写文本：分页器发 q、交互确认 y/n、REPL 输入等。
 * 会改变会话状态，计划模式下被 Tools.PLAN_OFF 拦掉。
 */
internal fun termSend(a: JSONObject): ToolOutcome {
    val text = a.optString("text")
    if (text.isEmpty()) return ToolOutcome(false, "text 为空：要写什么就传什么，例如 q、y、help", Route.SANDBOX)
    val r = Term.send(a.optString("session"), text, a.optBoolean("enter", false))
    return ToolOutcome(r.ok, r.out, routeNow())
} //向终端输入

internal fun execShell(
    command: String, path: String = "", session: String = "", keys: String = "",
    timeoutSec: Int = 120, env: String = "", stdin: String = ""
): ToolOutcome {
    //功能键：只往会话里打信号，不执行新命令
    if (keys.isNotBlank()) {
        val r = Term.keys(keys, session)
        return ToolOutcome(r.ok, r.out, routeNow())
    }
    if (command.isBlank()) return ToolOutcome(false, "命令为空", Route.SANDBOX)
    //计划模式一律不许落盘：带写操作的命令直接拒，只放过只读命令
    if (Tools.modeNow() == AgentMode.PLAN) {
        val hit = Tools.PLAN_WRITE.find { command.contains(it) }
        //重定向只拦真正落盘的目标，/dev/null 与 2>&1 放过
        val sink = Tools.REDIRECT.findAll(command)
            .map { it.groupValues[1] }
            .firstOrNull { it != "/dev/null" && it != "&1" && it != "&2" }
        val bad = hit ?: sink
        if (bad != null) {
            return ToolOutcome(
                false,
                "计划模式下不允许改动文件（命中「${bad.trim()}」），本次命令没有执行；先出计划，用户确认后再动手。",
                Route.SANDBOX
            )
        }
    }
    //env：每行一个 K=V，拼成 export 前缀；只影响本次命令（常驻会话里同样能看见）
    var cmd0 = command
    if (env.isNotBlank()) {
        val pre = env.lines().map { it.trim() }
            .filter { it.contains('=') && !it.startsWith("#") && it.substringBefore('=').isNotBlank() }
            .joinToString("; ") { "export " + it }
        if (pre.isNotEmpty()) cmd0 = pre + "; " + cmd0
    }
    //stdin：先落到缓存文件再重定向进去，绕开各通道的引号地狱
    if (stdin.isNotEmpty()) {
        val tmp = java.io.File(App.self.cacheDir, "stdin-" + System.currentTimeMillis() + ".txt")
        runCatching { tmp.writeText(stdin) }.onFailure {
            return ToolOutcome(false, "stdin 落临时文件失败：" + (it.message ?: "未知错误"), Route.SANDBOX)
        }
        cmd0 = cmd0 + " < '" + tmp.absolutePath + "'"
    }
    //超时：默认 120 秒，钳 5-1800 秒，跳过大文件构建、apt install 时给足
    val ms = timeoutSec.coerceIn(5, 1800) * 1000L
    //绑了工作区就先把 cwd 切进去：模型只写相对路径也能跑对
    //显式要会话或指定目录 → 走常驻会话：cd / export 跨调用保持，还能被 keys 打断
    if (session.isNotBlank() || path.isNotBlank()) {
        val name = session.ifBlank { "main" }
        val r = Term.exec(cmd0, path, name, ms)
        val dir = Term.cwdOf(name).ifBlank { path }
        val head = "[" + Cfg.workMode.label + " · 会话 " + name + "] exit=" + r.code +
            " · cwd=" + dir.ifBlank { "未绑工作区" } + "\n\$ " + echoCmd(cmd0) + "\n"
        return ToolOutcome(r.ok, head + r.out, routeNow())
    }
    val cmd = Workspace.wrap(cmd0)
    return when (Cfg.workMode) {
        WorkMode.ROOT -> {
            val r = Root.run(cmd, timeoutMs = ms)
            ToolOutcome(r.ok, shellHead("root", r.code, cmd0) + r.out, Route.ROOT)
        } //root 身份：一次 su -c
        WorkMode.SHIZUKU -> {
            val r = Shiz.run(cmd, timeoutMs = ms)
            ToolOutcome(r.ok, shellHead("Shizuku", r.code, cmd0) + r.out, Route.SHIZUKU)
        } //shell 身份：Shizuku 用户服务
        WorkMode.NORMAL -> {
            val r = Shell.run(cmd, timeoutMs = ms)
            //exec_shell 是应用身份的 sh，命令里的路径原样交给内核：零宽只作用于文件四件套，
            //命令直连 Android/data 或 obb 时失败必须说清原因，别让模型以为是零宽没开
            val lack = !r.ok && !Router.allFiles() &&
                (cmd0.contains("/Android/data") || cmd0.contains("/Android/obb"))
            val extra = if (lack) {
                "\n（exec_shell 走原路径，零宽变换只对 read_file / write_file / make_dir / delete_file 生效；" +
                    "这个目录请改用那几个工具，或在设置 → 权限 里打开「所有文件访问」）"
            } else ""
            ToolOutcome(r.ok, shellHead("沙箱", r.code, cmd0) + r.out + extra, Route.SANDBOX)
        } //应用身份：sh
    }
} //exec_shell：不自动降级，权限不足直接把错误回给模型

/** 执行头：通道 + 退出码 + 实际 cwd + 命令原文，模型不用猜命令跑在哪、跑的是什么 */
internal fun shellHead(tag: String, code: Int, command: String): String {
    val dir = runCatching { Workspace.path() }.getOrDefault("")
    val where = if (dir.isBlank()) "未绑工作区" else dir
    return "[$tag] exit=$code · cwd=$where\n\$ " + echoCmd(command) + "\n"
} //通道与命令回显

/** 命令原文压成一行：多行命令也只看得到前后文，换个行当分隔 */
internal fun echoCmd(command: String): String {
    val one = command.replace("\r", " ").replace("\n", " ⏎ ")
    return if (one.length > 300) one.take(300) + "…" else one
} //命令回显

/** 当前执行通道对应的 Route：结果卡片上的标签跟它走 */
internal fun routeNow(): Route = when (Cfg.workMode) {
    WorkMode.ROOT -> Route.ROOT
    WorkMode.SHIZUKU -> Route.SHIZUKU
    else -> Route.SANDBOX
} //当前通道

internal fun execLinux(command: String): ToolOutcome {
    if (command.isBlank()) return ToolOutcome(false, "命令为空", Route.SANDBOX)
    val r = Linux.run(Workspace.wrap(command))
    return ToolOutcome(r.ok, shellHead("Ubuntu", r.code, command) + r.out, Route.SANDBOX)
} //linux_shell：在自带 Ubuntu 里跑，/sdcard 是同一条路径
