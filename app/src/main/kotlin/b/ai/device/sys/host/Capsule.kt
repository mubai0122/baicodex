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

package b.ai.device.sys.host

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import b.ai.net.api.llm.text

object Capsule {
    private val main = Handler(Looper.getMainLooper())

    private const val IDLE_MS = 300_000L

    @Volatile private var a11yCtx: Context? = null

    @Volatile private var appCtx: Context? = null

    private var view: View? = null
    private var label: TextView? = null
    private var host: WindowManager? = null

    fun attachA11y(c: Context) {
        a11yCtx = c
    }

    fun detachA11y() {
        a11yCtx = null
        end()
    }

    fun attachApp(c: Context) {
        appCtx = c.applicationContext
    }

    @Volatile
    var pinned: Boolean = false
        private set

    private var lastAt = 0L

    private val guard =
        object : Runnable {
            override fun run() {
                if (!pinned) return
                if (System.currentTimeMillis() - lastAt > IDLE_MS) end()
                else main.postDelayed(this, 15_000L)
            }
        }

    fun show(text: String) {
        main.post {
            lastAt = System.currentTimeMillis()
            render(text)
        }
    }

    fun hide() {
        main.post { if (!pinned) remove() }
    }

    fun begin(text: String) {
        main.post {
            pinned = true
            lastAt = System.currentTimeMillis()
            render(text)
            main.removeCallbacks(guard)
            main.postDelayed(guard, 15_000L)
        }
    }

    fun end() {
        main.post {
            pinned = false
            main.removeCallbacks(guard)
            remove()
        }
    }

    private fun render(text: String) {
        val w = view
        if (w != null && host != null) {
            label?.text = text
            return
        }
        val (c, type) = pick() ?: return
        val wm = c.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return
        val root =
            LinearLayout(c).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(c, 14), dp(c, 8), dp(c, 16), dp(c, 8))
                background =
                    GradientDrawable().apply {
                        cornerRadius = dp(c, 24).toFloat()
                        setColor(Color.WHITE)
                    }
            }
        val bar =
            ProgressBar(c).apply {
                isIndeterminate = true
                if (Build.VERSION.SDK_INT >= 21)
                    indeterminateTintList =
                        android.content.res.ColorStateList.valueOf(Color.parseColor("#2F6BFF"))
            }
        root.addView(bar, LinearLayout.LayoutParams(dp(c, 16), dp(c, 16)))
        val tv =
            TextView(c).apply {
                this.text = text
                setTextColor(Color.parseColor("#1B1F26"))
                textSize = 12.5f
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }
        root.addView(
            tv,
            LinearLayout.LayoutParams(dp(c, 190), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginStart = dp(c, 8)
            },
        )
        val lp =
            WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    type,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    android.graphics.PixelFormat.TRANSLUCENT,
                )
                .apply {
                    gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                    y = dp(c, 54)
                }
        val ok = runCatching { wm.addView(root, lp) }.isSuccess
        if (!ok) return
        view = root
        label = tv
        host = wm
    }

    private fun remove() {
        val w = view ?: return
        runCatching { host?.removeView(w) }
        view = null
        label = null
        host = null
    }

    private fun pick(): Pair<Context, Int>? {
        a11yCtx?.let {
            return it to WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        }
        val c = appCtx ?: return null
        val can = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(c)
        if (!can) return null
        val type =
            if (Build.VERSION.SDK_INT >= 26) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
            }
        return c to type
    }

    private fun dp(c: Context, v: Int): Int = (c.resources.displayMetrics.density * v).toInt()
}
