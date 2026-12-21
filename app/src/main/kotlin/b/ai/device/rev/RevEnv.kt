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

package b.ai.device.rev

import b.ai.device.shell.local.Linux
import b.ai.device.shell.local.ShellResult

/**
 * Downloadable dependencies of the reverse engineering tool kit.
 *
 * Nothing is bundled: the pure Java APK reader always works, the three external tools are
 * installed on demand inside the built-in Ubuntu rootfs. Presence is probed from the rootfs
 * on every call, so a tool removed by hand in the terminal disappears from the list at once.
 *
 * Tool choices and why:
 *  · jadx     — dex / apk to Java sources, the de facto standard decompiler; no Ubuntu noble
 *               package exists, so it is fetched as the official release zip (SourceForge mirror
 *               first, GitHub release as fallback) and exposed as /usr/local/bin/jadx.
 *  · apktool  — smali / resources decode and rebuild, the Ubuntu noble universe package.
 *  · radare2  — native .so disassembly, analysis and cross references; the Ubuntu noble universe
 *               package. Decompiling to C pseudocode would need Ghidra (≈400 MB), out of scope here.
 */
object RevEnv {

    /** Dependency ids in the order shown in the settings page. */
    const val JADX = "jadx"
    const val APKTOOL = "apktool"
    const val RADARE2 = "radare2"

    val IDS = listOf(JADX, APKTOOL, RADARE2)

    /** Pinned jadx release; both urls carry the same file, one is a mirror of the other. */
    const val JADX_VER = "1.5.3"
    const val JADX_URL_SF =
        "https://sourceforge.net/projects/jadx.mirror/files/v$JADX_VER/jadx-$JADX_VER.zip/download"
    const val JADX_URL_GH =
        "https://github.com/skylot/jadx/releases/download/v$JADX_VER/jadx-$JADX_VER.zip"

    /** One downloadable tool: what it is, how to detect it and how to install it. */
    class Dep(
        val id: String,
        /** Display name, same across locales */
        val name: String,
        /** One line hint of what this tool is good at */
        val hint: String,
        /** Rootfs paths; any existing probe means the tool is installed */
        val probes: List<String>,
        /** Package size shown before the user commits to a download */
        val sizeText: String,
        /** Install command run inside the proot shell */
        val installCmd: String,
        /** Uninstall command run inside the proot shell */
        val uninstallCmd: String
    ) {
        /** True when the tool is present in the rootfs right now */
        fun present(): Boolean = probes.any { Linux.existsIn(it) }
    }

    /** apt prefix that pins the Ubuntu ports mirror, same two choices as the modelling page. */
    fun mirrorCmd(mirror: String): String {
        val host = if (mirror == RevConf.MIRROR_OFFICIAL) "http://ports.ubuntu.com/ubuntu-ports/"
        else "https://mirrors.tuna.tsinghua.edu.cn/ubuntu-ports/"
        return "sed -i -E 's#^URIs: .*#URIs: $host#' /etc/apt/sources.list.d/ubuntu.sources 2>/dev/null; "
    }

    /** Refresh the apt index once; on a missing stamp the install below retries once. */
    private const val APT_PREP =
        "export DEBIAN_FRONTEND=noninteractive; " +
            "if [ ! -f /var/lib/apt/.bai_stamp ]; then apt-get update -y && touch /var/lib/apt/.bai_stamp; fi; "

    private const val APT_INSTALL =
        "apt-get install -y --no-install-recommends %s || " +
            "{ rm -f /var/lib/apt/.bai_stamp; apt-get update -y && touch /var/lib/apt/.bai_stamp; " +
            "apt-get install -y --no-install-recommends %s; }"

    /** curl and unzip must exist before the jadx zip can be fetched and unpacked. */
    private val BASE_ENSURE =
        "if ! command -v curl >/dev/null 2>&1 || ! command -v unzip >/dev/null 2>&1; then " +
            String.format(APT_INSTALL, "curl unzip ca-certificates", "curl unzip ca-certificates") + "; fi; "

    /** jadx is a jar bundle: it needs a JRE even when the jdk package is not installed. */
    private val JAVA_ENSURE =
        "if ! command -v java >/dev/null 2>&1; then " +
            String.format(APT_INSTALL, "openjdk-17-jre-headless", "openjdk-17-jre-headless") + "; fi; "

    /** Fetch the pinned release zip from the mirror first, GitHub as the fallback. */
    private const val JADX_DOWNLOAD =
        "(curl -fL --connect-timeout 20 --retry 2 -o /tmp/jadx.zip '$JADX_URL_SF' || " +
            "curl -fL --connect-timeout 20 --retry 2 -o /tmp/jadx.zip '$JADX_URL_GH') && " +
            "rm -rf /opt/jadx && unzip -oq /tmp/jadx.zip -d /opt/jadx && " +
            "chmod +x /opt/jadx/bin/jadx && ln -sf /opt/jadx/bin/jadx /usr/local/bin/jadx && " +
            "rm -f /tmp/jadx.zip; jadx --version"

    /** The three tools with their probes and install commands. */
    val DEPS: List<Dep> = listOf(
        Dep(
            JADX, "jadx", "dex / apk 反编译成 Java 源码，追逻辑、看实现的主力",
            listOf("opt/jadx/bin/jadx", "usr/local/bin/jadx"), "≈112 MB",
            APT_PREP + BASE_ENSURE + JAVA_ENSURE + JADX_DOWNLOAD,
            "rm -rf /opt/jadx /usr/local/bin/jadx && echo removed jadx"
        ),
        Dep(
            APKTOOL, "apktool", "拆包与回编：反编译 AndroidManifest / 资源 / smali，可改后重打包",
            listOf("usr/bin/apktool"), "≈90 MB",
            APT_PREP + String.format(APT_INSTALL, "apktool", "apktool") + "; apktool --version 2>&1 | head -1",
            "export DEBIAN_FRONTEND=noninteractive; apt-get remove -y --purge apktool && apt-get autoremove -y"
        ),
        Dep(
            RADARE2, "radare2", "so 逆向：反汇编、函数分析、交叉引用与导入导出符号",
            listOf("usr/bin/r2", "usr/bin/radare2"), "≈30 MB",
            APT_PREP + String.format(APT_INSTALL, "radare2", "radare2") + "; r2 -v 2>&1 | head -1",
            "export DEBIAN_FRONTEND=noninteractive; apt-get remove -y --purge radare2 && apt-get autoremove -y"
        )
    )

    /** Look up a dependency by id, null when unknown. */
    fun dep(id: String): Dep? = DEPS.firstOrNull { it.id == id }

    /** Install one dependency; returns the raw proot result for the caller to report. */
    fun install(id: String, timeoutMs: Long = 1_800_000L): ShellResult {
        val d = dep(id) ?: return ShellResult(-1, "不认识的依赖：$id")
        if (!Linux.installed()) {
            return ShellResult(-1, "还没装 Ubuntu 环境：设置 → 扩展 → Linux 环境 里点安装后再回来")
        }
        return Linux.run(mirrorCmd(RevConf.load().mirror) + d.installCmd, timeoutMs)
    }

    /** Remove one dependency from the rootfs. */
    fun uninstall(id: String, timeoutMs: Long = 600_000L): ShellResult {
        val d = dep(id) ?: return ShellResult(-1, "不认识的依赖：$id")
        if (!Linux.installed()) {
            return ShellResult(-1, "还没装 Ubuntu 环境：设置 → 扩展 → Linux 环境 里点安装后再回来")
        }
        return Linux.run("export DEBIAN_FRONTEND=noninteractive; " + d.uninstallCmd, timeoutMs)
    }

    /** Last [lines] non blank lines of process output, with a marker when earlier lines were cut. */
    fun tail(out: String, lines: Int = 24): String {
        val kept = out.trim().lines().map { it.trimEnd() }.filter { it.isNotBlank() }
        if (kept.size <= lines) return kept.joinToString("\n")
        return "… " + (kept.size - lines) + " lines skipped\n" + kept.takeLast(lines).joinToString("\n")
    }

    /** Dependency ids currently installed, in the canonical order. */
    fun installed(): List<String> = DEPS.filter { it.present() }.map { it.id }
}