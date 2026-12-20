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

/**
 * Quiet screen operation, experimental.
 *
 * Half of the problem this file solves is the injected gesture landing on the wrong screen.
 * The accessibility gesture API has no display parameter and always injects into whichever
 * display holds input focus, so when the foreground app changes between the moment a coordinate
 * is read and the moment it is tapped, the tap silently goes somewhere else. [snapshot] and
 * [same] form the comparison the guard is built on: they capture a fingerprint of the focused
 * window before an action and re-read it right after, and any difference aborts the sequence.
 *
 * The other half is display isolation. Because [android.accessibilityservice.AccessibilityService.dispatchGesture]
 * takes no display id, an isolated display can only be driven through the shell input command
 * with an explicit -d, which in turn needs Shizuku or Root. [Route] reports whether that path is
 * available so the caller can fall back to the guard level instead of silently doing nothing.
 */

package b.ai.device.sys.a11y

import android.os.Build
import b.ai.core.cfg.app.Cfg
import b.ai.core.model.chat.WorkMode

/**
 * Selectable quiet operation levels, ordered from cheapest to strongest.
 *
 * The id strings match the values stored by Cfg.a11yQuiet so the enum doubles as the persisted
 * vocabulary: adding a level here means adding its two string resources and nothing else.
 */
internal enum class QuietLevel(val id: String, val labelRes: Int, val hintRes: Int) {
    OFF("off", b.ai.R.string.a11y_quiet_off_t, b.ai.R.string.a11y_quiet_off_d),
    GUARD("guard", b.ai.R.string.a11y_quiet_guard_t, b.ai.R.string.a11y_quiet_guard_d),
    ISOLATE("isolate", b.ai.R.string.a11y_quiet_iso_t, b.ai.R.string.a11y_quiet_iso_d)
}

/** Result of a quiet operation level probe, kept small so the UI can render it directly */
internal data class QuietSupport(
    /** A focused window fingerprint could be read at least once on this device */
    val canGuard: Boolean,
    /** Shell input with an explicit display id is reachable through Shizuku or Root */
    val canIsolate: Boolean,
    /** Human readable reason when a capability is missing, empty when everything works */
    val note: String = ""
)

/**
 * Fingerprint of one window, used to detect that the screen moved under our feet.
 *
 * Only fields that actually change on a foreground switch are kept. Bounds are included because
 * a split screen resize keeps the same package but invalidates every coordinate that was read
 * before, which is exactly the case a package only check would miss.
 */
internal data class WinSig(
    val pkg: String,
    val cls: String,
    val wid: Int,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
    val displayId: Int
) {
    /** Compact form for logs and tool output, no coordinates of the whole tree */
    val brief: String get() = "$pkg/${cls.substringAfterLast('.')}#w$wid@d$displayId"

    /** Same window, same geometry */
    fun same(other: WinSig?): Boolean = other != null && this == other
}

object Quiet {

    /**
     * Read the fingerprint of the window that currently owns the input focus.
     *
     * Returns null when the service is off or the active window can not be read, which the
     * guard treats as "can not verify" rather than "unchanged": letting an unverifiable state
     * pass would defeat the whole point of the guard.
     */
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
    } //取焦点窗口指纹

    // Resolve which display hosts the given window. AccessibilityNodeInfo exposes no display id at
    // all, only the owning AccessibilityWindowInfo does, and that getter arrived in Android 11.
    // Falling back to the default display keeps the signature shape identical on every release.
    private fun displayOf(s: A11yService, wid: Int): Int {
        val fallback = android.view.Display.DEFAULT_DISPLAY
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return fallback
        val win = runCatching { s.windows?.firstOrNull { it.id == wid } }.getOrNull()
            ?: return fallback
        return runCatching { win.displayId }.getOrDefault(fallback)
    } //解析窗口所在显示器

    /**
     * Decide whether an action may run at the current quiet level.
     *
     * The return value is the reason to abort, or null when the caller may proceed. It is
     * written as a plain string because every caller surfaces it to the model verbatim, and a
     * model that reads "前台已经变成 X，本次操作已中止" knows to re-read the tree instead of
     * retrying the same coordinate.
     */
    internal fun guardBefore(before: WinSig?, now: WinSig?): String? {
        if (now == null) {
            return "勿扰操作：读不到当前前台窗口，无法确认落点，已中止本次操作。" +
                "屏幕可能在锁屏 / 权限弹窗，或无障碍服务刚被系统回收。"
        }
        // No snapshot at all means this is the first action of a sequence, nothing to compare
        if (before == null) return null
        if (before.same(now)) return null
        return "勿扰操作：前台窗口在执行过程中变了（${before.brief} → ${now.brief}），" +
            "本次操作已中止。界面已经不是刚才那一个，先重新 see / tree 取最新坐标再动手。"
    } //动作前校验

    /** Same check after the gesture landed, reported as a warning instead of a hard abort */
    internal fun guardAfter(before: WinSig?, after: WinSig?): String? {
        if (before == null || after == null) return null
        if (before.same(after)) return null
        return "（勿扰提醒：动作后前台变成了 ${after.brief}，界面已被这次操作带走了）"
    } //动作后复核

    /**
     * Whether the isolate level can work here.
     *
     * The accessibility gesture API exposes no display parameter, so aiming at a second display
     * has to go through the shell. That needs Shizuku or Root; without one of them the isolate
     * level can not inject anywhere but the focused display and would give a false sense of
     * safety, so the caller degrades to guard.
     */
    internal fun support(s: A11yService): QuietSupport {
        val canGuard = snapshot(s) != null
        val shell = shellReady(s)
        val note = when {
            !canGuard && !shell -> "读不到前台窗口，也没有 Shizuku / Root，勿扰操作无法启用"
            !shell -> "隔离副屏需要 Shizuku 或 Root：无障碍手势接口没有 display 参数，只能靠 shell 的 input -d 注入"
            else -> ""
        }
        return QuietSupport(canGuard, shell, note)
    } //探测能力

    /**
     * Probe the shell channels that can drive another display.
     *
     * Root and Shizuku are probed directly instead of trusting [Cfg.workMode]: the work mode is
     * what the user selected, not what actually answered, and a selected-but-dead channel would
     * otherwise look like a working isolate path. Both probes are cached inside their own
     * objects, so calling this from the settings page is cheap.
     */
    private fun shellReady(c: android.content.Context): Boolean {
        if (Cfg.workMode == WorkMode.ROOT) {
            return runCatching { b.ai.device.shell.root.Root.probe().ok }.getOrDefault(false)
        }
        if (Cfg.workMode == WorkMode.SHIZUKU) {
            return runCatching { b.ai.device.shell.root.Shiz.probe(c).ok }.getOrDefault(false)
        }
        // Normal mode has no elevated channel at all, so isolation can never work there
        return false
    } //探测高权限通道

    /**
     * Effective level after degradation.
     *
     * Returns the level that will actually be used together with an optional note the caller
     * shows once. Isolation degrades to guard, and guard degrades to off only when not even a
     * window fingerprint can be read.
     */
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
    } //降级

    /** Run one shell command through the current elevated channel and report success plus output */
    private fun sh(cmd: String): Pair<Boolean, String> {
        val r = when (Cfg.workMode) {
            WorkMode.ROOT -> runCatching {
                val s = b.ai.device.shell.root.Root.run(cmd)
                s.ok to s.out
            }.getOrElse { false to (it.message ?: "root 通道异常") }

            WorkMode.SHIZUKU -> runCatching {
                val s = b.ai.device.shell.root.Shiz.run(cmd)
                s.ok to s.out
            }.getOrElse { false to (it.message ?: "Shizuku 通道异常") }

            else -> false to "当前是普通模式，没有 shell 通道"
        }
        return r
    } //跑一条高权限命令

    /**
     * Move the top activity stack of [pkg] to the secondary display.
     *
     * This is the only supported way to get an app onto another display without passing
     * --display to am start, which SafeActivityOptions rejects for every uid. Returns null on
     * success, or the failure text, so the caller can degrade to guard and tell the user.
     */
    internal fun moveToDisplay(pkg: String, displayId: Int): String? {
        if (pkg.isBlank()) return "包名为空，无法隔离"
        if (displayId <= 0) return "副屏显示 id 无效：$displayId"
        val (ok, out) = sh("am display move-stack $displayId $pkg")
        if (ok) return null
        return "副屏隔离失败：${out.take(300)}"
    } //把应用搬到副屏

    /** Bring the stack back to the main display so the user is not left staring at a dark screen */
    internal fun backToMain(pkg: String): String? {
        if (pkg.isBlank()) return "包名为空"
        val (ok, out) = sh("am display move-stack 0 $pkg")
        if (ok) return null
        return "搬回主屏失败：${out.take(300)}"
    } //搬回主屏

    /**
     * First display other than the default one, or null when the device has only one screen.
     *
     * Queried from DisplayManager rather than from the accessibility window list: an app that
     * has not been moved yet has no window on the secondary display, so the window list can
     * only ever confirm a display that already hosts something.
     */
    internal fun secondaryDisplay(c: android.content.Context): Int? {
        val dm = runCatching {
            c.getSystemService(android.content.Context.DISPLAY_SERVICE) as android.hardware.display.DisplayManager
        }.getOrNull() ?: return null
        val ids = runCatching { dm.displays.map { it.displayId } }.getOrDefault(emptyList())
        return ids.firstOrNull { it != android.view.Display.DEFAULT_DISPLAY }
    } //取副屏 id

    /**
     * Inject one input command aimed at a specific display.
     *
     * Required because dispatchGesture carries no display id at all: the accessibility channel
     * always reaches the display that holds input focus, which makes it unable to target an
     * isolated screen on purpose. Returns null on success, or the failure text.
     */
    internal fun input(displayId: Int, args: String): String? {
        if (displayId <= 0) return "副屏显示 id 无效：$displayId"
        val (ok, out) = sh("input -d $displayId $args")
        if (ok) return null
        return "副屏注入失败：${out.take(200)}"
    } //向指定显示器注入

    /**
     * Arrange isolation for [pkg] and report the display to inject into.
     *
     * Returns the display id together with an empty note on success, or 0 with the reason the
     * caller should surface while it falls back to the plain accessibility path. Degrading is
     * deliberate: a level that silently does nothing would be worse than telling the user.
     */
    internal fun isolate(s: A11yService, pkg: String): Pair<Int, String> {
        if (pkg.isBlank()) return 0 to "拿不到前台包名，副屏隔离不可用，已降级为窗口校验。"
        val eff = effective("isolate", support(s))
        if (eff.first != "isolate") return 0 to eff.second
        val disp = secondaryDisplay(s) ?: return 0 to "本机没有副屏，副屏隔离不可用，已降级为窗口校验。"
        val err = moveToDisplay(pkg, disp)
        if (err != null) return 0 to "$err 已降级为窗口校验。"
        return disp to ""
    } //布置副屏隔离
} //勿扰操作