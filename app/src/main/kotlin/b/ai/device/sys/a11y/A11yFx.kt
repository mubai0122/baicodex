/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-02 09:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.sys.a11y

// 操作反馈层：模型在屏幕上点 / 长按 / 滑动时，用一层「摸不到」的透明窗画涟漪与轨迹。
// 窗口走无障碍窗层级（TYPE_ACCESSIBILITY_OVERLAY），不需要悬浮窗权限；
// 全程只画不点（FLAG_NOT_TOUCHABLE），不会抢走手势，也不影响被操作的 app。

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.ui.graphics.toArgb
import kotlin.math.max
import kotlin.math.min

// Fallback accent + the highlight white used by the touch ripples (ARGB ints, paint level).
private const val ACCENT_FALLBACK: Int = 0xFF2F6BFF.toInt()
private const val FX_WHITE: Int = 0xFFFFFFFF.toInt()

object A11yFx {
    private val main = Handler(Looper.getMainLooper())

    @Volatile
    private var ctx: Context? = null

    @Volatile
    private var host: WindowManager? = null

    private var view: FxView? = null

    /** 失效保护：单条特效最长存活时间，防止某条动画没结尾把整层窗口一直挂着 */
    private const val MAX_LIFE_MS = 6_000L

    fun attach(c: Context) {
        ctx = c
        main.post { ensure() }
    }

    fun detach() {
        ctx = null
        main.post { remove() }
    } //服务断开：整层拆掉

    /** 点击：一圈扩散涟漪 + 按下点的实心点（时长与真实手势一致） */
    fun tap(x: Int, y: Int, dur: Long) = emit(FxView.KIND_TAP, x, y, x, y, dur)

    /** 长按：按住时给「进度环」，松手瞬间补一圈爆闪 */
    fun longPress(x: Int, y: Int, dur: Long) = emit(FxView.KIND_LONG, x, y, x, y, dur)

    /** 滑动：一条带光头的轨迹，光头位置按真实手势进度走 */
    fun swipe(x1: Int, y1: Int, x2: Int, y2: Int, dur: Long) = emit(FxView.KIND_SWIPE, x1, y1, x2, y2, dur)

    private fun emit(kind: Int, x1: Int, y1: Int, x2: Int, y2: Int, dur: Long) {
        main.post {
            val v = ensure() ?: return@post
            v.play(kind, x1.toFloat(), y1.toFloat(), x2.toFloat(), y2.toFloat(), dur.coerceIn(0L, MAX_LIFE_MS))
        }
    } //投递一条特效

    /** 懒建窗口：主线程调用，重复调用不会重建 */
    private fun ensure(): FxView? {
        view?.let { return it }
        val c = ctx ?: return null
        return runCatching {
            val v = FxView(c)
            val wm = c.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val lp = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                //只画不点：不吃触摸、不抢焦点，避免挡住模型要点的目标
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                if (Build.VERSION.SDK_INT >= 28) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
                //部分 ROM 会读标题做窗口归类，给个固定名字便于系统日志排查
                title = "bai-a11y-fx"
            }
            wm.addView(v, lp)
            host = wm
            view = v
            v
        }.getOrNull()
    } //创建反馈窗

    private fun remove() {
        val v = view ?: return
        view = null
        runCatching { host?.removeView(v) }
        host = null
    } //拆窗

    /**
     * 反馈画布：所有特效按「起始时间 + 时长」自己算进度，onDraw 里统一画。
     * 不用 ValueAnimator 是为了让多指并发的多条特效共用一个帧循环，也不会因为对象池被回收而丢帧。
     */
    private class FxView(c: Context) : View(c) {
        companion object {
            const val KIND_TAP = 0
            const val KIND_LONG = 1
            const val KIND_SWIPE = 2
        }

        private val density = resources.displayMetrics.density

        /** 一条特效：kind + 起止坐标 + 手势本体时长 + 开始时间（nanoTime） */
        private class Fx(
            val kind: Int,
            val x1: Float,
            val y1: Float,
            val x2: Float,
            val y2: Float,
            val dur: Long,
            val start: Long
        )

        private val live = ArrayList<Fx>(4)
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }

        /** 主色取自主题强调色，保证和 App 内观感一致 */
        private val accent: Int = runCatching { b.ai.ui.theme.AccentBlue.toArgb() }.getOrDefault(ACCENT_FALLBACK)
        private val white = FX_WHITE

        private fun dp(v: Float): Float = v * density

        fun play(kind: Int, x1: Float, y1: Float, x2: Float, y2: Float, dur: Long) {
            //同一时刻只保留少量特效，防止模型高频连点时无限堆积
            if (live.size > 6) live.removeAt(0)
            live.add(Fx(kind, x1, y1, x2, y2, dur, System.nanoTime()))
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (live.isEmpty()) return
            val now = System.nanoTime()
            val dead = ArrayList<Fx>()
            for (f in live) {
                val el = (now - f.start) / 1_000_000L
                val life = drawOne(canvas, f, el)
                if (el > life) dead.add(f)
            }
            live.removeAll(dead)
            if (live.isNotEmpty()) postInvalidateOnAnimation()
        } //统一绘制一帧

        /** 画一条特效，返回它的总寿命（含尾巴动画），超过就该回收 */
        private fun drawOne(c: Canvas, f: Fx, el: Long): Long = when (f.kind) {
            KIND_TAP -> drawTap(c, f, el)
            KIND_LONG -> drawLong(c, f, el)
            else -> drawSwipe(c, f, el)
        } //分发

        /** 点击：按下点实心圆（手势期间常驻） + 一圈 300ms 扩散的涟漪 */
        private fun drawTap(c: Canvas, f: Fx, el: Long): Long {
            val press = f.dur.coerceAtLeast(1L)
            //按下点：手势期间实心，结束随涟漪一起淡出
            val holdA = if (el <= press) 1f else max(0f, 1f - (el - press) / 220f)
            paint.style = Paint.Style.FILL
            paint.color = white
            paint.alpha = (70 * holdA).toInt()
            c.drawCircle(f.x1, f.y1, dp(11f), paint)
            //涟漪：半径 6dp → 30dp，透明度线性衰减
            val q = min(1f, el / 320f)
            if (q < 1f) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = dp(2.6f) * (1f - 0.35f * q)
                paint.color = accent
                paint.alpha = ((1f - q) * 235).toInt()
                c.drawCircle(f.x1, f.y1, dp(6f) + dp(24f) * q, paint)
            }
            //中心点再来一圈短促的强调环，让「点到了」更明确
            val q2 = min(1f, el / 240f)
            if (q2 < 1f) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = dp(3.2f)
                paint.color = white
                paint.alpha = ((1f - q2) * 200).toInt()
                c.drawCircle(f.x1, f.y1, dp(4f) + dp(9f) * q2, paint)
            }
            return 340L
        } //点击涟漪

        /** 长按：按住时实心点 + 绕圈进度（进度 = 已按/需要按多久），松手后补一圈爆闪 */
        private fun drawLong(c: Canvas, f: Fx, el: Long): Long {
            val press = f.dur.coerceAtLeast(200L)
            val inPress = el <= press
            val p = min(1f, el.toFloat() / press)
            paint.style = Paint.Style.FILL
            paint.color = accent
            paint.alpha = if (inPress) 60 else 0
            if (inPress) c.drawCircle(f.x1, f.y1, dp(12f), paint)
            //进度环：从 12 点方向开始扫，扫满即长按达成
            val r = dp(15f) + dp(3f) * p
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = dp(3f)
            paint.color = accent
            paint.alpha = if (inPress) 235 else 0
            if (inPress) {
                val box = RectF(f.x1 - r, f.y1 - r, f.x1 + r, f.y1 + r)
                c.drawArc(box, -90f, 360f * p, false, paint)
            }
            //底环：一直淡淡的，让长按目标位置始终可见
            paint.color = white
            paint.alpha = if (inPress) 90 else 0
            paint.strokeWidth = dp(1.6f)
            if (inPress) c.drawCircle(f.x1, f.y1, dp(15f), paint)
            //松手爆闪
            if (!inPress) {
                val q = min(1f, (el - press) / 300f)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = dp(3.4f) * (1f - 0.4f * q)
                paint.color = accent
                paint.alpha = ((1f - q) * 235).toInt()
                c.drawCircle(f.x1, f.y1, dp(18f) + dp(22f) * q, paint)
                paint.style = Paint.Style.FILL
                paint.color = white
                paint.alpha = ((1f - q) * 120).toInt()
                c.drawCircle(f.x1, f.y1, dp(8f) * (1f - q), paint)
            }
            return press + 320L
        } //长按进度

        /** 滑动：淡轨迹打底 + 高亮拖尾 + 光头，光头位置按手势进度推进 */
        private fun drawSwipe(c: Canvas, f: Fx, el: Long): Long {
            val dur = f.dur.coerceAtLeast(1L)
            val h = min(1f, el.toFloat() / dur)
            //整段淡轨迹：让方向一眼可见
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = dp(3f)
            paint.color = white
            paint.alpha = 55
            c.drawLine(f.x1, f.y1, f.x2, f.y2, paint)
            val hx = f.x1 + (f.x2 - f.x1) * h
            val hy = f.y1 + (f.y2 - f.y1) * h
            //高亮拖尾：从光头往回 32% 的一段
            val t = max(0f, h - 0.32f)
            val tx = f.x1 + (f.x2 - f.x1) * t
            val ty = f.y1 + (f.y2 - f.y1) * t
            paint.strokeWidth = dp(6f)
            paint.color = accent
            paint.alpha = 210
            c.drawLine(tx, ty, hx, hy, paint)
            //光头：外发光 + 白心
            paint.style = Paint.Style.FILL
            paint.color = accent
            paint.alpha = 150
            c.drawCircle(hx, hy, dp(10f), paint)
            paint.color = white
            paint.alpha = 225
            c.drawCircle(hx, hy, dp(4.5f), paint)
            //结束后整段淡出，避免残影突然消失
            if (h >= 1f) {
                val q = min(1f, (el - dur) / 200f)
                paint.style = Paint.Style.FILL
                paint.color = accent
                paint.alpha = ((1f - q) * 90).toInt()
                if (q < 1f) c.drawCircle(f.x2, f.y2, dp(10f) + dp(10f) * q, paint)
                return dur + 220L
            }
            return dur + 220L
        } //滑动轨迹
    } //反馈画布
} //操作反馈层