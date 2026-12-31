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

import android.util.Log
import android.view.Choreographer
import b.ai.R
import b.ai.ui.glass.fx.GlassPerf

object PerfProbe {
    private const val TAG = "PerfProbe"
    private var installed = false
    private var lastNanos = 0L

    fun install() {
        if (installed) return
        installed = true
        val cb =
            object : Choreographer.FrameCallback {
                override fun doFrame(frameTimeNanos: Long) {
                    val prev = lastNanos
                    lastNanos = frameTimeNanos

                    if (prev != 0L) {
                        val gap = (frameTimeNanos - prev) / 1_000_000L
                        if (gap >= 48L) {
                            Log.w(
                                TAG,
                                b.ai.App.self.getString(
                                    R.string.tx_983d58f9,
                                    gap,
                                    GlassPerf.scrolling,
                                ) +
                                    "anim=${GlassPerf.anim} dialog=${GlassPerf.dialog} heavy=${GlassPerf.heavy}",
                            )
                        }
                    }
                    Choreographer.getInstance().postFrameCallback(this)
                }
            }
        Choreographer.getInstance().postFrameCallback(cb)
    }
}
