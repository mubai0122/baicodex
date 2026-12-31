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

package b.ai.agent.tool.exec.device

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
import b.ai.agent.tool.ToolOutcome
import b.ai.agent.tool.Tools
import b.ai.agent.tool.exec.flow.extra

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
                    val r =
                        b.ai.device.shell.remote.Ssh.save(host, args.optInt("port", 22), user, pass)
                    out(r.copy(out = if (r.ok) "连接已保存并验证通过：$user@$host\n" + r.out else r.out))
                }
            }
        }
        Tools.SSH_LS ->
            need(path, "path")
                ?: out(b.ai.device.shell.remote.Ssh.ls(path, args.optInt("depth", 1)))
        Tools.SSH_READ ->
            need(path, "path")
                ?: out(b.ai.device.shell.remote.Ssh.read(path, args.optInt("max_lines", 0)))
        Tools.SSH_WRITE ->
            need(path, "path")
                ?: run {
                    if (!args.has("content")) {
                        ToolOutcome(false, "ssh_write 需要 content（写空文件就传空字符串）", Route.SANDBOX)
                    } else {
                        out(b.ai.device.shell.remote.Ssh.write(path, args.optString("content")))
                    }
                }
        Tools.SSH_SUDO ->
            need(cmd, "command") ?: out(b.ai.device.shell.remote.Ssh.sudo(cmd, timeout))
        Tools.SSH_EXEC ->
            need(cmd, "command") ?: out(b.ai.device.shell.remote.Ssh.exec(cmd, timeout))
        Tools.SSH_GET ->
            need(path, "path")
                ?: need(local, "local")
                ?: out(b.ai.device.shell.remote.Ssh.pull(path, local))
        Tools.SSH_PUT ->
            need(local, "local")
                ?: need(path, "path")
                ?: out(b.ai.device.shell.remote.Ssh.push(local, path))
        else -> ToolOutcome(false, "未知 SSH 工具：$name", Route.SANDBOX)
    }
}

internal fun termView(a: JSONObject): ToolOutcome {
    val r = Term.view(a.optString("session"), a.optInt("tail", 80))
    return ToolOutcome(r.ok, r.out, routeNow())
}

internal fun termSend(a: JSONObject): ToolOutcome {
    val text = a.optString("text")
    if (text.isEmpty()) return ToolOutcome(false, "text 为空：要写什么就传什么，例如 q、y、help", Route.SANDBOX)
    val r = Term.send(a.optString("session"), text, a.optBoolean("enter", false))
    return ToolOutcome(r.ok, r.out, routeNow())
}

internal fun execShell(
    command: String,
    path: String = "",
    session: String = "",
    keys: String = "",
    timeoutSec: Int = 120,
    env: String = "",
    stdin: String = "",
): ToolOutcome {

    if (keys.isNotBlank()) {
        val r = Term.keys(keys, session)
        return ToolOutcome(r.ok, r.out, routeNow())
    }
    if (command.isBlank()) return ToolOutcome(false, "命令为空", Route.SANDBOX)

    if (Tools.modeNow() == AgentMode.PLAN) {
        val hit = Tools.PLAN_WRITE.find { command.contains(it) }

        val sink =
            Tools.REDIRECT.findAll(command)
                .map { it.groupValues[1] }
                .firstOrNull { it != "/dev/null" && it != "&1" && it != "&2" }
        val bad = hit ?: sink
        if (bad != null) {
            return ToolOutcome(
                false,
                "计划模式下不允许改动文件（命中「${bad.trim()}」），本次命令没有执行；先出计划，用户确认后再动手。",
                Route.SANDBOX,
            )
        }
    }

    var cmd0 = command
    if (env.isNotBlank()) {
        val pre =
            env.lines()
                .map { it.trim() }
                .filter {
                    it.contains('=') && !it.startsWith("#") && it.substringBefore('=').isNotBlank()
                }
                .joinToString("; ") { "export " + it }
        if (pre.isNotEmpty()) cmd0 = pre + "; " + cmd0
    }

    if (stdin.isNotEmpty()) {
        val tmp = java.io.File(App.self.cacheDir, "stdin-" + System.currentTimeMillis() + ".txt")
        runCatching { tmp.writeText(stdin) }
            .onFailure {
                return ToolOutcome(false, "stdin 落临时文件失败：" + (it.message ?: "未知错误"), Route.SANDBOX)
            }
        cmd0 = cmd0 + " < '" + tmp.absolutePath + "'"
    }

    val ms = timeoutSec.coerceIn(5, 1800) * 1000L

    if (session.isNotBlank() || path.isNotBlank()) {
        val name = session.ifBlank { "main" }
        val r = Term.exec(cmd0, path, name, ms)
        val dir = Term.cwdOf(name).ifBlank { path }
        val head =
            "[" +
                Cfg.workMode.label +
                " · 会话 " +
                name +
                "] exit=" +
                r.code +
                " · cwd=" +
                dir.ifBlank { "未绑工作区" } +
                "\n\$ " +
                echoCmd(cmd0) +
                "\n"
        return ToolOutcome(r.ok, head + r.out, routeNow())
    }
    val cmd = Workspace.wrap(cmd0)
    return when (Cfg.workMode) {
        WorkMode.ROOT -> {
            val r = Root.run(cmd, timeoutMs = ms)
            ToolOutcome(r.ok, shellHead("root", r.code, cmd0) + r.out, Route.ROOT)
        }
        WorkMode.SHIZUKU -> {
            val r = Shiz.run(cmd, timeoutMs = ms)
            ToolOutcome(r.ok, shellHead("Shizuku", r.code, cmd0) + r.out, Route.SHIZUKU)
        }
        WorkMode.NORMAL -> {
            val r = Shell.run(cmd, timeoutMs = ms)

            val lack =
                !r.ok &&
                    !Router.allFiles() &&
                    (cmd0.contains("/Android/data") || cmd0.contains("/Android/obb"))
            val extra =
                if (lack) {
                    "\n（exec_shell 走原路径，零宽变换只对 read_file / write_file / make_dir / delete_file 生效；" +
                        "这个目录请改用那几个工具，或在设置 → 权限 里打开「所有文件访问」）"
                } else ""
            ToolOutcome(r.ok, shellHead("沙箱", r.code, cmd0) + r.out + extra, Route.SANDBOX)
        }
    }
}

internal fun shellHead(tag: String, code: Int, command: String): String {
    val dir = runCatching { Workspace.path() }.getOrDefault("")
    val where = if (dir.isBlank()) "未绑工作区" else dir
    return "[$tag] exit=$code · cwd=$where\n\$ " + echoCmd(command) + "\n"
}

internal fun echoCmd(command: String): String {
    val one = command.replace("\r", " ").replace("\n", " ⏎ ")
    return if (one.length > 300) one.take(300) + "…" else one
}

internal fun routeNow(): Route =
    when (Cfg.workMode) {
        WorkMode.ROOT -> Route.ROOT
        WorkMode.SHIZUKU -> Route.SHIZUKU
        else -> Route.SANDBOX
    }

internal fun execLinux(command: String): ToolOutcome {
    if (command.isBlank()) return ToolOutcome(false, "命令为空", Route.SANDBOX)
    val r = Linux.run(Workspace.wrap(command))
    return ToolOutcome(r.ok, shellHead("Ubuntu", r.code, command) + r.out, Route.SANDBOX)
}
