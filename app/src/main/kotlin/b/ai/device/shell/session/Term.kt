/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:12
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.shell.session

import b.ai.core.cfg.app.Cfg
import b.ai.core.model.chat.WorkMode
import b.ai.device.fs.Workspace
import b.ai.device.shell.local.Shell
import b.ai.device.shell.local.ShellResult
import b.ai.device.shell.root.Root
import b.ai.device.shell.root.Shiz
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.io.Writer
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

object Term {

    private const val DONE = "__BAI_DONE__"

    private const val PID = "__BAI_PID__"

    private const val MAX_LINES = 800

    const val MAX_SESS = 6

    private class Cmd(val token: Long) {
        val lines = ArrayList<String>()
        val done = CountDownLatch(1)

        @Volatile var code = -1

        @Volatile var pid = -1
    }

    private class Sess(
        val name: String,
        val tag: String,
        val proc: Process,
        val w: Writer,
        var cwd: String,
    ) {
        val lock = Any()
        val backlog = ArrayList<String>()

        val recent = ArrayList<String>()

        @Volatile var cur: Cmd? = null

        @Volatile var alive = true
        private var seq = 0L

        fun next(): Long = ++seq

        fun write(s: String) {
            w.write(s)
            w.flush()
        }

        fun close() {
            alive = false
            runCatching { proc.destroy() }
        }
    }

    private val pool = LinkedHashMap<String, Sess>()

    fun names(): List<String> = synchronized(pool) { pool.keys.toList() }

    fun cwdOf(name: String): String = synchronized(pool) { pool[name]?.cwd ?: "" }

    fun exec(cmd: String, path: String, session: String, timeoutMs: Long): ShellResult {
        val name = session.ifBlank { "main" }
        var s = synchronized(pool) { pool[name] }
        if (s != null && !s.alive) {
            synchronized(pool) { pool.remove(name) }
            s = null
        }
        val live = s ?: runCatching { sess(name) }.getOrNull()
        if (live == null) {

            val r = once(cmd, path)
            return ShellResult(r.code, "[当前通道没有常驻会话，本条按一次性执行]\n" + r.out)
        }
        synchronized(live.lock) {
            if (path.isNotBlank()) live.write("cd " + q(path) + "\n")
            val t = live.next()
            val c = Cmd(t)
            live.cur = c
            val pre =
                synchronized(live.backlog) {
                    val h = ArrayList(live.backlog)
                    live.backlog.clear()
                    h
                }
            val one = cmd.replace("\r", "")

            live.write("{\n" + one + "\n} &\n")
            live.write("echo \"" + PID + t + "__\$!\"\n")
            live.write("wait \$!\n")
            live.write("echo \"" + DONE + t + "__\$?|\$(pwd)\"\n")

            val finished =
                try {
                    c.done.await(timeoutMs, TimeUnit.MILLISECONDS)
                } catch (e: InterruptedException) {
                    runCatching { if (c.pid > 0) killPid(live.tag, c.pid) }
                    live.cur = null
                    Thread.currentThread().interrupt()
                    return ShellResult(-1, "已中断：命令已收到 SIGINT，会话「" + name + "」保留")
                }
            live.cur = null
            val body = synchronized(c.lines) { ArrayList(c.lines) }.joinToString("\n").trim()
            val head = pre.joinToString("\n").trim()
            val text =
                when {
                    head.isEmpty() -> body
                    body.isEmpty() -> head
                    else -> head + "\n" + body
                }
            if (!finished) {
                return ShellResult(
                    -1,
                    text + "\n[超时 ${timeoutMs}ms：命令还在会话「$name」里跑，会话保留；要停它用 keys=\"ctrl-c\"]",
                )
            }
            return ShellResult(c.code, text)
        }
    }

    fun keys(keys: String, session: String): ShellResult {
        val name = session.ifBlank { "main" }
        val s =
            synchronized(pool) { pool[name] }
                ?: return ShellResult(-1, "会话「$name」不存在：先在同一个 session 里跑一条命令把它开起来")
        val act = keys.trim().lowercase().replace("+", "-")
        val pid = s.cur?.pid ?: -1
        return when (act) {
            "ctrl-c",
            "ctrlc",
            "c-c",
            "int",
            "interrupt" -> {
                if (pid <= 0) return ShellResult(-1, "会话「$name」现在没有正在跑的命令")
                val r = killPid(s.tag, pid)
                if (r.ok) ShellResult(0, "已向会话「$name」的前台命令（pid=$pid）发 SIGINT")
                else ShellResult(-1, "打断失败：" + r.out.ifBlank { "退出码 ${r.code}" })
            }

            "ctrl-d",
            "ctrld",
            "eof" -> {
                runCatching { s.write("\u0004") }
                ShellResult(0, "已向会话「$name」写 EOF")
            }

            "enter",
            "cr" -> {
                runCatching { s.write("\n") }
                ShellResult(0, "已向会话「$name」回车")
            }

            else ->
                ShellResult(
                    -1,
                    "键「$act」不支持：当前是非 PTY 会话，只有 ctrl-c / ctrl-d / enter 真正有效。" +
                        "Esc、Tab 补全、方向键要等真 PTY（plan S6.6）。",
                )
        }
    }

    fun view(session: String, tail: Int): ShellResult {
        val name = session.ifBlank { "main" }
        val s =
            synchronized(pool) { pool[name] }
                ?: return ShellResult(-1, "会话「$name」不存在：先在同一个 session 里跑过命令把它开起来")
        val n = tail.coerceIn(1, MAX_LINES)
        val snap =
            synchronized(s.recent) {
                when {
                    s.recent.size <= n -> ArrayList(s.recent)
                    else -> ArrayList(s.recent.subList(s.recent.size - n, s.recent.size))
                }
            }
        val state = if (s.alive) "存活" else "已退出"
        val head = "[会话 " + name + " · " + state + " · cwd=" + s.cwd.ifBlank { "?" } + "]\n"
        val body = if (snap.isEmpty()) "(暂无输出)" else snap.joinToString("\n")
        return ShellResult(0, head + body)
    }

    fun send(session: String, text: String, enter: Boolean): ShellResult {
        val name = session.ifBlank { "main" }
        var s = synchronized(pool) { pool[name] }
        if (s == null || !s.alive) {
            synchronized(pool) { pool.remove(name) }
            s = sess(name) ?: return ShellResult(-1, "开不了会话「$name」（当前通道不支持常驻 shell）")
        }
        val payload = if (enter) text + "\n" else text
        if (payload.isEmpty()) return ShellResult(-1, "要写入的内容为空")
        runCatching { s.write(payload) }
            .onFailure {
                return ShellResult(-1, "写入失败：" + (it.message ?: "会话可能已退出"))
            }
        return ShellResult(0, "已向会话「$name」写入：" + payload.replace("\n", "\\n"))
    }

    fun close(name: String): Boolean {
        val s = synchronized(pool) { pool.remove(name) } ?: return false
        s.close()
        return true
    }

    fun closeAll() {
        synchronized(pool) {
            pool.values.forEach { it.close() }
            pool.clear()
        }
    }

    private fun sess(name: String): Sess? {
        synchronized(pool) {
            pool[name]?.let { if (it.alive) return it }
            if (pool.size >= MAX_SESS) return null
        }
        val s = spawn(name) ?: return null
        synchronized(pool) { pool[name] = s }
        return s
    }

    private fun spawn(name: String): Sess? {
        val dir = File(Workspace.path()).takeIf { it.isDirectory } ?: File("/sdcard")
        return runCatching {
            val tag: String
            val p: Process
            when (Cfg.workMode) {
                WorkMode.ROOT -> {
                    val su = Root.suPath() ?: return null
                    tag = "root"
                    p = ProcessBuilder(su).start()
                }

                WorkMode.SHIZUKU -> {
                    tag = "Shizuku"
                    p = Shiz.openShell() ?: return null
                }

                else -> {
                    tag = "沙箱"
                    p = ProcessBuilder("/system/bin/sh").start()
                }
            }
            Sess(name, tag, p, OutputStreamWriter(p.outputStream, Charsets.UTF_8), dir.absolutePath)
                .also {
                    pump(it)
                }
        }
            .getOrNull()
    }

    private fun pump(s: Sess) {
        fun one(ins: InputStream) {
            Thread {
                runCatching {
                    InputStreamReader(ins, Charsets.UTF_8).buffered().use { r ->
                        while (true) {
                            val line = r.readLine() ?: break
                            eat(s, line)
                        }
                    }
                }
                s.alive = false
            }
                .apply {
                    isDaemon = true
                    name = "term-" + s.name
                }
                .start()
        }
        one(s.proc.inputStream)
        one(s.proc.errorStream)
    }

    private fun eat(s: Sess, line: String) {
        val c = s.cur
        if (c != null) {
            val pidHead = PID + c.token + "__"
            if (line.startsWith(pidHead)) {
                c.pid = line.removePrefix(pidHead).trim().toIntOrNull() ?: -1
                return
            }
            val doneHead = DONE + c.token + "__"
            if (line.startsWith(doneHead)) {
                val body = line.removePrefix(doneHead)
                val bar = body.indexOf('|')
                c.code = body.take(if (bar < 0) body.length else bar).trim().toIntOrNull() ?: -1
                if (bar >= 0) body.substring(bar + 1).trim().let { if (it.isNotEmpty()) s.cwd = it }
                c.done.countDown()
                return
            }
            synchronized(c.lines) { if (c.lines.size < MAX_LINES) c.lines.add(line) }
            keep(s, line)
            return
        }
        synchronized(s.backlog) { if (s.backlog.size < MAX_LINES) s.backlog.add(line) }
        keep(s, line)
    }

    private fun keep(s: Sess, line: String) {
        synchronized(s.recent) {
            if (s.recent.size >= MAX_LINES) s.recent.removeAt(0)
            s.recent.add(line)
        }
    }

    private fun killPid(tag: String, pid: Int): ShellResult =
        when (tag) {
            "root" -> Root.run("kill -INT $pid", 15_000L)
            "Shizuku" -> Shiz.run("kill -INT $pid", timeoutMs = 15_000L)
            else -> Shell.run("kill -INT $pid", timeoutMs = 15_000L)
        }

    private fun once(cmd: String, path: String): ShellResult {
        val full = if (path.isBlank()) cmd else "cd " + q(path) + " && " + cmd
        return when (Cfg.workMode) {
            WorkMode.ROOT -> Root.run(full)
            WorkMode.SHIZUKU -> Shiz.run(full, timeoutMs = 120_000L)
            else -> Shell.run(full, timeoutMs = 120_000L)
        }
    }

    private fun q(p: String) = "'" + p.replace("'", "'\\''") + "'"
}
