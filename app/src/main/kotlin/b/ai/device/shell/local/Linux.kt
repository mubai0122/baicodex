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

import android.content.Context
import android.os.Process
import b.ai.App
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.io.store.Layout
import b.ai.core.model.chat.WorkMode
import b.ai.device.shell.root.Root
import b.ai.device.shell.root.Shiz
import java.io.File
import java.nio.file.Files

object Linux {

    private const val SHARED_BASE = "/data/local/tmp/bai-linux"

    fun sharedMode(): Boolean = Cfg.workMode == WorkMode.SHIZUKU

    private fun privBase() = Layout.dir(App.self, Layout.USER + "/linux")

    private fun base() = if (sharedMode()) File(SHARED_BASE) else privBase()

    private fun libs() = File(base(), "lib")

    private fun tmp() = File(base(), "tmp").apply { mkdirs() }

    private fun nativeDir(): File = runCatching {
        File(App.self.applicationInfo.nativeLibraryDir)
    }
        .getOrDefault(File(base(), "native"))

    val proot: File
        get() = File(nativeDir(), "libproot.so").takeIf { it.isFile } ?: File(base(), "proot")

    val rootfs: File
        get() = File(base(), "rootfs")

    private fun tarball() = File(base(), "ubuntu.tar.gz")

    private fun tarPath(): File =
        if (sharedMode()) File(EXT_TAR).apply { parentFile?.mkdirs() } else tarball()

    private const val EXT_TAR = "/sdcard/BaiAgent/linux/ubuntu.tar.gz"
    private const val ASSET_PROOT = "linux/proot"
    private const val ASSET_LOADER = "linux/loader"
    private const val ASSET_TALLOC = "linux/libtalloc.so.2"
    private const val ASSET_TAR = "linux/rootfs.tgz"

    private const val NO_LOCAL = -999

    @Volatile private var relabeled = false

    @Volatile private var sharedProbe: Boolean? = null

    fun abiOk(): Boolean = android.os.Build.SUPPORTED_ABIS.any { it == "arm64-v8a" }

    fun inside(rel: String): File {
        val root = rootfs.absoluteFile
        var cur = File(root, rel.removePrefix("/"))
        var hops = 0
        while (hops++ < 16) {
            val link =
                runCatching { java.nio.file.Files.readSymbolicLink(cur.toPath()).toString() }
                    .getOrNull() ?: break
            cur =
                if (link.startsWith("/")) File(root, link.removePrefix("/"))
                else File(cur.parentFile ?: root, link)
        }
        return cur
    }

    fun existsIn(rel: String): Boolean {
        if (!sharedMode()) return runCatching { inside(rel).exists() }.getOrDefault(false)
        return runCatching {
                val p = File(rootfs, rel.removePrefix("/")).absolutePath
                Shiz.run("[ -e '$p' ] && echo Y", null, 20_000L).out.trim().endsWith("Y")
            }
            .getOrDefault(false)
    }

    private fun dirExists(f: File): Boolean {
        if (!sharedMode()) return f.exists()
        return runCatching { Shiz.run("[ -d '${f.absolutePath}' ] && echo Y", null, 20_000L) }
            .getOrNull()
            ?.out
            ?.trim()
            ?.endsWith("Y") == true
    }

    private fun shellInstalled(): Boolean = runCatching {
        val p = File(rootfs, "usr/bin/apt-get").absolutePath
        val r = Shiz.run("[ -x '$p' ] && echo Y", null, 20_000L)
        r.out.trim().endsWith("Y")
    }
        .getOrDefault(false)

    fun installed(): Boolean {
        if (!abiOk() || !proot.isFile) return false

        if (sharedMode()) return sharedProbe ?: shellInstalled().also { sharedProbe = it }
        return existsIn("usr/bin/apt-get") &&
            (existsIn("usr/lib/os-release") || existsIn("etc/os-release"))
    }

    fun prootReady(): Boolean = abiOk() && proot.isFile

    fun canRun(): Boolean = abiOk() && proot.isFile

    class Launch(val env: Map<String, String>, val argv: List<String>, val cmdline: String)

    fun guestShell(): String = if (existsIn("bin/bash")) "/bin/bash" else "/bin/sh"

    private val BINDS: List<String> =
        listOf(
            "/dev",
            "/proc",
            "/sys",
            "/storage",
            "/sdcard",
            "/mnt/media_rw",
        )

    private fun hostTz(): String = runCatching {
        java.util.TimeZone.getDefault().id
    }
        .getOrNull()
        .orEmpty()
        .ifBlank { "UTC" }

    @Volatile private var tzSynced: String? = null

    internal fun syncTz() {
        val tz = hostTz()
        if (tzSynced == tz) return
        val local = File(rootfs, "etc/localtime")
        if (!sharedMode()) {
            runCatching {
                val etc = File(rootfs, "etc").apply { mkdirs() }
                File(etc, "timezone").writeText(tz + "\n")
                val zone = File(rootfs, "usr/share/zoneinfo/$tz")
                if (zone.isFile) {
                    zone.inputStream().use { i ->
                        File(etc, "localtime").outputStream().use { o -> i.copyTo(o) }
                    }
                } else {
                    local.delete()
                }
            }
            tzSynced = tz
            return
        }

        val etc = File(rootfs, "etc").absolutePath
        val zone = File(rootfs, "usr/share/zoneinfo/$tz").absolutePath
        val ok = runCatching {
            Shiz.run(
                    "mkdir -p '$etc' && printf '%s\\n' '$tz' > '$etc/timezone'" +
                        " && { [ -f '$zone' ] && cp -f '$zone' '$etc/localtime' || true; }",
                    null,
                    20_000L,
                )
                .code == 0
        }
            .getOrDefault(false)
        if (ok) tzSynced = tz
    }

    internal fun guestEnv(home: String): Map<String, String> =
        mapOf(
            "HOME" to home,
            "PATH" to "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin",
            "LANG" to "C.UTF-8",
            "LC_ALL" to "C.UTF-8",
            "TERM" to "dumb",
            "TZ" to hostTz(),
            "DEBIAN_FRONTEND" to "noninteractive",
        )

    fun launch(inner: List<String>): Launch? {
        if (!proot.isFile) return null

        ensureTalloc()

        syncTz()
        val ld = ensureLoader()
        val env =
            mapOf(
                "LD_LIBRARY_PATH" to libs().absolutePath + ":" + nativeDir().absolutePath,
                "PROOT_TMP_DIR" to tmp().absolutePath,
                "PROOT_LOADER" to ld.absolutePath,
            )
        val argv = ArrayList<String>(20)
        argv += proot.absolutePath
        argv += listOf("--link2symlink", "-0", "-r", rootfs.absolutePath)
        BINDS.forEach { argv += listOf("-b", it) }
        argv += listOf("-w", "/root")
        argv += inner

        val cmdline = buildString {
            env.forEach { (k, v) -> append(k).append("='").append(v).append("' ") }
            argv.forEach { append(shq(it)).append(' ') }
        }
            .trimEnd()
        return Launch(env, argv, cmdline)
    }

    private fun shq(s: String) = "'" + s.replace("'", "'\\''") + "'"

    private fun blocked(): ShellResult? =
        when {
            !abiOk() ->
                ShellResult(
                    -1,
                    "[linux] 当前设备是 32 位（armeabi-v7a），内置 Ubuntu 沙箱只支持 arm64 设备；终端类需求可改用 Shizuku / Root 通道",
                )
            !proot.isFile -> ShellResult(-1, "[linux] 缺少 proot：APK 里的 libproot.so 没解压出来，重装一次 APK")
            else -> null
        }

    fun install(
        force: Boolean = false,
        onStep: (Int, Int, String) -> Unit = { _, _, _ -> },
        onLog: (String) -> Unit,
    ): Boolean {
        blocked()?.let {
            onLog(it.out)
            return false
        }

        val total = 8
        val b = base()
        onLog(
            if (sharedMode()) "落点：公共目录 ${b.absolutePath}（Shizuku / shell 身份，App 身份读不到）"
            else "落点：应用私有目录 ${b.absolutePath}（普通身份直跑）",
        )
        if (sharedMode()) {

            val mk =
                exec(
                    "mkdir -p '${b.absolutePath}/lib' '${tmp().absolutePath}' && chmod -R 0777 '${b.absolutePath}'",
                    60_000L,
                )
            if (!mk.ok) onLog("建目录失败(${mk.code})：${mk.out.take(200)}")
        } else {
            b.mkdirs()
            libs().mkdirs()
            tmp().mkdirs()
        }

        if (force) {
            onLog("清除旧 rootfs…")
            if (sharedMode()) exec("rm -rf '${rootfs.absolutePath}'", 600_000L)
            else if (rootfs.exists()) remove()
        }

        onStep(1, total, "准备 proot")
        onLog("准备 proot…")
        if (!proot.isFile) {
            if (!copyAsset(ASSET_PROOT, proot)) {
                onLog("缺少 proot 资产：$ASSET_PROOT")
                return false
            }
        }
        proot.setExecutable(true)
        ensureTalloc()
        ensureLoader()

        if (installed()) {
            onLog("Ubuntu 已就绪，跳过解包")
            return true
        }

        onStep(2, total, "准备 Ubuntu 镜像")
        onLog("准备 Ubuntu 镜像…")
        val tar = tarPath()
        if (!tar.isFile) {
            val ext = File(EXT_TAR)

            if (ext.absolutePath != tar.absolutePath && ext.isFile) {

                onLog("用外置镜像 ${ext.absolutePath}")
                if (!ext.copyTo(tar, overwrite = true).isFile) {
                    onLog("复制镜像失败")
                    return false
                }
            } else {

                val src = Cfg.linuxMirrorNode
                onLog(
                    "镜像源：" +
                        (if (src.isBlank()) "自动（并行测速择优，TTFB ≤ ${LinuxMirror.fastTtfbMs}ms 优先）"
                        else "手动 ${src}") +
                        "（设置 → Linux 沙箱 → 镜像源 可改）",
                )
                onLog("本地没有镜像，开始从镜像节点下载…")
                var lastPct = -1
                val okDl =
                    LinuxMirror.fetch(
                        dst = tar,
                        manualId = Cfg.linuxMirrorNode,
                        onLog = { line -> onLog(line) },
                        onProgress = { got, total ->
                            if (total > 0) {
                                val pct = (got * 100 / total).toInt()
                                if (pct >= lastPct + 5) {
                                    lastPct = pct
                                    onLog(
                                        "下载 $pct%（${got / 1024 / 1024} / ${total / 1024 / 1024} MB）",
                                    )
                                }
                            }
                        },
                    )
                if (!okDl || !tar.isFile) {

                    if (!copyAsset(ASSET_TAR, tar)) {
                        onLog("没有可用的 Ubuntu 镜像：下载失败，且本地 $EXT_TAR 不存在")
                        return false
                    }
                }
            }
        }

        onLog("镜像 ${tar.length() / 1024 / 1024} MB，开始解包…")
        val stage = File(base(), "rootfs.new")

        runCatching {
            exec("rm -rf '${stage.absolutePath}' && mkdir -p '${stage.absolutePath}'", 120_000L)
        }
        if (!sharedMode()) {
            stage.deleteRecursively()
            stage.mkdirs()
        }
        onStep(3, total, "解包镜像（逐文件回显）")
        onLog("开始解包（1-3 分钟）…")
        relabeled = false

        var unpacked = 0
        val r =
            exec("cd '${stage.absolutePath}' && tar -xzvf '${tar.absolutePath}'", 600_000L) { line
                ->
                if (line.isNotBlank()) {
                    unpacked++
                    if (unpacked % 200 == 0) onLog("… 已解包 $unpacked 个文件")
                }
            }
        onLog("解包结束：共 $unpacked 个条目")

        if (!r.ok) onLog("tar 返回 ${r.code}（部分告警不影响使用）")
        val aptInStage =
            if (sharedMode()) {
                runCatching {
                        Shiz.run(
                                "[ -x '${stage.absolutePath}/usr/bin/apt-get' ] && echo Y",
                                null,
                                20_000L,
                            )
                            .out
                            .trim()
                            .endsWith("Y")
                    }
                    .getOrDefault(false)
            } else File(stage, "usr/bin/apt-get").isFile
        if (!aptInStage) {
            onLog("解包后没有 apt-get：镜像可能不完整，已保留原 rootfs")
            runCatching { exec("rm -rf '${stage.absolutePath}'", 120_000L) }
            return false
        }
        onStep(4, total, "替换 rootfs")

        val old = File(base(), "rootfs.old")
        exec("rm -rf '${old.absolutePath}'", 120_000L)

        if (old.exists())
            runCatching {
                Root.run("rm -rf '${old.absolutePath}'", 120_000L)
            }
        if (old.exists()) {
            val sway = File(base(), "rootfs.old.${System.currentTimeMillis()}")
            onLog("旧 rootfs.old 删不掉，改名让位：${sway.name}")
            runCatching { exec("mv '${old.absolutePath}' '${sway.absolutePath}'", 120_000L) }
        }
        if (dirExists(rootfs)) {
            val mv1 = exec("mv '${rootfs.absolutePath}' '${old.absolutePath}'", 120_000L)
            if (!mv1.ok || !dirExists(old)) {
                onLog("旧 rootfs 改名失败(${mv1.code})：${mv1.out.take(300)}")
                runCatching { exec("rm -rf '${stage.absolutePath}'", 120_000L) }
                return false
            }
        }
        val mv2 = exec("mv '${stage.absolutePath}' '${rootfs.absolutePath}'", 120_000L)
        if (!mv2.ok || !dirExists(rootfs)) {
            onLog("新 rootfs 替换失败(${mv2.code})：${mv2.out.take(300)}，已回退")
            runCatching { exec("mv '${old.absolutePath}' '${rootfs.absolutePath}'", 120_000L) }
            return false
        }
        runCatching { exec("rm -rf '${old.absolutePath}'", 120_000L) }
        onStep(5, total, "修正属主")
        if (sharedMode()) {

            onLog("公共目录模式：文件属主为 shell，跳过改属主")
        } else {
            onLog("解包完成，修正属主…")

            val uid = Process.myUid()
            val own = exec("chown -R $uid:$uid '${rootfs.absolutePath}'", 120_000L)
            if (!own.ok) onLog("改属主失败(${own.code})：${own.out.take(300)}")
        }

        onStep(6, total, "补 SELinux 标签")
        if (sharedMode()) {

            onLog("公共目录模式：不需要补 MLS 标签，跳过")
        } else if (relabel()) {
            relabeled = true
            onLog("已补文件标签")
        }

        onStep(7, total, "写 DNS 与 apt 配置")

        val d = rootfs.absolutePath
        val w =
            exec(
                "{ echo 'nameserver 1.1.1.1'; echo 'nameserver 8.8.8.8'; } > '$d/etc/resolv.conf' && " +
                    "echo 'bai' > '$d/etc/hostname' && " +
                    "mkdir -p '$d/etc/apt/apt.conf.d' && " +
                    "printf '%s\\n' 'Acquire::ForceIPv4 \"true\";' 'Acquire::http::Timeout \"20\";' " +
                    "'Acquire::https::Timeout \"20\";' 'Acquire::Retries \"1\";' > '$d/etc/apt/apt.conf.d/99bai'",
                120_000L,
            )
        if (!w.ok) onLog("写 DNS / apt 配置失败(${w.code})：${w.out.take(300)}")

        runCatching { tar.delete() }

        if (sharedMode()) sharedProbe = null
        if (!installed()) {
            onLog("解包后校验没过：rootfs 里缺 apt-get 或 os-release，镜像可能不完整（已保留镜像副本可重试）")
            return false
        }
        onStep(8, total, "完成")
        onLog("完成：Ubuntu 已可用")
        return true
    }

    fun run(
        cmd: String,
        timeoutMs: Long = 600_000L,
        onLine: ((String) -> Unit)? = null,
    ): ShellResult {
        blocked()?.let {
            return it
        }

        ensureTalloc()
        val ld = ensureLoader()
        if (!installed()) {
            return ShellResult(-1, "[linux] 还没装 Ubuntu 环境：设置 → 扩展 → Linux 环境 里点安装")
        }

        syncTz()

        val envPrefix =
            guestEnv("/root").entries.joinToString(" ") { (k, v) ->
                "$k=" + "'" + v.replace("'", "'\\''") + "'"
            }
        val inner = "/usr/bin/env -i $envPrefix /bin/sh -c '${cmd.replace("'", "'\\''")}'"
        val args = buildString {
            append("LD_LIBRARY_PATH='")
                .append(libs().absolutePath)
                .append(":")
                .append(nativeDir().absolutePath)
                .append("' ")
            append("PROOT_TMP_DIR='").append(tmp().absolutePath).append("' ")
            append("PROOT_LOADER='").append(ld.absolutePath).append("' ")
            append("'").append(proot.absolutePath).append("' ")
            append("--link2symlink -0 ")
            append("-r '").append(rootfs.absolutePath).append("' ")
            BINDS.forEach { append("-b ").append(it).append(' ') }
            append("-w /root ")
            append(inner)
        }

        if (sharedMode()) {
            val s = Shiz.run(args, null, timeoutMs)
            if (s.out.startsWith("[Shizuku]")) {
                return ShellResult(
                    -1,
                    s.out + "\n[linux] Shizuku 通道不可用：先在设置里授权并启动 Shizuku 服务，或切到 Root 模式",
                )
            }

            onLine?.let { cb -> s.out.lineSequence().forEach { if (it.isNotBlank()) cb(it) } }
            return s
        }
        val local = exec(args, timeoutMs, onLine)
        if (
            local.code == 0 ||
                !(local.out.contains("proot error") || local.out.contains("CANNOT LINK"))
        )
            return local

        val rr = Root.run(args, timeoutMs)
        if (rr.code == 0 || !rr.out.contains("proot error")) {
            onLine?.let { cb -> rr.out.lineSequence().forEach { if (it.isNotBlank()) cb(it) } }
            return rr
        }
        return ShellResult(
            rr.code,
            rr.out + "\n[linux] 内置 Ubuntu 需要 root / Shizuku：App 身份无法执行 guest 里的程序",
        )
    }

    fun selfTest(): ShellResult =
        run(
            "uname -m; . /etc/os-release 2>/dev/null; echo \"\$PRETTY_NAME\"; " +
                "command -v apt-get >/dev/null && echo apt-ok || echo apt-missing; " +
                "command -v bash >/dev/null && echo bash-ok || echo bash-missing",
        )

    val DEPS =
        listOf(
            "openjdk-17-jdk-headless",
            "gradle",
            "git",
            "curl",
            "wget",
            "unzip",
            "zip",
            "xz-utils",
            "python3",
            "python3-pip",
            "python3-venv",
            "nodejs",
            "npm",
            "build-essential",
            "cmake",
            "make",
            "pkg-config",
            "openssh-client",
            "vim",
            "nano",
            "tmux",
            "ca-certificates",
            "unrar",
            "p7zip-full",
            "p7zip-rar",
        )

    fun hasSsh(): Boolean = installed() && existsIn("usr/bin/ssh") && existsIn("usr/bin/scp")

    fun installSsh(onLog: (String) -> Unit): Boolean {
        if (!installed()) {
            onLog("先装 Ubuntu 环境，再补 openssh-client")
            return false
        }
        if (hasSsh()) {
            onLog("openssh-client 已经在了")
            return true
        }
        onLog("apt-get update…")
        val u = run("export DEBIAN_FRONTEND=noninteractive; apt-get update -y", 900_000L)
        if (!u.ok) onLog("update 返回 ${u.code}：${u.out.takeLast(400)}")
        onLog("apt-get install -y --no-install-recommends openssh-client…")
        val r =
            run(
                "export DEBIAN_FRONTEND=noninteractive; " +
                    "apt-get install -y --no-install-recommends openssh-client",
                900_000L,
            )
        onLog(r.out.takeLast(800))
        val ok = hasSsh()
        onLog(if (ok) "openssh-client 装好了" else "openssh-client 没装上（退出码 ${r.code}）：查网络后重试")
        return ok
    }

    fun depsInstalled(): Boolean =
        installed() && existsIn("usr/bin/python3") && existsIn("usr/bin/git")

    fun depReport(): List<Pair<String, Boolean>> =
        listOf(
            "python3" to existsIn("usr/bin/python3"),
            "pip3" to existsIn("usr/bin/pip3"),
            "git" to existsIn("usr/bin/git"),
            "curl" to existsIn("usr/bin/curl"),
            "gcc" to existsIn("usr/bin/gcc"),
            "make" to existsIn("usr/bin/make"),
            "node" to existsIn("usr/bin/node"),
            "java" to existsIn("usr/lib/jvm"),
            "gradle" to existsIn("usr/bin/gradle"),
            "ssh" to existsIn("usr/bin/ssh"),
            "7z" to existsIn("usr/bin/7z"),
            "unrar" to existsIn("usr/bin/unrar"),
        )

    fun installDeps(onLog: (String) -> Unit): Boolean {
        if (!installed()) {
            onLog("先装 Ubuntu 环境，再装依赖")
            return false
        }
        onLog("apt-get update（第一次要几分钟）…")
        val u = run("export DEBIAN_FRONTEND=noninteractive; apt-get update -y", 900_000L)
        if (!u.ok) onLog("update 返回 ${u.code}：${u.out.takeLast(600)}")
        onLog("apt-get install -y ${DEPS.size} 个包…")
        val r =
            run(
                "export DEBIAN_FRONTEND=noninteractive; " +
                    "apt-get install -y --no-install-recommends ${DEPS.joinToString(" ")}",
                1_800_000L,
            )
        onLog(r.out.takeLast(1500))
        val ok = depsInstalled()
        onLog(if (ok) "依赖装好了：python3 / git 都能用" else "依赖没装全（退出码 ${r.code}），可再点一次")
        return ok
    }

    fun remove(): Boolean {
        sharedProbe = null
        if (sharedMode()) {

            exec("rm -rf '${rootfs.absolutePath}'", 600_000L)
            return !dirExists(rootfs)
        }
        runCatching { rootfs.deleteRecursively() }

        if (rootfs.exists()) runCatching { exec("rm -rf '${rootfs.absolutePath}'", 120_000L) }
        return !rootfs.exists()
    }

    private fun mls(): String = runCatching {
        val raw = File("/proc/self/attr/current").readText().trim().trim('\u0000')
        raw.split(":", limit = 4).getOrNull(3) ?: "s0"
    }
        .getOrDefault("s0")

    private fun relabel(): Boolean {
        val ctx = "u:object_r:app_data_file:${mls()}"
        val cmd =
            "chcon -h -R '$ctx' '${rootfs.absolutePath}' '${libs().absolutePath}' '${tmp().absolutePath}' '${loader().absolutePath}'"
        return Root.run(cmd, 300_000L).code == 0
    }

    private fun loader(): File = File(base(), "loader")

    private fun ensureLoader(): File {
        val native = File(nativeDir(), "libproot-loader.so")
        if (native.isFile) return native
        val dst = loader()
        dst.parentFile?.mkdirs()
        if (!dst.isFile || dst.length() == 0L) copyAsset(ASSET_LOADER, dst)
        dst.setExecutable(true)
        return dst
    }

    private fun ensureTalloc() {

        if (sharedMode()) {
            val talloc = File(libs(), "libtalloc.so.2")
            val native = File(nativeDir(), "libtalloc.so")
            if (!native.isFile) return
            val stage = File(EXT_TAR).parentFile?.resolve("libtalloc.so.2") ?: return
            runCatching {
                stage.parentFile?.mkdirs()
                native.copyTo(stage, overwrite = true)
            }
            if (!stage.isFile) return
            exec(
                "mkdir -p '${libs().absolutePath}' && cp -f '${stage.absolutePath}' '${talloc.absolutePath}' && " +
                    "chmod 0644 '${talloc.absolutePath}' && rm -f '${stage.absolutePath}'",
                60_000L,
            )
            return
        }
        libs().mkdirs()
        val talloc = File(libs(), "libtalloc.so.2")
        val native = File(nativeDir(), "libtalloc.so")
        if (native.isFile) {
            if (talloc.isFile && talloc.length() == native.length()) return

            runCatching { talloc.delete() }
            runCatching { native.copyTo(talloc, overwrite = true) }
            if (talloc.isFile) return
        }
        if (!talloc.isFile) {
            libs().mkdirs()
            copyAsset(ASSET_TALLOC, talloc)
        }
    }

    fun writeGuest(rel: String, body: String): ShellResult {
        val f = File(rootfs, rel.removePrefix("/"))
        if (!sharedMode()) {
            return runCatching {
                f.parentFile?.mkdirs()
                f.writeText(body)
                ShellResult(0, "")
            }
                .getOrElse { ShellResult(-1, it.message ?: "写入失败") }
        }
        val dir = f.parentFile?.absolutePath ?: rootfs.absolutePath
        return exec(
            "mkdir -p '$dir' && cat > '${f.absolutePath}' <<'BXL_GUEST_EOF'\n$body\nBXL_GUEST_EOF",
            60_000L,
        )
    }

    private fun copyAsset(name: String, dst: File): Boolean {
        val ctx: Context = App.self
        return runCatching {
                dst.parentFile?.mkdirs()
                ctx.assets.open(name).use { ins ->
                    dst.outputStream().use { out -> ins.copyTo(out) }
                }
                true
            }
            .getOrDefault(false)
    }

    private fun exec(
        cmd: String,
        timeoutMs: Long,
        onLine: ((String) -> Unit)? = null,
    ): ShellResult {
        blocked()?.let {
            return it
        }
        if (sharedMode()) {
            val s = Shiz.run(cmd, null, timeoutMs)

            if (!s.out.startsWith("[Shizuku]")) {
                onLine?.let { cb -> s.out.lineSequence().forEach { if (it.isNotBlank()) cb(it) } }
                return s
            }
        }
        val local = localExec(arrayOf("/system/bin/sh", "-c", cmd), timeoutMs, onLine)
        if (local.code != NO_LOCAL) return local
        return Root.run(cmd, timeoutMs)
    }

    private fun localExec(
        argv: Array<String>,
        timeoutMs: Long,
        onLine: ((String) -> Unit)? = null,
    ): ShellResult {
        return runCatching {
            val p = ProcessBuilder(*argv).redirectErrorStream(true).start()
            val out = StringBuilder()
            val pump = Thread {
                runCatching {
                    p.inputStream.bufferedReader().forEachLine { line ->
                        out.appendLine(line)

                        onLine?.invoke(line)
                    }
                }
            }
                .apply {
                    isDaemon = true
                    start()
                }

            val st = awaitExit(p, timeoutMs)
            if (st != 0) {
                runCatching { p.destroyForcibly() }
                pump.join(1200)
                return if (st == 2) ShellResult(-1, out.toString() + "\n[已中断]")
                else ShellResult(-1, out.toString() + "\n[超时 ${timeoutMs / 1000}s，已中止]")
            }
            pump.join(2000)
            ShellResult(p.exitValue(), out.toString())
        }
            .getOrElse { ShellResult(NO_LOCAL, it.message ?: "本地执行失败") }
    }
}
