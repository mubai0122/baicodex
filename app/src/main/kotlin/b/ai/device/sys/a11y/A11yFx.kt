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

private const val ACCENT_FALLBACK: Int = 0xFF2F6BFF.toInt()
private const val FX_WHITE: Int = 0xFFFFFFFF.toInt()

object A11yFx {
    private val main = Handler(Looper.getMainLooper())

    @Volatile private var ctx: Context? = null

    @Volatile private var host: WindowManager? = null

    private var view: FxView? = null

    private const val MAX_LIFE_MS = 6_000L

    fun attach(c: Context) {
        ctx = c
        main.post { ensure() }
    }

    fun detach() {
        ctx = null
        main.post { remove() }
    }

    fun tap(x: Int, y: Int, dur: Long) = emit(FxView.KIND_TAP, x, y, x, y, dur)

    fun longPress(x: Int, y: Int, dur: Long) = emit(FxView.KIND_LONG, x, y, x, y, dur)

    fun swipe(x1: Int, y1: Int, x2: Int, y2: Int, dur: Long) =
        emit(FxView.KIND_SWIPE, x1, y1, x2, y2, dur)

    private fun emit(kind: Int, x1: Int, y1: Int, x2: Int, y2: Int, dur: Long) {
        main.post {
            val v = ensure() ?: return@post
            v.play(
                kind,
                x1.toFloat(),
                y1.toFloat(),
                x2.toFloat(),
                y2.toFloat(),
                dur.coerceIn(0L, MAX_LIFE_MS),
            )
        }
    }

    private fun ensure(): FxView? {
        view?.let {
            return it
        }
        val c = ctx ?: return null
        return runCatching {
            val v = FxView(c)
            val wm = c.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val lp =
                WindowManager.LayoutParams(
                        WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                        PixelFormat.TRANSLUCENT,
                    )
                    .apply {
                        gravity = Gravity.TOP or Gravity.START
                        if (Build.VERSION.SDK_INT >= 28) {
                            layoutInDisplayCutoutMode =
                                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                        }

                        title = "bai-a11y-fx"
                    }
            wm.addView(v, lp)
            host = wm
            view = v
            v
        }
            .getOrNull()
    }

    private fun remove() {
        val v = view ?: return
        view = null
        runCatching { host?.removeView(v) }
        host = null
    }

    private class FxView(c: Context) : View(c) {
        companion object {
            const val KIND_TAP = 0
            const val KIND_LONG = 1
            const val KIND_SWIPE = 2
        }

        private val density = resources.displayMetrics.density

        private class Fx(
            val kind: Int,
            val x1: Float,
            val y1: Float,
            val x2: Float,
            val y2: Float,
            val dur: Long,
            val start: Long,
        )

        private val live = ArrayList<Fx>(4)
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }

        private val accent: Int = runCatching {
            b.ai.ui.theme.AccentBlue.toArgb()
        }
            .getOrDefault(ACCENT_FALLBACK)
        private val white = FX_WHITE

        private fun dp(v: Float): Float = v * density

        fun play(kind: Int, x1: Float, y1: Float, x2: Float, y2: Float, dur: Long) {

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
        }

        private fun drawOne(c: Canvas, f: Fx, el: Long): Long =
            when (f.kind) {
                KIND_TAP -> drawTap(c, f, el)
                KIND_LONG -> drawLong(c, f, el)
                else -> drawSwipe(c, f, el)
            }

        private fun drawTap(c: Canvas, f: Fx, el: Long): Long {
            val press = f.dur.coerceAtLeast(1L)

            val holdA = if (el <= press) 1f else max(0f, 1f - (el - press) / 220f)
            paint.style = Paint.Style.FILL
            paint.color = white
            paint.alpha = (70 * holdA).toInt()
            c.drawCircle(f.x1, f.y1, dp(11f), paint)

            val q = min(1f, el / 320f)
            if (q < 1f) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = dp(2.6f) * (1f - 0.35f * q)
                paint.color = accent
                paint.alpha = ((1f - q) * 235).toInt()
                c.drawCircle(f.x1, f.y1, dp(6f) + dp(24f) * q, paint)
            }

            val q2 = min(1f, el / 240f)
            if (q2 < 1f) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = dp(3.2f)
                paint.color = white
                paint.alpha = ((1f - q2) * 200).toInt()
                c.drawCircle(f.x1, f.y1, dp(4f) + dp(9f) * q2, paint)
            }
            return 340L
        }

        private fun drawLong(c: Canvas, f: Fx, el: Long): Long {
            val press = f.dur.coerceAtLeast(200L)
            val inPress = el <= press
            val p = min(1f, el.toFloat() / press)
            paint.style = Paint.Style.FILL
            paint.color = accent
            paint.alpha = if (inPress) 60 else 0
            if (inPress) c.drawCircle(f.x1, f.y1, dp(12f), paint)

            val r = dp(15f) + dp(3f) * p
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = dp(3f)
            paint.color = accent
            paint.alpha = if (inPress) 235 else 0
            if (inPress) {
                val box = RectF(f.x1 - r, f.y1 - r, f.x1 + r, f.y1 + r)
                c.drawArc(box, -90f, 360f * p, false, paint)
            }

            paint.color = white
            paint.alpha = if (inPress) 90 else 0
            paint.strokeWidth = dp(1.6f)
            if (inPress) c.drawCircle(f.x1, f.y1, dp(15f), paint)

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
        }

        private fun drawSwipe(c: Canvas, f: Fx, el: Long): Long {
            val dur = f.dur.coerceAtLeast(1L)
            val h = min(1f, el.toFloat() / dur)

            paint.style = Paint.Style.STROKE
            paint.strokeWidth = dp(3f)
            paint.color = white
            paint.alpha = 55
            c.drawLine(f.x1, f.y1, f.x2, f.y2, paint)
            val hx = f.x1 + (f.x2 - f.x1) * h
            val hy = f.y1 + (f.y2 - f.y1) * h

            val t = max(0f, h - 0.32f)
            val tx = f.x1 + (f.x2 - f.x1) * t
            val ty = f.y1 + (f.y2 - f.y1) * t
            paint.strokeWidth = dp(6f)
            paint.color = accent
            paint.alpha = 210
            c.drawLine(tx, ty, hx, hy, paint)

            paint.style = Paint.Style.FILL
            paint.color = accent
            paint.alpha = 150
            c.drawCircle(hx, hy, dp(10f), paint)
            paint.color = white
            paint.alpha = 225
            c.drawCircle(hx, hy, dp(4.5f), paint)

            if (h >= 1f) {
                val q = min(1f, (el - dur) / 200f)
                paint.style = Paint.Style.FILL
                paint.color = accent
                paint.alpha = ((1f - q) * 90).toInt()
                if (q < 1f) c.drawCircle(f.x2, f.y2, dp(10f) + dp(10f) * q, paint)
                return dur + 220L
            }
            return dur + 220L
        }
    }
}
