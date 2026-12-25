/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 08:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.sys.hw

import b.ai.core.cfg.app.Cfg
import b.ai.core.model.chat.WorkMode
import b.ai.device.shell.local.Shell
import b.ai.device.shell.local.ShellResult
import b.ai.device.shell.root.Root
import b.ai.device.shell.root.Shiz

object Priv {

    data class Run(val res: ShellResult, val trail: String) {
        val ok: Boolean
            get() = res.ok && !looksDenied(res.out)
    }

    private fun order(): List<Path> =
        when (Cfg.workMode) {
            WorkMode.ROOT -> listOf(Path.ROOT, Path.SHIZUKU, Path.SHELL)
            WorkMode.SHIZUKU -> listOf(Path.SHIZUKU, Path.ROOT, Path.SHELL)
            WorkMode.NORMAL -> listOf(Path.ROOT, Path.SHIZUKU, Path.SHELL)
        }

    fun exec(cmd: String, timeoutMs: Long = 30_000L): Run {
        val trail = StringBuilder()
        for (p in order()) {
            val r =
                when (p) {
                    Path.ROOT -> Root.run(cmd, timeoutMs)
                    Path.SHIZUKU -> Shiz.run(cmd, null, timeoutMs)
                    else -> Shell.run(cmd, null, timeoutMs)
                }
            if (r.code == -1) {
                trail.append(if (trail.isEmpty()) "" else " -> ").append(p.label).append(" 不可用")
                continue
            }
            val hit = r.ok && !looksDenied(r.out)
            trail.append(if (trail.isEmpty()) "" else " -> ")
            if (hit) {
                trail.append(p.label).append(" 成功")
                return Run(r, trail.toString().trim())
            }
            val why = r.out.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
            trail.append(p.label).append(" 退出码 ").append(r.code)
            if (why.isNotEmpty()) trail.append("（").append(why.take(80)).append("）")
        }
        return Run(ShellResult(1, "所有通道都不可用"), trail.toString().trim().ifEmpty { "无可用通道" })
    }

    fun looksDenied(out: String): Boolean {
        val t = out.lowercase()
        return t.contains("permission denied") ||
            t.contains("securityexception") ||
            t.contains("not allowed") ||
            t.contains("operation not permitted") ||
            t.contains("requires ") ||
            t.contains("unknown command") ||
            t.contains("inaccessible or not found")
    }

    fun get(namespace: String, key: String, timeoutMs: Long = 15_000L): String? {
        val r = exec("settings get $namespace $key", timeoutMs)
        if (!r.ok) return null
        return r.res.out.trim().takeIf { it.isNotEmpty() && it != "null" }
    }

    fun put(namespace: String, key: String, value: String, timeoutMs: Long = 15_000L): Run =
        exec("settings put $namespace $key $value", timeoutMs)
}
