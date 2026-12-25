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

object RevEnv {

    const val JADX = "jadx"
    const val APKTOOL = "apktool"
    const val RADARE2 = "radare2"

    val IDS = listOf(JADX, APKTOOL, RADARE2)

    const val JADX_VER = "1.5.3"
    const val JADX_URL_SF =
        "https://sourceforge.net/projects/jadx.mirror/files/v$JADX_VER/jadx-$JADX_VER.zip/download"
    const val JADX_URL_GH =
        "https://github.com/skylot/jadx/releases/download/v$JADX_VER/jadx-$JADX_VER.zip"

    class Dep(
        val id: String,
        val name: String,
        val hint: String,
        val probes: List<String>,
        val sizeText: String,
        val installCmd: String,
        val uninstallCmd: String,
    ) {

        fun present(): Boolean = probes.any { Linux.existsIn(it) }
    }

    fun mirrorCmd(mirror: String): String {
        val host =
            if (mirror == RevConf.MIRROR_OFFICIAL) "http://ports.ubuntu.com/ubuntu-ports/"
            else "https://mirrors.tuna.tsinghua.edu.cn/ubuntu-ports/"
        return "sed -i -E 's#^URIs: .*#URIs: $host#' /etc/apt/sources.list.d/ubuntu.sources 2>/dev/null; "
    }

    private const val APT_PREP =
        "export DEBIAN_FRONTEND=noninteractive; " +
            "if [ ! -f /var/lib/apt/.bai_stamp ]; then apt-get update -y && touch /var/lib/apt/.bai_stamp; fi; "

    private const val APT_INSTALL =
        "apt-get install -y --no-install-recommends %s || " +
            "{ rm -f /var/lib/apt/.bai_stamp; apt-get update -y && touch /var/lib/apt/.bai_stamp; " +
            "apt-get install -y --no-install-recommends %s; }"

    private val BASE_ENSURE =
        "if ! command -v curl >/dev/null 2>&1 || ! command -v unzip >/dev/null 2>&1; then " +
            String.format(APT_INSTALL, "curl unzip ca-certificates", "curl unzip ca-certificates") +
            "; fi; "

    private val JAVA_ENSURE =
        "if ! command -v java >/dev/null 2>&1; then " +
            String.format(APT_INSTALL, "openjdk-17-jre-headless", "openjdk-17-jre-headless") +
            "; fi; "

    private const val JADX_DOWNLOAD =
        "(curl -fL --connect-timeout 20 --retry 2 -o /tmp/jadx.zip '$JADX_URL_SF' || " +
            "curl -fL --connect-timeout 20 --retry 2 -o /tmp/jadx.zip '$JADX_URL_GH') && " +
            "rm -rf /opt/jadx && unzip -oq /tmp/jadx.zip -d /opt/jadx && " +
            "chmod +x /opt/jadx/bin/jadx && ln -sf /opt/jadx/bin/jadx /usr/local/bin/jadx && " +
            "rm -f /tmp/jadx.zip; jadx --version"

    val DEPS: List<Dep> =
        listOf(
            Dep(
                JADX,
                "jadx",
                "dex / apk 反编译成 Java 源码，追逻辑、看实现的主力",
                listOf("opt/jadx/bin/jadx", "usr/local/bin/jadx"),
                "≈112 MB",
                APT_PREP + BASE_ENSURE + JAVA_ENSURE + JADX_DOWNLOAD,
                "rm -rf /opt/jadx /usr/local/bin/jadx && echo removed jadx",
            ),
            Dep(
                APKTOOL,
                "apktool",
                "拆包与回编：反编译 AndroidManifest / 资源 / smali，可改后重打包",
                listOf("usr/bin/apktool"),
                "≈90 MB",
                APT_PREP +
                    String.format(APT_INSTALL, "apktool", "apktool") +
                    "; apktool --version 2>&1 | head -1",
                "export DEBIAN_FRONTEND=noninteractive; apt-get remove -y --purge apktool && apt-get autoremove -y",
            ),
            Dep(
                RADARE2,
                "radare2",
                "so 逆向：反汇编、函数分析、交叉引用与导入导出符号",
                listOf("usr/bin/r2", "usr/bin/radare2"),
                "≈30 MB",
                APT_PREP +
                    String.format(APT_INSTALL, "radare2", "radare2") +
                    "; r2 -v 2>&1 | head -1",
                "export DEBIAN_FRONTEND=noninteractive; apt-get remove -y --purge radare2 && apt-get autoremove -y",
            ),
        )

    fun dep(id: String): Dep? = DEPS.firstOrNull { it.id == id }

    fun install(id: String, timeoutMs: Long = 1_800_000L): ShellResult {
        val d = dep(id) ?: return ShellResult(-1, "不认识的依赖：$id")
        if (!Linux.installed()) {
            return ShellResult(-1, "还没装 Ubuntu 环境：设置 → 扩展 → Linux 环境 里点安装后再回来")
        }
        return Linux.run(mirrorCmd(RevConf.load().mirror) + d.installCmd, timeoutMs)
    }

    fun uninstall(id: String, timeoutMs: Long = 600_000L): ShellResult {
        val d = dep(id) ?: return ShellResult(-1, "不认识的依赖：$id")
        if (!Linux.installed()) {
            return ShellResult(-1, "还没装 Ubuntu 环境：设置 → 扩展 → Linux 环境 里点安装后再回来")
        }
        return Linux.run("export DEBIAN_FRONTEND=noninteractive; " + d.uninstallCmd, timeoutMs)
    }

    fun tail(out: String, lines: Int = 24): String {
        val kept = out.trim().lines().map { it.trimEnd() }.filter { it.isNotBlank() }
        if (kept.size <= lines) return kept.joinToString("\n")
        return "… " +
            (kept.size - lines) +
            " lines skipped\n" +
            kept.takeLast(lines).joinToString("\n")
    }

    fun installed(): List<String> = DEPS.filter { it.present() }.map { it.id }
}
