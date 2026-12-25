/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-16
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.sys.a11y

import android.os.Build
import b.ai.core.cfg.app.Cfg
import b.ai.core.model.chat.WorkMode

internal enum class QuietLevel(val id: String, val labelRes: Int, val hintRes: Int) {
    OFF("off", b.ai.R.string.a11y_quiet_off_t, b.ai.R.string.a11y_quiet_off_d),
    GUARD("guard", b.ai.R.string.a11y_quiet_guard_t, b.ai.R.string.a11y_quiet_guard_d),
    ISOLATE("isolate", b.ai.R.string.a11y_quiet_iso_t, b.ai.R.string.a11y_quiet_iso_d),
}

internal data class QuietSupport(
    val canGuard: Boolean,
    val canIsolate: Boolean,
    val note: String = "",
)

internal data class WinSig(
    val pkg: String,
    val cls: String,
    val wid: Int,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
    val displayId: Int,
) {

    val brief: String
        get() = "$pkg/${cls.substringAfterLast('.')}#w$wid@d$displayId"

    fun same(other: WinSig?): Boolean = other != null && this == other
}

object Quiet {

    internal fun snapshot(s: A11yService): WinSig? {
        val root = runCatching { s.rootInActiveWindow }.getOrNull() ?: return null
        runCatching { root.refresh() }
        val pkg = runCatching { root.packageName?.toString() }.getOrNull() ?: return null
        val cls = runCatching { root.className?.toString() }.getOrNull().orEmpty()
        val wid = runCatching { root.windowId }.getOrDefault(0)
        val rect = android.graphics.Rect()
        runCatching { root.getBoundsInScreen(rect) }
        val disp = displayOf(s, wid)
        return WinSig(pkg, cls, wid, rect.left, rect.top, rect.right, rect.bottom, disp)
    }

    private fun displayOf(s: A11yService, wid: Int): Int {
        val fallback = android.view.Display.DEFAULT_DISPLAY
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return fallback
        val win =
            runCatching { s.windows?.firstOrNull { it.id == wid } }.getOrNull() ?: return fallback
        return runCatching { win.displayId }.getOrDefault(fallback)
    }

    internal fun guardBefore(before: WinSig?, now: WinSig?): String? {
        if (now == null) {
            return "勿扰操作：读不到当前前台窗口，无法确认落点，已中止本次操作。" + "屏幕可能在锁屏 / 权限弹窗，或无障碍服务刚被系统回收。"
        }

        if (before == null) return null
        if (before.same(now)) return null
        return "勿扰操作：前台窗口在执行过程中变了（${before.brief} → ${now.brief}），" +
            "本次操作已中止。界面已经不是刚才那一个，先重新 see / tree 取最新坐标再动手。"
    }

    internal fun guardAfter(before: WinSig?, after: WinSig?): String? {
        if (before == null || after == null) return null
        if (before.same(after)) return null
        return "（勿扰提醒：动作后前台变成了 ${after.brief}，界面已被这次操作带走了）"
    }

    internal fun support(s: A11yService): QuietSupport {
        val canGuard = snapshot(s) != null
        val shell = shellReady(s)
        val note =
            when {
                !canGuard && !shell -> "读不到前台窗口，也没有 Shizuku / Root，勿扰操作无法启用"
                !shell -> "隔离副屏需要 Shizuku 或 Root：无障碍手势接口没有 display 参数，只能靠 shell 的 input -d 注入"
                else -> ""
            }
        return QuietSupport(canGuard, shell, note)
    }

    private fun shellReady(c: android.content.Context): Boolean {
        if (Cfg.workMode == WorkMode.ROOT) {
            return runCatching { b.ai.device.shell.root.Root.probe().ok }.getOrDefault(false)
        }
        if (Cfg.workMode == WorkMode.SHIZUKU) {
            return runCatching { b.ai.device.shell.root.Shiz.probe(c).ok }.getOrDefault(false)
        }

        return false
    }

    internal fun effective(requested: String, sup: QuietSupport): Pair<String, String> {
        if (requested == "off") return "off" to ""
        if (requested == "isolate" && !sup.canIsolate) {
            return if (sup.canGuard) {
                "guard" to "副屏隔离不可用，已降级为窗口校验。${sup.note}"
            } else {
                "off" to "勿扰操作不可用，已关闭。${sup.note}"
            }
        }
        if (requested == "guard" && !sup.canGuard) {
            return "off" to "勿扰操作不可用，已关闭。${sup.note}"
        }
        return requested to ""
    }

    private fun sh(cmd: String): Pair<Boolean, String> {
        val r =
            when (Cfg.workMode) {
                WorkMode.ROOT -> runCatching {
                        val s = b.ai.device.shell.root.Root.run(cmd)
                        s.ok to s.out
                    }
                        .getOrElse { false to (it.message ?: "root 通道异常") }

                WorkMode.SHIZUKU -> runCatching {
                        val s = b.ai.device.shell.root.Shiz.run(cmd)
                        s.ok to s.out
                    }
                        .getOrElse { false to (it.message ?: "Shizuku 通道异常") }

                else -> false to "当前是普通模式，没有 shell 通道"
            }
        return r
    }

    internal fun moveToDisplay(pkg: String, displayId: Int): String? {
        if (pkg.isBlank()) return "包名为空，无法隔离"
        if (displayId <= 0) return "副屏显示 id 无效：$displayId"
        val (ok, out) = sh("am display move-stack $displayId $pkg")
        if (ok) return null
        return "副屏隔离失败：${out.take(300)}"
    }

    internal fun backToMain(pkg: String): String? {
        if (pkg.isBlank()) return "包名为空"
        val (ok, out) = sh("am display move-stack 0 $pkg")
        if (ok) return null
        return "搬回主屏失败：${out.take(300)}"
    }

    internal fun secondaryDisplay(c: android.content.Context): Int? {
        val dm =
            runCatching {
                c.getSystemService(android.content.Context.DISPLAY_SERVICE)
                    as android.hardware.display.DisplayManager
            }
                .getOrNull() ?: return null
        val ids = runCatching { dm.displays.map { it.displayId } }.getOrDefault(emptyList())
        return ids.firstOrNull { it != android.view.Display.DEFAULT_DISPLAY }
    }

    internal fun input(displayId: Int, args: String): String? {
        if (displayId <= 0) return "副屏显示 id 无效：$displayId"
        val (ok, out) = sh("input -d $displayId $args")
        if (ok) return null
        return "副屏注入失败：${out.take(200)}"
    }

    internal fun isolate(s: A11yService, pkg: String): Pair<Int, String> {
        if (pkg.isBlank()) return 0 to "拿不到前台包名，副屏隔离不可用，已降级为窗口校验。"
        val eff = effective("isolate", support(s))
        if (eff.first != "isolate") return 0 to eff.second
        val disp = secondaryDisplay(s) ?: return 0 to "本机没有副屏，副屏隔离不可用，已降级为窗口校验。"
        val err = moveToDisplay(pkg, disp)
        if (err != null) return 0 to "$err 已降级为窗口校验。"
        return disp to ""
    }
}
