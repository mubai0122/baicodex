/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:20
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.overlay.ime

import android.app.Activity
import android.graphics.Rect
import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

object Ime {

    var fallback by mutableStateOf(0)
        private set

    var inset by mutableStateOf(0)
        private set

    private var lastLog = ""

    private var lastIme = -1

    fun attach(act: Activity) {
        val root = act.window?.decorView ?: return

        root.viewTreeObserver.addOnGlobalLayoutListener { sync(root) }
        sync(root)
    }

    private fun sync(root: View) {
        val wi = ViewCompat.getRootWindowInsets(root)
        val imePx = wi?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0
        val navPx = wi?.getInsets(WindowInsetsCompat.Type.navigationBars())?.bottom ?: 0

        val shown = wi?.isVisible(WindowInsetsCompat.Type.ime()) == true

        if (imePx != lastIme) {
            lastIme = imePx
            b.ai.ui.glass.fx.GlassPerf.animWindow(320L)
        }

        if (imePx > 0) {
            fallback = 0
            inset = imePx
            log("官方上报 shown=$shown", root, imePx, navPx, 0, 0)
            return
        }
        val r = Rect()

        root.getWindowVisibleDisplayFrame(r)
        if (root.height <= 0) return

        val covered = root.height - r.bottom - navPx
        val h = root.height

        val fb =
            when {
                covered < h / 8 -> 0
                covered > h * 9 / 10 -> 0
                else -> covered
            }
        fallback = fb
        inset = fb
        log("可见区域差 shown=$shown", root, imePx, navPx, covered, fb)
    }

    private fun log(how: String, root: View, ime: Int, nav: Int, covered: Int, fb: Int) {

        val s = "$how root=${root.height} ime=$ime nav=$nav covered=$covered fb=$fb"
        if (s == lastLog) return
        lastLog = s
        android.util.Log.w("Ime", s)
    }
}
