/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-25
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.dsh.pack

import b.ai.device.shell.local.Linux
import b.ai.device.shell.local.ShellResult
import b.ai.device.shell.root.Root
import java.io.File
import b.ai.core.dsh.sdk.DshFile

data class InstallOutcome(
    val ok: Boolean,
    val message: String,
    val pkg: String = "",
)

object DshInstall {

    private const val NODE = "/opt/node24/bin/node"
    private const val DSH_BIN = "/opt/node24/lib/node_modules/@deepseek-ai/dsh/lib/bin.js"

    private const val PROFILE_DIR = "/root/.dsh/profiles/sdk"

    private const val LOCAL_ROOT = "/root/.dsh/local-plugins"

    private const val PATH_PREFIX =
        "PATH=/opt/node24/bin:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin; export PATH; "

    @Volatile private var pnpmReady = false

    @Volatile private var pnpmBin = ""

    private const val ADD_STEPS = 3

    private const val CREATE_STEPS = 4

    private fun findPnpm(): String {
        val probe =
            Linux.run(
                PATH_PREFIX +
                    "P=\$(command -v pnpm 2>/dev/null); " +
                    "[ -n \"\$P\" ] || { [ -x /opt/node24/bin/pnpm ] && P=/opt/node24/bin/pnpm; }; " +
                    "[ -n \"\$P\" ] || { G=\$(npm prefix -g 2>/dev/null); [ -n \"\$G\" ] && [ -x \"\$G/bin/pnpm\" ] && P=\"\$G/bin/pnpm\"; }; " +
                    "echo \"PNPMBIN=\$P\"",
                30_000L,
            )
        val line =
            probe.out.lineSequence().firstOrNull { it.trim().startsWith("PNPMBIN=") } ?: return ""
        return line.trim().removePrefix("PNPMBIN=").trim()
    }

    fun ensurePnpm(): Result<Unit> = runCatching {
        if (pnpmReady && pnpmBin.isNotBlank()) return@runCatching
        if (pnpmBin.isBlank()) pnpmBin = findPnpm()
        if (pnpmBin.isNotBlank()) {
            pnpmReady = true
            return@runCatching
        }

        val r =
            Linux.run(
                PATH_PREFIX +
                    "npm install -g pnpm@9 --no-fund --no-audit 2>&1 | tail -5; " +
                    "echo '--- npm prefix:'; npm prefix -g 2>/dev/null; " +
                    "echo '--- prefix/bin:'; ls -1 \$(npm prefix -g 2>/dev/null)/bin 2>/dev/null | head -20",
                300_000L,
            )
        pnpmBin = findPnpm()
        if (pnpmBin.isBlank()) {
            pnpmReady = false
            throw IllegalStateException("pnpm 仍不可用（npm exit=${r.code}）：${r.out.takeLast(400)}")
        }
        pnpmReady = true
    }

    fun add(
        spec: String,
        onLog: (String) -> Unit = {},
        onStep: (step: Int, total: Int, label: String) -> Unit = { _, _, _ -> },
        onPct: (Int) -> Unit = {},
    ): InstallOutcome {
        val target = spec.trim()
        if (target.isBlank()) return InstallOutcome(false, "安装目标为空")

        onStep(0, ADD_STEPS, "准备 pnpm")
        ensurePnpm().onFailure {
            onStep(ADD_STEPS, ADD_STEPS, "pnpm 不可用")
            return InstallOutcome(false, it.message ?: "pnpm 不可用")
        }
        onLog("pnpm 就绪，开始安装 $target")

        onStep(1, ADD_STEPS, "安装依赖：$target")

        var lastPct = -1
        var peakPct = 0
        onPct(0)
        val r =
            runPlugin("add", target, 600_000L) { line ->
                val p = parsePnpmProgress(line) ?: return@runPlugin

                if (p > peakPct) {
                    peakPct = p
                    if (p != lastPct) {
                        lastPct = p
                        onPct(p)
                    }
                }
            }
        onLog(r.out.takeLast(1200))
        if (r.code == 0) {
            onPct(100)
            onStep(ADD_STEPS, ADD_STEPS, "安装完成")
            val id = shortId(target)
            return InstallOutcome(true, "已安装：$target", id)
        }

        onStep(2, ADD_STEPS, "安装失败，回滚依赖")
        onLog("安装失败（exit=${r.code}），开始回滚…")
        val back = runPlugin("remove", target, 300_000L)
        onLog("回滚结果 exit=${back.code}")
        onStep(ADD_STEPS, ADD_STEPS, "已回滚")
        val pkgName = pkgNameOf(target)
        val hint =
            when {
                r.out.contains("ERR_PNPM_FETCH_404") -> "依赖里有未公开发布的包（常见于依赖 @deepseek-ai 内部包的社区插件）"
                r.out.contains("ERR_PNPM_ADDING_TO_ROOT") -> "工作区根校验（应带 -w，属程序 bug）"
                r.out.contains("EAI_AGAIN") || r.out.contains("ETIMEDOUT") -> "网络超时"
                else -> "原因见上面的安装日志"
            }
        return InstallOutcome(false, "安装失败：$hint（包：$pkgName）")
    }

    fun remove(pkg: String, onLog: (String) -> Unit = {}): InstallOutcome {
        val name =
            pkgNameOf(pkg).ifBlank {
                return InstallOutcome(false, "包名为空")
            }
        ensurePnpm().onFailure {
            return InstallOutcome(false, it.message ?: "pnpm 不可用")
        }
        val r = runPlugin("remove", name, 300_000L)
        onLog(r.out.takeLast(1200))
        return if (r.code == 0) InstallOutcome(true, "已卸载：$name", name)
        else InstallOutcome(false, "卸载失败（exit=${r.code}），原因见日志")
    }

    fun create(
        id: String,
        title: String,
        pkgName: String = "",
        onLog: (String) -> Unit = {},
        onStep: (step: Int, total: Int, label: String) -> Unit = { _, _, _ -> },
        onPct: (Int) -> Unit = {},
    ): Result<String> = runCatching {
        val pid = id.trim().replace(Regex("[^a-zA-Z0-9._-]"), "-").trim('-')
        if (pid.isBlank()) throw IllegalArgumentException("插件 id 不能为空")
        val pkg = pkgName.trim().ifBlank { "bxl-plugin-${pid.lowercase()}" }
        if (!Regex("^(?:@[a-z0-9][a-z0-9._~-]*/)?[a-z0-9][a-z0-9._~-]*$").matches(pkg)) {
            throw IllegalArgumentException("包名不合法（要小写 npm 名）：$pkg")
        }
        val dirAbs = Linux.inside("$LOCAL_ROOT/$pid")

        if (DshFile.isFile(File(dirAbs, "package.json")))
            throw IllegalStateException("已存在同名插件：$LOCAL_ROOT/$pid")
        onStep(0, CREATE_STEPS, "写入骨架文件")

        val desc = title.trim().ifBlank { pid }
        val manifest =
            """
            {
              "name": "$pkg",
              "version": "0.0.1",
              "description": "$desc",
              "type": "module",
              "main": "./index.js",
              "license": "MIT",
              "dsh": {
                "bundle": {
                  "patch": "./cordis.patch.yml"
                }
              }
            }

        """
                .trimIndent()

        val patch =
            """
            # 本插件插入的 loader 行：id 是开关单位，name 必须等于本包包名
            - insert:
                - id: $pid
                  name: '$pkg'

        """
                .trimIndent()

        val index =
            """
                                                                            
                                                                            
                                                                                 
            export const name = '$pid'

                                           
            export const inject = []

            export function apply(ctx) {
              ctx.logger?.info?.('[$pid] loaded')
            }

        """
                .trimIndent()

        writeFile(File(dirAbs, "package.json"), manifest)
        writeFile(File(dirAbs, "cordis.patch.yml"), patch)
        writeFile(File(dirAbs, "index.js"), index)
        onLog("已写入骨架：$LOCAL_ROOT/$pid")

        runCatching { Root.run("chown -R root:root '${dirAbs.absolutePath}'", 20_000L) }

        val r =
            add(
                "file:$LOCAL_ROOT/$pid",
                onLog,
                { s, _, label ->
                    onStep((1 + s).coerceAtMost(CREATE_STEPS), CREATE_STEPS, label)
                },
                onPct,
            )
        if (!r.ok) throw IllegalStateException(r.message)
        "$pkg（$LOCAL_ROOT/$pid）"
    }

    private fun runPlugin(
        sub: String,
        target: String,
        timeoutMs: Long,
        onLine: ((String) -> Unit)? = null,
    ): ShellResult {
        val cmd =
            PATH_PREFIX +
                "cd $PROFILE_DIR && $NODE $DSH_BIN plugin --profile sdk $sub -w ${q(target)} 2>&1; RC=\$?; " +
                fixPermsCmd() +
                "; exit \$RC"
        return Linux.run(cmd, timeoutMs, onLine)
    }

    internal fun parsePnpmProgress(line: String): Int? {
        val s = line.trim()
        if (!s.contains("Progress:") && !s.contains("Packages:")) return null
        if (s.endsWith(", done") || s.endsWith(" done")) return 100
        val resolved =
            Regex("""resolved\s+(\d+)""").find(s)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: return null
        val downloaded =
            Regex("""(?:downloaded|reused)\s+(\d+)""")
                .findAll(s)
                .mapNotNull { it.groupValues.getOrNull(1)?.toIntOrNull() }
                .sum()
        if (resolved <= 0) return null
        return (downloaded * 100 / resolved).coerceIn(0, 100)
    }

    private fun fixPermsCmd(): String =
        "chmod 755 /root /root/.dsh /root/.dsh/profiles $PROFILE_DIR 2>/dev/null; " +
            "chmod 644 $PROFILE_DIR/package.json $PROFILE_DIR/pnpm-lock.yaml $PROFILE_DIR/cordis.patch.yml 2>/dev/null; true"

    private fun writeFile(f: File, body: String) {
        val root = Linux.rootfs.absolutePath
        val abs = f.absolutePath
        val rel = abs.removePrefix(root).removePrefix("/")
        val r =
            if (rel.isNotEmpty() && rel != abs) Linux.writeGuest(rel, body)
            else ShellResult(-1, "路径不在 rootfs 内：$abs")
        if (!r.ok) throw IllegalStateException("写 ${f.name} 失败：${r.out.take(200)}")
    }

    private fun q(s: String): String = "'" + s.replace("'", "'\\''") + "'"

    private fun pkgNameOf(spec: String): String {
        var s = spec.trim()
        if (s.startsWith("file:")) return s.removePrefix("file:")
        if (s.startsWith("link:")) return s.removePrefix("link:")
        val at = s.indexOf('@', 1)
        if (at > 0 && !s.startsWith("git")) s = s.substring(0, at)
        return s
    }

    private fun shortId(spec: String): String =
        pkgNameOf(spec).substringAfter("/").ifBlank { "plugin" }
}
