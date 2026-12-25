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

package b.ai.device.sys.a11y

import android.content.Context
import b.ai.core.cfg.app.Cfg
import b.ai.core.model.chat.WorkMode
import b.ai.device.shell.local.ShellResult
import b.ai.device.shell.root.Root
import b.ai.device.shell.root.Shiz
import java.util.concurrent.atomic.AtomicBoolean

object AutoA11y {
    private const val WAIT_MS = 4_000L
    private const val SU_PROBE_MS = 20_000L
    private const val COOL_MS = 30_000L

    @Volatile private var lastTry = 0L

    private val busy = AtomicBoolean(false)

    private fun order(): List<String> =
        if (Cfg.workMode == WorkMode.ROOT) listOf("root", "shizuku") else listOf("shizuku", "root")

    fun quickChannel(ctx: Context): String? {
        val shiz = Shiz.probe(ctx).ok
        val root = Root.suPath() != null
        return order().firstOrNull { (it == "shizuku" && shiz) || (it == "root" && root) }
    }

    fun channels(ctx: Context): List<String> {
        val shiz = Shiz.probe(ctx).ok
        val root = Root.probe(SU_PROBE_MS).ok
        return order().filter { (it == "shizuku" && shiz) || (it == "root" && root) }
    }

    private fun exec(ch: String, cmd: String): ShellResult =
        if (ch == "root") Root.run(cmd, 30_000L) else Shiz.run(cmd, timeoutMs = 30_000L)

    fun run(ctx: Context, onStep: ((Int, String) -> Unit)? = null): Boolean {
        if (!busy.compareAndSet(false, true)) return false
        lastTry = System.currentTimeMillis()
        try {
            if (A11y.ready()) {
                onStep?.invoke(2, "")
                return true
            }
            onStep?.invoke(0, "")
            val list = channels(ctx)
            if (list.isEmpty()) {
                onStep?.invoke(3, "没有 Shizuku / Root 权限")
                return false
            }
            val comp = ctx.packageName + "/" + A11yService::class.java.name
            val errs = ArrayList<String>()
            for (ch in list) {
                onStep?.invoke(1, if (ch == "root") "正在用 Root 写入无障碍设置" else "正在用 Shizuku 写入无障碍设置")
                val bad = activate(ch, comp)
                if (bad == null) {
                    onStep?.invoke(2, "")
                    return true
                }
                errs.add((if (ch == "root") "Root" else "Shizuku") + "：" + bad)
            }
            onStep?.invoke(3, errs.joinToString("；"))
            return false
        } catch (e: Exception) {
            onStep?.invoke(3, e.message ?: e.javaClass.simpleName)
            return false
        } finally {
            busy.set(false)
        }
    }

    private fun activate(ch: String, comp: String): String? {
        val cur = exec(ch, "settings get secure enabled_accessibility_services")
        if (cur.code != 0) return cur.out.trim().ifBlank { "读取当前设置失败（退出码 ${cur.code}）" }
        val items =
            cur.out
                .trim()
                .trim('\'')
                .split(':')
                .map { it.trim() }
                .filter { it.isNotEmpty() && it != "null" }
        val rest = items.filter { it != comp }

        if (rest.size != items.size) {
            val off = exec(ch, putSvc(rest.joinToString(":")))
            if (off.code != 0) return off.out.trim().ifBlank { "摘掉旧值时写入失败（退出码 ${off.code}）" }
            Thread.sleep(300L)
        }
        val on = exec(ch, putSvc((rest + comp).joinToString(":")))
        if (on.code != 0) return on.out.trim().ifBlank { "写入服务列表失败（退出码 ${on.code}）" }

        exec(ch, "settings put secure accessibility_enabled 0")
        Thread.sleep(150L)
        val sw = exec(ch, "settings put secure accessibility_enabled 1")
        if (sw.code != 0) return sw.out.trim().ifBlank { "打开无障碍总开关失败（退出码 ${sw.code}）" }
        val end = System.currentTimeMillis() + WAIT_MS
        while (System.currentTimeMillis() < end) {
            if (A11y.ready()) return null
            Thread.sleep(200L)
        }

        val now =
            exec(ch, "settings get secure enabled_accessibility_services")
                .out
                .trim()
                .trim('\'')
                .trim()
        val flag = exec(ch, "settings get secure accessibility_enabled").out.trim()
        val v = if (now.isEmpty() || now == "null") "空" else now
        return "设置已写入但系统没挂上（服务列表=$v，总开关=$flag）"
    }

    private fun putSvc(v: String): String =
        if (v.isEmpty()) "settings put secure enabled_accessibility_services ''"
        else "settings put secure enabled_accessibility_services '$v'"

    fun need(ctx: Context): Boolean {
        if (!Cfg.autoA11y) return false
        if (A11y.ready()) return false
        if (System.currentTimeMillis() - lastTry < COOL_MS) return false
        return quickChannel(ctx) != null
    }
}
