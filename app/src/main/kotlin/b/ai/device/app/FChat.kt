/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:10
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.app

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import b.ai.core.cfg.app.Cfg
import b.ai.device.sys.host.SecureWin
import b.ai.ui.overlay.FChatUi
import b.ai.ui.theme.BaiTheme

object FChat {
    private val main = Handler(Looper.getMainLooper())
    private var ctx: Context? = null
    private var host: WindowManager? = null
    private var view: View? = null
    private var lp: WindowManager.LayoutParams? = null
    private var owner: FloatOwner? = null

    @Volatile
    var visible: Boolean = false
        private set

    fun attach(c: Context) {
        ctx = c.applicationContext
    }

    fun canShow(c: Context): Boolean {
        val cc = ctx ?: c.applicationContext
        return runCatching { Settings.canDrawOverlays(cc) }.getOrDefault(false)
    }

    fun show(c: Context? = null): Boolean {
        c?.let { attach(it) }
        val cc = ctx ?: return false
        if (!canShow(cc)) return false
        main.post { render() }
        return true
    }

    fun hide() {
        main.post { remove() }
    }

    fun apply() {
        main.post { layout() }
    }

    fun moveBy(dx: Float, dy: Float) {
        val v = view ?: return
        val p = lp ?: return
        val dm = ctx?.resources?.displayMetrics ?: return
        p.x = (p.x + dx.toInt()).coerceIn(0, (dm.widthPixels - p.width).coerceAtLeast(0))
        p.y = (p.y + dy.toInt()).coerceIn(0, (dm.heightPixels - p.height).coerceAtLeast(0))
        runCatching { host?.updateViewLayout(v, p) }
    }

    fun savePos() {
        lp?.let {
            Cfg.fcX = it.x
            Cfg.fcY = it.y
        }
    }

    private fun dp(v: Int): Int {
        val d = ctx?.resources?.displayMetrics?.density ?: 1f
        return (v * d).toInt()
    }

    private fun render() {
        if (visible) {
            layout()
            return
        }
        val cc = ctx ?: return
        val wm = cc.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return
        val o = FloatOwner()
        val cv = ComposeView(cc)
        cv.setViewTreeLifecycleOwner(o)
        cv.setViewTreeSavedStateRegistryOwner(o)
        cv.setContent { BaiTheme { FChatUi(onClose = { hide() }) } }
        val p = build(cc)
        SecureWin.open(wm, cv, p)
        runCatching { wm.addView(cv, p) }
            .onFailure {
                return
            }
        host = wm
        view = cv
        lp = p
        owner = o
        visible = true
    }

    private fun build(cc: Context): WindowManager.LayoutParams {
        val dm = cc.resources.displayMetrics
        val p =
            WindowManager.LayoutParams(
                dp(Cfg.fcW.coerceIn(200, 600)),
                dp(Cfg.fcH.coerceIn(240, 900)),
                if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                else WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT,
            )
        p.gravity = Gravity.TOP or Gravity.START
        p.x =
            if (Cfg.fcX >= 0) Cfg.fcX.coerceAtMost((dm.widthPixels - p.width).coerceAtLeast(0))
            else (dm.widthPixels - p.width - dp(10)).coerceAtLeast(0)
        p.y =
            if (Cfg.fcY >= 0) Cfg.fcY.coerceAtMost((dm.heightPixels - p.height).coerceAtLeast(0))
            else dm.heightPixels / 5
        p.alpha = Cfg.fcAlpha.coerceIn(35, 100) / 100f
        p.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        return p
    }

    private fun layout() {
        val v = view ?: return
        val p = lp ?: return
        val dm = ctx?.resources?.displayMetrics ?: return
        p.width = dp(Cfg.fcW.coerceIn(200, 600))
        p.height = dp(Cfg.fcH.coerceIn(240, 900))
        p.alpha = Cfg.fcAlpha.coerceIn(35, 100) / 100f
        p.x = p.x.coerceIn(0, (dm.widthPixels - p.width).coerceAtLeast(0))
        p.y = p.y.coerceIn(0, (dm.heightPixels - p.height).coerceAtLeast(0))
        runCatching { host?.updateViewLayout(v, p) }
    }

    private fun remove() {
        val v = view ?: return
        runCatching { host?.removeView(v) }
        SecureWin.close(v)
        view = null
        lp = null
        owner = null
        visible = false
    }
}

private class FloatOwner : LifecycleOwner, SavedStateRegistryOwner {
    private val reg = LifecycleRegistry(this)
    private val ssr = SavedStateRegistryController.create(this)

    init {
        ssr.performAttach()
        ssr.performRestore(null)
        reg.currentState = Lifecycle.State.RESUMED
    }

    override val lifecycle: Lifecycle
        get() = reg

    override val savedStateRegistry: SavedStateRegistry
        get() = ssr.savedStateRegistry
}
