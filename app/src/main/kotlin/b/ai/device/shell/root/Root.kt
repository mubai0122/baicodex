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

package b.ai.device.shell.root

import b.ai.device.shell.local.Shell
import b.ai.device.shell.local.ShellResult
import java.io.File

object Root {
    enum class State {
        NO_SU,
        DENIED,
        TIMEOUT,
        GRANTED,
    }

    private const val GRANT_TIMEOUT = 60_000L

    data class Probe(val state: State, val desc: String, val suPath: String?) {
        val ok: Boolean
            get() = state == State.GRANTED
    }

    private val commonPaths =
        listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/su/bin/su",
            "/debug_ramdisk/su",
            "/data/adb/ksu/bin/su",
            "/data/adb/ap/bin/su",
        )

    @Volatile private var cached: String? = null

    fun init() {}

    fun warmUp() {
        if (cached != null) return
        Thread { runCatching { probe(GRANT_TIMEOUT) } }.apply { isDaemon = true }.start()
    }

    fun suPath(): String? {
        cached?.let {
            return it
        }
        val p =
            commonPaths.firstOrNull { File(it).exists() }
                ?: Shell.run("command -v su", timeoutMs = 5_000)
                    .out
                    .lineSequence()
                    .map { it.trim() }
                    .firstOrNull { it.startsWith("/") }
        cached = p
        return p
    }

    private fun call(cmd: String, timeoutMs: Long): ShellResult {
        val s =
            suPath()
                ?: return ShellResult(-1, "设备没有 su：需先解锁 bootloader 并刷入 Magisk / KernelSU / APatch")
        return Shell.exec(listOf(s, "-c", cmd), timeoutMs)
    }

    fun probe(timeoutMs: Long = GRANT_TIMEOUT): Probe {
        val path =
            suPath()
                ?: return Probe(
                    State.NO_SU,
                    "设备没有 su：需先解锁 bootloader 并刷入 Magisk / KernelSU / APatch",
                    null,
                )
        val r = call("id", timeoutMs)
        return when {
            r.code == -1 -> Probe(State.TIMEOUT, "等待 su 授权超时：请在 su 授权框点「允许」后重试", path)
            r.out.contains("uid=0") -> Probe(State.GRANTED, "已获得 root（$path）", path)
            else ->
                Probe(
                    State.DENIED,
                    "su 未授权：在 su 管理器里给本应用放行（${r.out.take(120).ifBlank { "无输出，退出码 ${r.code}" }}）",
                    path,
                )
        }
    }

    fun run(cmd: String, timeoutMs: Long = 120_000L): ShellResult {
        val r = call(cmd, timeoutMs)

        if (r.code == -1) return ShellResult(-1, "[root] ${r.out}")

        if (r.code != 0 && r.out.isBlank()) {
            return ShellResult(r.code, "[root] 命令返回 ${r.code} 且无输出：多半是 su 被拒，去 su 管理器放行本应用")
        }
        return r
    }

    fun reset() {
        cached = null
    }
}
