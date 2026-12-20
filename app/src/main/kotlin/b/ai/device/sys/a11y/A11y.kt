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
import b.ai.core.cfg.app.Cfg
import b.ai.device.sys.host.Capsule
import b.ai.device.pet.Pet
import b.ai.net.api.llm.text
import b.ai.ui.widget.tap

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.accessibilityservice.GestureDescription
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Display
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** 屏幕操作：无障碍侧读控件树、注入手势、截图。服务没开时所有调用一律返回失败原因 */
object A11y {
    internal const val TAG = "bai.a11y"

    @Volatile
    private var svc: A11yService? = null

    fun attach(s: A11yService) {
        svc = s
    }

    fun detach(s: A11yService) {
        if (svc === s) svc = null
    }

    fun ready(): Boolean = svc != null

    /**
     * The connected service, for callers that need to read accessibility state directly.
     *
     * Kept internal: the service instance itself must never leak outside the a11y package, but
     * the quiet level probe needs it to fingerprint the focused window and to check whether a
     * shell channel exists on this device.
     */
    internal fun service(): A11yService? = svc

    /** 没权限时置 true：界面据此弹引导，用户开完再置回 false */
    val needPerm = b.ai.core.misc.state.MainState(false)

    /**
     * Fingerprint of the focused window left by the previous action of the current sequence.
     *
     * This is what makes the quiet guard able to fire at all: comparing a snapshot to itself is
     * a no-op, so the comparison has to cross actions. It is cleared by [quietReset] whenever a
     * sequence ends, and it is intentionally volatile because gestures run on the service thread.
     */
    @Volatile
    private var lastSig: WinSig? = null

    fun askPerm() {
        needPerm.value = true
    }

    fun permHandled() {
        needPerm.value = false
    }

    fun name(): String = svc?.let { it::class.java.simpleName } ?: "未开启"

    /** 服务状态：开着才下发 screen 工具，否则模型看不到这个能力 */
    fun status(): String {
        val s = svc ?: return "无障碍服务未开启：设置 → 无障碍 → 已下载的服务 → BaiAgent 打开"
        val pkg = runCatching { s.rootInActiveWindow?.packageName?.toString() }.getOrNull()
        return "无障碍服务已连接" + (pkg?.let { "，当前前台 $it" } ?: "，暂无可读窗口")
    } //服务是否就绪

    /** 控件树：一行一个可交互/有文字的节点，坐标是屏幕绝对坐标 */
    fun dump(maxNodes: Int = 400, all: Boolean = false): String {
        val s = svc ?: return "无障碍服务未开启，先在设置里打开 BaiAgent 的屏幕操作"
        val roots = windowRoots(s)
        if (roots.isEmpty()) return "拿不到任何窗口的控件树（可能在锁屏 / 权限弹窗 / 系统禁止截取的安全界面）"
        val pkgs = roots.mapNotNull { runCatching { it.packageName?.toString() }.getOrNull() }.distinct()
        Log.i(TAG, "dump windows=" + roots.size + " pkgs=" + pkgs)
        val sb = StringBuilder()
        var n = 0
        val r = Rect()
        fun walk(node: AccessibilityNodeInfo?, depth: Int, tag: String) {
            if (node == null || n >= maxNodes) return
            val cls = node.className?.toString()?.substringAfterLast('.') ?: "?"
            val text = node.text?.toString()?.trim().orEmpty()
            val desc = node.contentDescription?.toString()?.trim().orEmpty()
            val id = node.viewIdResourceName?.substringAfterLast('/').orEmpty()
            val click = node.isClickable
            val edit = node.isEditable
            val scroll = node.isScrollable
            val show = all || text.isNotBlank() || desc.isNotBlank() || id.isNotBlank() || click || edit || scroll
            if (show) {
                n++
                node.getBoundsInScreen(r)
                sb.append(n).append(". ").append(tag).append(cls)
                if (text.isNotBlank()) sb.append(" text=\"").append(text.take(60)).append('"')
                if (desc.isNotBlank()) sb.append(" desc=\"").append(desc.take(60)).append('"')
                if (id.isNotBlank()) sb.append(" id=").append(id)
                if (click) sb.append(" click")
                if (edit) sb.append(" input")
                if (scroll) sb.append(" scroll")
                if (!node.isVisibleToUser) sb.append(" hidden")
                sb.append(" [").append(r.left).append(',').append(r.top).append("][").append(r.right).append(',')
                    .append(r.bottom).append("] center=").append((r.left + r.right) / 2).append(',')
                    .append((r.top + r.bottom) / 2).append('\n')
            }
            if (depth < 32) for (i in 0 until node.childCount) walk(node.getChild(i), depth + 1, tag)
        }
        roots.forEachIndexed { i, root ->
            val pkg = runCatching { root.packageName?.toString() }.getOrNull() ?: "?"
            val tag = if (roots.size > 1) "w${i + 1}:" else ""
            sb.append("窗口").append(i + 1).append(": ").append(pkg).append('\n')
            walk(root, 0, tag)
        }
        if (n == 0) {
            val raw = dump(maxNodes, true)
            return "默认过滤后没有可读控件，下面是诊断模式（含空壳容器）：\n" + raw
        }
        sb.append("共 ").append(n).append(" 个可读控件（坐标可直接用于 tap / long / swipe）")
        if (roots.size > 1) sb.append("，来自 ").append(roots.size).append(" 个窗口")
        return sb.toString()
    } //读当前界面控件树

    /** 取所有可读窗口的根：先 activeWindow，再 getWindows() 兜底并去重，第三方 app 的树往往只能从后者拿到 */
    private fun windowRoots(s: A11yService): List<AccessibilityNodeInfo> {
        val out = ArrayList<AccessibilityNodeInfo>()
        runCatching { s.rootInActiveWindow }.getOrNull()?.let { r ->
            runCatching { r.refresh() }
            out.add(r)
        }
        runCatching { s.windows }.getOrNull().orEmpty().forEach { w ->
            val r = runCatching { w.root }.getOrNull() ?: return@forEach
            if (out.any { runCatching { it.windowId == r.windowId }.getOrDefault(false) }) return@forEach
            runCatching { r.refresh() }
            out.add(r)
        }
        return out
    } //取窗口根列表

    /** 点击用的按下时长：原来取系统 tapTimeout（100ms），压到 50ms 让模型连点时更跟手，仍然够被识别为正常点击 */
    private const val TAP_MS = 50L

    /**
     * 动作前置检查：服务在不在、屏幕亮不亮、是否锁屏、坐标合不合法。
     * 返回 null 表示可以执行，否则是给模型看的具体原因（比「已执行」却没动一下强）。
     */
    private fun precheck(x: Int, y: Int, needSecond: Boolean = false, x2: Int = 0, y2: Int = 0): String? {
        val s = svc ?: return "无障碍服务未开启，先在设置里打开 BaiAgent 的屏幕操作"
        if (x < 0 || y < 0) return "坐标无效（x=$x, y=$y）：先用 action=tree 或 see 取控件中心坐标，再传整数坐标"
        if (needSecond && (x2 < 0 || y2 < 0)) return "终点坐标无效（x2=$x2, y2=$y2）：swipe 需要 x/y 与 x2/y2 四个整数"
        val pm = s.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
        if (pm != null && !pm.isInteractive) return "屏幕是熄的：先亮屏再操作（可先 exec_shell input keyevent 224 唤醒）"
        val km = s.getSystemService(Context.KEYGUARD_SERVICE) as? android.app.KeyguardManager
        if (km != null && km.isKeyguardLocked) return "设备处于锁屏状态：先解锁再做屏幕操作"
        val (w, h) = screenSize(s)
        if (x >= w || y >= h || (needSecond && (x2 >= w || y2 >= h))) {
            return "坐标超出屏幕范围（当前屏幕 ${w}x$h）：控件树里的坐标才是屏幕绝对坐标，注意别用截图缩放后的坐标"
        }
        return null
    } //前置检查

    /** 真实屏幕尺寸（含状态栏与导航栏），用来卡坐标越界 */
    private fun screenSize(c: Context): Pair<Int, Int> = runCatching {
        val wm = c.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val b = wm.currentWindowMetrics.bounds
            b.width() to b.height()
        } else {
            val d = android.util.DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(d)
            d.widthPixels to d.heightPixels
        }
    }.getOrDefault(1080 to 2400)

    /**
     * Result of trying to route one gesture through the isolated display path.
     *
     * [handled] tells the caller the shell already delivered the gesture and the accessibility
     * channel must be skipped. When it is false, [note] carries the reason the routing degraded
     * so the caller can surface it instead of pretending nothing happened.
     */
    private data class IsoOutcome(val handled: Boolean, val text: String = "", val note: String = "")

    /**
     * Deliver [cmd] on the isolated display when the isolate level is active.
     *
     * The accessibility gesture API always injects into the display that holds input focus, so
     * a deliberately chosen display can only be reached through the shell. Every failure here
     * degrades to the accessibility path with a note rather than failing the action outright:
     * isolation is an enhancement, and losing it must not break basic screen control.
     */
    private fun isoRoute(s: A11yService, before: WinSig?, cmd: String): IsoOutcome {
        if (!Cfg.a11yQuietIso) return IsoOutcome(false)
        val (disp, note) = Quiet.isolate(s, before?.pkg.orEmpty())
        if (disp <= 0) return IsoOutcome(false, note = note)
        val err = Quiet.input(disp, cmd)
        if (err != null) return IsoOutcome(false, note = "$err 已降级为窗口校验。")
        return IsoOutcome(true, "已执行（副屏 d$disp 注入）")
    } //副屏注入路由

    fun tap(x: Int, y: Int): String {
        precheck(x, y)?.let { return it }
        val s = svc ?: return "无障碍服务未开启，先在设置里打开 BaiAgent 的屏幕操作"
        val before = guardEnter(s) ?: return guardAbort(s)
        val iso = isoRoute(s, before, "tap $x $y")
        if (iso.handled) return iso.text + guardLeave(s, before)
        A11yFx.tap(x, y, TAP_MS) //先让涟漪亮起，再下黑手：顺序反了会出现「点完了才看到反馈」
        val r = gesture(TAP_MS) { b ->
            val p = Path().apply { moveTo(x.toFloat(), y.toFloat()) }
            b.addStroke(GestureDescription.StrokeDescription(p, 0, TAP_MS))
        }
        return r + iso.note + guardLeave(s, before)
    } //点击坐标

    fun longPress(x: Int, y: Int, ms: Long = 800L): String {
        precheck(x, y)?.let { return it }
        val s = svc ?: return "无障碍服务未开启，先在设置里打开 BaiAgent 的屏幕操作"
        val before = guardEnter(s) ?: return guardAbort(s)
        val dur = ms.coerceIn(500L, 5000L)
        val iso = isoRoute(s, before, "swipe $x $y $x $y $dur")
        if (iso.handled) return iso.text + guardLeave(s, before)
        A11yFx.longPress(x, y, dur)
        val r = gesture(dur) { b ->
            val p = Path().apply { moveTo(x.toFloat(), y.toFloat()) }
            b.addStroke(GestureDescription.StrokeDescription(p, 0, dur))
        }
        return r + iso.note + guardLeave(s, before)
    } //长按坐标

    fun swipe(x1: Int, y1: Int, x2: Int, y2: Int, ms: Long = 300L): String {
        precheck(x1, y1, true, x2, y2)?.let { return it }
        val s = svc ?: return "无障碍服务未开启，先在设置里打开 BaiAgent 的屏幕操作"
        val before = guardEnter(s) ?: return guardAbort(s)
        val dur = ms.coerceIn(80L, 5000L)
        val iso = isoRoute(s, before, "swipe $x1 $y1 $x2 $y2 $dur")
        if (iso.handled) return iso.text + guardLeave(s, before)
        A11yFx.swipe(x1, y1, x2, y2, dur)
        val r = gesture(dur) { b ->
            val p = Path().apply {
                moveTo(x1.toFloat(), y1.toFloat())
                lineTo(x2.toFloat(), y2.toFloat())
            }
            b.addStroke(GestureDescription.StrokeDescription(p, 0, dur))
        }
        return r + iso.note + guardLeave(s, before)
    } //滑动

    /**
     * Quiet level entry check.
     *
     * Returns the fingerprint to compare against after the gesture, or null when the guard has
     * to abort. A null return is unambiguous only together with [guardAbort], which is why the
     * two are always called as a pair.
     *
     * The comparison is against the window seen at the previous action in this sequence, not
     * against itself: a guard that only compares a value to itself can never fire. The very
     * first action has no prior fingerprint and only has to prove the window is readable now.
     */
    private fun guardEnter(s: A11yService): WinSig? {
        val now = Quiet.snapshot(s) ?: return null
        if (!Cfg.a11yQuietOn) return now
        val prev = lastSig
        // A previous action in this sequence left a fingerprint: the screen must not have moved
        // on since then, otherwise every coordinate read earlier is stale
        if (prev != null && !prev.same(now)) {
            lastSig = now
            return null
        }
        lastSig = now
        return now
    } //序列入口校验

    /** Abort text for the entry check, kept in one place so both callers agree on the wording */
    private fun guardAbort(s: A11yService): String {
        if (!Cfg.a11yQuietOn) return "无障碍服务未开启，先在设置里打开 BaiAgent 的屏幕操作"
        val now = Quiet.snapshot(s)
            ?: return "勿扰操作：读不到当前前台窗口，无法确认落点，已中止本次操作。" +
                "屏幕可能在锁屏 / 权限弹窗，或无障碍服务刚被系统回收。"
        return "勿扰操作：前台窗口在执行过程中变了（现在是 ${now.brief}），本次操作已中止。" +
            "界面已经不是刚才那一个，先重新 see / tree 取最新坐标再动手。"
    } //中止原因

    /** Post gesture check: a foreground swap during the gesture is reported, never hidden */
    private fun guardLeave(s: A11yService, before: WinSig?): String {
        if (!Cfg.a11yQuietOn) return ""
        return Quiet.guardAfter(before, Quiet.snapshot(s)).orEmpty()
    } //动作后复核

    /** Leave the sequence: forget the fingerprint so the next sequence starts clean */
    fun quietReset() {
        lastSig = null
    } //清空序列指纹

    /** 手势注入：dispatchGesture 同步等结果，免得模型以为点过了其实没点 */
    private fun gesture(durMs: Long, build: (GestureDescription.Builder) -> Unit): String {
        val s = svc ?: return "无障碍服务未开启，先在设置里打开 BaiAgent 的屏幕操作"
        val b = GestureDescription.Builder()
        build(b)
        val latch = CountDownLatch(1)
        var ok = false
        val sent = runCatching {
            s.dispatchGesture(b.build(), object : AccessibilityService.GestureResultCallback() {
                override fun onCompleted(g: GestureDescription?) {
                    ok = true
                    latch.countDown()
                }

                override fun onCancelled(g: GestureDescription?) {
                    ok = false
                    latch.countDown()
                }
            }, null)
        }.getOrDefault(false)
        if (!sent) return "手势没发出去（服务可能刚被系统回收，重开无障碍再试）"
        //等待窗口按手势时长算（原来固定 6 秒，超时了一次点击得干等 6 秒才回落，手感很差）
        latch.await(durMs + 2_000L, TimeUnit.MILLISECONDS)
        return if (ok) "已执行" else "手势被系统取消（目标界面可能刚切走了）"
    } //注入一段手势

    /** 全局动作：返回 / 桌面 / 多任务 / 通知栏 / 快捷设置 */
    fun global(which: String): String {
        val s = svc ?: return "无障碍服务未开启，先在设置里打开 BaiAgent 的屏幕操作"
        val code = when (which) {
            "back" -> AccessibilityService.GLOBAL_ACTION_BACK
            "home" -> AccessibilityService.GLOBAL_ACTION_HOME
            "recents" -> AccessibilityService.GLOBAL_ACTION_RECENTS
            "notifications" -> AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS
            "quick" -> AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS
            else -> return "不支持的动作：$which（可用 back / home / recents / notifications / quick）"
        }
        return if (s.performGlobalAction(code)) "已执行 $which" else "系统拒绝执行 $which"
    } //系统级按键

    /** 输入文字：先给焦点节点 SET_TEXT，不认再退剪贴板粘贴 */
    fun input(text: String): String {
        val s = svc ?: return "无障碍服务未开启，先在设置里打开 BaiAgent 的屏幕操作"
        val focus = s.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: s.rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: return "当前界面没有输入框焦点，先 tap 一下输入框再输入"
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        if (runCatching { focus.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args) }.getOrDefault(false)) {
            return "已输入：$text"
        }
        val cm = s.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return "输入失败：拿不到剪贴板"
        runCatching { cm.setPrimaryClip(ClipData.newPlainText("bai", text)) }
        val pasted = runCatching { focus.performAction(AccessibilityNodeInfo.ACTION_PASTE) }.getOrDefault(false)
        return if (pasted) "已粘贴：$text" else "输入失败：这个输入框既不认 SET_TEXT 也不认粘贴，改用 shell 的 input text"
    } //往焦点输入框打字

    /** 截图落盘：失败自动重试（系统对连续截图有间隔限制，短于限制直接返回错误码） */
    fun shot(out: File, retry: Int = 2): String {
        val s = svc ?: return "无障碍服务未开启，先在设置里打开 BaiAgent 的屏幕操作"
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return "系统低于 Android 11，无障碍截图不可用；改用 Shizuku / Root 通道执行 screencap"
        }
        var last = "截图失败"
        for (i in 0..retry) {
            val r = shotOnce(s, out)
            if (r != null) return r
            last = "截图失败（第 ${i + 1} 次）"
            Thread.sleep(1200L)
        }
        return last
    } //截图并保存

    @android.annotation.TargetApi(Build.VERSION_CODES.R)
    private fun shotOnce(s: A11yService, out: File): String? {
        val latch = CountDownLatch(1)
        var done: String? = null
        var err = -1
        val cb = object : AccessibilityService.TakeScreenshotCallback {
            override fun onSuccess(result: AccessibilityService.ScreenshotResult) {
                runCatching {
                    val buf = result.hardwareBuffer
                    val bmp = Bitmap.wrapHardwareBuffer(buf, result.colorSpace)
                        ?.copy(Bitmap.Config.ARGB_8888, false)
                    runCatching { buf.close() }
                    if (bmp != null) {
                        out.parentFile?.mkdirs()
                        FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.JPEG, 82, it) }
                        val w = bmp.width
                        val h = bmp.height
                        bmp.recycle()
                        done = out.absolutePath + "（${w}x$h，" + (out.length() / 1024) + "KB）"
                    }
                }
                latch.countDown()
            }

            override fun onFailure(errorCode: Int) {
                err = errorCode
                latch.countDown()
            }
        }
        runCatching { s.takeScreenshot(Display.DEFAULT_DISPLAY, { it.run() }, cb) }
        latch.await(6, TimeUnit.SECONDS)
        if (done != null) return done
        return when (err) {
            AccessibilityService.ERROR_TAKE_SCREENSHOT_INTERVAL_TIME_SHORT -> null
            AccessibilityService.ERROR_TAKE_SCREENSHOT_NO_ACCESSIBILITY_ACCESS -> "截图失败：无障碍没有截图权限"
            AccessibilityService.ERROR_TAKE_SCREENSHOT_INVALID_DISPLAY -> "截图失败：显示 ID 不对"
            //ERROR_TAKE_SCREENSHOT_SECURE_WINDOW 是 API34 才有的常量，这里不引用它，免得低版本 NoSuchFieldError
            -1 -> "截图超时"
            else -> null
        }
    } //单次截图
} //屏幕操作

/** 无障碍服务本体：只负责挂载到 A11y，具体能力都在 A11y 里 */
class A11yService : AccessibilityService() {
    override fun onServiceConnected() {
        super.onServiceConnected()
        runCatching {
            serviceInfo = (serviceInfo ?: AccessibilityServiceInfo()).apply {
                flags = flags or
                    AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS or
                    AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS or
                    AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS
                notificationTimeout = 80
            }
        }
        Log.i(A11y.TAG, "connected flags=" + runCatching { serviceInfo.flags }.getOrDefault(0))
        A11y.attach(this)
        //顺带把胶囊与桌宠的宿主也换成无障碍窗层：不需要悬浮窗权限就能显示在上面
        Capsule.attachA11y(this)
        Pet.attachA11y(this)
        //操作反馈层：模型点击 / 长按 / 滑动时在这层画涟漪与轨迹（只画不点，不吃手势）
        A11yFx.attach(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        A11y.detach(this)
        Pet.detachA11y()
        A11yFx.detach() //服务解绑（比如用户关掉无障碍）：反馈层一并拆掉，免得留一层空窗
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        A11y.detach(this)
        Capsule.detachA11y()
        A11yFx.detach()
        super.onDestroy()
    }
} //屏幕操作服务