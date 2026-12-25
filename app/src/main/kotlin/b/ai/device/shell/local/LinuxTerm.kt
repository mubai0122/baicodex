/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:11
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.shell.local

import android.os.Handler
import android.os.Looper
import b.ai.core.cfg.app.Cfg
import b.ai.core.model.chat.WorkMode
import b.ai.device.shell.root.Root
import b.ai.device.shell.root.Shiz
import java.io.File
import java.io.OutputStreamWriter
import java.io.Writer
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

object LinuxTerm {

    private const val DONE = "__BXL_DONE__"

    private const val PID = "__BXL_PID__"

    private const val MAX = 2000

    @Volatile var onDirty: (() -> Unit)? = null

    @Volatile var onState: (() -> Unit)? = null

    private const val FLUSH_MS = 100L
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var pendingDirty = false
    @Volatile private var dirtyPosted = false

    private fun notifyDirty() {
        pendingDirty = true
        if (dirtyPosted) return
        dirtyPosted = true
        main.postDelayed(
            {
                dirtyPosted = false
                if (pendingDirty) {
                    pendingDirty = false
                    onDirty?.invoke()
                }
            },
            FLUSH_MS,
        )
    }

    @Volatile
    var ready = false
        private set

    @Volatile
    var running = false
        private set

    private val lock = Any()
    private val buf = ArrayList<String>()
    private var proc: Process? = null
    private var sink: Writer? = null
    private var cur = 0L
    private var curPid = -1
    private var latch: CountDownLatch? = null

    private var viaSu = false

    private var viaShiz = false

    private val ansi = Regex("\u001B\\[[0-9;?]*[ -/]*[@-~]")

    fun lines(): List<String> = synchronized(lock) { ArrayList(buf) }

    fun append(text: String) {
        text.split('\n').forEach { if (it.isNotBlank()) add(it) }
    }

    fun clear() {
        synchronized(lock) { buf.clear() }
        notifyDirty()
    }

    private fun add(raw: String) {
        val line = ansi.replace(raw, "").replace("\r", "").trimEnd()
        synchronized(lock) {
            if (buf.size >= MAX) buf.removeAt(0)
            buf.add(line)
        }
        notifyDirty()
    }

    fun start(): Boolean {
        if (ready && procAlive(proc)) return true
        if (!Linux.installed()) {
            add("[还没装 Ubuntu 环境]先点上面的「安装环境」")
            return false
        }

        val envArgs = Linux.guestEnv("/root").entries.flatMap { (k, v) -> listOf("$k=$v") }
        val inner =
            ArrayList<String>(envArgs.size + 8).apply {
                add("/usr/bin/env")
                add("-i")
                addAll(envArgs)
                add("PS1=")
                add(Linux.guestShell())
                add("--noprofile")
                add("--norc")
            }
        val launch =
            Linux.launch(inner)
                ?: run {
                    add("[缺少 proot]APK 里的 libproot.so 没解压出来，重装一次 APK")
                    return false
                }
        val p =
            spawn(launch)
                ?: run {
                    add(
                        "[起不来]proot 进程启动失败。" +
                            "普通模式（无 root / 无 Shizuku）在 Android 10 以上跑不了内置 Ubuntu：" +
                            "系统禁止执行应用私有目录里的文件（execve Permission denied）。" +
                            "请先在 Shizuku 或 Root 模式下安装并使用环境",
                    )
                    return false
                }
        proc = p
        sink = OutputStreamWriter(p.outputStream, Charsets.UTF_8)
        ready = true
        running = false
        add("[Ubuntu 终端已就绪]输入命令回车执行；apt 提示 y/n 时直接在下面输入行里回")

        pump(p)
        onState?.invoke()
        return true
    }

    private fun spawn(launch: Linux.Launch): Process? {

        if (Cfg.workMode == WorkMode.ROOT) {
            Root.suPath()?.let { su ->
                runCatching {
                    viaSu = true
                    return ProcessBuilder(su, "-c", launch.cmdline)
                        .redirectErrorStream(true)
                        .start()
                }
            }
        }

        if (Linux.sharedMode()) {
            Shiz.openProcess(launch.cmdline)?.let {
                viaShiz = true
                viaSu = false
                return it
            }
            add("[Shizuku 身份起不来 proot]改走其它通道")
        }
        val local = runCatching {
            ProcessBuilder(launch.argv)
                .redirectErrorStream(true)
                .apply {
                    environment().putAll(launch.env)
                }
                .start()
        }
            .getOrNull()
        if (local != null) {

            val dead = runCatching { local.waitFor(1200, TimeUnit.MILLISECONDS) }.getOrDefault(true)
            if (!dead) {
                viaSu = false
                return local
            }
            val err = localError(local)

            if (err.contains("Permission denied") && err.contains("execve")) {
                return null
            }
            add("[App 身份起不来 proot]改走其他通道：" + err)
        }
        if (Cfg.workMode == WorkMode.ROOT) return null
        val su = Root.suPath() ?: return null
        return runCatching {
            viaSu = true
            ProcessBuilder(su, "-c", launch.cmdline).redirectErrorStream(true).start()
        }
            .getOrNull()
    }

    private fun localError(p: Process): String = runCatching {
        p.inputStream
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
            .lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotBlank() } ?: "无输出"
    }
        .getOrDefault("无输出")

    fun stop() {
        ready = false
        running = false
        viaShiz = false
        viaSu = false
        runCatching { sink?.close() }
        runCatching { proc?.destroy() }
        proc = null
        sink = null
        latch?.countDown()
        latch = null
        add("[会话已关闭]")
        onState?.invoke()
    }

    private fun pump(p: Process) {
        Thread {
            runCatching {
                p.inputStream.bufferedReader(Charsets.UTF_8).use { r ->
                    while (true) {
                        val line = r.readLine() ?: break
                        eat(line)
                    }
                }
            }

            if (proc === p) {
                ready = false
                running = false
                latch?.countDown()
                add("[会话已退出]")
                onState?.invoke()
            }
        }
            .apply {
                isDaemon = true
                name = "lterm"
            }
            .start()
    }

    private fun eat(line: String) {
        val pidHead = PID + cur + "__"
        if (line.startsWith(pidHead)) {
            curPid = line.removePrefix(pidHead).trim().toIntOrNull() ?: -1
            return
        }
        val doneHead = DONE + cur + "__"
        if (line.startsWith(doneHead)) {
            val code = line.removePrefix(doneHead).trim().toIntOrNull() ?: -1

            add(if (code == 0) "[完成]" else "[出错，退出码 $code]")
            running = false
            latch?.countDown()
            onState?.invoke()
            return
        }
        add(line)
    }

    fun submit(cmd: String): Boolean {
        val one = cmd.trim().replace("\r", "")
        if (one.isEmpty()) return false
        if (!start()) return false
        val w = sink ?: return false
        if (running) {
            add("[上一条命令还在跑]先点「打断」再执行")
            return false
        }
        val t = System.currentTimeMillis()
        cur = t
        curPid = -1
        latch = CountDownLatch(1)
        running = true
        add("root@bai:~# $one")
        onState?.invoke()
        return runCatching {
            w.write("set -m\n")
            w.write(HELPER)
            w.write("\n")

            w.write("{\n" + one + "\n} &\n")
            w.write("echo \"" + PID + t + "__\$!\"\n")
            w.write("wait \$!\n")
            w.write("echo \"" + DONE + t + "__\$?\"\n")
            w.flush()
            true
        }
            .getOrElse {
                running = false
                add("[写入失败]" + (it.message ?: "会话可能已退出"))
                onState?.invoke()
                false
            }
    }

    fun interrupt(): Boolean {
        if (!running) {
            add("[当前没有正在跑的命令]")
            return false
        }
        val pid = curPid
        if (pid <= 0) {
            add("[取不到 pid]直接重开会话")
            stop()
            start()
            return true
        }
        Thread {
            add("[打断 pid=$pid]")
            killGroup("INT", pid)
            Thread.sleep(600)
            if (alive(pid)) killGroup("TERM", pid)
            Thread.sleep(400)
            if (alive(pid)) killGroup("KILL", pid)
        }
            .apply {
                isDaemon = true
                name = "lterm-kill"
            }
            .start()
        return true
    }

    private fun alive(pid: Int): Boolean = File("/proc/$pid").exists()

    private fun killGroup(sig: String, pid: Int) = runCatching {
        val cmd = "kill -$sig -$pid 2>/dev/null || kill -$sig $pid 2>/dev/null"
        if (viaSu) Root.run(cmd, 15_000L)
        else if (viaShiz) Shiz.run(cmd, null, 15_000L)
        else
            ProcessBuilder("/system/bin/sh", "-c", cmd).redirectErrorStream(true).start().also {
                it.waitFor(15, TimeUnit.SECONDS)
            }
        Unit
    }
        .getOrDefault(Unit)

    fun key(k: String): Boolean {
        if (k == "ctrl-c") return interrupt()
        if (!start()) return false
        val w = sink ?: return false
        val seq =
            when (k) {
                "ctrl-d" -> "\u0004"
                "tab" -> "\t"
                "up" -> "\u001B[A"
                "down" -> "\u001B[B"
                "esc" -> "\u001B"
                "enter" -> "\n"
                else -> return false
            }
        return runCatching {
                w.write(seq)
                w.flush()
                true
            }
            .getOrDefault(false)
    }

    fun input(text: String, enter: Boolean = true): Boolean {
        if (!start()) return false
        val w = sink ?: return false
        return runCatching {
                w.write(if (enter) text + "\n" else text)
                w.flush()
                add("> $text")
                true
            }
            .getOrDefault(false)
    }

    fun installEnv(force: Boolean = false, done: (Boolean) -> Unit = {}) {

        if (!installLock.compareAndSet(false, true)) {
            add("[安装已在进行中]不要重复点击，等当前任务结束（可在上面看进度）")
            return
        }
        Thread {
            try {

                if (ready) stop()
                add("[开始安装 Ubuntu 环境]")
                running = true
                onState?.invoke()
                val ok =
                    Linux.install(
                        force = force,
                        onStep = { c, t, s -> add("[$c/$t] $s") },
                    ) { line ->
                        add(line)
                    }
                running = false

                ready = false
                runCatching { proc?.destroy() }
                proc = null
                sink = null
                add(if (ok) "[环境已就绪]可以开终端装开发工具了" else "[安装失败]看上面日志，可再点一次")
                onState?.invoke()
                done(ok)
            } finally {
                installLock.set(false)
            }
        }
            .apply {
                isDaemon = true
                name = "lterm-env"
            }
            .start()
    }

    private val installLock = java.util.concurrent.atomic.AtomicBoolean(false)

    val installing: Boolean
        get() = installLock.get()

    class Tool(
        val id: String,
        val name: String,
        val hint: String,
        val probes: List<String>,
        val cmd: String,
    ) {

        fun present(): Boolean = probes.any { Linux.existsIn(it) }
    }

    private val HELPER =
        """
        # bai_apt：装包统一入口，索引没备好会自己 update，装不上会自愈重刷一次
        bai_apt() {
          export DEBIAN_FRONTEND=noninteractive
          if [ ! -f /etc/apt/apt.conf.d/99bai ]; then
            cat > /etc/apt/apt.conf.d/99bai <<'EOB'
        Acquire::ForceIPv4 "true";
        Acquire::http::Timeout "20";
        Acquire::https::Timeout "20";
        Acquire::Retries "1";
        EOB
          fi
          if [ ! -f /var/lib/apt/.bai_stamp ]; then
            echo "[更新 apt 索引（首次约 15-60 秒，能看见进度）…]"
            apt-get update -y && touch /var/lib/apt/.bai_stamp
          fi
          apt-get install -y --no-install-recommends ${'$'}@ && return 0
          echo "[安装失败：重刷索引后再试一次]"
          rm -f /var/lib/apt/.bai_stamp
          apt-get update -y && touch /var/lib/apt/.bai_stamp
          apt-get install -y --no-install-recommends ${'$'}@
        }
        """
            .trimIndent()

    val TOOLS =
        listOf(
            Tool(
                "python",
                "Python3",
                "python3 / pip / venv",
                listOf("usr/bin/python3"),
                "bai_apt python3 python3-pip python3-venv",
            ),
            Tool(
                "node",
                "Node.js",
                "node / npm",
                listOf("usr/bin/node"),
                "bai_apt nodejs npm",
            ),
            Tool(
                "pnpm",
                "pnpm",
                "npm i -g pnpm",
                listOf("usr/local/bin/pnpm", "usr/bin/pnpm"),
                "bai_apt nodejs npm && npm install -g pnpm",
            ),
            Tool(
                "go",
                "Go",
                "golang-go",
                listOf("usr/bin/go", "usr/lib/go/bin/go"),
                "bai_apt golang-go",
            ),
            Tool(
                "rust",
                "Rust",
                "rustc / cargo",
                listOf("usr/bin/rustc"),
                "bai_apt rustc cargo",
            ),
            Tool(
                "git",
                "Git",
                "版本管理",
                listOf("usr/bin/git"),
                "bai_apt git",
            ),
            Tool(
                "cc",
                "GCC / Make",
                "编译链",
                listOf("usr/bin/gcc"),
                "bai_apt build-essential cmake make pkg-config",
            ),
            Tool(
                "java",
                "Java (JDK17)",
                "javac / java -version",
                listOf("usr/lib/jvm"),
                "bai_apt openjdk-17-jdk-headless",
            ),
            Tool(
                "ssl",
                "OpenSSL",
                "openssl / libssl-dev",
                listOf("usr/bin/openssl"),
                "bai_apt openssl libssl-dev",
            ),
            Tool(
                "ndk",
                "Android NDK",
                "下载约 600MB → /opt/android-ndk",
                listOf("opt/android-ndk/build/cmake/android.toolchain.cmake"),
                "bai_apt curl unzip && mkdir -p /opt && " +
                    "curl -fL --progress-bar -o /tmp/ndk.zip https://dl.google.com/android/repository/android-ndk-r26d-linux.zip && " +
                    "rm -rf /opt/android-ndk /opt/android-ndk-r26d && unzip -q /tmp/ndk.zip -d /opt && " +
                    "mv /opt/android-ndk-r26d /opt/android-ndk && rm -f /tmp/ndk.zip && " +
                    "echo '[NDK 就绪] /opt/android-ndk/build/cmake/android.toolchain.cmake'",
            ),
            Tool(
                "net",
                "curl / unzip",
                "下载与解压",
                listOf("usr/bin/curl"),
                "bai_apt curl wget ca-certificates unzip zip xz-utils",
            ),
            Tool(
                "office",
                "Office 工具包",
                "PDF / Excel / Word / OCR",
                listOf(
                    "usr/bin/tesseract",
                    "usr/bin/pdftotext",
                    "usr/lib/python3/dist-packages/pypdf",
                ),
                "bai_apt python3 python3-pip python3-venv poppler-utils tesseract-ocr && " +
                    "pip3 install --no-cache-dir --break-system-packages pypdf openpyxl python-docx pdf2image pillow && " +
                    "echo '[Office 工具包就绪] pypdf / openpyxl / python-docx / tesseract 均可用'",
            ),
        )

    const val BASE_ENV =
        "bai_apt git curl wget unzip zip xz-utils ca-certificates ncurses-bin procps openssl " +
            "build-essential cmake make pkg-config " +
            "python3 python3-pip python3-venv nodejs npm golang-go rustc cargo vim nano tmux"

    const val APT_UPDATE =
        "rm -f /var/lib/apt/.bai_stamp; apt-get update -y && touch /var/lib/apt/.bai_stamp"
}
